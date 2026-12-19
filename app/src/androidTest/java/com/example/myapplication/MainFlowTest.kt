package com.example.myapplication

import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import org.junit.After
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

/**
 * Walks through the main flow on a device against the local Firebase emulator.
 * Run it with scripts/ui-test.sh, which also records the screen and collects screenshots.
 */
@RunWith(AndroidJUnit4::class)
class MainFlowTest {
    private val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val arguments = InstrumentationRegistry.getArguments()

    @Before
    fun setUp() {
        // Only the release workflow passes an account: it checks the APK with the real Firebase.
        if (!isFirebaseConfigured && arguments.getString(ARG_EMAIL) == null) {
            FirebaseAuth.getInstance().useEmulator(HOST, 9099)
            FirebaseFirestore.getInstance().useEmulator(HOST, 8080)
            isFirebaseConfigured = true
        }
        FirebaseAuth.getInstance().signOut()
        openApp(clearTask = true)
    }

    @After
    fun tearDown() {
        shell("cmd connectivity airplane-mode disable")
        device.setOrientationNatural()
        device.unfreezeRotation()
    }

    @Test
    fun mainFlow() {
        // Validation, then a new account
        tap("No account yet? Create one")
        tap("Create account")
        find(By.text("Enter a valid email address"))
        find(By.text("Enter your password"))
        signUp("student${System.currentTimeMillis()}@kbtu.kz")
        // The first connection to Firestore is slow on a cold emulator.
        find(By.text("No tasks yet"), timeout = 60_000)

        // Create
        addTask("Read Lecture 13", "40", "Firebase Auth and security rules")
        addTask("Solve algorithm problems", "60", "")
        addTask("Prepare for the defense", "1", "Trace one tap through all layers")
        screenshot("1-tasks")

        // Read and update
        tap("Prepare for the defense")
        find(By.text("Trace one tap through all layers"))
        screenshot("2-details")
        tapDescription("Edit task")
        field(0).text = "Practice the defense speech"
        tap("Save")
        find(By.text("Practice the defense speech"))

        // Timer: permission, rotation, finish
        tap("Start focus session")
        tap("Allow notifications")
        tapSystem("Don.t allow")
        find(By.text("Notifications are off"))
        tap("Allow notifications")
        tapSystem("Allow")
        device.wait(Until.gone(By.text("Notifications are off")), TIMEOUT)
        tap("Start")
        find(By.text("Pause"))
        Thread.sleep(3_000)
        device.setOrientationLeft()
        find(By.text("Pause"))
        Thread.sleep(1_500)
        screenshot("3-timer-landscape")
        device.setOrientationNatural()
        find(By.text("Pause"))
        Thread.sleep(1_500)
        screenshot("4-timer")
        tap("Finish")
        find(By.text("Completed"))
        device.pressBack()
        find(By.text("Focus minutes"))

        // REST data and its offline cache
        tap("Motivation")
        device.wait(Until.gone(By.desc("Loading")), TIMEOUT)
        Thread.sleep(1_000)
        screenshot("5-quotes")
        shell("cmd connectivity airplane-mode enable")
        Thread.sleep(2_000)
        tapDescription("Load new quotes")
        find(By.text("You are offline. Showing saved data."))
        tap("Tasks")
        addTask("Added without internet", "15", "")
        shell("cmd connectivity airplane-mode disable")

        // Settings
        tap("Settings")
        tap("Dark")
        Thread.sleep(1_000)
        screenshot("6-settings-dark")
        tap("Tasks")
        Thread.sleep(1_000)
        screenshot("7-tasks-dark")

        // The session and the theme are kept after the app is closed
        openApp(clearTask = true)
        find(By.text("Added without internet"))

        // Delete and sign out
        tap("Solve algorithm problems")
        tapDescription("Delete")
        tap("Delete")
        check(device.wait(Until.gone(By.text("Solve algorithm problems")), TIMEOUT))
        // Gives the offline task time to reach the server; the script checks it there.
        Thread.sleep(8_000)
        tap("Settings")
        tap("Same as system")
        tap("Sign out")
        find(By.text("Sign out?"))
        tap("Sign out")
        find(By.text("No account yet? Create one"))
    }

    @Test
    fun reminderComesWhenTheAppIsInBackground() {
        tap("No account yet? Create one")
        signUp("timer${System.currentTimeMillis()}@kbtu.kz")
        shell("pm grant ${context.packageName} android.permission.POST_NOTIFICATIONS")
        addTask("One minute", "1", "")
        tapDescription("Start a session for One minute")
        tap("Start")
        find(By.text("Pause"))
        device.pressHome()
        Thread.sleep(65_000)
        device.openNotification()
        find(By.text("Focus session complete"))
        device.pressHome()
        openApp(clearTask = false)
        find(By.text("00:00"))
        tap("Finish")
        find(By.text("Completed"))
    }

    /** Release check, part 1: a new account saves a task in the real Firebase. */
    @Test
    fun cloudSave() {
        assumeCloud()
        tap("No account yet? Create one")
        signUp(arguments.getString(ARG_EMAIL).orEmpty(), arguments.getString(ARG_PASSWORD).orEmpty())
        find(By.text("No tasks yet"), timeout = 60_000)
        addTask("Saved in the cloud", "25", "")
        Thread.sleep(8_000)
    }

    /** Part 2 runs after the app data is cleared, so the task can come only from the server. */
    @Test
    fun cloudRestore() {
        assumeCloud()
        field(0).text = arguments.getString(ARG_EMAIL).orEmpty()
        field(1).text = arguments.getString(ARG_PASSWORD).orEmpty()
        tap("Sign in")
        find(By.text("Saved in the cloud"), timeout = 60_000).click()
        tapDescription("Delete")
        tap("Delete")
        find(By.text("No tasks yet"), timeout = 60_000)
        Thread.sleep(5_000)
        // The test account must not stay in the project.
        val user = checkNotNull(FirebaseAuth.getInstance().currentUser)
        val profile = FirebaseFirestore.getInstance().collection("users").document(user.uid)
        Tasks.await(profile.delete(), 30, TimeUnit.SECONDS)
        Tasks.await(user.delete(), 30, TimeUnit.SECONDS)
    }

    private fun assumeCloud() = assumeTrue(arguments.getString(ARG_EMAIL) != null)

    private fun signUp(email: String, password: String = "demo-123456") {
        field(0).text = email
        field(1).text = password
        tap("Create account")
        find(By.text("Tasks"))
    }

    private fun addTask(title: String, minutes: String, note: String) {
        tapDescription("Add task", orText = true)
        find(By.text("New task"))
        field(0).text = title
        field(1).text = minutes
        if (note.isNotEmpty()) field(2).text = note
        tap("Save")
        find(By.text(title))
        find(By.text("Focus minutes"))
    }

    private fun field(index: Int): UiObject2 {
        find(By.clazz("android.widget.EditText"))
        return device.findObjects(By.clazz("android.widget.EditText"))[index]
    }

    /** The same text can be a title and a button, so the clickable one is preferred. */
    private fun tap(text: String) {
        val button = device.wait(Until.findObject(By.text(text).clickable(true)), 2_000)
        (button ?: find(By.text(text))).click()
        pause()
    }

    private fun tapDescription(description: String, orText: Boolean = false) {
        val icon = device.wait(Until.findObject(By.desc(description)), if (orText) 2_000 else TIMEOUT)
        (icon ?: find(By.text(description))).click()
        pause()
    }

    private fun tapSystem(pattern: String) {
        find(By.text(Pattern.compile(pattern, Pattern.CASE_INSENSITIVE)).pkg(Pattern.compile(".*permissioncontroller"))).click()
        pause()
    }

    private fun find(selector: BySelector, timeout: Long = TIMEOUT): UiObject2 =
        checkNotNull(device.wait(Until.findObject(selector), timeout)) {
            screenshot("failure")
            val visible = device.findObjects(By.text(Pattern.compile(".+"))).map { it.text }
            "Not found: $selector. On the screen: $visible"
        }

    /** Makes the recording easy to follow. */
    private fun pause() = Thread.sleep(700)

    private fun openApp(clearTask: Boolean) {
        val intent = checkNotNull(context.packageManager.getLaunchIntentForPackage(context.packageName))
        if (clearTask) intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK)
        context.startActivity(intent)
        device.wait(Until.hasObject(By.pkg(context.packageName)), TIMEOUT)
    }

    private fun screenshot(name: String) = shell("screencap -p /sdcard/focusflow/$name.png")

    private fun shell(command: String) {
        device.executeShellCommand(command)
    }

    private companion object {
        const val HOST = "10.0.2.2"
        const val TIMEOUT = 15_000L
        const val ARG_EMAIL = "cloudEmail"
        const val ARG_PASSWORD = "cloudPassword"
        var isFirebaseConfigured = false
    }
}
