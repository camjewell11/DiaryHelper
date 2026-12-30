package com.camjewell.diaryhelper.data;

import com.camjewell.diaryhelper.logic.Requirement;
import java.util.List;
import lombok.Value;

@Value
public class DiaryTask
{
	String id;
	Tier tier;
	String text;
	/** RuneLite's wording of the journal line where it differs from the wiki's, or empty. */
	String journalText;
	Completion completion;
	/** Top-level requirements; all of them have to be met. */
	List<Requirement> requirements;
	List<ItemNeed> items;
	List<String> steps;
	List<String> notes;
	String location;
	String wiki;
	/** Points the data sources disagree on, or that the client can't confirm. */
	List<String> unverified;
}
