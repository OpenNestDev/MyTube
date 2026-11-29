/*
 * Copyright (C) 2025-2026 Flow | A-EDev
 *
 * This file is part of Flow (https://github.com/Flow-Tube/Flow).
 */

package io.github.aedev.flow.ui.components.shared

import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp

/**
 * Vertical gap between the rows of a segmented track list.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
val FlowSegmentedGap: Dp = 1.dp // MyTube: a hairline between the rows of one card, as OpenTune draws groups

/**
 * Shape of row [index] in a segmented list of [count] rows: the outer rows carry the group's
 * rounded ends, the middle rows the small corners. The playing row keeps the group shape and is
 * told apart by its artwork colours instead.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun flowSegmentShape(
    index: Int,
    count: Int,
): Shape =
    // MyTube: OpenTune's group card, rounded 28 dp at its ends and square between its rows.
    when {
        count <= 1 -> RoundedCornerShape(GroupCardCorner)
        index == 0 -> RoundedCornerShape(topStart = GroupCardCorner, topEnd = GroupCardCorner)
        index == count - 1 -> RoundedCornerShape(bottomStart = GroupCardCorner, bottomEnd = GroupCardCorner)
        // Not RectangleShape: rows read that one as "not in a group" and drop their container.
        else -> MiddleRowShape
    }

private val MiddleRowShape = RoundedCornerShape(0.dp)

private val GroupCardCorner = 28.dp
