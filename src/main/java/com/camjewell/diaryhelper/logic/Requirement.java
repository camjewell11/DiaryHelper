package com.camjewell.diaryhelper.logic;

import java.util.Collections;
import java.util.List;

public interface Requirement
{
	Evaluation evaluate(AccountSnapshot account, BoostPool boosts);

	/** The requirement itself, regardless of the account. */
	String describe();

	/** The requirements inside a group, or none. */
	default List<Requirement> children()
	{
		return Collections.emptyList();
	}
}
