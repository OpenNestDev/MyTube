package io.github.aedev.flow.ui.screens.library

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import io.github.aedev.flow.R
import io.github.aedev.flow.data.account.YouTubeAccount
import io.github.aedev.flow.ui.components.layout.topbar.LocalFlowGlobalActions
import io.github.aedev.flow.ui.screens.settings.integrations.YouTubeLoginActivity

private val AvatarSize = 64.dp

/**
 * The top of the You tab, as on YouTube: the signed-in account's avatar, name and email, a button to
 * switch profile and one to Settings. Signed out, MyTube's profile stands in, with a sign-in button.
 */
@Composable
internal fun YouHeader(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val actions = LocalFlowGlobalActions.current
    val signedIn by YouTubeAccount.signedIn.collectAsStateWithLifecycle()
    val account by YouTubeAccount.info.collectAsStateWithLifecycle()

    Column(
        modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            val avatar = account?.thumbnailUrl
            if (avatar != null) {
                AsyncImage(model = avatar, contentDescription = null, modifier = Modifier.size(AvatarSize).clip(CircleShape))
            } else {
                // The profile avatar, which also opens the profile switcher.
                actions?.profileAction?.invoke(false)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    account?.name ?: stringResource(R.string.nav_you),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val detail = account?.channelHandle ?: account?.email
                Text(
                    detail ?: stringResource(if (signedIn) R.string.youtube_account_signed_in else R.string.youtube_account_signed_out),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!signedIn) {
                FilledTonalButton(onClick = { context.startActivity(Intent(context, YouTubeLoginActivity::class.java)) }) {
                    Text(stringResource(R.string.youtube_account_sign_in))
                }
            } else if (account?.thumbnailUrl != null) {
                // Signed in, the account avatar stands in the header; the profile switcher is here.
                actions?.profileAction?.invoke(false)
            }
            FilledTonalButton(onClick = { actions?.onOpenSettings?.invoke() }) {
                Icon(Icons.Outlined.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(stringResource(R.string.settings), modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}
