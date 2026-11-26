package io.github.yeasirrifat.musico.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.yeasirrifat.musico.ui.resources.Res
import io.github.yeasirrifat.musico.ui.resources.app_name
import io.github.yeasirrifat.musico.ui.resources.dev_info_email
import io.github.yeasirrifat.musico.ui.resources.dev_info_source
import io.github.yeasirrifat.musico.ui.resources.dev_info_telegram
import io.github.yeasirrifat.musico.ui.resources.dev_info_website
import org.jetbrains.compose.resources.stringResource

/** Dev. Info.: the app's identity plus the project's links. */
@Composable
internal fun DevInfoScreen(graph: AppGraph, links: AppLinks) {
    val uriHandler = LocalUriHandler.current
    val scrollState = rememberScrollState()
    TrackScroll { scrollState.canScrollBackward }
    Column(
        Modifier.fillMaxSize().verticalScroll(scrollState).padding(bottom = 24.dp + LocalMiniPlayerInset.current),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            Modifier.fillMaxWidth().padding(top = 32.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DrawerLogo(88.dp)
            Text(
                stringResource(Res.string.app_name),
                style = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = DesignColors.InkStrong),
            )
            graph.appVersion?.let {
                Text(it, style = TextStyle(fontSize = 13.sp, color = DesignColors.InkSecondary))
            }
        }
        SettingsSection(Res.string.dev_info_website) {
            DevInfoRow(links.website) { uriHandler.openUri(links.website) }
        }
        SettingsSection(Res.string.dev_info_source) {
            DevInfoRow(links.sourceCode) { uriHandler.openUri(links.sourceCode) }
        }
        SettingsSection(Res.string.dev_info_telegram) {
            DevInfoRow(links.telegram) { uriHandler.openUri(links.telegram) }
        }
        SettingsSection(Res.string.dev_info_email) {
            DevInfoRow(links.feedbackEmail) { uriHandler.openUri("mailto:" + links.feedbackEmail) }
        }
    }
}

@Composable
private fun DevInfoRow(text: String, onClick: () -> Unit) {
    Text(
        text,
        style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = DesignColors.Ink),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = DesignSpacing.SettingsRowHorizontal, vertical = DesignSpacing.SettingsRowVertical),
    )
}
