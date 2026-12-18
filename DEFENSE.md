# Preparing for the defense

## Two-minute demo

1. Create an account. First type a wrong email and a short password to show the messages under the fields.
2. Show the empty state, add a task, open it, edit it.
3. Start a 1-minute session and rotate the phone while the timer runs. Deny notifications, show the explanation, then allow them.
4. Press Home and wait for the reminder. Return and press Finish. The focus minutes grow.
5. Open Motivation. Turn on airplane mode and press refresh: the old quotes stay, and a banner appears.
6. Still offline, add a task. Turn the internet on and show the task in the Firestore console.
7. Switch to the dark theme, close the app completely and open it again: the theme and the session are kept.
8. Delete a task, sign out.

To show the full Error + Retry screen: use a fresh install, sign in, turn on airplane mode, then open Motivation for the first time.

## One tap through every layer: Save a new task

1. `EditTaskScreen.kt`: the button calls `onSave`. The composable knows nothing about saving.
2. `EditTaskViewModel.onSave()` sets `isSaving = true` and starts a coroutine in `viewModelScope`.
3. `SaveTaskUseCase` checks the title and minutes. If something is wrong, it returns `SaveTaskResult.Invalid`, and the screen shows messages under the fields.
4. If all is correct, it creates a `FocusTask` and calls `TaskRepository.saveTask()`. This is an interface in `domain`.
5. Koin has given the real class, `TaskRepositoryImpl`. It switches to `Dispatchers.IO`, maps the task to `TaskEntity` and saves it in Room. Then it maps the task to `TaskDto` and sends it to Firestore.
6. `TaskDao.observeAll()` returns a Flow, so Room emits the new list by itself.
7. `ObserveTasksUseCase` sorts the list, and `TasksViewModel` turns it into `TasksUiState` with `combine` and `stateIn`.
8. `TasksScreen` collects the state with `collectAsStateWithLifecycle()` and draws the new card.

## Questions about this code

**Why is there an interface in `domain` and a class in `data`?**
So `domain` does not depend on Room or Firebase. We can change the database, or use a fake repository in tests, as in `app/src/test`.

**Why are there three classes for one task: `FocusTask`, `TaskEntity`, `TaskDto`?**
Each layer has its own model. If a Firestore field changes, only the DTO and the mapper change, not the UI.

**What does `stateIn(viewModelScope, WhileSubscribed(5_000), initial)` do?**
It turns a cold Flow into a StateFlow. It stops 5 seconds after the last collector leaves. Rotation takes less time, so loading does not start again.

**StateFlow or SharedFlow, cold or hot?**
A Flow from Room is cold: it starts for each collector. StateFlow is hot, always has a value and gives the latest one to a new collector.

**What happens when the phone is rotated?**
The Activity is created again, but the ViewModel stays. Small UI state, such as an open dialog, is in `rememberSaveable`. Form text and the timer are also in `SavedStateHandle`, which survives process death.

**How does the timer stay correct?**
`CountdownTimer` stores the time when it must end and compares it with `elapsedRealtime()`. It does not count ticks, so a delay cannot break it.

**Why AlarmManager and not `delay()` for the reminder?**
Android can stop the app's process in the background. The alarm belongs to the system and works even then.

**Why is there a timeout around Firestore writes?**
`await()` returns only after the server answers. Offline it would wait forever. The write is already in the Firestore queue, so we stop waiting after 2 seconds.

**Can a write error be lost because of that timeout?**
If the server rejects a write later, Firestore rolls it back locally and the next snapshot corrects Room. The user does not get a separate message in this case.

**Where are errors caught?**
In `data`: `appCall` for suspend functions and `catch` for Flow. They become `AppException`. `launchCatching` in the ViewModel turns it into a text for the user.

**Why is `CancellationException` thrown again?**
It is how coroutines are cancelled. If we catch it and do nothing, the coroutine does not stop correctly.

**Why not `GlobalScope` or `runBlocking`?**
`GlobalScope` is not tied to any lifecycle, and `runBlocking` blocks the thread. The messaging service uses an application scope from Koin, because it can be destroyed before the token is saved.

**What if the user denies notifications twice?**
Android does not show the dialog any more. The card then opens the system settings.

**How do the security rules work?**
`request.auth.uid == userId` lets only the owner read or write under `users/{userId}`. Check it in the Rules Playground: your UID is allowed, another UID is denied.

**Why Koin?**
It creates objects and passes their dependencies. `single` makes one object for the app, `factory` makes a new one each time, and `viewModelOf` connects a ViewModel to the screen's lifecycle.

**What is the difference between Room and DataStore?**
Room is a database for lists and queries. DataStore keeps a few simple settings.
