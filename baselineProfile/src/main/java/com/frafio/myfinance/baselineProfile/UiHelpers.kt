package com.frafio.myfinance.baselineProfile

import android.os.SystemClock
import android.util.Log
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import java.io.File
import java.util.regex.Pattern

internal const val PACKAGE_NAME = "com.frafio.myfinance"
internal const val TAG = "MyFinanceBP"

private const val IDLE_BUDGET_MS = 600L
private const val FRAME_MS = 120L
private const val FIND_MS = 2_000L
private const val MAX_SCROLL_STEPS = 10
private const val STALE_ATTEMPTS = 5
private const val STABLE_MS = 30_000L
private const val QUIET_MS = 2_000L
private const val STABLE_POLL_MS = 250L
private val ANY_TEXT: Pattern = Pattern.compile(".+", Pattern.DOTALL)

/** Read from the `bpEmail` / `bpPassword` instrumentation arguments; never hardcoded. */
internal object Credentials {
    private val arguments = InstrumentationRegistry.getArguments()

    val email: String get() = arguments.getString("bpEmail").orEmpty()
    val password: String get() = arguments.getString("bpPassword").orEmpty()
    val areAvailable: Boolean get() = email.isNotEmpty() && password.isNotEmpty()

    const val MISSING_MESSAGE: String =
        "No signed-in session and no credentials. Pass them as instrumentation arguments:\n" +
            "  -Pandroid.testInstrumentationRunnerArguments.bpEmail=you@example.com\n" +
            "  -Pandroid.testInstrumentationRunnerArguments.bpPassword=your-password"
}

/**
 * Read from the `bpJourneys` / `bpQuick` instrumentation arguments, to check journey steps without a full run.
 * Without them every journey runs and the profile is collected until it is stable.
 */
internal object RunOptions {
    private val arguments = InstrumentationRegistry.getArguments()

    private val journeys: Set<String>?
        get() = arguments.getString("bpJourneys")?.split(",")?.map { it.trim() }?.filterTo(HashSet()) { it.isNotEmpty() }

    /** Whether the top-level [journey] runs: all of them, or those listed in `bpJourneys`. */
    fun runs(journey: String): Boolean = journeys?.contains(journey) ?: true

    /** One collection instead of waiting for identical ones. */
    val isQuick: Boolean get() = arguments.getString("bpQuick").toBoolean()
}

/** Works only because MainActivity's root Surface sets `testTagsAsResourceId = true`. */
internal fun res(testTag: String): BySelector = By.res(testTag)

internal fun UiDevice.await(testTag: String, timeoutMs: Long): UiObject2? =
    wait(Until.findObject(res(testTag)), timeoutMs)

internal fun UiDevice.awaitTag(testTag: String, timeoutMs: Long): Boolean =
    wait(Until.hasObject(res(testTag)), timeoutMs)

internal fun UiDevice.waitForAny(timeoutMs: Long, vararg testTags: String): Boolean =
    pollUntil(timeoutMs) { testTags.any { hasObject(res(it)) } }

internal fun pollUntil(timeoutMs: Long, condition: () -> Boolean): Boolean {
    val deadline = SystemClock.uptimeMillis() + timeoutMs
    while (SystemClock.uptimeMillis() < deadline) {
        if (condition()) return true
        SystemClock.sleep(100)
    }
    return condition()
}

/** waitForIdle alone can return mid-animation; the short sleep covers the last frame. */
internal fun UiDevice.settle() {
    waitForIdle(IDLE_BUDGET_MS)
    SystemClock.sleep(FRAME_MS)
}

/**
 * Runs [block], retrying when a node it holds is redrawn under it (StaleObjectException). [block] must
 * look its nodes up itself, so each attempt gets live ones; the last failure is rethrown.
 */
internal fun <T> UiDevice.retryIfStale(what: String, attempts: Int = STALE_ATTEMPTS, block: () -> T): T {
    repeat(attempts - 1) {
        try {
            return block()
        } catch (e: StaleObjectException) {
            log("'$what' went stale, retrying.")
            settle()
        }
    }
    return block()
}

/** Finds [testTag] and runs [action] on it, looking it up again if it goes stale; false if it never appears. */
internal fun UiDevice.withObject(testTag: String, timeoutMs: Long = FIND_MS, action: (UiObject2) -> Unit): Boolean =
    retryIfStale(testTag) {
        val target = await(testTag, timeoutMs) ?: return@retryIfStale false
        action(target)
        true
    }

internal fun UiDevice.tap(testTag: String, timeoutMs: Long = FIND_MS): Boolean {
    if (!withObject(testTag, timeoutMs) { it.click() }) return false
    settle()
    return true
}

internal fun UiDevice.longTap(testTag: String, timeoutMs: Long = FIND_MS): Boolean {
    if (!withObject(testTag, timeoutMs) { it.longClick() }) return false
    settle()
    return true
}

/**
 * Scrolls [containerTag] until [testTag] is on screen, then taps it; false if it never shows. Off-screen
 * Compose nodes exist in the tree with empty bounds, and a click on one is a no-op.
 */
internal fun UiDevice.scrollToAndTap(containerTag: String, testTag: String): Boolean {
    repeat(MAX_SCROLL_STEPS) {
        val step = retryIfStale(testTag) {
            val target = findObject(res(testTag))
            when {
                target != null && target.visibleBounds.height() > 0 -> ScrollStep.VISIBLE
                else -> {
                    val container = findObject(res(containerTag)) ?: return@retryIfStale ScrollStep.STUCK
                    val before = container.childBounds()
                    container.setGestureMargin(displayWidth / 10)
                    // Compose may not send the scroll event scroll() waits for, so its result can't tell the end.
                    container.scroll(Direction.DOWN, 0.6f)
                    settle()
                    val after = findObject(res(containerTag))?.childBounds()
                    if (after == null || after == before) ScrollStep.STUCK else ScrollStep.SCROLLED
                }
            }
        }
        when (step) {
            ScrollStep.VISIBLE -> return tap(testTag)
            ScrollStep.STUCK -> return isOnScreen(testTag) && tap(testTag)
            ScrollStep.SCROLLED -> Unit
        }
    }
    return isOnScreen(testTag) && tap(testTag)
}

private enum class ScrollStep { VISIBLE, SCROLLED, STUCK }

/**
 * Waits until [containerTag] shows the same rows, in tags and bounds, and the same texts for [quietMs]: new data,
 * such as a period change, rewrites rows in place, and a node found before it settles goes stale.
 * False if it still changes after [timeoutMs].
 */
internal fun UiDevice.awaitStable(containerTag: String, quietMs: Long = QUIET_MS, timeoutMs: Long = STABLE_MS): Boolean {
    val end = SystemClock.uptimeMillis() + timeoutMs
    var previous: List<String>? = null
    var since = SystemClock.uptimeMillis()
    while (SystemClock.uptimeMillis() < end) {
        val current = contentOf(containerTag)
        val now = SystemClock.uptimeMillis()
        if (current == null || current != previous) {
            previous = current
            since = now
        } else if (now - since >= quietMs) {
            return true
        }
        SystemClock.sleep(STABLE_POLL_MS)
    }
    return false
}

// A total's text changes even when no row moves.
private fun UiDevice.contentOf(containerTag: String): List<String>? = try {
    findObject(res(containerTag))?.let { container ->
        container.children.map { "${it.resourceName}@${it.visibleBounds.flattenToString()}" } +
            container.findObjects(By.text(ANY_TEXT)).map { "${it.text}@${it.visibleBounds.flattenToString()}" }
    }
} catch (e: StaleObjectException) {
    null
}

// Where the children sit: unchanged after a swipe means the end was reached.
private fun UiObject2.childBounds(): List<String> = children.map { it.visibleBounds.flattenToString() }

private fun UiDevice.isOnScreen(testTag: String): Boolean =
    retryIfStale(testTag) { (findObject(res(testTag))?.visibleBounds?.height() ?: 0) > 0 }

internal fun UiObject2.typeText(value: String) {
    text = value
    SystemClock.sleep(FRAME_MS)
}

internal fun UiDevice.scrollBothWays(containerTag: String, percent: Float = 0.8f) {
    val found = withObject(containerTag, 5_000) {
        it.setGestureMargin(displayWidth / 10)
        it.scroll(Direction.DOWN, percent)
    }
    if (!found) return
    settle()
    withObject(containerTag, 5_000) {
        it.setGestureMargin(displayWidth / 10)
        it.scroll(Direction.UP, 1.0f)
    }
    settle()
}

internal fun UiDevice.openTab(tabTag: String, contentTag: String): Boolean {
    return tap(tabTag, 5_000) && awaitTag(contentTag, 10_000)
}

/**
 * Signs in if there is no persisted session. Call right after launching; it waits out the
 * splash itself. Safe in a benchmark `setupBlock` - that block is not measured.
 */
internal fun MacrobenchmarkScope.signIn() {
    device.waitForAny(20_000, "email_field", "tab_dashboard")
    if (device.hasObject(res("tab_dashboard"))) {
        log("Already signed in.")
        return
    }

    check(device.awaitTag("email_field", 5_000)) {
        "Auth screen not found: no node with resource-id 'email_field'. Check that " +
            "MainActivity's root Surface sets Modifier.semantics { testTagsAsResourceId = true }."
    }
    check(Credentials.areAvailable) { Credentials.MISSING_MESSAGE }

    log("Filling in the credentials.")
    // Set text without tapping the fields first, or the keyboard covers the sign-in button.
    check(device.withObject("email_field", 5_000) { it.typeText(Credentials.email) }) {
        "Email field ('email_field') not found."
    }
    check(device.withObject("password_field", 5_000) { it.typeText(Credentials.password) }) {
        "Password field ('password_field') not found."
    }

    log("Signing in.")
    check(device.withObject("login_button", 5_000) { it.click() }) {
        "Sign-in button ('login_button') not found."
    }

    if (!device.awaitTag("tab_dashboard", 45_000)) {
        log("Dashboard not reached, retrying the sign-in tap.")
        device.withObject("login_button", 2_000) { it.click() }
        check(device.awaitTag("tab_dashboard", 45_000)) {
            "Sign-in failed: the dashboard never appeared. Check the credentials, the network " +
                "connection, and logcat for Firebase auth errors."
        }
    }
    log("Signed in.")
}

internal fun log(message: String) {
    Log.i(TAG, message)
}

/**
 * Saves a screenshot of the device to the test's additional output, which Gradle copies to
 * `baselineProfile/build/outputs/connected_android_test_additional_output/` after the run.
 */
internal fun UiDevice.saveScreenshot(name: String) {
    val dir = InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")?.let(::File)
        ?: InstrumentationRegistry.getInstrumentation().context.getExternalFilesDir(null)
        ?: return
    val file = File(dir, "$name-${System.currentTimeMillis()}.png")
    log(if (takeScreenshot(file)) "Screenshot saved: ${file.name}" else "Screenshot failed: ${file.name}")
}

/** Waits until no node has [testTag], e.g. for the previous screen to leave once a new screen's transition ends. */
internal fun UiDevice.awaitGone(testTag: String, timeoutMs: Long): Boolean = wait(Until.gone(res(testTag)), timeoutMs)
