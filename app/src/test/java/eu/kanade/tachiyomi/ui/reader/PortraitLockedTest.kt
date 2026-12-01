package eu.kanade.tachiyomi.ui.reader

import android.app.Activity
import android.app.Application
import android.view.Surface
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.view.WindowManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import org.robolectric.shadows.ShadowDisplay
import tachiyomi.domain.entries.manga.model.Manga

/** The cover on the cover screen stays upright however the phone's turned. */
@RunWith(RobolectricTestRunner::class)
// The app ships Conscrypt for Android, which can't load on the JVM; nothing here needs TLS.
@ConscryptMode(ConscryptMode.Mode.OFF)
@Config(sdk = [34], application = Application::class)
class PortraitLockedTest {

    private fun laidOut(rotation: Int, width: Int, height: Int): View {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        shadowOf(ShadowDisplay.getDefaultDisplay()).setRotation(rotation)
        val cover = View(activity)
        val locked = PortraitLocked(activity).apply { addView(cover) }
        activity.setContentView(locked, ViewGroup.LayoutParams(width, height))
        locked.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY),
        )
        locked.layout(0, 0, width, height)
        return cover
    }

    @Test
    fun `upright as it's held, it fills the screen as it is`() {
        val cover = laidOut(Surface.ROTATION_0, 400, 800)
        assertEquals(400, cover.width)
        assertEquals(800, cover.height)
        assertEquals(0f, cover.rotation)
    }

    @Test
    fun `turned sideways, it's laid out portrait and turned back`() {
        // The screen turned a quarter: the window's landscape; the cover stays portrait on the glass.
        val cover = laidOut(Surface.ROTATION_90, 800, 400)
        assertEquals(400, cover.width)
        assertEquals(800, cover.height)
        assertEquals(-90f, cover.rotation)
    }

    @Test
    fun `the cover dims to the brightness set, and asks its window not to animate a turn`() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        val cover = CoverView(activity, Manga.create())
        activity.setContentView(cover)
        cover.brightness = 0.25f
        val dim = cover.getChildAt(1)
        assertEquals(0.75f, dim.alpha, 0.001f)
        cover.brightness = 1f
        assertEquals(0f, dim.alpha, 0.001f)
        val params = cover.rootView.layoutParams as WindowManager.LayoutParams
        assertEquals(WindowManager.LayoutParams.ROTATION_ANIMATION_CROSSFADE, params.rotationAnimation)
    }

    @Test
    fun `the cover's asked for only when it can be - free, not already, not just turned down`() {
        assertTrue(shouldPresent(refused = false, presenting = false, free = true))
        assertFalse(shouldPresent(refused = true, presenting = false, free = true))
        assertFalse(shouldPresent(refused = false, presenting = true, free = true))
        assertFalse(shouldPresent(refused = false, presenting = false, free = false))
    }

    @Test
    fun `the reader's focus is followed - lost to the settings sheet, back when it closes`() = runBlocking {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        val focus = activity.windowFocus()
        val start = focus.first()
        val dispatch = ViewTreeObserver::class.java
            .getDeclaredMethod("dispatchOnWindowFocusChange", Boolean::class.javaPrimitiveType)
            .apply { isAccessible = true }
        val seen = mutableListOf<Boolean>()
        val job = launch(kotlinx.coroutines.Dispatchers.Unconfined) {
            focus.take(3).toList(seen)
        }
        val observer = activity.window.decorView.viewTreeObserver
        dispatch.invoke(observer, !start)
        dispatch.invoke(observer, start)
        job.join()
        assertEquals(listOf(start, !start, start), seen)
    }
}
