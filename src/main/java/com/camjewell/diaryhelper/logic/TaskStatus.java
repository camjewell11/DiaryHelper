package com.camjewell.diaryhelper.logic;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum TaskStatus
{
	COMPLETED("Completed"),
	CAN_DO("Can do now"),
	CAN_BOOST("Can do with a boost"),
	MISSING("Missing requirements"),
	NEEDS_CHECKING("Needs checking");

	private final String displayName;

	static TaskStatus of(Outcome outcome)
	{
		switch (outcome)
		{
			case MET:
				return CAN_DO;
			case BOOST:
				return CAN_BOOST;
			case UNKNOWN:
				return NEEDS_CHECKING;
			default:
				return MISSING;
		}
	}
}
