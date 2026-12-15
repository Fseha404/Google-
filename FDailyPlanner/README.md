# FDailyPlanner

An educational Android daily planner, written in Kotlin with Jetpack Compose (Material 3).
It works like popular to-do/daily-planner apps; the code, name, icon and visual design are original.

## Features

- **Today view**: a week strip (tap a day, use the arrows, or swipe the list left/right), a progress card,
  an *Overdue* section, open tasks and a collapsible *Completed* list.
- **Tasks with unlimited subtasks**: subtasks can have their own subtasks. Progress shows as `2/4` and a percentage ring,
  and there's a breadcrumb back to parent tasks. Completing a task also completes its subtasks.
- **Task details**: title, note, date, time, priority (none/low/medium/high), folder, duplicate and delete.
- **Reminders**: notifications at the task time or 5, 15 or 30 minutes, 1 hour or 1 day before, with a *Mark as done* action.
  Alarms are rescheduled after a reboot.
- **Repeating tasks**: daily, weekly (on chosen weekdays), monthly or yearly, every *N* periods, with an optional end date.
  Each occurrence is completed separately.
- **Calendar**: a month grid with task dots, and the selected day's tasks under it.
- **Folders**: nested folders with colours, an Inbox for tasks with no folder, and rename/recolour/delete.
- **Search** across task titles and notes.
- **Home screen widget** showing today's tasks and progress.
- **Settings**: light/dark/system theme, accent colours (including Android 12+ system colours), first day of the week,
  12/24-hour clock, show or hide completed tasks, exact-alarm permission, JSON **backup export/restore** and statistics.

Data is stored locally in `files/planner.json`.

## Build

Requires JDK 17+ and the Android SDK (platform 35).

```bash
./gradlew assembleDebug           # APK: app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest       # unit tests (repeat rules, reminders, JSON)
./gradlew recordRoborazziDebug    # render screenshots into app/screenshots/ (Robolectric)
```

A prebuilt APK (signed with a debug key, for testing only) is in `apk/FDailyPlanner-1.0.apk`.

```text
```

## Project layout

```
app/src/main/java/com/fdailyplanner/app/
  data/        Models, repeat rules, repository + JSON persistence
  reminders/   AlarmManager scheduling, notification + boot receivers
  widget/      Home screen widget
  ui/          MainActivity + navigation, theme, components, screens
```
