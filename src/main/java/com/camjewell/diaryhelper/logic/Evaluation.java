package com.camjewell.diaryhelper.logic;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import lombok.Value;

@Value
public class Evaluation
{
	Outcome outcome;
	/** What is still in the way, one entry per requirement. Empty when met. */
	List<Problem> problems;
	/** Total levels short of the requirement, before boosts. */
	int levelsMissing;

	@Value
	public static class Problem
	{
		String text;
		/** BOOST when any boost in the game is enough, even one the player didn't select. */
		Outcome outcome;
	}

	/** The outcome if the player had every boost. */
	public Outcome withEveryBoost()
	{
		return problems.stream().map(Problem::getOutcome).min(Comparator.naturalOrder()).orElse(Outcome.MET);
	}

	String text()
	{
		return problems.stream().map(Problem::getText).collect(Collectors.joining(" and "));
	}

	static Evaluation met()
	{
		return new Evaluation(Outcome.MET, Collections.emptyList(), 0);
	}

	static Evaluation of(Outcome outcome, String problem)
	{
		return of(outcome, problem, 0);
	}

	static Evaluation of(Outcome outcome, String problem, int levelsMissing)
	{
		return of(outcome, new Problem(problem, outcome), levelsMissing);
	}

	static Evaluation of(Outcome outcome, Problem problem, int levelsMissing)
	{
		return new Evaluation(outcome, Collections.singletonList(problem), levelsMissing);
	}
}
