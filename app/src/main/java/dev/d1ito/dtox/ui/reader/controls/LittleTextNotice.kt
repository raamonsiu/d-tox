package dev.d1ito.dtox.ui.reader.controls

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import dev.d1ito.dtox.domain.Book

/**
 * Shows the controls once, when [book] is opened, if it has little text (probably a PDF scan),
 * so its notice is seen before reading. Rotating the screen does not show it again.
 *
 * @param reveal shows the controls.
 */
@Composable
fun RevealControlsForLittleText(
    book: Book,
    reveal: () -> Unit,
) {
    var revealed by rememberSaveable(book.identifier.value) { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (book.metadata.hasLittleText && !revealed) {
            revealed = true
            reveal()
        }
    }
}
