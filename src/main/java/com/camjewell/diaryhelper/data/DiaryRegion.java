package com.camjewell.diaryhelper.data;

import java.util.List;
import lombok.Value;

@Value
public class DiaryRegion
{
	String id;
	String name;
	String journalTitle;
	String wiki;
	List<DiaryTask> tasks;
}
