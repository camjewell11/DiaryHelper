package com.camjewell.diaryhelper.logic;

/**
 * Result of one requirement, ordered worst to best so "all of" is the minimum and "any of" the maximum.
 */
public enum Outcome
{
	UNMET,
	UNKNOWN,
	BOOST,
	MET
}
