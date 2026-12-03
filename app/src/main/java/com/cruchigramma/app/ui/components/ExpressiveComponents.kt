package com.cruchigramma.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class SegmentedPosition {
    Single,
    Top,
    Middle,
    Bottom
}

fun segmentedPosition(index: Int, count: Int): SegmentedPosition = when {
    count <= 1 -> SegmentedPosition.Single
    index <= 0 -> SegmentedPosition.Top
    index >= count - 1 -> SegmentedPosition.Bottom
    else -> SegmentedPosition.Middle
}

@Composable
fun rememberSegmentedShape(
    position: SegmentedPosition,
    pressed: Boolean = false,
    outerRadius: Dp = 24.dp,
    innerRadius: Dp = 6.dp
): RoundedCornerShape {
    val activeInner = if (pressed) 16.dp else innerRadius
    val activeOuter = if (pressed) (outerRadius - 2.dp).coerceAtLeast(16.dp) else outerRadius

    val targetTop = when (position) {
        SegmentedPosition.Single, SegmentedPosition.Top -> activeOuter
        SegmentedPosition.Middle, SegmentedPosition.Bottom -> activeInner
    }
    val targetBottom = when (position) {
        SegmentedPosition.Single, SegmentedPosition.Bottom -> activeOuter
        SegmentedPosition.Middle, SegmentedPosition.Top -> activeInner
    }

    val spatial = MaterialTheme.motionScheme.fastSpatialSpec<Dp>()
    val topRadius by animateDpAsState(targetValue = targetTop, animationSpec = spatial, label = "segTop")
    val bottomRadius by animateDpAsState(targetValue = targetBottom, animationSpec = spatial, label = "segBottom")

    return RoundedCornerShape(
        topStart = topRadius,
        topEnd = topRadius,
        bottomStart = bottomRadius,
        bottomEnd = bottomRadius
    )
}

@Composable
fun ExpressiveSegmentedCard(
    position: SegmentedPosition,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val shape = rememberSegmentedShape(position = position, pressed = onClick != null && pressed)
    val animBg by animateColorAsState(
        targetValue = containerColor,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "segBg"
    )

    if (onClick != null) {
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            shape = shape,
            color = animBg,
            contentColor = contentColor,
            modifier = modifier
                .fillMaxWidth()
                .expressivePressMotion(interactionSource)
        ) {
            content()
        }
    } else {
        Surface(
            shape = shape,
            color = animBg,
            contentColor = contentColor,
            modifier = modifier.fillMaxWidth()
        ) {
            content()
        }
    }
}

/**
 * Material 3 Expressive Switch with Check/Close thumb glyphs and crisp 2026 accessible contrast.
 */
@Composable
fun ExpressiveThumbSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        colors = SwitchDefaults.colors(
            checkedIconColor = cs.primary
        ),
        thumbContent = {
            Icon(
                imageVector = if (checked) Icons.Rounded.Check else Icons.Rounded.Close,
                contentDescription = null,
                modifier = Modifier.size(SwitchDefaults.IconSize)
            )
        },
        modifier = modifier
    )
}

@Composable
fun ExpressiveLeadingIconBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        contentColor = contentColor,
        modifier = modifier.size(40.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun ExpressiveSectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(start = 6.dp, bottom = 6.dp)
    )
}

@Composable
fun ExpressiveBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilledTonalIconButton(
        onClick = onClick,
        shapes = IconButtonDefaults.shapes(),
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        modifier = modifier
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "Volver"
        )
    }
}
