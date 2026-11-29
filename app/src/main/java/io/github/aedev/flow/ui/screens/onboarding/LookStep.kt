package io.github.aedev.flow.ui.screens.onboarding

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aedev.flow.R
import io.github.aedev.flow.data.account.YouTubeAccount
import io.github.aedev.flow.data.local.LocalDataManager
import io.github.aedev.flow.ui.components.shared.FlowNavRow
import io.github.aedev.flow.ui.components.shared.FlowSegmentedGap
import io.github.aedev.flow.ui.components.shared.FlowSwitchRow
import io.github.aedev.flow.ui.components.shared.flowRowGroupShape
import io.github.aedev.flow.ui.screens.settings.integrations.YouTubeLoginActivity
import io.github.aedev.flow.ui.theme.ThemeVariant
import kotlinx.coroutines.launch

private val FootnotePadding = 16.dp
private const val ROWS = 3

/**
 * MyTube's look and account, in one step: the AMOLED palette, the glass blur, and an optional
 * YouTube sign-in. Every choice applies at once and can be changed later in Settings.
 */
@Composable
internal fun LookStep(
    header: LazyListScope.() -> Unit,
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings = remember { LocalDataManager(context.applicationContext) }
    val variant by settings.themeVariant.collectAsStateWithLifecycle(ThemeVariant.DARK)
    val blur by settings.glassBlur.collectAsStateWithLifecycle(true)
    val signedIn by YouTubeAccount.signedIn.collectAsStateWithLifecycle()
    val signIn = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = contentPadding) {
        header()
        item(key = "rows") {
            Column(verticalArrangement = Arrangement.spacedBy(FlowSegmentedGap)) {
                FlowSwitchRow(
                    title = stringResource(R.string.onboarding_look_amoled),
                    supportingText = stringResource(R.string.onboarding_look_amoled_summary),
                    leadingIcon = Icons.Outlined.DarkMode,
                    checked = variant == ThemeVariant.AMOLED,
                    onCheckedChange = { on -> scope.launch { settings.setThemeVariant(if (on) ThemeVariant.AMOLED else ThemeVariant.DARK) } },
                    shape = flowRowGroupShape(0, ROWS),
                )
                FlowSwitchRow(
                    title = stringResource(R.string.settings_glass_blur_title),
                    supportingText = stringResource(R.string.settings_glass_blur_summary),
                    leadingIcon = Icons.Outlined.BlurOn,
                    checked = blur,
                    onCheckedChange = { on -> scope.launch { settings.setGlassBlur(on) } },
                    shape = flowRowGroupShape(1, ROWS),
                )
                FlowNavRow(
                    title = stringResource(R.string.onboarding_look_account),
                    supportingText =
                        stringResource(
                            if (signedIn) R.string.youtube_account_signed_in else R.string.onboarding_look_account_summary,
                        ),
                    leadingIcon = Icons.Outlined.AccountCircle,
                    showChevron = !signedIn,
                    shape = flowRowGroupShape(2, ROWS),
                    onClick = { if (!signedIn) signIn.launch(Intent(context, YouTubeLoginActivity::class.java)) },
                )
            }
        }
        item(key = "footnote") {
            Text(
                text = stringResource(R.string.onboarding_look_footnote),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(FootnotePadding),
            )
        }
    }
}
