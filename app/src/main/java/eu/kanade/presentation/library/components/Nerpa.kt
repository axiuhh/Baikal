package eu.kanade.presentation.library.components

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.tachiyomi.util.system.ControllerRumble
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.i18n.stringResource
import java.time.LocalDate
import java.time.Month
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sin

/*
 * Nerpa, the seal by the library's search: Baikal's own. A tap picks up where you left off, a long
 * press has it roll over on the ice; left alone a while it dozes off, and on holidays it dresses up.
 */

/** Nerpa. */
const val BAIKAL_SEAL = "(•⩊•)っ)3"

/** Nerpa, delighted: rolling over on the ice. */
const val BAIKAL_SEAL_DELIGHTED = "(>⩊<)っ)3"

/** Nerpa, fed: stars in its eyes. */
const val NERPA_STARRY = "(★⩊★)っ)3"

/** Nerpa, asleep. */
const val NERPA_ASLEEP = "(-⩊-)っ)3"

/** Nerpa, sad: an empty search, among the other empty screens. */
val NerpaSadFaces: List<String> get() = tachiyomi.presentation.core.screens.NerpaSadFaces

/** How long nothing's touched before Nerpa dozes off. */
const val NERPA_NAP_AFTER_MS = 30_000L

/** When the app was last touched, or a key pressed: Nerpa naps when it's a while ago. */
object NerpaWatch {
    var lastPoke by mutableLongStateOf(SystemClock.uptimeMillis())
        private set

    /** Something's been touched or pressed: Nerpa wakes, and starts counting again. */
    fun poke() {
        lastPoke = SystemClock.uptimeMillis()
    }
}

/** What day it is, for Nerpa's hats - the real one, but for tests. */
val LocalNerpaToday = staticCompositionLocalOf<() -> LocalDate> { { LocalDate.now() } }

/** The hats Nerpa wears on holidays. */
enum class NerpaHat { SANTA, WITCH, PARTY, BUNNY }

/**
 * Nerpa's hat on [date], if any: Santa's for Christmas, a witch's for Halloween, a party hat for New
 * Year, and bunny ears for Easter - Palm Sunday to Easter Monday.
 */
fun nerpaHatOn(date: LocalDate): NerpaHat? = when {
    easterSunday(date.year).let { date in it.minusDays(7)..it.plusDays(1) } -> NerpaHat.BUNNY
    date.month == Month.DECEMBER && date.dayOfMonth in 1..26 -> NerpaHat.SANTA
    date.month == Month.OCTOBER && date.dayOfMonth >= 24 -> NerpaHat.WITCH
    date.month == Month.DECEMBER && date.dayOfMonth == 31 -> NerpaHat.PARTY
    date.month == Month.JANUARY && date.dayOfMonth == 1 -> NerpaHat.PARTY
    else -> null
}

/** Easter Sunday in [year]: the Gregorian computus (Anonymous / Meeus-Jones-Butcher). */
fun easterSunday(year: Int): LocalDate {
    val a = year % 19
    val b = year / 100
    val c = year % 100
    val d = b / 4
    val e = b % 4
    val f = (b + 8) / 25
    val g = (b - f + 1) / 3
    val h = (19 * a + b - d - g + 15) % 30
    val i = c / 4
    val k = c % 4
    val l = (32 + 2 * e + 2 * i - h - k) % 7
    val m = (a + 11 * h + 22 * l) / 451
    val month = (h + l - 7 * m + 114) / 31
    val day = (h + l - 7 * m + 114) % 31 + 1
    return LocalDate.of(year, month, day)
}

@Composable
internal fun Nerpa(onClick: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val roll = remember { Animatable(0f) }
    val hop = remember { Animatable(0f) }
    var delighted by remember { mutableStateOf(false) }

    // Dozing off when left alone; any touch or key wakes it.
    var asleep by remember { mutableStateOf(false) }
    val lastPoke = NerpaWatch.lastPoke
    LaunchedEffect(lastPoke) {
        asleep = false
        delay((NERPA_NAP_AFTER_MS - (SystemClock.uptimeMillis() - lastPoke)).coerceAtLeast(0L))
        asleep = true
    }

    // Fed a fish: stars in its eyes, a happy hop.
    var starry by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        NerpaFeed.fed.collect {
            NerpaWatch.poke()
            starry = true
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            launch { hop.animateTo(0f, SealHop) }
            delay(NERPA_STARRY_MS)
            starry = false
        }
    }

    val paddingPx = with(LocalDensity.current) { Offset(NerpaPaddingX.toPx(), NerpaPaddingY.toPx()) }
    val today = LocalNerpaToday.current
    val hat = remember(today) { nerpaHatOn(today()) }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val face = when {
        starry -> NERPA_STARRY
        delighted -> BAIKAL_SEAL_DELIGHTED
        asleep -> NERPA_ASLEEP
        else -> BAIKAL_SEAL
    }
    val zzz = if (asleep && !delighted) rememberZzz() else null
    val zColor = MaterialTheme.colorScheme.onSurfaceVariant
    val zMeasurer = rememberTextMeasurer()
    val zStyle = MaterialTheme.typography.labelSmall
    // The hat's size: from the plain face, whatever face is on.
    val faceStyle = MaterialTheme.typography.titleSmall
    val hatHeadWidth = remember(faceStyle) {
        headBounds(zMeasurer.measure(BAIKAL_SEAL, style = faceStyle, maxLines = 1)).width
    }

    Box {
        Text(
            text = face,
            maxLines = 1,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
            onTextLayout = { layout = it },
            modifier = Modifier
                // Where its mouth is on screen, for a fish to be tossed into.
                .onGloballyPositioned { coordinates ->
                    val text = layout ?: return@onGloballyPositioned
                    val mouth = text.getBoundingBox(minOf(2, text.layoutInput.text.length - 1)).center +
                        paddingPx
                    NerpaFeed.mouth = coordinates.localToWindow(mouth)
                }
                // Outermost, so all of it turns: the roll is never clipped to where it stood.
                .graphicsLayer {
                    rotationZ = roll.value
                    // Smaller on its side, so it rolls within the bar rather than out of it.
                    val sideways = abs(sin(roll.value * PI.toFloat() / 180f))
                    scaleX = 1f - 0.2f * sideways
                    scaleY = 1f - 0.2f * sideways
                    translationY = -hop.value * 6.dp.toPx()
                }
                // Its hat and zzz: outside the clip below, so they can stand above it.
                .drawWithContent {
                    drawContent()
                    val text = layout ?: return@drawWithContent
                    val head = headBounds(text).translate(NerpaPaddingX.toPx(), NerpaPaddingY.toPx())
                    hat?.let { drawHat(it, head, hatHeadWidth) }
                    zzz?.let { progress ->
                        drawZzz(progress(), head, zColor) { z, size ->
                            zMeasurer.measure(z, style = zStyle.copy(fontSize = size.sp))
                        }
                    }
                }
                .clip(MaterialTheme.shapes.small)
                .combinedClickable(
                    onClickLabel = stringResource(AYMR.strings.seal_resume),
                    onLongClickLabel = stringResource(AYMR.strings.seal_roll),
                    onClick = {
                        NerpaWatch.poke()
                        onClick()
                    },
                    onLongClick = {
                        NerpaWatch.poke()
                        if (roll.isRunning) return@combinedClickable
                        scope.launch {
                            delighted = true
                            // A happy little buzz-buzz.
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            launch {
                                delay(110)
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            CoverWave.send()
                            // With a controller in hand, it feels the roll too.
                            ControllerRumble.roll()
                            launch { hop.animateTo(0f, SealHop) }
                            roll.snapTo(0f)
                            roll.animateTo(360f, tween(durationMillis = 700, easing = FastOutSlowInEasing))
                            roll.snapTo(0f)
                            delay(500)
                            delighted = false
                        }
                    },
                )
                .padding(horizontal = NerpaPaddingX, vertical = NerpaPaddingY)
                .testTag("library_seal"),
        )
    }
}

private val NerpaPaddingX = 4.dp
private val NerpaPaddingY = 2.dp

/** How long Nerpa's eyes shine after a fish. */
private const val NERPA_STARRY_MS = 1_600L

/** Up off the ice, down, and a smaller hop: the seal's bounce as it rolls. */
private val SealHop = keyframes {
    durationMillis = 800
    0f at 0
    1f at 180 using FastOutSlowInEasing
    0f at 380
    0.45f at 520 using FastOutSlowInEasing
    0f at 680
}

/** Where Nerpa's head is - "(•⩊•)", its first five characters - in its text. */
private fun headBounds(text: TextLayoutResult): Rect {
    val last = (minOf(5, text.layoutInput.text.length) - 1).coerceAtLeast(0)
    val first = text.getBoundingBox(0)
    val end = text.getBoundingBox(last)
    return Rect(first.left, first.top, end.right, maxOf(first.bottom, end.bottom))
}

/** The zzz's running progress, 0 to 1 and round again. */
@Composable
private fun rememberZzz(): () -> Float {
    val transition = rememberInfiniteTransition(label = "nerpaZzz")
    val progress = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(ZZZ_MS, easing = LinearEasing), RepeatMode.Restart),
        label = "nerpaZzzProgress",
    )
    return { progress.value }
}

private const val ZZZ_MS = 2_400

/**
 * Three z's drifting up out of Nerpa's head and off to the right along a gentle arc, smaller the
 * further they go, each fading in as it starts and out as it goes - round and round.
 */
private fun DrawScope.drawZzz(
    progress: Float,
    head: Rect,
    color: Color,
    measure: (String, Float) -> TextLayoutResult,
) {
    val start = Offset(head.right - 2.dp.toPx(), head.top + head.height * 0.25f)
    repeat(3) { i ->
        val t = (progress + i / 3f) % 1f
        // Up, and curving right as it goes.
        val x = start.x + 18.dp.toPx() * t * t + 5.dp.toPx() * t
        val y = start.y - 20.dp.toPx() * t
        val size = 14f - 7f * t
        val alpha = (sin(t * PI).toFloat() * 1.5f).coerceIn(0f, 1f) * 0.9f
        val z = measure("z", size)
        drawText(z, color = color, topLeft = Offset(x, y - z.size.height), alpha = alpha)
    }
}

/**
 * A holiday hat on Nerpa's head, leaning a little. Its size is always the same - taken from Nerpa's
 * plain face, [hatHeadWidth] across - whichever face it's wearing: a wider one (starry-eyed, say)
 * doesn't make it bigger, or push it out of the bar.
 */
private fun DrawScope.drawHat(hat: NerpaHat, head: Rect, hatHeadWidth: Float) {
    val width = hatHeadWidth * 0.62f * 0.9f
    val height = width * 0.9f
    val base = Offset(head.center.x, head.top + head.height * 0.22f)
    // A slight, jaunty lean.
    rotate(degrees = -8f, pivot = base) {
        translate(base.x - width / 2f, base.y - height) {
            when (hat) {
                NerpaHat.SANTA -> drawSantaHat(width, height)
                NerpaHat.WITCH -> drawWitchHat(width, height)
                NerpaHat.PARTY -> drawPartyHat(width, height)
                NerpaHat.BUNNY -> drawBunnyEars(width, height)
            }
        }
    }
}

private val SantaRed = Color(0xFFD32F2F)
private val SantaWhite = Color(0xFFF7F7F7)
private val WitchPurple = Color(0xFF4A2C6F)
private val WitchBand = Color(0xFFFF9800)
private val PartyBlue = Color(0xFF4FC3F7)
private val PartyPink = Color(0xFFF06292)
private val PartyGold = Color(0xFFFFD54F)

private fun DrawScope.drawSantaHat(w: Float, h: Float) {
    // A floppy red cone, flopping right, with a white trim and a bobble.
    val cone = Path().apply {
        moveTo(0f, h)
        quadraticTo(w * 0.35f, h * 0.05f, w * 1.05f, h * 0.18f)
        quadraticTo(w * 0.75f, h * 0.45f, w, h)
        close()
    }
    drawPath(cone, SantaRed)
    drawRoundRect(SantaWhite, Offset(-w * 0.08f, h * 0.8f), Size(w * 1.16f, h * 0.26f), CornerRadius(h * 0.13f))
    drawCircle(SantaWhite, radius = w * 0.13f, center = Offset(w * 1.05f, h * 0.2f))
}

private fun DrawScope.drawWitchHat(w: Float, h: Float) {
    // A wide brim, a crooked point and an orange band.
    val cone = Path().apply {
        moveTo(w * 0.15f, h * 0.88f)
        lineTo(w * 0.62f, -h * 0.05f)
        lineTo(w * 0.85f, h * 0.88f)
        close()
    }
    drawPath(cone, WitchPurple)
    drawRect(WitchBand, Offset(w * 0.2f, h * 0.68f), Size(w * 0.6f, h * 0.12f))
    drawOval(WitchPurple, Offset(-w * 0.2f, h * 0.8f), Size(w * 1.4f, h * 0.2f))
}

private val BunnyWhite = Color(0xFFFAFAFA)
private val BunnyPink = Color(0xFFF8BBD0)
private val BunnyOutline = Color(0x33000000)

private fun DrawScope.drawBunnyEars(w: Float, h: Float) {
    // Two tall ears, white with pink insides, leaning apart - the right one a little floppy.
    val earWidth = w * 0.3f
    val earHeight = h * 1.35f
    listOf(-1f to -12f, 1f to 18f).forEach { (side, lean) ->
        val base = Offset(w / 2f + side * w * 0.2f, h)
        rotate(lean, pivot = base) {
            val topLeft = Offset(base.x - earWidth / 2f, base.y - earHeight)
            drawOval(BunnyOutline, topLeft - Offset(1f, 1f), Size(earWidth + 2f, earHeight + 2f))
            drawOval(BunnyWhite, topLeft, Size(earWidth, earHeight))
            drawOval(
                BunnyPink,
                topLeft + Offset(earWidth * 0.25f, earHeight * 0.14f),
                Size(earWidth * 0.5f, earHeight * 0.7f),
            )
        }
    }
}

private fun DrawScope.drawPartyHat(w: Float, h: Float) {
    // A striped cone with a pompom on top.
    val cone = Path().apply {
        moveTo(w * 0.1f, h)
        lineTo(w * 0.5f, h * 0.1f)
        lineTo(w * 0.9f, h)
        close()
    }
    drawPath(cone, PartyBlue)
    clipPathStripes(cone, w, h)
    drawCircle(PartyGold, radius = w * 0.12f, center = Offset(w * 0.5f, h * 0.1f))
}

private fun DrawScope.clipPathStripes(cone: Path, w: Float, h: Float) {
    clipPath(cone) {
        listOf(0.35f, 0.65f).forEach { at ->
            drawLine(PartyPink, Offset(0f, h * at), Offset(w, h * (at - 0.18f)), strokeWidth = h * 0.1f)
        }
    }
}

/**
 * Pull to refresh, with a fish for Nerpa: a fish slides down as the library's pulled - flapping
 * once it's far enough - and let go, it's tossed up into Nerpa's mouth.
 */
@Composable
fun NerpaRefreshIndicator(state: PullToRefreshState, refreshing: Boolean) {
    val flap = rememberFlap()
    // Where the fish is on screen: it's tossed from there.
    var fishAt by remember { mutableStateOf<Offset?>(null) }
    // Tossed once, as the refresh starts; until then it's in the pill.
    var tossed by remember { mutableStateOf(false) }
    LaunchedEffect(refreshing) {
        if (refreshing) {
            fishAt?.let { NerpaFeed.toss(it) }
            tossed = true
        } else if (tossed) {
            // Eaten: no fish to slide back up with the pill. Back in it only once it's all the way up.
            snapshotFlow { state.distanceFraction }.first { it <= 0.01f }
            tossed = false
        }
    }
    Box(
        modifier = Modifier
            .graphicsLayer {
                val distance = state.distanceFraction
                // Down from above the list as far as it's pulled.
                translationY = distance.coerceAtMost(1.5f) * NerpaRefreshThreshold.toPx() - size.height
                alpha = if (tossed) 0f else (distance * 3f).coerceIn(0f, 1f)
            }
            .size(width = 56.dp, height = 34.dp)
            .clip(MaterialTheme.shapes.extraLarge)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f))
            .border(1.dp, IcyRim, MaterialTheme.shapes.extraLarge)
            .onGloballyPositioned { fishAt = it.localToWindow(Offset(it.size.width / 2f, it.size.height / 2f)) }
            .drawBehind {
                val pulled = state.distanceFraction
                // Past the line it flaps, ready to go; before, it tips up as it's pulled.
                val angle = if (pulled >= 1f) flap() else -20f * pulled.coerceAtMost(1f)
                drawFish(center, length = size.height * 0.95f, angle = angle)
            }
            .testTag("nerpa_refresh"),
    )
}

/** A fish, flapping back and forth. */
@Composable
private fun rememberFlap(): () -> Float {
    val transition = rememberInfiniteTransition(label = "fishFlap")
    val angle = transition.animateFloat(
        initialValue = -14f,
        targetValue = 14f,
        animationSpec = infiniteRepeatable(tween(180, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "fishFlapAngle",
    )
    return { angle.value }
}

private val FishBody = Color(0xFF5FB8F0)
private val FishBelly = Color(0xFFBFE9FF)
private val FishFin = Color(0xFF3A8FCC)
private val FishEye = Color(0xFF15324A)

/** A little fish at [center], [length] long, nose first along [angle] degrees (0 is right). */
internal fun DrawScope.drawFish(center: Offset, length: Float, angle: Float) {
    rotate(angle, pivot = center) {
        val bodyLength = length * 0.72f
        val bodyHeight = length * 0.42f
        val nose = Offset(center.x + length / 2f, center.y)
        val bodyCenter = Offset(nose.x - bodyLength / 2f, center.y)
        // The tail, behind the body.
        val tailRoot = Offset(bodyCenter.x - bodyLength * 0.42f, center.y)
        val tail = Path().apply {
            moveTo(tailRoot.x + bodyLength * 0.05f, center.y)
            lineTo(center.x - length / 2f, center.y - bodyHeight * 0.55f)
            lineTo(center.x - length / 2f + length * 0.06f, center.y)
            lineTo(center.x - length / 2f, center.y + bodyHeight * 0.55f)
            close()
        }
        drawPath(tail, FishFin)
        drawOval(
            FishBody,
            Offset(bodyCenter.x - bodyLength / 2f, center.y - bodyHeight / 2f),
            Size(bodyLength, bodyHeight),
        )
        drawOval(
            FishBelly,
            Offset(bodyCenter.x - bodyLength * 0.3f, center.y + bodyHeight * 0.02f),
            Size(bodyLength * 0.62f, bodyHeight * 0.36f),
        )
        drawCircle(
            FishEye,
            radius = bodyHeight * 0.1f,
            center = Offset(
                nose.x - bodyLength * 0.22f,
                center.y - bodyHeight * 0.1f,
            ),
        )
    }
}

/** Fish tossed to Nerpa: from the pull-to-refresh to its mouth. */
object NerpaFeed {
    /** Where Nerpa's mouth is on screen, while it's showing. */
    @Volatile
    var mouth: Offset? = null

    private val tossed = MutableSharedFlow<Offset>(extraBufferCapacity = 1)
    internal val tosses = tossed.asSharedFlow()

    private val eaten = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    internal val fed = eaten.asSharedFlow()

    /** Tosses a fish from [from], on screen, to Nerpa. */
    fun toss(from: Offset) {
        tossed.tryEmit(from)
    }

    internal fun caught() {
        eaten.tryEmit(Unit)
    }
}

/** How long a fish takes to reach Nerpa. */
private const val TOSS_MS = 560

/**
 * The fish tossed to Nerpa, in flight over everything else: up in an arc from where it was pulled
 * down to Nerpa's mouth, nose first, a little smaller as it goes. Set on what holds every screen;
 * it draws nothing until a fish is tossed.
 */
fun Modifier.nerpaFeeding(): Modifier = composed {
    val flight = remember { Animatable(0f) }
    var path by remember { mutableStateOf<Pair<Offset, Offset>?>(null) }
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    LaunchedEffect(Unit) {
        NerpaFeed.tosses.collect { from ->
            val to = NerpaFeed.mouth ?: return@collect
            path = from to to
            flight.snapTo(0f)
            flight.animateTo(1f, tween(TOSS_MS, easing = LinearEasing))
            path = null
            NerpaFeed.caught()
        }
    }
    this
        .onGloballyPositioned { coordinates = it }
        .drawWithContent {
            drawContent()
            val (fromWindow, toWindow) = path ?: return@drawWithContent
            val here = coordinates?.takeIf { it.isAttached } ?: return@drawWithContent
            val from = here.windowToLocal(fromWindow)
            val to = here.windowToLocal(toWindow)
            val t = flight.value
            // Straight up, curving over into the mouth at the last: it never goes past it.
            val peak = Offset(from.x, to.y - 6.dp.toPx())
            fun at(t: Float) = Offset(
                (1 - t) * (1 - t) * from.x + 2 * (1 - t) * t * peak.x + t * t * to.x,
                (1 - t) * (1 - t) * from.y + 2 * (1 - t) * t * peak.y + t * t * to.y,
            )
            val position = at(t)
            val ahead = at((t + 0.02f).coerceAtMost(1f)) - at((t - 0.02f).coerceAtLeast(0f))
            val angle = Math.toDegrees(atan2(ahead.y, ahead.x).toDouble()).toFloat()
            drawFish(position, length = 32.dp.toPx() * (1f - 0.45f * t), angle = angle)
        }
}

/** As far as it's pulled to refresh: Material's own. */
private val NerpaRefreshThreshold = PullToRefreshDefaults.PositionalThreshold

private val IcyRim = Color(0x80BFEFFF)
