# FocusFlow

FocusFlow is a study planner with a focus timer. You plan a task, start a countdown, finish the session and see how much time you really studied. The app works offline: tasks are stored on the phone and synchronised with the cloud.

Final project for Android Development, Fall 2026 (KBTU, SITE).

## Features

- Email and password account; the session is kept after a restart
- Tasks: create, read, update, delete, filter, sort, mark as done
- Focus timer that survives rotation, background and process death
- Exact reminder at the end of a session, plus push messages (FCM)
- Motivational quotes from a REST API, cached for offline use
- Progress: focus minutes, completed tasks, tasks to do
- Light and dark theme, portrait and landscape

## Screenshots

| Tasks | Task details | Focus session |
|---|---|---|
| ![Task list](docs/screenshots/1-tasks.png) | ![Task details](docs/screenshots/2-details.png) | ![Timer](docs/screenshots/4-timer.png) |

| Motivation | Dark theme | Landscape |
|---|---|---|
| ![Quotes](docs/screenshots/5-quotes.png) | ![Task list in the dark theme](docs/screenshots/7-tasks-dark.png) | ![Timer in landscape](docs/screenshots/3-timer-landscape.png) |

## Download

[Debug APK](https://github.com/006aka/project-focusflow/releases/latest). It needs Android 8.0 (API 26) or newer.

## Demo video

[Two-minute video of the main flow](docs/demo.mp4). The UI test `MainFlowTest` drives the app in this recording.

## Setup

You need Android Studio with Android SDK 35 and JDK 17. Use an emulator or phone with Google Play services, Android 8.0 (API 26) or newer.

1. Open the [Firebase console](https://console.firebase.google.com/) and create a project or use an existing one.
2. Add an Android app with the package name `com.example.myapplication`. Download `google-services.json` and put it into `app/`. The build fails without this file. It is in `.gitignore`.
3. Authentication → Sign-in method → turn on **Email/Password**.
4. Firestore Database → create a database in **production mode**. Open **Rules**, paste the text of `firestore.rules` and press **Publish**.
5. Open the project folder in Android Studio and press Run, or use the terminal:

```
./gradlew assembleDebug        # APK: app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest    # unit tests of the domain layer
./gradlew lint
```

### UI test

`MainFlowTest` walks through the main flow on an Android emulator. It uses the local Firebase emulator, so no test data gets into the real project. GitHub Actions runs it after every push, together with the unit tests and lint. To run it locally, start an Android emulator and use:

```
npx firebase-tools emulators:start --only auth,firestore --project demo-focusflow
./gradlew assembleDebug assembleDebugAndroidTest && ./scripts/ui-test.sh
```

For this local run the `project_id` in `google-services.json` must be `demo-focusflow`. The workflow file shows a placeholder config.

The quotes API ([dummyjson.com](https://dummyjson.com/docs/quotes)) needs no key.

## Architecture

Clean Architecture with MVVM and unidirectional data flow. `presentation` and `data` depend on `domain`; `domain` depends on neither of them and has no Android imports.

```mermaid
flowchart TB
    subgraph presentation
        UI[Composable screens] -- events --> VM[ViewModels]
        VM -- "StateFlow&lt;UiState&gt;" --> UI
    end
    subgraph domain
        UC[Use cases] --> RI[Repository interfaces]
        M[Models]
    end
    subgraph data
        R[Repository implementations] --> Room[(Room)]
        R --> DS[(DataStore)]
        R --> API[Retrofit: DummyJSON]
        R --> FB[Firebase: Auth, Firestore, FCM]
    end
    VM --> UC
    VM --> RI
    R -. implements .-> RI
    DI[di: Koin modules] -. creates .-> VM
    DI -. creates .-> UC
    DI -. creates .-> R
```

```
com.example.myapplication
├── FocusFlowApp.kt        starts Koin
├── domain                 pure Kotlin
│   ├── model              FocusTask, CountdownTimer, Quote, AppException…
│   ├── repository         interfaces
│   ├── service            interfaces: reminder, analytics, clock
│   └── usecase            validation and business rules
├── data
│   ├── local              Room: entities, DAOs, database
│   ├── remote             Retrofit API and Firestore data source with DTOs
│   ├── repository         implementations and mappers
│   ├── notification       notifications, alarm, receiver
│   ├── push               FirebaseMessagingService
│   ├── analytics          Firebase Analytics
│   └── common             error mapping
├── di                     Koin modules
└── presentation
    ├── MainActivity.kt    the only Activity
    ├── app, navigation    root composable, NavHost, routes
    ├── theme, components  design system
    └── auth, tasks, details, edit, timer, quotes, settings
```

A ViewModel calls a use case when there is a rule to apply (validation, sorting, adding focus time). For a plain read or delete it calls the repository interface directly, so there are no use cases that only forward a call.

### Data flow

- **Tasks.** The UI reads only Room. A change is written to Room first and then to Firestore. Firestore snapshots update Room, and Room updates the screen. Without internet, Firestore keeps the change in its queue and sends it later.
- **Quotes.** Retrofit downloads quotes into Room, and the screen reads Room. If a refresh fails, the old quotes stay on the screen.

### Firestore structure

```
users/{uid}
  fcmToken: string
  focusTasks/{taskId}
    title, note: string
    plannedMinutes, focusedSeconds: number
    completed: boolean
    createdAt: timestamp
```

Only the owner can read or write `users/{uid}` and everything below it (see `firestore.rules`).

## Libraries

Jetpack Compose and Material 3, Navigation Compose, Koin, Coroutines and Flow, Room, DataStore, Retrofit with Gson and OkHttp, Firebase (Auth, Firestore, Messaging, Analytics), JUnit, UI Automator. Icons: Google Material Icons (Apache 2.0).

## Requirements and code

Paths are relative to `app/src/main/java/com/example/myapplication/`.

| ID | Where it is implemented |
|---|---|
| AR-1 | packages `presentation`, `domain`, `data`, `di` |
| AR-2 | `domain/`: only Kotlin, Java and coroutines imports |
| AR-3 | `domain/repository/TaskRepository.kt` and `data/repository/TaskRepositoryImpl.kt` |
| AR-4 | `domain/usecase/`: `SaveTaskUseCase`, `FinishSessionUseCase`, `ObserveTasksUseCase` and others |
| AR-5 | every `*ViewModel.kt`, for example `presentation/tasks/TasksViewModel.kt` |
| AR-6 | `presentation/tasks/TasksScreen.kt`, `presentation/edit/EditTaskScreen.kt` |
| AR-7 | `di/`, started in `FocusFlowApp.kt` |
| AR-8 | `data/repository/Mappers.kt` |
| AR-9 | `presentation/MainActivity.kt` |
| AR-10 | `data/push/FocusMessagingService.kt` |
| FN-1 | `presentation/navigation/FocusFlowNavHost.kt`, checked by `app/src/androidTest/.../MainFlowTest.kt` |
| FN-2 | `data/repository/TaskRepositoryImpl.kt`, `data/local/TaskDao.kt`, `data/remote/TaskRemoteDataSource.kt` |
| FN-3 | `presentation/navigation/FocusFlowNavHost.kt` (7 screens), argument `taskId` in `Routes.kt` |
| FN-4 | `data/remote/QuotesApi.kt` |
| FN-5 | `presentation/common/ContentState.kt`, `presentation/components/StateViews.kt` |
| FN-6 | `data/local/` |
| FN-7 | `data/repository/SettingsRepositoryImpl.kt` (theme and sort order) |
| FN-8 | `data/repository/QuoteRepositoryImpl.kt` |
| FN-9 | `presentation/edit/EditTaskViewModel.kt`, `presentation/timer/TimerViewModel.kt` |
| FN-10 | `presentation/common/ViewModelExt.kt`, `Dispatchers.IO` from `di/DataModule.kt` |
| FN-11 | `stateIn` in `presentation/tasks/TasksViewModel.kt`, `catch` in `data/repository/TaskRepositoryImpl.kt` |
| FN-12 | `presentation/components/NotificationPermissionCard.kt`, `data/notification/` |
| FN-13 | `data/repository/AuthRepositoryImpl.kt`, `presentation/auth/` |
| FN-14 | `data/remote/TaskRemoteDataSource.kt`, `firestore.rules` |
| UI-1 | all screens in `presentation/` |
| UI-2 | `presentation/tasks/TasksScreen.kt`, `presentation/components/FocusScaffold.kt` |
| UI-3, UI-5 | `presentation/theme/` |
| UI-4 | `presentation/theme/Dimens.kt`, `presentation/components/` |
| UI-6 | `TimerLayout` in `presentation/timer/TimerScreen.kt`, scrollable forms |
| UI-7 | `contentDescription` on action icons, 48 dp touch targets |
| UI-8 | `presentation/components/FocusTextField.kt`, `SnackbarController` in `FocusScaffold.kt` |
| UI-9 | `FocusFlowNavHost.kt` (transitions), `OfflineBanner.kt`, `TimerScreen.kt` |
| UI-10 | `*Route` composables hold the state, the composables below them only receive it |
| CQ-1 | `domain/model/SyncStatus.kt`, `domain/usecase/SaveTaskUseCase.kt` (sealed results) |
| CQ-2 | no `!!` in the project; nullable DTOs in `data/remote/QuotesApi.kt` |
| CQ-4 | `app/src/main/res/values/strings.xml` |
