package id.hpdealfinder.ui.glasmio

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@Immutable
data class GlasmioNavItem<T>(
    val tab: T,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val count: Int,
    val testTag: String
)

/**
 * Glasmio Floating Liquid Glass Bottom Tab Bar.
 * Features:
 * - Samples the scrolling feed underneath via [LocalGlasmioBackdrop]
 * - Elastic spring-animated & horizontally draggable Liquid Glass Lens indicator
 * - Respects WindowInsets.navigationBars so bottom pills/labels never clip
 */
@Composable
fun <T> GlasmioFloatingBottomBar(
    items: List<GlasmioNavItem<T>>,
    selectedTab: T,
    onSelectTab: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = GlasmioTheme.colors
    val dimensions = GlasmioTheme.dimensions
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val selectedIndex = items.indexOfFirst { it.tab == selectedTab }.coerceAtLeast(0)
    val lensPosition = remember { Animatable(selectedIndex.toFloat()) }
    var isDragging by remember { mutableStateOf(false) }
    var dragVelocityBoost by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(selectedIndex, isDragging) {
        if (!isDragging) {
            lensPosition.animateTo(
                targetValue = selectedIndex.toFloat(),
                animationSpec = spring(
                    dampingRatio = 0.74f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

    val lensScale by animateFloatAsState(
        targetValue = if (isDragging || abs(lensPosition.value - selectedIndex) > 0.08f) 1.08f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "glasmioTabLensScale"
    )

    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .height(dimensions.bottomBarHeight)
                .clip(CircleShape)
                .glasmioGlassSurface(
                    shape = CircleShape,
                    cornerRadiusHint = 32.dp,
                    blurRadius = 24.dp,
                    refractionStrength = 10.dp,
                    elevationShadow = true
                )
                .padding(4.dp)
        ) {
            val count = items.size.coerceAtLeast(1)
            val tabWidthPx = with(density) { (maxWidth / count).toPx() }
            val currentPos = lensPosition.value.coerceIn(0f, (count - 1).toFloat())

            // Draggable & spring-animated Liquid Glass Lens Indicator
            Box(
                modifier = Modifier
                    .offset { IntOffset((currentPos * tabWidthPx).roundToInt(), 0) }
                    .width(maxWidth / count)
                    .fillMaxHeight()
                    .graphicsLayer {
                        scaleX = lensScale + (dragVelocityBoost * 0.06f).coerceIn(0f, 0.14f)
                        scaleY = lensScale
                    }
                    .clip(CircleShape)
                    .background(
                        if (colors.isDark) {
                            Color.White.copy(alpha = 0.16f)
                        } else {
                            Color.Black.copy(alpha = 0.075f)
                        }
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(items, tabWidthPx) {
                        detectHorizontalDragGestures(
                            onDragStart = {
                                isDragging = true
                            },
                            onDragEnd = {
                                isDragging = false
                                dragVelocityBoost = 0f
                                val target = lensPosition.value
                                    .roundToInt()
                                    .coerceIn(0, count - 1)
                                onSelectTab(items[target].tab)
                                scope.launch {
                                    lensPosition.animateTo(
                                        targetValue = target.toFloat(),
                                        animationSpec = spring(
                                            dampingRatio = 0.72f,
                                            stiffness = Spring.StiffnessMediumLow
                                        )
                                    )
                                }
                            },
                            onDragCancel = {
                                isDragging = false
                                dragVelocityBoost = 0f
                            },
                            onHorizontalDrag = { _, dragAmount ->
                                if (tabWidthPx > 1f) {
                                    dragVelocityBoost = abs(dragAmount) / 24f
                                    scope.launch {
                                        val next = (lensPosition.value + dragAmount / tabWidthPx)
                                            .coerceIn(0f, (count - 1).toFloat())
                                        lensPosition.snapTo(next)
                                    }
                                }
                            }
                        )
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEachIndexed { idx, item ->
                    val selected = idx == selectedIndex
                    val tint = if (selected) colors.content else colors.secondaryContent

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Tab
                            ) {
                                onSelectTab(item.tab)
                            }
                            .testTag(item.testTag)
                    ) {
                        BadgedBox(
                            badge = {
                                if (item.count > 0) {
                                    Badge(
                                        containerColor = if (selected) colors.accent else colors.content,
                                        contentColor = Color.White
                                    ) {
                                        Text(
                                            text = if (item.count > 99) "99+" else item.count.toString(),
                                            fontSize = 8.5.sp
                                        )
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = item.label,
                                tint = tint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = tint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
