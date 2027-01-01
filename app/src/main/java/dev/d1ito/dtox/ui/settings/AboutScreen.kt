package dev.d1ito.dtox.ui.settings

import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Resources
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.annotation.RawRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import dev.d1ito.dtox.R
import dev.d1ito.dtox.ui.components.clickableRow
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.LineIcon
import dev.d1ito.dtox.ui.theme.Spacing
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/**
 * "Acerca de" (docs/04-design.md §Ajustes): version and code license, with the full text of every
 * bundled license one tap away. Nothing here uses the network or opens the browser. Back closes an
 * open license first, then the screen.
 *
 * @param ioDispatcher where the version and the license texts are read; never the main thread.
 * @param onBack closes the screen.
 */
@Composable
fun AboutScreen(
    ioDispatcher: CoroutineDispatcher,
    onBack: () -> Unit,
) {
    var openName by rememberSaveable { mutableStateOf<String?>(null) }
    val open = openName?.let(Attributions::named)
    if (open == null) {
        BackHandler(onBack = onBack)
        AboutContent(rememberInstalledVersion(ioDispatcher), onOpenLicense = {
            openName = it.name
        }, onBack = onBack)
    } else {
        BackHandler { openName = null }
        val resources = LocalResources.current
        val text by produceState<Result<String>?>(null, open, resources) {
            value = withContext(ioDispatcher) { readText(resources, open.licenseText) }
        }
        LicenseContent(open, text, onBack = { openName = null })
    }
}

/**
 * The version, the code license and the list of bundled works.
 *
 * @param versionName the installed version; null while it is read.
 * @param onOpenLicense shows the license text of the tapped work.
 * @param onBack closes the screen.
 */
@Composable
fun AboutContent(
    versionName: Result<String>?,
    onOpenLicense: (Attribution) -> Unit,
    onBack: () -> Unit,
) {
    SettingsPageFrame(
        stringResource(R.string.about_title),
        backTo = stringResource(R.string.settings_title),
        onBack,
    ) {
        PageIntro(stringResource(R.string.settings_intro_about))
        Column {
            RowDivider()
            FactRow(stringResource(R.string.about_version), shownVersion(versionName))
        }
        AttributionGroup(R.string.about_section_code, listOf(Attributions.code), onOpenLicense)
        PageNote(stringResource(R.string.about_code_notice))
        AttributionGroup(R.string.about_section_fonts, Attributions.fonts, onOpenLicense)
        AttributionGroup(R.string.about_section_libraries, Attributions.libraries, onOpenLicense)
    }
}

/**
 * The full license text of [attribution], verbatim.
 *
 * @param text the text; null while it is read.
 * @param onBack goes back to the list.
 */
@Composable
fun LicenseContent(
    attribution: Attribution,
    text: Result<String>?,
    onBack: () -> Unit,
) {
    SettingsPageFrame(attribution.name, backTo = stringResource(R.string.about_title), onBack) {
        PageIntro(attribution.licenseName)
        text?.fold(
            onSuccess = { licenseText -> LicenseText(licenseText) },
            onFailure = { ResultText(R.string.about_license_unavailable) },
        )
    }
}

/** @return the installed version, or `null` while it is read on [ioDispatcher]. */
@Composable
internal fun rememberInstalledVersion(ioDispatcher: CoroutineDispatcher): Result<String>? {
    val context = LocalContext.current
    val versionName by produceState<Result<String>?>(null, context) {
        value = withContext(ioDispatcher) { installedVersionName(context) }
    }
    return versionName
}

/** @return the version, empty while it is read so that the page does not move. */
@Composable
private fun shownVersion(versionName: Result<String>?): String =
    versionName
        ?.getOrElse { stringResource(R.string.about_version_unavailable) }
        .orEmpty()

@Composable
private fun LicenseText(text: String) {
    Text(
        text,
        style = DTOXTheme.typography.support,
        color = DTOXTheme.palette.text,
        modifier = Modifier.padding(horizontal = rowTextInset),
    )
}

/** The works of a kind, each opening its license. */
@Composable
private fun AttributionGroup(
    @StringRes title: Int,
    attributions: List<Attribution>,
    onOpenLicense: (Attribution) -> Unit,
) {
    Column {
        GroupTitle(stringResource(title))
        attributions.forEach { attribution ->
            RowDivider()
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickableRow { onOpenLicense(attribution) },
            ) {
                RowTexts(attribution.name, attribution.licenseName, Modifier.weight(1f))
                RowIcon(LineIcon.FORWARD, DTOXTheme.palette.textMuted)
            }
        }
    }
}

/**
 * Reads the installed `versionName` (the `VERSION` file at build time). Blocking: call it off the
 * main thread.
 *
 * @return the version, or the failure if the package manager cannot describe this app.
 */
internal fun installedVersionName(context: Context): Result<String> =
    runCatching {
        val packageManager = context.packageManager
        val packageInfo =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0),
                )
            } else {
                @Suppress("DEPRECATION") // The flags overload needs API 33.
                packageManager.getPackageInfo(context.packageName, 0)
            }
        checkNotNull(packageInfo.versionName) { "The package has no versionName" }
    }

/**
 * Reads a UTF-8 raw resource whole. Blocking: call it off the main thread.
 *
 * @return the text, or the failure if the resource is missing or unreadable.
 */
private fun readText(
    resources: Resources,
    @RawRes resource: Int,
): Result<String> =
    runCatching {
        resources.openRawResource(resource).bufferedReader().use { reader -> reader.readText() }
    }
