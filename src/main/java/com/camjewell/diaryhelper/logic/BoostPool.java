package com.camjewell.diaryhelper.logic;

import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import net.runelite.api.Skill;

/**
 * The boosts that count towards a task's status.
 */
public class BoostPool
{
	static final Set<Boost> OWN_HOUSE_ONLY = EnumSet.of(Boost.CUP_OF_TEA_CLAY, Boost.CUP_OF_TEA,
		Boost.CUP_OF_TEA_TRIMMED);
	static final BoostPool ALL = new BoostPool(EnumSet.allOf(Boost.class));

	private final Set<Boost> enabled = EnumSet.noneOf(Boost.class);

	public BoostPool(Collection<Boost> enabled)
	{
		this.enabled.addAll(enabled);
	}

	public static BoostPool none()
	{
		return new BoostPool(Collections.emptySet());
	}

	/**
	 * What to use to reach the level, or null if the enabled boosts can't. Prefers guaranteed boosts over random
	 * ones, then the smallest that is enough. Only a crystal saw is ever added to another boost.
	 */
	String covering(Requirements.SkillLevel requirement, int baseLevel)
	{
		Skill skill = requirement.getSkill();
		int gap = requirement.getLevel() - baseLevel;
		int saw = requirement.isSaw() && enabled.contains(Boost.CRYSTAL_SAW)
			? Boost.CRYSTAL_SAW.amount(skill, baseLevel) : 0;
		for (boolean random : new boolean[]{false, true})
		{
			Boost alone = smallest(requirement, baseLevel, gap, random);
			if (alone != null)
			{
				return name(alone, skill, baseLevel);
			}
			if (saw >= gap)
			{
				return Boost.CRYSTAL_SAW.getDisplayName();
			}
			Boost withSaw = saw == 0 ? null : smallest(requirement, baseLevel, gap - saw, random);
			if (withSaw != null)
			{
				return name(withSaw, skill, baseLevel) + " + " + Boost.CRYSTAL_SAW.getDisplayName();
			}
		}
		return null;
	}

	private Boost smallest(Requirements.SkillLevel requirement, int baseLevel, int gap, boolean random)
	{
		Skill skill = requirement.getSkill();
		Boost best = null;
		for (Boost boost : enabled)
		{
			if (boost == Boost.CRYSTAL_SAW || boost.isRandom() != random || !boost.getSkills().contains(skill)
				|| !requirement.isHouse() && OWN_HOUSE_ONLY.contains(boost)
				|| boost.amount(skill, baseLevel) < gap)
			{
				continue;
			}
			if (best == null || boost.amount(skill, baseLevel) < best.amount(skill, baseLevel))
			{
				best = boost;
			}
		}
		return best;
	}

	private static String name(Boost boost, Skill skill, int baseLevel)
	{
		return boost.isRandom()
			? boost.getDisplayName() + ", possible up to +" + boost.amount(skill, baseLevel)
			: boost.getDisplayName();
	}
}
