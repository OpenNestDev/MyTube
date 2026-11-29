package io.github.aedev.flow.ui.components.shared

import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * The app's switch: Material 3's own, with a check on the thumb when on and a cross when off, so
 * the state reads from the thumb alone and not only from its colour and position.
 */
@Composable
fun FlowSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
        // MyTube: OpenTune's high-contrast switch, a light track with a dark thumb when on.
        colors =
            MaterialTheme.colorScheme.let { c ->
                SwitchDefaults.colors(
                    checkedTrackColor = c.onSurface,
                    checkedThumbColor = c.background,
                    checkedIconColor = c.onSurface,
                    checkedBorderColor = c.onSurface,
                    uncheckedTrackColor = c.surfaceContainerHighest,
                    uncheckedThumbColor = c.onSurfaceVariant.copy(alpha = 0.6f),
                    uncheckedIconColor = c.surfaceContainerHighest,
                    uncheckedBorderColor = c.surfaceContainerHighest,
                )
            },
        thumbContent = {
            Icon(
                imageVector = if (checked) Icons.Rounded.Check else Icons.Rounded.Close,
                contentDescription = null,
                modifier = Modifier.size(SwitchDefaults.IconSize),
            )
        },
    )
}
