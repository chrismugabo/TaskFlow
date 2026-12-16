# TaskFlow: Employee Task Manager

CST3115 Enterprise Mobile Application Development · Chris Mugabo and Bethel Yohannes

TaskFlow is an Android app that keeps a team's tasks in one place. Each task has a due date and a priority, overdue tasks stand out, and a daily reminder notification lists overdue tasks and tasks due within 24 hours.

## Features

- Task list sorted by due date, with All / Open / Done filters
- Add and edit tasks: title, description, due date, priority (Low, Medium, High)
- Task details: mark complete, edit, delete (with confirmation)
- Overdue tasks shown with a red outline and the word "Overdue"
- Daily reminder notification, with an on/off switch and a reminder time in Settings
- Settings stored encrypted (EncryptedSharedPreferences); tasks stored in a Room database

## Requirements

- Android Studio Koala Feature Drop (2024.1.2) or newer
- Android SDK 34 (compileSdk 34, minSdk 27)
- An emulator or phone running Android 8.1 (API 27) or newer. Tested on an API 35 emulator.

## Set up and run

1. In Android Studio, choose **File → New → Project from Version Control**.
2. Paste `https://github.com/chrismugabo/TaskFlow.git` and click **Clone**.
3. When asked, click **Trust Project**.
4. Wait for Gradle sync to finish. If it doesn't start, choose **File → Sync Project with Gradle Files**.
5. Choose **Build → Rebuild Project**. It should finish with BUILD SUCCESSFUL.
6. Pick an emulator or connected phone from the device list and click **Run ▶**.
7. On Android 13 or newer, tap **Allow** when the app asks to send notifications, so reminders can appear.

## How to use it

- Tap **+** to add a task.
- Tap a task to see its details, mark it complete, edit it or delete it.
- Tick a task's checkbox to mark it done; untick it to reopen it.
- Use **All / Open / Done** to filter the list.
- Tap the gear icon to turn the daily reminder on or off and choose its time.

## Project structure

```
app/src/main/java/com/cst3115/enterprise/taskflow/
├── MainActivity.kt          Task list screen (app start)
├── AddEditTaskActivity.kt   Add or edit a task
├── TaskDetailActivity.kt    Task details
├── SettingsActivity.kt      Reminder settings
├── ui/                      ViewModels and shared UI helpers
└── data/                    Task model, Room database, repositories, reminder worker
```

The four screens are separate activities connected with explicit intents. Each screen reads data through a ViewModel, which talks to the repositories in `data/`.

## Team

- **Chris Mugabo:** data layer: Task model, Room database, repositories, encrypted settings, reminder worker
- **Bethel Yohannes:** user interface: the four Compose screens, their ViewModels, and navigation between them
