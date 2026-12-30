package com.camjewell.diaryhelper.logic;

import lombok.Value;

@Value
public class ItemCount
{
	int inventory;
	int equipment;
	int bank;

	public int total()
	{
		return (int) Math.min(Integer.MAX_VALUE, (long) inventory + equipment + bank);
	}
}
