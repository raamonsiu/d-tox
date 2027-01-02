package dev.d1ito.dtox.ui.reader.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.MultiContentMeasurePolicy
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.Spacing
import dev.d1ito.dtox.ui.theme.minimumTouchTarget

/** Part of the screen height always left for the page, however tall the controls are. */
private const val SMALLEST_PAGE_FRACTION = 0.25f

/** Room at each side of the reduced page: the gap and enough of its neighbour to touch it. */
private val neighbourRoom = Spacing.screenMargin + minimumTouchTarget

/**
 * The page and its controls. While reading, the page takes the whole screen. Stepped back, the
 * whole page is drawn smaller between the controls, so they never cover the text, and at once: only
 * page turns animate (docs/04-design.md, Lector). The page is always laid out as large as the
 * screen, so its text is not paginated again and the reading position does not move.
 *
 * @param above controls over the page; shown only while stepped back.
 * @param below controls under the page; shown only while stepped back. They must scroll when they
 *   do not fit in their room, e.g. with a large font on a low screen.
 */
@Composable
internal fun ReaderStage(
    isSteppedBack: Boolean,
    above: @Composable () -> Unit,
    below: @Composable () -> Unit,
    page: @Composable () -> Unit,
) {
    val palette = DTOXTheme.palette
    Layout(
        contents = listOf(page, { if (isSteppedBack) above() }, { if (isSteppedBack) below() }),
        measurePolicy = if (isSteppedBack) SteppedBackPolicy else ReadingPolicy,
        modifier =
            Modifier
                .fillMaxSize()
                .background(if (isSteppedBack) palette.surface else palette.background),
    )
}

private object ReadingPolicy : MultiContentMeasurePolicy {
    override fun MeasureScope.measure(
        measurables: List<List<Measurable>>,
        constraints: Constraints,
    ): MeasureResult {
        val pages = measurables.first().map { it.measure(wholeScreen(constraints)) }
        return layout(constraints.maxWidth, constraints.maxHeight) {
            pages.forEach { page -> page.placeWithLayer(0, 0) }
        }
    }
}

private object SteppedBackPolicy : MultiContentMeasurePolicy {
    override fun MeasureScope.measure(
        measurables: List<List<Measurable>>,
        constraints: Constraints,
    ): MeasureResult {
        val screen = IntSize(constraints.maxWidth, constraints.maxHeight)
        val (pageContent, aboveContent, belowContent) = measurables
        val pages = pageContent.map { it.measure(wholeScreen(constraints)) }
        val controlsRoom = (screen.height * (1 - SMALLEST_PAGE_FRACTION)).toInt()
        val aboveLimits = Constraints(maxWidth = screen.width, maxHeight = controlsRoom)
        val above = aboveContent.map { it.measure(aboveLimits) }
        val aboveHeight = above.sumOf { it.height }
        val belowRoom = (controlsRoom - aboveHeight).coerceAtLeast(0)
        val belowLimits = Constraints(maxWidth = screen.width, maxHeight = belowRoom)
        val below = belowContent.map { it.measure(belowLimits) }
        val pageRoom = screen.height - aboveHeight - below.sumOf { it.height }
        val scale = steppedBackScale(screen, pageRoom, neighbourRoom.roundToPx())
        val pageTop = aboveHeight + ((pageRoom - screen.height * scale) / 2).toInt()
        return layout(screen.width, screen.height) {
            pages.forEach { page ->
                page.placeWithLayer(0, pageTop) {
                    transformOrigin = TransformOrigin(pivotFractionX = 0.5f, pivotFractionY = 0f)
                    scaleX = scale
                    scaleY = scale
                }
            }
            above.forEach { controls -> controls.placeRelative(0, 0) }
            below.forEach { controls -> controls.placeRelative(0, aboveHeight + pageRoom) }
        }
    }
}

private fun wholeScreen(constraints: Constraints): Constraints =
    Constraints.fixed(constraints.maxWidth, constraints.maxHeight)

/**
 * How much the whole page is reduced to fit between the controls and let its neighbours show.
 *
 * @param pageRoom height left by the controls, in pixels.
 * @param sideRoom width left at each side of the page, in pixels.
 * @return the largest scale that fits both, up to 1.
 */
internal fun steppedBackScale(
    screen: IntSize,
    pageRoom: Int,
    sideRoom: Int,
): Float {
    if (screen.width <= 0 || screen.height <= 0) return 1f
    val byHeight = pageRoom.toFloat() / screen.height
    val byWidth = (screen.width - 2 * sideRoom).toFloat() / screen.width
    return minOf(byHeight, byWidth).coerceIn(0f, 1f)
}
