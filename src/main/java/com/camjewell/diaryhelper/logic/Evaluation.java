package com.camjewell.diaryhelper.logic;

import java.util.Collections;
import java.util.List;
import lombok.Value;

@Value
public class Evaluation
{
	Outcome outcome;
	/** What is still in the way, one entry per requirement. Empty when met. */
	List<String> problems;
	/** Total levels short of the requirement, before boosts. */
	int levelsMissing;

	static Evaluation met()
	{
		return new Evaluation(Outcome.MET, Collections.emptyList(), 0);
	}

	static Evaluation of(Outcome outcome, String problem)
	{
		return new Evaluation(outcome, Collections.singletonList(problem), 0);
	}
}
