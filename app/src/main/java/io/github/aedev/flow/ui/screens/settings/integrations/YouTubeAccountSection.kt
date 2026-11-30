package io.github.aedev.flow.ui.screens.settings.integrations

import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.runtime.rememberCoroutineScope
import io.github.aedev.flow.data.account.AccountSync
import io.github.aedev.flow.data.local.PlaylistRepository
import io.github.aedev.flow.ui.components.shared.FlowLoadingIndicator
import kotlinx.coroutines.launch
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import io.github.aedev.flow.R
import io.github.aedev.flow.data.account.YouTubeAccount
import io.github.aedev.flow.innertube.YouTube
import io.github.aedev.flow.innertube.models.AccountInfo
import io.github.aedev.flow.ui.components.settings.SettingsListScope

internal fun SettingsListScope.youTubeAccountSection() {
    group(
        key = "integrations.youtube.group",
        header = R.string.youtube_account_title,
        footer = R.string.youtube_account_footer,
    ) {
        row("integrations.youtube.account") { shape -> YouTubeAccountRow(shape) }
        row("integrations.youtube.import") { shape -> YouTubeImportRow(shape) }
    }
}

/** Copies the account's subscriptions, likes, Watch later and playlists into MyTube; signed out, the row is not drawn. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun YouTubeImportRow(shape: Shape) {
    val signedIn by YouTubeAccount.signedIn.collectAsStateWithLifecycle()
    if (!signedIn) return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var running by remember { mutableStateOf(false) }
    var summary by remember { mutableStateOf<String?>(null) }
    SegmentedListItem(
        verticalAlignment = Alignment.CenterVertically,
        shapes = ListItemDefaults.shapes(shape = shape),
        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        leadingContent = { Icon(Icons.Outlined.CloudDownload, contentDescription = null) },
        supportingContent = {
            Text(
                when {
                    running -> stringResource(R.string.youtube_import_running)
                    else -> summary ?: stringResource(R.string.youtube_import_desc)
                },
            )
        },
        trailingContent = {
            if (running) {
                // A fixed size: the indicator fills whatever it is given, and in a trailing slot it took the
                // whole row and squeezed the text to a letter per line.
                FlowLoadingIndicator(Modifier.size(32.dp))
            } else {
                TextButton(onClick = {
                    running = true
                    scope.launch {
                        val result = AccountSync.importAll(context.applicationContext, PlaylistRepository(context.applicationContext))
                        summary =
                            context.getString(
                                R.string.youtube_import_result,
                                result.history,
                                result.channels,
                                result.likes,
                                result.watchLater,
                                result.playlists,
                            ) + result.failures.joinToString(prefix = "\n", separator = "\n").takeIf { result.failures.isNotEmpty() }.orEmpty()
                        running = false
                    }
                }) { Text(stringResource(R.string.youtube_import_action)) }
            }
        },
    ) {
        Text(stringResource(R.string.youtube_import_title))
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun YouTubeAccountRow(shape: Shape) {
    val context = LocalContext.current
    val signedIn by YouTubeAccount.signedIn.collectAsStateWithLifecycle()
    val account by YouTubeAccount.info.collectAsStateWithLifecycle()
    LaunchedEffect(signedIn) { if (signedIn && account == null) AccountSync.refreshInfo() }
    val signIn = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { }

    SegmentedListItem(
        verticalAlignment = Alignment.CenterVertically,
        shapes = ListItemDefaults.shapes(shape = shape),
        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        leadingContent = {
            val avatar = account?.thumbnailUrl
            if (avatar != null) {
                AsyncImage(model = avatar, contentDescription = null, modifier = Modifier.size(40.dp).clip(CircleShape))
            } else {
                Icon(Icons.Outlined.AccountCircle, contentDescription = null)
            }
        },
        supportingContent = {
            Text(
                when {
                    !signedIn -> stringResource(R.string.youtube_account_signed_out)
                    else -> account?.email ?: account?.channelHandle ?: stringResource(R.string.youtube_account_signed_in)
                },
            )
        },
        trailingContent = {
            if (signedIn) {
                TextButton(onClick = { YouTubeAccount.signOut(context) }) { Text(stringResource(R.string.youtube_account_sign_out)) }
            } else {
                TextButton(onClick = { signIn.launch(Intent(context, YouTubeLoginActivity::class.java)) }) {
                    Text(stringResource(R.string.youtube_account_sign_in))
                }
            }
        },
    ) {
        Text(account?.name ?: stringResource(R.string.youtube_account_title))
    }
}

/**
 * Settings' main page shows the account as one row (avatar, name, handle) that opens the account page,
 * where signing in or out and importing live, so the list starts uncluttered, as OpenTune's does.
 */
internal fun SettingsListScope.youTubeAccountShortcut(onOpen: () -> Unit) {
    group(key = "home.youtube_account") {
        row("home.youtube_account.row") { shape -> YouTubeAccountShortcutRow(shape, onOpen) }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun YouTubeAccountShortcutRow(
    shape: Shape,
    onOpen: () -> Unit,
) {
    val signedIn by YouTubeAccount.signedIn.collectAsStateWithLifecycle()
    val account by YouTubeAccount.info.collectAsStateWithLifecycle()
    SegmentedListItem(
        onClick = onOpen,
        verticalAlignment = Alignment.CenterVertically,
        shapes = ListItemDefaults.shapes(shape = shape),
        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        leadingContent = {
            val avatar = account?.thumbnailUrl
            if (avatar != null) {
                AsyncImage(model = avatar, contentDescription = null, modifier = Modifier.size(40.dp).clip(CircleShape))
            } else {
                Icon(Icons.Outlined.AccountCircle, contentDescription = null)
            }
        },
        supportingContent = {
            Text(
                if (signedIn) account?.channelHandle ?: account?.email ?: stringResource(R.string.youtube_account_signed_in)
                else stringResource(R.string.youtube_account_signed_out),
            )
        },
        trailingContent = { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null) },
    ) {
        Text(account?.name ?: stringResource(R.string.youtube_account_title))
    }
}
