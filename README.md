# Diary Helper

A RuneLite plugin that shows which achievement diary tasks your account can do right now, and what is
stopping you from doing the rest. It covers all 492 tasks in the 12 diaries.

## The panel

- **Diaries**: progress for every region and tier. Click a region for its tasks, and a task for its
  requirements, items, steps and wiki link.
- **Tasks**: search every task by text, region, skill, quest or item, then filter and sort.
- **Skills**: the next levels that open tasks need, the tasks at each level, and what else those tasks need.

| Status | Meaning |
| --- | --- |
| Completed | The game says the task is done. |
| Can do now | Your real levels, quests and unlocks are enough. |
| Can do with a boost | A boost closes the gap. |
| Missing requirements | Something is missing; the task lists what. |
| Needs checking | The game doesn't tell the plugin enough, such as how far you are in a quest. |

A missing level shows in yellow when some boost is enough, even one you left out in the settings. A task's details list
every boost for that skill and where you have it, including spicy stews with the spice they need. Those that
aren't enough alone are listed last. For the tasks where Raiments of the Eye lower the Runecraft level, the
pieces you own do count.

Other items never change a status. They are listed with where they were last seen: worn, in your inventory, or
in your bank the last time you opened it.

The game only shows your chompy bird total when you use **Check kills** on an ogre bow. Do that once, and the plugin
counts from there.

## Settings

**Boosts to count** decides which boosts can make a task "Can do with a boost": every boost, only those that aren't
random, or none. Boosts of the same skill don't add up, except the crystal saw. Spicy stews are random, so they are
only shown as a possibility.

## Syncing

Progress syncs when you log in and as you complete tasks, and is saved per account. The plugin sends
nothing anywhere.

## Credits

- Task requirements and steps are adapted from [Quest Helper](https://github.com/Zoinkwiz/quest-helper)
  (BSD 2-Clause, see [LICENSE-quest-helper](LICENSE-quest-helper)) and checked against
  [RuneLite](https://github.com/runelite/runelite)'s Diary Requirements plugin (BSD 2-Clause).
- Facts are checked against the [Old School RuneScape Wiki](https://oldschool.runescape.wiki)
  (CC BY-NC-SA 3.0).
- The icon uses the achievement diary star from Old School RuneScape, © Jagex Ltd.

Diary Helper itself is under the [BSD 2-Clause License](LICENSE).
