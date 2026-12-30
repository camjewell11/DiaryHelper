package com.camjewell.diaryhelper.data;

import lombok.Value;

@Value
public class ItemNeed
{
	DiaryItem item;
	int quantity;
	boolean optional;
	/** Empty when there is nothing to add. */
	String note;
}
