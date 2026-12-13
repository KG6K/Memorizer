package com.example.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Shared Material 3 Expressive segmented-group geometry tokens.
 * Adjacent items in a group meet across a tight 2dp gap with subtle 4dp inner corners,
 * while the first and last items carry generous rounded outer corners.
 */
object ExpressiveGroupTokens {
    val OuterCornerRadius: Dp = 22.dp
    val SectionCornerRadius: Dp = 24.dp
    val NestedCornerRadius: Dp = 16.dp
    val HorizontalOuterCornerRadius: Dp = 20.dp
    val InnerCornerRadius: Dp = 4.dp
    val ItemGap: Dp = 2.dp
    val ExpandedInnerPadding: Dp = 10.dp
}

/**
 * Returns the segmented corner shape for item at [index] in a vertical group of [count] items.
 * - Single item (`count <= 1`): all four corners use [outerRadius].
 * - First item: top corners use [outerRadius], bottom corners use [innerRadius].
 * - Middle items: all four corners use [innerRadius].
 * - Last item: top corners use [innerRadius], bottom corners use [outerRadius].
 */
fun expressiveVerticalGroupShape(
    index: Int,
    count: Int,
    outerRadius: Dp = ExpressiveGroupTokens.OuterCornerRadius,
    innerRadius: Dp = ExpressiveGroupTokens.InnerCornerRadius
): RoundedCornerShape {
    if (count <= 1) {
        return RoundedCornerShape(outerRadius)
    }
    val safeIndex = index.coerceIn(0, count - 1)
    val topRadius = if (safeIndex == 0) outerRadius else innerRadius
    val bottomRadius = if (safeIndex == count - 1) outerRadius else innerRadius
    return RoundedCornerShape(
        topStart = topRadius,
        topEnd = topRadius,
        bottomStart = bottomRadius,
        bottomEnd = bottomRadius
    )
}

/**
 * Returns the corner shape for an expandable group header card (Folders, Playlists, Albums).
 * When [isExpandedWithChildren] is true, bottom corners flatten to `0.dp` so the header flows
 * seamlessly into the expanded container shell holding nested grouped song rows.
 */
fun expressiveExpandableHeaderShape(
    index: Int,
    count: Int,
    isExpandedWithChildren: Boolean,
    outerRadius: Dp = ExpressiveGroupTokens.OuterCornerRadius,
    innerRadius: Dp = ExpressiveGroupTokens.InnerCornerRadius
): RoundedCornerShape {
    val safeCount = count.coerceAtLeast(1)
    val safeIndex = index.coerceIn(0, safeCount - 1)
    val topRadius = if (safeIndex == 0) outerRadius else innerRadius
    val bottomRadius = if (isExpandedWithChildren) {
        0.dp
    } else if (safeIndex == safeCount - 1) {
        outerRadius
    } else {
        innerRadius
    }
    return RoundedCornerShape(
        topStart = topRadius,
        topEnd = topRadius,
        bottomStart = bottomRadius,
        bottomEnd = bottomRadius
    )
}

/**
 * Returns the outer shell shape for a lazy child item inside an expanded parent container.
 * Intermediate rows use [RectangleShape] so the parent container stays continuous; the last child
 * rounds off the bottom corners to match the group's position in the outer stack.
 */
fun expressiveExpandableChildShellShape(
    parentIndex: Int,
    parentCount: Int,
    isLastChild: Boolean,
    outerRadius: Dp = ExpressiveGroupTokens.OuterCornerRadius,
    innerRadius: Dp = ExpressiveGroupTokens.InnerCornerRadius
): Shape {
    if (!isLastChild) return RectangleShape
    val safeCount = parentCount.coerceAtLeast(1)
    val safeIndex = parentIndex.coerceIn(0, safeCount - 1)
    val bottomRadius = if (safeIndex == safeCount - 1) outerRadius else innerRadius
    return RoundedCornerShape(
        topStart = 0.dp,
        topEnd = 0.dp,
        bottomStart = bottomRadius,
        bottomEnd = bottomRadius
    )
}

/**
 * Returns the segmented corner shape for item at [index] in a horizontal group of [count] items.
 */
fun expressiveHorizontalGroupShape(
    index: Int,
    count: Int,
    outerRadius: Dp = ExpressiveGroupTokens.HorizontalOuterCornerRadius,
    innerRadius: Dp = ExpressiveGroupTokens.InnerCornerRadius
): RoundedCornerShape {
    if (count <= 1) {
        return RoundedCornerShape(outerRadius)
    }
    val safeIndex = index.coerceIn(0, count - 1)
    val startRadius = if (safeIndex == 0) outerRadius else innerRadius
    val endRadius = if (safeIndex == count - 1) outerRadius else innerRadius
    return RoundedCornerShape(
        topStart = startRadius,
        bottomStart = startRadius,
        topEnd = endRadius,
        bottomEnd = endRadius
    )
}
