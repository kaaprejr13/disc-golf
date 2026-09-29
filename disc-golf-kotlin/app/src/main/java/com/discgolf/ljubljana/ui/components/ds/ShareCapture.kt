package com.discgolf.ljubljana.ui.components.ds

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MonotonicFrameClock
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Share images rendered from ordinary composables. Replaces the Picture-based capture in
// util/ShareImage.kt once screens migrate (that one stays until then).

/** Every share card is laid out 360 dp wide, so it looks the same on every phone. */
private const val CARD_WIDTH_DP = 360f

/**
 * The fixed pixel sizes a share image comes in; all 1080 px wide. The card is laid out at a
 * fixed density (1080 px = 360 dp, font scale 1), not the phone's, so a 360 dp design fills it
 * exactly and the image never depends on the sender's screen or text size.
 */
enum class ShareFormat(val widthPx: Int, val heightPx: Int) {
    /** 1:1, a feed post. */
    SQUARE(1080, 1080),

    /** 4:5, a portrait post. */
    PORTRAIT(1080, 1350),

    /** 9:16, a story. */
    STORY(1080, 1920);

    /** Pixels per dp inside the card (3 for 1080 px). */
    val density: Float get() = widthPx / CARD_WIDTH_DP

    /** The card's layout size in dp: 360 wide, 360 / 450 / 640 tall. */
    val widthDp: Dp get() = CARD_WIDTH_DP.dp
    val heightDp: Dp get() = (heightPx / density).dp
}

/**
 * The handle a screen keeps to take a picture of whatever its [ShareCaptureHost] shows:
 *
 * ```
 * val shareCapture = rememberShareCapture()
 * ShareCaptureHost(shareCapture, ShareFormat.PORTRAIT) { RoundShareCard(round) }
 * val scope = rememberCoroutineScope()
 * Button(onClick = { scope.launch { shareBitmap(context, shareCapture.capture(), err) } }) { … }
 * ```
 */
@Stable
class ShareCapture internal constructor() {
    private var layer: GraphicsLayer? = null
    private var frameClock: MonotonicFrameClock? = null

    /** True while a [ShareCaptureHost] using this handle is in the composition. */
    val isAttached: Boolean get() = layer != null

    internal fun attach(layer: GraphicsLayer, clock: MonotonicFrameClock?) {
        this.layer = layer
        this.frameClock = clock
    }

    internal fun detach(layer: GraphicsLayer) {
        if (this.layer === layer) {
            this.layer = null
            this.frameClock = null
        }
    }

    /**
     * Renders the host's content to a software ARGB_8888 bitmap of the format's exact size.
     * Waits for frames first, so content composed or changed just before the call is drawn.
     * Runs on the main thread (where the layer is recorded) and the composition's frame clock,
     * so any coroutine scope may call it while the host is composed; throws
     * [IllegalStateException] if no host is.
     */
    suspend fun capture(): Bitmap {
        val clock = checkNotNull(frameClock) { "ShareCaptureHost is not in the composition" }
        return withContext(Dispatchers.Main.immediate + clock) {
            // One frame for a fresh host's first draw, a second for anything that changed then.
            withFrameNanos { }
            withFrameNanos { }
            var waited = 0
            while ((layer?.size ?: IntSize.Zero) == IntSize.Zero && waited++ < 10) withFrameNanos { }
            val recorded = checkNotNull(layer) { "ShareCaptureHost left the composition" }
            // A host that is composed but never drawn (e.g. inside a lazy list that skipped it)
            // leaves an empty layer; say so rather than failing inside toImageBitmap.
            check(recorded.size != IntSize.Zero) { "ShareCaptureHost was never drawn; keep it in a visible layout" }
            // toImageBitmap may hand back a hardware bitmap; sharing and saving need pixels.
            recorded.toImageBitmap().asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false)
        }
    }
}

/** A [ShareCapture] handle that lives as long as the calling composable. */
@Composable
fun rememberShareCapture(): ShareCapture = remember { ShareCapture() }

/**
 * Composes [content] at [format]'s exact pixel size without showing it: the host takes no space
 * of its own, and the content is recorded into a graphics layer (never painted on screen) that
 * [ShareCapture.capture] turns into a bitmap. Hidden from TalkBack. Keep the host composed for
 * as long as the share action is available (e.g. on the screen that offers it); theme and
 * language come from the surroundings like any other composable.
 *
 * Not yet run on a device: try it once on API 26–27 (software snapshot path) and on API 34+
 * before the first screen switches to it from util/ShareImage.kt.
 */
@Composable
fun ShareCaptureHost(
    capture: ShareCapture,
    format: ShareFormat,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val layer = rememberGraphicsLayer()
    val clock = rememberCoroutineScope().coroutineContext[MonotonicFrameClock]
    DisposableEffect(capture, layer) {
        capture.attach(layer, clock)
        onDispose { capture.detach(layer) }
    }
    val cardDensity = remember(format) { Density(format.density, fontScale = 1f) }

    Layout(
        content = {
            CompositionLocalProvider(LocalDensity provides cardDensity) {
                // Recorded into the layer only, never painted onto the screen: whatever size the
                // parent gives the host, no part of the card can show through.
                Box(
                    modifier = Modifier.drawWithContent {
                        layer.record { this@drawWithContent.drawContent() }
                    },
                    propagateMinConstraints = true,
                ) { content() }
            }
        },
        // The host is as small as its parent allows (0 × 0 unless the parent insists on a
        // minimum) and clips to that: the card is drawn (and so recorded) but never seen.
        modifier = modifier.clipToBounds().clearAndSetSemantics { },
    ) { measurables, constraints ->
        val card = measurables.first().measure(Constraints.fixed(format.widthPx, format.heightPx))
        layout(constraints.minWidth, constraints.minHeight) { card.place(0, 0) }
    }
}
