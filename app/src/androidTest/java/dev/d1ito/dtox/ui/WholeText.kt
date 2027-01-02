package dev.d1ito.dtox.ui

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import org.junit.Assert.assertFalse

/**
 * Asserts that no line of this text is cut. `hasVisualOverflow` would not do: in the layout that
 * the semantics give, it is also true for any text narrower than its room.
 *
 * @return how the text is laid out, to check more of it.
 */
internal fun SemanticsNodeInteraction.assertTextIsWhole(): TextLayoutResult {
    val layouts = mutableListOf<TextLayoutResult>()
    performSemanticsAction(SemanticsActions.GetTextLayoutResult) { getLayout -> getLayout(layouts) }
    val layout = layouts.single()
    assertFalse("${layout.layoutInput.text} is cut", layout.didOverflowHeight)
    return layout
}
