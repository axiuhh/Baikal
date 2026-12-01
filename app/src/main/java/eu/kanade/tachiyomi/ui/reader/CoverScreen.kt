package eu.kanade.tachiyomi.ui.reader

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.hardware.display.DisplayManager
import android.os.Build
import android.view.Surface
import android.view.View
import android.view.ViewTreeObserver
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.window.area.WindowAreaCapability
import androidx.window.area.WindowAreaController
import androidx.window.area.WindowAreaInfo
import androidx.window.area.WindowAreaPresentationSessionCallback
import androidx.window.area.WindowAreaSessionPresenter
import androidx.window.core.ExperimentalWindowApi
import coil3.asDrawable
import coil3.imageLoader
import coil3.request.ImageRequest
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.entries.manga.model.Manga

/*
 * The cover of what's being read, on a foldable's cover screen while it's read unfolded: the
 * system's "rear display presentation" (Jetpack WindowManager). Only where the device offers it -
 * Pixel's foldables do; others may not - and only while the reader's showing.
 */

/** Whether [info] is the outside screen, free to show something on now. */
@OptIn(ExperimentalWindowApi::class)
internal fun isCoverScreenFree(info: WindowAreaInfo?): Boolean =
    info?.type == WindowAreaInfo.Type.TYPE_REAR_FACING &&
        info.getCapability(WindowAreaCapability.Operation.OPERATION_PRESENT_ON_AREA).status ==
        WindowAreaCapability.Status.WINDOW_AREA_STATUS_AVAILABLE

/** One cover-screen presentation: what's showing, and whether the device has turned it down. */
@OptIn(ExperimentalWindowApi::class)
private class CoverScreenSession(
    private val manga: Manga,
    /** Told when the cover comes up on the cover screen, and when it goes. */
    private val onShowing: (Boolean) -> Unit,
) : WindowAreaPresentationSessionCallback {
    var presenter: WindowAreaSessionPresenter? = null
        private set

    /** How bright the cover shows, 0..1 - kept for a presentation that starts after it's set. */
    var brightness = 1f
        set(value) {
            field = value
            view?.brightness = value
        }

    private var view: CoverView? = null

    /** Turned down: not asked again until the reader's been out of focus and back. */
    var refused = false

    /** Asked for, and not yet started or ended. */
    var requested = false

    /** Showing, or about to. */
    val presenting: Boolean get() = presenter != null || requested

    override fun onSessionStarted(session: WindowAreaSessionPresenter) {
        presenter = session
        requested = false
        onShowing(true)
        runCatching {
            val cover = CoverView(session.context, manga).also { it.brightness = brightness }
            view = cover
            session.setContentView(cover)
        }
            .onFailure { logcat(LogPriority.WARN, it) { "Cover screen: couldn't show the cover" } }
    }

    override fun onSessionEnded(t: Throwable?) {
        presenter = null
        requested = false
        onShowing(false)
        view = null
        if (t != null) {
            refused = true
            logcat(LogPriority.WARN, t) { "Cover screen: ended" }
        }
    }

    override fun onContainerVisibilityChanged(isVisible: Boolean) {}

    fun close() {
        runCatching { presenter?.close() }
        presenter = null
        requested = false
        onShowing(false)
        view = null
    }
}

/**
 * Shows [manga]'s cover on the cover screen whenever it's free - unfolded - until cancelled, and
 * takes it off again, as bright as [brightness] says (0..1), as that changes. Does nothing on a
 * device without one, or one that doesn't share it.
 *
 * Asked for only while the reader has focus: with the reader's settings sheet - a window of its own -
 * open over it, as when the setting's just been turned on there, the system turns the request down.
 * So it waits for the sheet to close, and a request turned down is asked again the next time the
 * reader has focus, rather than not until the series is opened again.
 */
@OptIn(ExperimentalWindowApi::class)
suspend fun showCoverOnCoverScreen(activity: Activity, manga: Manga, brightness: Flow<Float>) {
    val controller = runCatching { WindowAreaController.getOrCreate() }.getOrNull() ?: return
    // While it shows, the reader turns with a crossfade rather than a spin. Unfolded, both screens turn
    // together, as one turn led by the reader's window: so its animation is the cover screen's too,
    // and a crossfade there - from the cover upright to the cover upright - is nothing to see.
    val readerRotation = activity.window.attributes.rotationAnimation
    val session = CoverScreenSession(manga) { showing ->
        val rotation = if (showing) WindowManager.LayoutParams.ROTATION_ANIMATION_CROSSFADE else readerRotation
        val attributes = activity.window.attributes
        if (attributes.rotationAnimation != rotation) {
            attributes.rotationAnimation = rotation
            activity.window.attributes = attributes
        }
    }
    try {
        coroutineScope {
            launch { brightness.collect { session.brightness = it } }
            launch {
                combine(
                    controller.windowAreaInfos
                        .map { infos -> infos.firstOrNull { it.type == WindowAreaInfo.Type.TYPE_REAR_FACING } }
                        .distinctUntilChanged(),
                    activity.windowFocus(),
                ) { info, focused -> info to focused }
                    .collect { (info, focused) ->
                        if (!focused) {
                            // A new chance once it's back in front.
                            session.refused = false
                            return@collect
                        }
                        if (!shouldPresent(session.refused, session.presenting, isCoverScreenFree(info))) {
                            return@collect
                        }
                        session.requested = true
                        runCatching {
                            controller.presentContentOnWindowArea(
                                info!!.token,
                                activity,
                                activity.mainExecutor,
                                session,
                            )
                        }.onFailure {
                            session.requested = false
                            session.refused = true
                            logcat(LogPriority.WARN, it) { "Cover screen: couldn't present" }
                        }
                    }
            }
            awaitCancellation()
        }
    } finally {
        session.close()
    }
}

/**
 * Whether to ask for the cover screen now, with the reader in front: not if it's just been turned
 * down, or it's showing or asked for already, and only if it's free.
 */
internal fun shouldPresent(refused: Boolean, presenting: Boolean, free: Boolean): Boolean =
    !refused && !presenting && free

/** Whether the activity's window has focus - nothing of the app's, like a dialog, over it - as it changes. */
internal fun Activity.windowFocus(): Flow<Boolean> = callbackFlow {
    val observer = window.decorView.viewTreeObserver
    val listener = ViewTreeObserver.OnWindowFocusChangeListener { trySend(it) }
    trySend(hasWindowFocus())
    observer.addOnWindowFocusChangeListener(listener)
    awaitClose {
        val current = window.decorView.viewTreeObserver
        if (current.isAlive) current.removeOnWindowFocusChangeListener(listener)
    }
}.distinctUntilChanged()

/**
 * The cover, filling the cover screen edge to edge - cropped to its shape, not letterboxed - and
 * upright on it whichever way the phone's turned: portrait, as the cover screen's held. Held still,
 * too: the screen isn't asked to turn, and if it turns anyway it does so without the turning
 * animation - the cover stays exactly where it was.
 */
internal class CoverView(context: Context, manga: Manga) : PortraitLocked(context) {

    private val cover = ImageView(context).apply {
        scaleType = ImageView.ScaleType.CENTER_CROP
        setBackgroundColor(Color.BLACK)
    }

    /** Black over the cover, as see-through as the cover's bright. */
    private val dim = View(context).apply { setBackgroundColor(Color.BLACK) }

    /** How bright the cover shows: 1 as it is, down towards 0 - black. */
    var brightness = 1f
        set(value) {
            field = value.coerceIn(0f, 1f)
            dim.alpha = 1f - field
        }

    init {
        setBackgroundColor(Color.BLACK)
        addView(cover)
        addView(dim)
        brightness = 1f
        val request = ImageRequest.Builder(context)
            .data(manga)
            .target { image -> cover.setImageDrawable(image.asDrawable(context.resources)) }
            .build()
        context.imageLoader.enqueue(request)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        holdStill()
    }

    /**
     * The presentation's window, asked not to turn the screen - its natural way up - and, should it
     * turn regardless, to turn it without the animation: the content's turned back by
     * [PortraitLocked], so nothing on it moves.
     */
    private fun holdStill() {
        val root = rootView
        val params = root.layoutParams as? WindowManager.LayoutParams ?: return
        if (params.rotationAnimation == WindowManager.LayoutParams.ROTATION_ANIMATION_CROSSFADE &&
            params.screenOrientation == ActivityInfo.SCREEN_ORIENTATION_NOSENSOR &&
            params.flags and WindowManager.LayoutParams.FLAG_FULLSCREEN != 0
        ) {
            return
        }
        // A crossfade, from the cover upright to the cover upright: nothing to see. (The system only
        // uses a window's own rotation animation for a full-screen window.)
        params.rotationAnimation = WindowManager.LayoutParams.ROTATION_ANIMATION_CROSSFADE
        params.screenOrientation = ActivityInfo.SCREEN_ORIENTATION_NOSENSOR
        params.flags = params.flags or WindowManager.LayoutParams.FLAG_FULLSCREEN
        runCatching { context.getSystemService(WindowManager::class.java)?.updateViewLayout(root, params) }
            .onFailure { logcat(LogPriority.WARN, it) { "Cover screen: couldn't hold the cover still" } }
    }
}

/**
 * Holds its one child in the screen's natural - portrait - orientation, whatever the screen's turned
 * to: on a turned screen it lays the child out with width and height swapped and turns it back.
 */
internal open class PortraitLocked(context: Context) : FrameLayout(context) {

    /** How far the screen's turned from its natural orientation, in degrees. */
    private val turned: Int
        get() {
            val rotation = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display?.rotation
            } else {
                @Suppress("DEPRECATION")
                (context.getSystemService(Context.WINDOW_SERVICE) as android.view.WindowManager).defaultDisplay.rotation
            } ?: Surface.ROTATION_0
            return when (rotation) {
                Surface.ROTATION_90 -> 90
                Surface.ROTATION_180 -> 180
                Surface.ROTATION_270 -> 270
                else -> 0
            }
        }

    private val displays = context.getSystemService(DisplayManager::class.java)
    private val listener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) {}
        override fun onDisplayRemoved(displayId: Int) {}
        override fun onDisplayChanged(displayId: Int) {
            // Turned: laid out again, the other way round.
            requestLayout()
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        displays?.registerDisplayListener(listener, handler)
    }

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration?) {
        super.onConfigurationChanged(newConfig)
        // The same turn, heard of sooner: laid out the other way round in the turn's first frame.
        requestLayout()
    }

    override fun onDetachedFromWindow() {
        displays?.unregisterDisplayListener(listener)
        super.onDetachedFromWindow()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val height = MeasureSpec.getSize(heightMeasureSpec)
        setMeasuredDimension(width, height)
        val sideways = turned % 180 != 0
        val (childWidth, childHeight) = if (sideways) height to width else width to height
        for (i in 0 until childCount) {
            getChildAt(i).measure(
                MeasureSpec.makeMeasureSpec(childWidth, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(childHeight, MeasureSpec.EXACTLY),
            )
        }
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        val width = right - left
        val height = bottom - top
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            val childLeft = (width - child.measuredWidth) / 2
            val childTop = (height - child.measuredHeight) / 2
            child.layout(childLeft, childTop, childLeft + child.measuredWidth, childTop + child.measuredHeight)
            // Turned back against the screen's turn, about its middle: upright again.
            child.pivotX = child.measuredWidth / 2f
            child.pivotY = child.measuredHeight / 2f
            child.rotation = -turned.toFloat()
        }
    }
}
