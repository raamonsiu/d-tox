package dev.d1ito.dtox.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.d1ito.dtox.R
import dev.d1ito.dtox.ui.theme.DTOXTheme
import kotlinx.coroutines.delay
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** How long the controls stay without being used (docs/04-design.md: "se oculta sola"). */
val READER_CONTROLS_AUTO_HIDE: Duration = 4.seconds

private val barHorizontalPadding = 8.dp
private val noticeHorizontalPadding = 16.dp

/**
 * Horizontal padding inside each button. The Material default (12 dp) makes the six buttons
 * wider than a 360 dp screen; 4 dp keeps them on one line there and the 48 dp minimum width
 * still gives the touch target.
 */
private val buttonHorizontalPadding = 4.dp
private val buttonContentPadding = PaddingValues(horizontal = buttonHorizontalPadding)

/** Minimum touch target for every control (docs/04-design.md: zonas táctiles ≥ 48 dp). */
private val minimumTouchTarget = 48.dp

/**
 * What the reader controls can do. A `null` action has no button, so the bar never shows a
 * button that does nothing.
 *
 * @property onBack closes the book and returns to the library.
 * @property onChapters opens the chapter list.
 * @property onTextSettings opens the text settings.
 * @property onSearch opens the search inside the book.
 * @property bookmark marks or unmarks the page being read.
 * @property onAnnotations opens the list of the book's marks and notes.
 */
class ReaderControlActions(
    val onBack: () -> Unit,
    val onChapters: (() -> Unit)? = null,
    val onTextSettings: (() -> Unit)? = null,
    val onSearch: (() -> Unit)? = null,
    val bookmark: BookmarkToggle? = null,
    val onAnnotations: (() -> Unit)? = null,
)

/**
 * Minimal bar over the top of the page, shown after a tap in the center of the page. It appears
 * and disappears without animation (only the page turn animates) and hides by itself after
 * [READER_CONTROLS_AUTO_HIDE]. Buttons are text, with the standard 48 dp touch target.
 *
 * @param visible whether the bar is shown.
 * @param actions what each button does.
 * @param onHide asks the owner to hide the bar, after the timeout or once an action runs.
 * @param notice a muted line under the buttons with the action it offers, e.g. that the book's
 *   text is incomplete; `null` for none.
 */
@Suppress("LongParameterList") // The bar's state, its actions and callback, and the usual slots.
@Composable
fun ReaderControlsBar(
    visible: Boolean,
    actions: ReaderControlActions,
    onHide: () -> Unit,
    modifier: Modifier = Modifier,
    notice: ReaderNotice? = null,
) {
    if (!visible) return
    LaunchedEffect(Unit) {
        delay(READER_CONTROLS_AUTO_HIDE)
        onHide()
    }
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .background(DTOXTheme.palette.background)
                // Taps on the bar's empty space must not reach the page and turn it.
                .pointerInput(Unit) { detectTapGestures {} }
                .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        ControlButtons(actions, onHide)
        notice?.let { shown -> NoticeLine(shown, onHide) }
        HorizontalDivider(color = DTOXTheme.palette.divider)
    }
}

/**
 * A line about the book under the bar's buttons.
 *
 * @property text what is wrong or limited, e.g. that a PDF has little text.
 * @property actionLabel the button that does something about it.
 * @property onAction called by the button.
 */
class ReaderNotice(
    val text: String,
    val actionLabel: String,
    val onAction: () -> Unit,
)

@Composable
private fun NoticeLine(
    notice: ReaderNotice,
    onHide: () -> Unit,
) {
    Text(
        text = notice.text,
        style = MaterialTheme.typography.bodyMedium,
        color = DTOXTheme.palette.textMuted,
        modifier = Modifier.padding(horizontal = noticeHorizontalPadding, vertical = 8.dp),
    )
    TextButton(
        onClick = {
            onHide()
            notice.onAction()
        },
        modifier =
            Modifier
                .padding(horizontal = barHorizontalPadding)
                .sizeIn(minWidth = minimumTouchTarget, minHeight = minimumTouchTarget),
    ) {
        Text(text = notice.actionLabel, color = DTOXTheme.palette.text)
    }
}

/**
 * The bar's buttons in one row: back, then only the actions there are.
 *
 * Labels never wrap (see [ControlTextButton]), so when the buttons do not fit the width, because
 * the screen is very narrow or the system font is large, the row scrolls horizontally instead of
 * breaking words or growing taller. Scrolling is the simplest option that keeps every button, its
 * label and its 48 dp target intact, and unlike grouping them it adds no menu to the bar. When
 * there is room, the row is as wide as the bar and spreads the buttons out.
 */
@Composable
private fun ControlButtons(
    actions: ReaderControlActions,
    onHide: () -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier =
                Modifier
                    .widthIn(min = maxWidth)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = barHorizontalPadding),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            ControlButton(R.string.reader_controls_back, actions.onBack, onHide)
            actions.onChapters?.let { open ->
                ControlButton(R.string.reader_controls_chapters, open, onHide)
            }
            actions.onTextSettings?.let { open ->
                ControlButton(R.string.reader_controls_text, open, onHide)
            }
            actions.onSearch?.let { open ->
                ControlButton(R.string.reader_controls_search, open, onHide)
            }
            actions.bookmark?.let { toggle -> BookmarkButton(toggle) }
            actions.onAnnotations?.let { open ->
                ControlButton(R.string.reader_controls_annotations, open, onHide)
            }
        }
    }
}

@Composable
private fun ControlButton(
    label: Int,
    action: () -> Unit,
    onHide: () -> Unit,
) {
    ControlTextButton(
        label = stringResource(label),
        onClick = {
            onHide()
            action()
        },
    )
}

/**
 * A text button of the bar: one line, never cut mid-word, in the text color, with a touch target
 * of at least 48 dp.
 *
 * @param label the button's text.
 * @param onClick called when the button is pressed.
 * @param fontWeight weight of the label, e.g. bold for a marked page.
 */
@Composable
internal fun ControlTextButton(
    label: String,
    onClick: () -> Unit,
    fontWeight: FontWeight = FontWeight.Normal,
) {
    TextButton(
        onClick = onClick,
        contentPadding = buttonContentPadding,
        modifier = Modifier.sizeIn(minWidth = minimumTouchTarget, minHeight = minimumTouchTarget),
    ) {
        Text(
            text = label,
            color = DTOXTheme.palette.text,
            fontWeight = fontWeight,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
        )
    }
}
