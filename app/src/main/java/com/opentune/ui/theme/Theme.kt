/*
 * From OpenTune (https://github.com/justshivv/Opentune, commit 46ff8ba), GPL-3.0-or-later.
 * Ported into MyTube, also GPL-3.0; changes are marked "MyTube:".
 */
package com.opentune.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** MyTube: the player's two accents. MyTube's theme already follows the artwork, so they are its own. */
@Composable
fun songAccents(): Pair<Color, Color> = MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.tertiary
