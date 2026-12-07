package id.hpdealfinder.ui.glasmio

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Liquid Glass pill / rounded button with backdrop sampling & spring press physics.
 */
@Composable
fun GlasmioPillSurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape,
    cornerRadiusHint: Dp = 24.dp,
    prominent: Boolean = false,
    tintColor: Color? = null,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val colors = GlasmioTheme.colors
    val contentColor = if (prominent) Color.White else colors.content

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .glasmioInteractiveScale(enabled = enabled)
            .clip(shape)
            .glasmioGlassSurface(
                shape = shape,
                cornerRadiusHint = cornerRadiusHint,
                prominent = prominent,
                tintColor = tintColor,
                blurRadius = 18.dp,
                refractionStrength = 6.dp,
                elevationShadow = prominent
            )
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .graphicsLayer { alpha = if (enabled) 1f else 0.45f }
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            ProvideTextStyle(
                value = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
            ) {
                content()
            }
        }
    }
}

/**
 * Authentic Glasmio iOS 26/27 Switch:
 * 63 x 28 dp capsule track with an elastic 37 x 24 dp spring thumb and system green active fill.
 */
@Composable
fun GlasmioSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onTintColor: Color? = null,
    contentDesc: String? = null
) {
    val colors = GlasmioTheme.colors
    val activeGreen = onTintColor ?: colors.switchOnGreen
    val trackColor = if (checked) {
        activeGreen
    } else if (colors.isDark) {
        Color(0xFF39393D)
    } else {
        Color(0xFFE9E9EA)
    }

    val thumbProgress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "glasmioSwitchThumb"
    )
    val stretchScale by animateFloatAsState(
        targetValue = if (thumbProgress in 0.08f..0.92f) 1.18f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "glasmioSwitchStretch"
    )

    val trackWidth = 60.dp
    val trackHeight = 30.dp
    val thumbWidth = 34.dp
    val thumbHeight = 24.dp
    val horizontalPadding = 3.dp
    val travelDp = trackWidth - thumbWidth - horizontalPadding * 2

    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .semantics {
                if (!contentDesc.isNullOrBlank()) {
                    contentDescription = contentDesc
                }
            }
            .graphicsLayer { alpha = if (enabled) 1f else 0.5f }
            .size(width = trackWidth, height = trackHeight)
            .clip(CircleShape)
            .background(trackColor)
            .clickable(
                enabled = enabled,
                role = Role.Switch,
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                onCheckedChange(!checked)
            }
            .padding(horizontal = horizontalPadding)
    ) {
        Box(
            modifier = Modifier
                .offset(x = travelDp * thumbProgress)
                .size(width = thumbWidth, height = thumbHeight)
                .graphicsLayer {
                    scaleX = stretchScale
                    scaleY = 1f + (stretchScale - 1f) * 0.35f
                }
                .shadow(elevation = 3.dp, shape = CircleShape, clip = false)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

/**
 * Clear-to-Tinted Glass Diffusion slider (0f..1f) from Glasmio.
 */
@Composable
fun GlasmioDiffusionSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colors = GlasmioTheme.colors
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Clear",
                style = MaterialTheme.typography.labelSmall,
                color = colors.secondaryContent
            )
            Text(
                text = "Difusi Kaca ${(value * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.content
            )
            Text(
                text = "Tinted",
                style = MaterialTheme.typography.labelSmall,
                color = colors.secondaryContent
            )
        }
        Slider(
            value = value.coerceIn(0f, 1f),
            onValueChange = onValueChange,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = colors.accent,
                inactiveTrackColor = colors.segmentedTrack
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("slider_glass_diffusion")
        )
    }
}

/**
 * Glasmio Segmented Control with a spring-animated floating glass lens indicator.
 */
@Composable
fun <T> GlasmioSegmentedControl(
    items: List<T>,
    selectedItem: T,
    onItemSelected: (T) -> Unit,
    labelProvider: (T) -> String,
    modifier: Modifier = Modifier,
    itemTestTag: ((T) -> String)? = null
) {
    val colors = GlasmioTheme.colors
    val selectedIndex = items.indexOf(selectedItem).coerceAtLeast(0)
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(38.dp)
            .clip(CircleShape)
            .background(colors.segmentedTrack)
            .padding(3.dp)
    ) {
        val count = items.size.coerceAtLeast(1)
        val segmentWidth = maxWidth / count
        val animatedOffset by animateDpAsState(
            targetValue = segmentWidth * selectedIndex,
            animationSpec = spring(
                dampingRatio = 0.78f,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "glasmioSegmentedOffset"
        )

        // Sliding Glass Lens Indicator
        Box(
            modifier = Modifier
                .offset { IntOffset(with(density) { animatedOffset.roundToPx() }, 0) }
                .width(segmentWidth)
                .fillMaxHeight()
                .shadow(elevation = 2.dp, shape = CircleShape, clip = false)
                .clip(CircleShape)
                .background(colors.elevatedBackground)
        )

        Row(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
            items.forEach { item ->
                val isSelected = item == selectedItem
                val tag = itemTestTag?.invoke(item)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .let { if (tag != null) it.testTag(tag) else it }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab
                        ) {
                            onItemSelected(item)
                        }
                        .padding(horizontal = 6.dp)
                ) {
                    Text(
                        text = labelProvider(item),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isSelected) colors.content else colors.secondaryContent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Glasmio Liquid Glass Search Capsule with smooth animated trailing clear button.
 */
@Composable
fun GlasmioSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    val colors = GlasmioTheme.colors

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(CircleShape)
            .glasmioGlassSurface(
                shape = CircleShape,
                cornerRadiusHint = 22.dp,
                tintColor = if (colors.isDark) Color(0xFF1F1F23) else Color(0xFFF5F5F7),
                blurRadius = 16.dp,
                refractionStrength = 5.dp,
                elevationShadow = false
            )
            .padding(horizontal = 14.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.Search,
            contentDescription = null,
            tint = colors.secondaryContent,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier.weight(1f)
        ) {
            if (query.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.secondaryContent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.content),
                cursorBrush = SolidColor(colors.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { }),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_bar_input")
            )
        }
        AnimatedVisibility(
            visible = query.isNotEmpty(),
            enter = expandHorizontally(expandFrom = Alignment.End) + fadeIn(),
            exit = shrinkHorizontally(shrinkTowards = Alignment.End) + fadeOut()
        ) {
            IconButton(
                onClick = { onQueryChange("") },
                modifier = Modifier
                    .size(32.dp)
                    .testTag("btn_clear_search")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Bersihkan pencarian",
                    tint = colors.secondaryContent,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

/**
 * iOS / Glasmio Grouped Card Section with rounded corners and optional title/footer.
 */
@Composable
fun GlasmioGroupedSection(
    modifier: Modifier = Modifier,
    title: String? = null,
    footer: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = GlasmioTheme.colors
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (!title.isNullOrBlank()) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = colors.secondaryContent,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
        }
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = colors.elevatedBackground,
            tonalElevation = 0.dp,
            border = androidx.compose.foundation.BorderStroke(0.6.dp, colors.separator),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                content = content
            )
        }
        if (!footer.isNullOrBlank()) {
            Text(
                text = footer,
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryContent,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
        }
    }
}

@Composable
fun GlasmioSectionDivider() {
    HorizontalDivider(
        color = GlasmioTheme.colors.separator,
        thickness = 0.5.dp,
        modifier = Modifier.padding(start = 16.dp)
    )
}

@Composable
fun GlasmioSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    switchTag: String? = null
) {
    val colors = GlasmioTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = colors.content
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryContent
                )
            }
        }
        GlasmioSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            contentDesc = title,
            modifier = if (switchTag != null) Modifier.testTag(switchTag) else Modifier
        )
    }
}
