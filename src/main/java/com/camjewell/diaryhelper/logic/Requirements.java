package com.camjewell.diaryhelper.logic;

import com.camjewell.diaryhelper.data.DiaryItem;
import com.camjewell.diaryhelper.data.DiaryVar;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import lombok.Value;
import net.runelite.api.Quest;
import net.runelite.api.QuestState;
import net.runelite.api.Skill;

public final class Requirements
{
	private Requirements()
	{
	}

	public enum QuestStage
	{
		STARTED,
		PARTIAL,
		FINISHED
	}

	/** Combines requirements that all have to be met. */
	public static Evaluation all(List<Requirement> requirements, AccountSnapshot account, BoostPool boosts)
	{
		Outcome outcome = Outcome.MET;
		List<Evaluation.Problem> problems = new ArrayList<>();
		int levels = 0;
		for (Requirement requirement : requirements)
		{
			Evaluation evaluation = requirement.evaluate(account, boosts);
			outcome = Collections.min(List.of(outcome, evaluation.getOutcome()));
			problems.addAll(evaluation.getProblems());
			levels += evaluation.getLevelsMissing();
		}
		return new Evaluation(outcome, Collections.unmodifiableList(problems), levels);
	}

	@Value
	public static class All implements Requirement
	{
		List<Requirement> requirements;

		@Override
		public Evaluation evaluate(AccountSnapshot account, BoostPool boosts)
		{
			return all(requirements, account, boosts);
		}

		@Override
		public String describe()
		{
			return requirements.stream().map(Requirement::describe).collect(Collectors.joining(" and "));
		}

		@Override
		public List<Requirement> children()
		{
			return requirements;
		}
	}

	@Value
	public static class Any implements Requirement
	{
		List<Requirement> requirements;

		@Override
		public Evaluation evaluate(AccountSnapshot account, BoostPool boosts)
		{
			List<Evaluation> options = new ArrayList<>();
			Outcome best = Outcome.UNMET;
			Outcome boosted = Outcome.UNMET;
			int levels = Integer.MAX_VALUE;
			for (Requirement requirement : requirements)
			{
				Evaluation option = requirement.evaluate(account, boosts);
				options.add(option);
				best = Collections.max(List.of(best, option.getOutcome()));
				boosted = Collections.max(List.of(boosted, option.withEveryBoost()));
			}
			if (best == Outcome.MET)
			{
				return Evaluation.met();
			}

			List<String> texts = new ArrayList<>();
			for (Evaluation option : options)
			{
				if (option.getOutcome() == best)
				{
					levels = Math.min(levels, option.getLevelsMissing());
				}
				// Once a boost is enough, the options that need more than that are noise
				if (best != Outcome.BOOST || option.getOutcome() == best)
				{
					texts.add(option.text());
				}
			}
			return Evaluation.of(best, new Evaluation.Problem(String.join(" or ", texts), boosted), levels);
		}

		@Override
		public String describe()
		{
			return requirements.stream().map(Requirement::describe).collect(Collectors.joining(", or "));
		}

		@Override
		public List<Requirement> children()
		{
			return requirements;
		}
	}

	@Value
	public static class SkillLevel implements Requirement
	{
		Skill skill;
		int level;
		boolean boostable;
		/** Done inside the player's own house, where tea can boost it. */
		boolean house;
		/** Built with a saw, so a crystal saw helps. */
		boolean saw;

		@Override
		public Evaluation evaluate(AccountSnapshot account, BoostPool boosts)
		{
			Integer current = account.getLevels().get(skill);
			if (current == null)
			{
				return Evaluation.of(Outcome.UNKNOWN, skill.getName() + " level not read yet");
			}
			int gap = level - current;
			if (gap <= 0)
			{
				return Evaluation.met();
			}

			String boost = boostable ? boosts.covering(this, current) : null;
			if (boost != null)
			{
				return Evaluation.of(Outcome.BOOST,
					"Needs +" + gap + " " + skill.getName() + " (" + boost + ")", gap);
			}
			boolean possible = boostable && BoostPool.ALL.covering(this, current) != null;
			return Evaluation.of(Outcome.UNMET, new Evaluation.Problem(
				skill.getName() + " " + current + "/" + level + (boostable ? "" : " (can't boost)"),
				possible ? Outcome.BOOST : Outcome.UNMET), gap);
		}

		@Override
		public String describe()
		{
			return level + " " + skill.getName() + (boostable ? "" : " (can't boost)");
		}
	}

	/** Several skills added together, such as Attack and Strength for the Warriors' Guild. */
	@Value
	public static class SkillTotal implements Requirement
	{
		List<Skill> skills;
		int total;

		@Override
		public Evaluation evaluate(AccountSnapshot account, BoostPool boosts)
		{
			int current = 0;
			for (Skill skill : skills)
			{
				Integer level = account.getLevels().get(skill);
				if (level == null)
				{
					return Evaluation.of(Outcome.UNKNOWN, names() + " levels not read yet");
				}
				current += level;
			}
			return current >= total ? Evaluation.met() : Evaluation.of(Outcome.UNMET,
				names() + " " + current + "/" + total, total - current);
		}

		@Override
		public String describe()
		{
			return total + " " + names() + " combined";
		}

		private String names()
		{
			return skills.stream().map(Skill::getName).collect(Collectors.joining(" + "));
		}
	}

	/** One skill, whichever it is, at this level. */
	@Value
	public static class AnySkill implements Requirement
	{
		int level;

		@Override
		public Evaluation evaluate(AccountSnapshot account, BoostPool boosts)
		{
			if (account.getLevels().isEmpty())
			{
				return Evaluation.of(Outcome.UNKNOWN, "Levels not read yet");
			}
			int highest = Collections.max(account.getLevels().values());
			return highest >= level ? Evaluation.met() : Evaluation.of(Outcome.UNMET,
				"Highest skill " + highest + "/" + level, level - highest);
		}

		@Override
		public String describe()
		{
			return level + " in any skill";
		}
	}

	@Value
	public static class AllQuests implements Requirement
	{
		@Override
		public Evaluation evaluate(AccountSnapshot account, BoostPool boosts)
		{
			Integer most = account.getVars().get(DiaryVar.QUEST_POINTS_MAX);
			if (most == null || most == 0)
			{
				return Evaluation.of(Outcome.UNKNOWN, "Quest points not read yet");
			}
			return account.getQuestPoints() >= most ? Evaluation.met()
				: Evaluation.of(Outcome.UNMET, "All quests (" + account.getQuestPoints() + "/" + most + " quest points)");
		}

		@Override
		public String describe()
		{
			return "All quests";
		}
	}

	@Value
	public static class QuestProgress implements Requirement
	{
		Quest quest;
		QuestStage stage;
		/** How far a partial quest has to be, or empty. */
		String note;

		@Override
		public Evaluation evaluate(AccountSnapshot account, BoostPool boosts)
		{
			QuestState state = account.getQuests().get(quest);
			if (state == null)
			{
				return Evaluation.of(Outcome.UNKNOWN, quest.getName() + " not read yet");
			}
			if (state == QuestState.FINISHED || stage == QuestStage.STARTED && state == QuestState.IN_PROGRESS)
			{
				return Evaluation.met();
			}
			if (stage == QuestStage.FINISHED)
			{
				return Evaluation.of(Outcome.UNMET, quest.getName() + " not finished");
			}
			if (state == QuestState.NOT_STARTED)
			{
				return Evaluation.of(Outcome.UNMET, quest.getName() + " not started");
			}
			// The client only says "in progress", not how far
			return Evaluation.of(Outcome.UNKNOWN, "Check " + quest.getName() + " progress" + suffix());
		}

		@Override
		public String describe()
		{
			switch (stage)
			{
				case STARTED:
					return "Started " + quest.getName();
				case PARTIAL:
					return "Part of " + quest.getName() + suffix();
				default:
					return quest.getName();
			}
		}

		private String suffix()
		{
			return note.isEmpty() ? "" : " (" + note + ")";
		}
	}

	@Value
	public static class QuestPoints implements Requirement
	{
		int points;

		@Override
		public Evaluation evaluate(AccountSnapshot account, BoostPool boosts)
		{
			return account.getQuestPoints() >= points ? Evaluation.met()
				: Evaluation.of(Outcome.UNMET, "Quest points " + account.getQuestPoints() + "/" + points);
		}

		@Override
		public String describe()
		{
			return points + " quest points";
		}
	}

	@Value
	public static class CombatLevel implements Requirement
	{
		int level;

		@Override
		public Evaluation evaluate(AccountSnapshot account, BoostPool boosts)
		{
			return account.getCombatLevel() >= level ? Evaluation.met()
				: Evaluation.of(Outcome.UNMET, "Combat level " + account.getCombatLevel() + "/" + level);
		}

		@Override
		public String describe()
		{
			return level + " combat";
		}
	}

	@Value
	public static class VarAtLeast implements Requirement
	{
		DiaryVar var;
		int min;
		String label;

		@Override
		public Evaluation evaluate(AccountSnapshot account, BoostPool boosts)
		{
			Integer value = account.getVars().get(var);
			if (value == null)
			{
				return Evaluation.of(Outcome.UNKNOWN, label + " not read yet");
			}
			if (value >= min)
			{
				return Evaluation.met();
			}
			return Evaluation.of(Outcome.UNMET, min == 1 ? label + " not unlocked" : label + " " + value + "/" + min);
		}

		@Override
		public String describe()
		{
			return min == 1 ? label : min + " " + label;
		}
	}

	/** Gear that changes the other requirements. Not finding it never proves the player doesn't own it. */
	@Value
	public static class OwnedGear implements Requirement
	{
		List<DiaryItem> gear;
		int count;
		String label;

		@Override
		public Evaluation evaluate(AccountSnapshot account, BoostPool boosts)
		{
			long found = gear.stream().filter(item -> account.count(item).total() > 0).count();
			return found >= count ? Evaluation.met()
				: Evaluation.of(Outcome.UNKNOWN, count + " " + label + " (found " + found + ")");
		}

		@Override
		public String describe()
		{
			return count + " " + label;
		}
	}

	@Value
	public static class ChompyBirds implements Requirement
	{
		int kills;

		@Override
		public Evaluation evaluate(AccountSnapshot account, BoostPool boosts)
		{
			Integer known = account.getChompyKills();
			if (known == null)
			{
				return Evaluation.of(Outcome.UNKNOWN,
					"Check: " + describe() + " (use Check kills on an ogre bow to update this)");
			}
			return known >= kills ? Evaluation.met()
				: Evaluation.of(Outcome.UNMET, String.format(Locale.ENGLISH, "Chompy bird kills %,d/%,d", known, kills));
		}

		@Override
		public String describe()
		{
			return String.format(Locale.ENGLISH, "%,d chompy bird kills", kills);
		}
	}

	@Value
	public static class ManualCheck implements Requirement
	{
		String text;

		@Override
		public Evaluation evaluate(AccountSnapshot account, BoostPool boosts)
		{
			return Evaluation.of(Outcome.UNKNOWN, "Check: " + text);
		}

		@Override
		public String describe()
		{
			return text;
		}
	}
}
