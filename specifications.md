Of course. Here is a detailed and structured specification for the hydration application, designed to be clear for developers, QA testers, and AI implementation agents.

---

# Project Specification: Hydration Tracker App

## 1. Project Overview & Vision

This document outlines the specifications for a simple, user-friendly Android application designed to help users monitor and improve their daily water consumption. The app's core philosophy is "tech for good," focusing on simplicity, positive reinforcement, and ease of use. The primary interaction—adding a glass of water—should be achievable with a single tap, both from within the app and from a home screen widget.

### 1.1. Target Audience

Individuals looking to track their hydration levels for health and wellness benefits. The user is likely health-conscious but needs a low-friction tool to maintain consistency.

### 1.2. Core Principles

*   **Simplicity:** The user interface must be intuitive and clutter-free.
*   **Low Friction:** Key actions (like adding water) must be instantaneous.
*   **Positive Reinforcement:** The app should use encouraging language and visuals to motivate the user.
*   **Personalization:** Users must be able to configure the app to their specific needs (units, goals, glass size).

## 2. Branding & Identity

### 2.1. Application Name Suggestions

*   **Serious/Descriptive:**
    *   **HydroPal:** Friendly and supportive.
    *   **AquaLog:** Simple and technical.
    *   **Daily Gulp:** A bit more casual, but clear.
    *   **The Hydrator:** Direct and empowering.
*   **Funny/Quirky:**
    *   **Drinky:** Playful and simple.
    *   **Sunk:** A pun, memorable.
    *   **WaterLogged:** A tech/nature pun.
    *   **H2-Go!:** Action-oriented and catchy.

### 2.2. App Icon

**Name:** **H₂Go!**

A glass tilted 20° that runs off the bottom edge, with water that stays level and a single drop above the rim. Flat fills on a deep blue to navy ground.

**Fonts:** M PLUS Rounded 1c for titles, Nunito Sans for content.

**Colors:**

- ![](https://img.shields.io/static/v1?label=&message=%230D47A1&color=0D47A1) Deep blue
- ![](https://img.shields.io/static/v1?label=&message=%230A2A4F&color=0A2A4F) Navy
- ![](https://img.shields.io/static/v1?label=&message=%230288D1&color=0288D1) Ocean
- ![](https://img.shields.io/static/v1?label=&message=%2340C4FF&color=40C4FF) Aqua
- ![](https://img.shields.io/static/v1?label=&message=%23E1F6FF&color=E1F6FF) Ice

Full reference: `design/brand.html`.

## 3. Core Concepts & Data Entities

| Entity            | Description                                                                                                         | Attributes                                                                                                                                                                              |
|-------------------|---------------------------------------------------------------------------------------------------------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| **Daily Record**  | A day on which the user logged water, with the target that applied that day.                                        | `date` (Primary Key), `target` (Int), `unit` (String representation of an enum, e.g., "ml", "oz")                                                                                       |
| **Glass**         | One glass logged on a day.                                                                                          | `id` (PK, unique across devices), `date` (Daily Record), `volume` (Int), `unit` (as above), `loggedAt` (time), `isRemoved` (Boolean), `updatedAt` (time)                                |
| **User Settings** | Stores the user's personalized configuration. This will be a singleton entity in the database (i.e., only one row). | `id` (PK), `currentDailyTarget` (Double), `glassVolume` (Double), `volumeUnit` (String representation of an enum), `notificationsEnabled` (Boolean), `notificationFrequencyHours` (Int) |

**Note on Target:** To meet the requirement of preserving historical targets, the `target` and `unit` are stored within the Daily Record. When a new Daily Record is created for the day, it copies the current values from User Settings.

**Note on Consumed Volume:** The volume consumed on a day is computed from its glasses. Each glass keeps the volume and unit it was logged with, so changing the glass size or the unit never alters it. Volumes are converted to the current unit when they are shown.

**Note on Removed Glasses:** A removed glass is kept and flagged, so sync does not bring it back.

## 4. Functional Specifications (User Stories)

### Epic 1: Onboarding & First-Time Setup

*   **FS-1.1: First Launch Onboarding:** As a new user, upon first opening the app, I want to be shown a simple onboarding screen that explains the app's purpose (to easily track water intake) so I understand its value.
*   **FS-1.2: Initial Configuration:** As a new user, after the onboarding screen, I want to be taken to a configuration screen where I must set my preferences before proceeding.
    *   **Acceptance Criteria:**
        *   I can choose my preferred volume unit (ml/l, oz/gal).
        *   The default unit is pre-selected based on my device's `Locale` (e.g., US -> oz, France -> ml).
        *   I can set my daily target volume in the chosen unit.
        *   I can set the volume of a standard "glass" in the chosen unit.
        *   A "Continue" or "Save" button takes me to the main app screen.

### Epic 2: Daily Tracking

*   **FS-2.1: View Daily Progress:** As a user, I want to see my current day's consumption on the main screen, visualized as a series of glass icons, so I can quickly assess my progress.
    *   **Acceptance Criteria:**
        *   The UI displays one filled glass icon for each `glassVolume` I have consumed. The consumed volume (e.g., "25 cl") is displayed below each filled glass.
        *   The UI displays empty glass icons up to my daily target.
        *   When the target is not a multiple of the glass volume, the last empty glass goes over it.
        *   A button at the bottom always offers to add a glass and shows its volume.
*   **FS-2.2: Add Water:** As a user, I want to add one glass of water to my daily total with a single tap.
    *   **Acceptance Criteria:**
        *   Tapping the bottom button or an empty glass logs one glass of the configured `glassVolume`.
        *   If there are empty glasses, the first empty glass visually transforms into a filled glass.
        *   If all target glasses are full, a new filled glass is added at the end of the list.
*   **FS-2.3: Remove Water:** As a user, I want to be able to remove one glass of water in case of a mistake.
    *   **Acceptance Criteria:**
        *   Tapping a filled glass removes that glass at once, with the volume it was logged with. It becomes an empty glass, or disappears if it was an "extra" glass.
        *   The tapped glass empties on screen, then is removed. There is no undo.
*   **FS-2.4: Motivational Messages:** As a user, I want to receive positive feedback to stay motivated.
    *   **Acceptance Criteria:**
        *   When `consumedVolume` >= `targetVolume`, a celebratory message is displayed (e.g., "Goal reached! You're awesome!").
        *   If it's past midday and the goal is still far, an encouraging message appears (e.g., "Just 2 more glasses to hit your target! You can do it!").

### Epic 3: History & Analytics

*   **FS-3.1: Access History:** As a user, I want to navigate to a history screen to see my consumption over time.
*   **FS-3.2: View Consumption Graph:** As a user, on the history screen, I want to see a bar chart of my water consumption.
    *   **Acceptance Criteria:**
        *   The X-axis represents the date.
        *   The Y-axis represents the consumed volume.
        *   Each bar shows the total `consumedVolume` for that day.
        *   A horizontal line is drawn across the chart representing the `targetVolume` for that specific day, allowing me to see if I met my goal.
*   **FS-3.3: Navigate Time Ranges:** As a user, I want to filter the graph by different time periods.
    *   **Acceptance Criteria:**
        *   Segmented controls are available for "Weekly," "Monthly," and "Yearly" views.
        *   "Previous" and "Next" buttons (or a swipe gesture) allow me to navigate through time periods (e.g., next week, previous month).
        *   The currently displayed date range is clearly visible (e.g., "Oct 16 - Oct 22, 2023").
*   **FS-3.4: Edit Past Entries:** As a user, I want to be able to correct the consumption data for a previous day.
    *   **Acceptance Criteria:**
        *   Tapping on a bar in the chart (or a list item for the day) navigates to a detail view for that day.
        *   The detail view is similar to the main screen, allowing me to add/remove glasses for that selected past date.

### Epic 4: Home Screen Widget

*   **FS-4.1: Add Widget:** As a user, I want to add a widget to my home screen to track my progress without opening the app.
*   **FS-4.2: Widget Functionality:** As a user, the widget should be functional and always up-to-date.
    *   **Acceptance Criteria:**
        *   The widget displays my current progress for the day (e.g., "1250 / 2000 ml" or a circular progress bar).
        *   The widget has an "Add" button (+) to log one glass of water.
        *   The widget has a "Remove" button (-) to remove one glass of water.
        *   The widget UI updates immediately after a glass is added or removed, whether the action originated from the widget or the app.

*   **FS-4.3: Discover Widget:** As a user, I want to learn that the widget exists.
    *   **Acceptance Criteria:**
        *   Settings has an "Add the widget" row, hidden once a widget is placed or when the launcher cannot pin widgets.
        *   A bottom sheet offers it once, after a glass is added in the app, when glasses were logged on 3 distinct days and no widget is placed. It waits for a later glass when the added one reaches the target.

### Epic 5: Settings & Notifications

*   **FS-5.1: Access Settings:** As a user, I want to easily access a settings screen from the main dashboard to change my preferences at any time.
    *   **Acceptance Criteria:**
        *   A settings icon on the main screen opens a bottom sheet with all configuration options.
*   **FS-5.2: Configure Settings:** As a user, from the settings bottom sheet, I can update my preferences.
    *   **Acceptance Criteria:**
        *   I can modify my `dailyTarget`, `glassVolume`, and `volumeUnit`.
        *   I can enable or disable reminder notifications.
        *   If notifications are enabled, I can set the frequency (e.g., every 1 hour, 2 hours, 4 hours).
        *   A "Save" button applies the changes.
*   **FS-5.3: Reminder Notifications:** As a user, if I haven't logged water for a while, I want to receive a notification to remind me to drink.
    *   **Acceptance Criteria:**
        *   Notifications are only sent if enabled in settings.
        *   A notification is triggered if no water has been logged within the configured frequency (e.g., 2 hours).
        *   The notification includes an action button to "Add a glass," which updates the daily consumption without opening the app.

### Epic 6: Cloud Sync (V1.3)

Sync is optional but encouraged during onboarding: the app stays fully usable offline and without a Google account. Synced data is stored in Cloud Firestore, under the Google account of the user.

*   **FS-6.1: Sync Data:** As a user, I want my consumption history and settings kept in sync with my Google account so I never lose them and find them on all my devices.
    *   **Acceptance Criteria:**
        *   Once sync is on, changes are sent automatically. There is no manual backup or restore action.
        *   Logging water never waits for the network. Changes made offline are synced later.
        *   Changes from several devices are merged: a glass logged on either device is kept, and a removed glass does not come back.
        *   When settings are changed on several devices, the latest change wins.
        *   A user can only access their own data.
*   **FS-6.2: Set Up Sync During Onboarding:** As a returning user, I want my preferences and history back when I first open the app. As a new user, I want to know that I can back up my data, now or later.
    *   **Acceptance Criteria:**
        *   Signing in is optional and never a step of its own: onboarding can be completed without seeing it.
        *   Two places open the same sign-in sheet: `Restore my data` on the Welcome screen, and an optional row at the end of the configuration screen. The text of the sheet follows the way in.
        *   The sheet says what is saved (preferences and history), that it can be done later in settings, and links to the privacy policy.
        *   `Not now` closes the sheet, without a warning or a second prompt.
        *   If synced data exists, it is restored, sync is turned on, and a "Welcome back" screen leads to the main screen without the rest of the configuration. The main screen shows a recap of the restored preferences once (daily target, glass size, and the reminder schedule when reminders are on), with a link to settings. Closing it asks for the notification permission when reminders are on and the phone does not allow notifications yet.
        *   If there is none, sync is turned on, the sheet says so, and onboarding goes on. The row of the configuration screen then shows that the backup is on.
        *   If sign-in is cancelled or fails, I can try again from the sheet or close it. Closing it leaves me signed out.
*   **FS-6.3: Manage Sync in Settings:** As a user, I want to turn sync on or off at any time.
    *   **Acceptance Criteria:**
        *   A switch turns sync on, asking me to sign in if needed, or off.
        *   The account in use, the last sync time and any sync problem are visible.
        *   Turning sync on when both the phone and the cloud hold data merges them. If the account is not the one used last time, the app asks first.
        *   Turning sync off signs me out and keeps the data, on the phone and in the cloud.
*   **FS-6.4: Delete Synced Data:** As a user, I want to delete my data from the cloud, with the account that goes with it.
    *   **Acceptance Criteria:**
        *   The action is in Settings, separate from the sync switch, and asks for confirmation.
        *   Data on the phone is kept and sync is turned off, on my other devices too.
        *   A web page lets me sign in and delete the same data at once, without the app.

## 5. Non-Functional Requirements

### 5.1. Architecture & Design Patterns

*   **Architecture:** Clean Architecture (`UI -> ViewModel -> Use Case -> Repository -> DAO`).
*   **UI Pattern:** Unidirectional Data Flow (UDF). The UI observes a `UiState` object exposed as a `StateFlow` from the `ViewModel`.
*   **Dependency Injection:** Koin will be used for managing dependencies across all layers.

### 5.2. Technology Stack

*   **Language:** Kotlin (100%).
*   **UI:** Jetpack Compose, with Compose Navigation for screen transitions.
*   **Asynchronicity:** Kotlin Coroutines for all background tasks (DB access, etc.).
*   **Persistence:** Room Persistence Library, the source of truth of the app. DAOs will use `suspend` functions for writes and return `Flow` for reactive reads.
*   **Date/Time:** `kotlinx-datetime` for all date and time operations.
*   **Sync:** Cloud Firestore, with Firebase Authentication (Google sign-in) and WorkManager.
*   **I/O:** `kotlinx-io` for any file operations.
*   **Serialization:** `kotlinx-serialization` for any JSON parsing.

### 5.3. Platform & Compatibility

*   **Minimum SDK:** API 26 (Android 8.0 Oreo).
*   **Target SDK:** Latest stable Android version.

### 5.4. Testing & Quality Assurance

*   **Unit Testing:** JUnit 5 for JVM unit tests.
*   **Test Coverage:** Kover will be used to track test coverage. High coverage is required for `ViewModel`, `UseCase`, `Repository`, and `DAO` layers.
*   **Fakes:** hand-written fakes, no mocking library (see `CODING_GUIDELINES.md`).
*   **UI Testing:** Headless UI tests using `runComposeUiTest` for critical Composable components.

## 6. Screen Flow & UI/UX Breakdown

1.  **Onboarding Flow:**
    *   `App Launch (First Time)` -> `Welcome Screen` -> `Configuration Screen` -> `Main Dashboard`.
    *   With sync (V1.3): `Welcome Screen` or `Configuration Screen` -> `Sign-In Sheet (optional)` -> `Welcome Back Screen` -> `Main Dashboard` if synced data exists. Otherwise onboarding goes on with the `Configuration Screen`.
2.  **Main App Flow:**
    *   `Main Dashboard (Today)` <-> `History Screen`
    *   `Main Dashboard (Today)` -> `Settings Bottom Sheet`
    *   `History Screen` -> `Past Day Detail Screen`

### UI Component Details

*   **Main Dashboard:**
    *   **Header:** Current Date (e.g., "Today, October 26"). Settings icon.
    *   **Body:** A `LazyVerticalGrid` displaying the glass icons.
    *   **Footer:** Progress text (e.g., "1500 / 2000 ml") and a motivational message. A bottom navigation bar to switch between "Today" and "History".
*   **History Screen:**
    *   **Header:** Date range display (e.g., "Oct 2023").
    *   **Controls:** Segmented buttons for "Week" / "Month" / "Year". Left/right arrow buttons for navigation.
    *   **Body:** A Composable containing the bar chart.
*   **Settings Bottom Sheet:**
    *   A scrollable column of settings fields: `dailyTarget`, `glassVolume`, `unit` (dropdown), `notificationsEnabled` (switch), `notificationFrequency` (dropdown, visible if enabled). "Save" button at the bottom.
*   **Home Screen Widget:**
    *   Implemented using the `Glance` API for modern widgets.
    *   Will use `WorkManager` to periodically refresh if needed, but primarily updates will be pushed from the app upon data changes.

## 7. QA Validation Checklist

| ID       | Feature                   | Verification Steps                                                                                                                                                                                                           | Status                |
|----------|---------------------------|------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|-----------------------|
| **QA-1** | Initial Setup             | 1. Launch app first time. 2. Verify onboarding appears. 3. Verify config screen appears. 4. Set unit to 'oz', target to 64, glass to 8. 5. Save and verify main screen reflects these settings.                              | `[ ] PASS` `[ ] FAIL` |
| **QA-2** | Add/Remove Water (App)    | 1. On main screen, tap the add button. 2. Verify one glass fills and total volume updates. 3. Tap a filled glass. 4. Verify it becomes empty, then disappears and the total decrements.                       | `[ ] PASS` `[ ] FAIL` |
| **QA-3** | Add/Remove Water (Widget) | 1. Add widget to home screen. 2. Tap '+' on widget. 3. Verify widget UI updates. 4. Open app and verify data is consistent. 5. Tap '-' on widget and verify both widget and app update.                                      | `[ ] PASS` `[ ] FAIL` |
| **QA-4** | History Graph             | 1. Add data for several days. 2. Go to history screen. 3. Verify bar chart shows correct data. 4. Change target in settings. 5. Add water for today. 6. Verify graph shows old target for old days and new target for today. | `[ ] PASS` `[ ] FAIL` |
| **QA-5** | History Navigation        | 1. In history, switch between Week/Month/Year views. 2. Verify date range and graph update correctly. 3. Use prev/next arrows and verify navigation.                                                                         | `[ ] PASS` `[ ] FAIL` |
| **QA-6** | Notifications             | 1. Enable notifications for 1 hour. 2. Log a glass. 3. Wait >1 hour without logging. 4. Verify notification appears. 5. Tap 'Add a glass' action. 6. Verify data updates without app opening.                                | `[ ] PASS` `[ ] FAIL` |
| **QA-7** | Edit Past Day             | 1. Go to history. 2. Select a past day. 3. Add a glass to that day. 4. Go back to history graph. 5. Verify the bar for that day has updated correctly.                                                                       | `[ ] PASS` `[ ] FAIL` |
| **QA-8** | Sync, New User            | 1. Launch app first time. 2. Open the backup row of the config screen and sign in with an account without synced data. 3. Verify the sheet, then the row, say the backup is on. 4. Save and log a glass. 5. Verify settings show sync on and a recent sync time.                                  | `[ ] PASS` `[ ] FAIL` |
| **QA-9** | Sync, Returning User      | 1. Reinstall the app, or use a second device. 2. Tap `Restore my data` on Welcome and sign in with the account from QA-8. 3. Verify the welcome-back screen, then the main screen with previous history and settings. 4. Log a glass offline. 5. Go online and verify it reaches the other device. | `[ ] PASS` `[ ] FAIL` |
| **QA-10** | Delete Synced Data | 1. With sync on, delete synced data from settings and confirm. 2. Verify sync is off and history is still on the phone. 3. Sign in again with the same account. 4. Verify no previous synced data is found. | `[ ] PASS` `[ ] FAIL` |
