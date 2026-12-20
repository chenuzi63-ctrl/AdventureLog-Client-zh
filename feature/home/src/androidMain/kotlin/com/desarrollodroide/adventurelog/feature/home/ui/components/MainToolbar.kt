package com.desarrollodroide.adventurelog.feature.home.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.core.constants.ThemeMode
import com.desarrollodroide.adventurelog.feature.home.ui.navigation.CurrentScreen
import com.desarrollodroide.adventurelog.feature.ui.components.ShellAction
import com.desarrollodroide.adventurelog.feature.ui.theme.ChinaMiuixDefaultKeyColor
import com.desarrollodroide.adventurelog.feature.ui.theme.ChinaMiuixTheme
import top.yukonga.miuix.kmp.basic.FloatingActionButton
import top.yukonga.miuix.kmp.basic.FloatingToolbar
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt

/** Theme settings bridged from [MainShellRoute] into the shell's Miuix navigation chrome. */
@Immutable
internal data class ShellMiuixThemeConfig(
    val themeMode: ThemeMode = ThemeMode.AUTO,
    val useDynamicColors: Boolean = false,
)

internal val LocalShellMiuixThemeConfig = staticCompositionLocalOf { ShellMiuixThemeConfig() }

/**
 * Ensures Miuix navigation chrome always renders inside [ChinaMiuixTheme] with the active
 * light/dark/Monet preference, without double-wrapping when a caller already installed one.
 */
@Composable
internal fun WithShellMiuixTheme(content: @Composable () -> Unit) {
    if (MiuixTheme.colorSchemeMode != null) {
        content()
    } else {
        val config = LocalShellMiuixThemeConfig.current
        ChinaMiuixTheme(
            themeMode = config.themeMode,
            useDynamicColors = config.useDynamicColors,
            keyColor = if (config.useDynamicColors) null else ChinaMiuixDefaultKeyColor,
            content = content,
        )
    }
}

object MainToolbarDefaults {
    /** Floating HyperOS pill height and individual touch target size. */
    val Height: Dp = 64.dp
    val ItemSize: Dp = 48.dp

    /** The screen's main action beside the toolbar. */
    val ActionSize: Dp = 56.dp

    /** Gap between the toolbar and the gesture bar. */
    val BottomGap: Dp = 24.dp

    const val TestTag = "main_toolbar"

    /** Clear space kept either side of the floating row. */
    val SideMargin: Dp = 12.dp

    internal val CornerRadius: Dp = 28.dp
    internal val DividerWidth: Dp = 0.75.dp
    internal val ShadowElevation: Dp = 4.dp
    internal val ContentPadding: Dp = 6.dp
    internal val SelectedPillCornerRadius: Dp = 22.dp
    internal val ItemCornerRadius: Dp = 22.dp
    internal val ItemIconSize: Dp = 22.dp
    internal val PillStart: Dp = 12.dp
    internal val PillEnd: Dp = 16.dp
    internal val PillIcon: Dp = 22.dp
    internal val PillGap: Dp = 8.dp
    internal val MaxPillWidth: Dp = 168.dp
    internal val ActionSpacing: Dp = 8.dp
    internal val ActionShadowElevation: Dp = 4.dp
    internal val ActionIconSize: Dp = 24.dp

    /** The toolbar's width with the current destination's name [labelWidth] wide, or with no
     *  current destination among the five when it is null. */
    internal fun toolbarWidth(labelWidth: Dp?): Dp {
        val chrome = (ContentPadding + DividerWidth) * 2
        if (labelWidth == null) return chrome + ItemSize * 5
        val pill = (PillStart + PillIcon + PillGap + labelWidth + PillEnd).coerceAtMost(MaxPillWidth)
        return chrome + ItemSize * 4 + pill
    }
}

/**
 * How far the floating row has slid off the bottom edge. Scrolling content down pushes it out,
 * scrolling up brings it back, a fling settles it fully in or out - Material's "exit always"
 * behaviour. Hidden at the end of a list, so nothing stays under it for good.
 */
@Stable
class ToolbarScrollState {
    /** 0 shown, [limitPx] fully hidden. */
    var hiddenPx by mutableFloatStateOf(0f)
        private set
    internal var limitPx by mutableFloatStateOf(0f)

    fun show() {
        hiddenPx = 0f
    }

    val connection: NestedScrollConnection = object : NestedScrollConnection {
        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            // consumed.y < 0 when content moves up, i.e. the user scrolls down the list.
            hiddenPx = (hiddenPx - consumed.y).coerceIn(0f, limitPx)
            return Offset.Zero
        }

        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
            val target = if (hiddenPx > limitPx / 2) limitPx else 0f
            if (hiddenPx != target) animate(hiddenPx, target) { value, _ -> hiddenPx = value }
            return Velocity.Zero
        }
    }
}

@Composable
fun rememberToolbarScrollState(): ToolbarScrollState = remember { ToolbarScrollState() }

/**
 * The phone's floating row: the five destinations and, when the screen has one, its main action
 * beside them. Rendered in restrained HyperOS Miuix 0.9.4 style; floats over content with
 * `navigationBarsPadding()` and slides away while content scrolls down.
 */
@Composable
fun MainToolbarRow(
    current: CurrentScreen,
    onSelect: (CurrentScreen) -> Unit,
    action: ShellAction?,
    scroll: ToolbarScrollState,
    modifier: Modifier = Modifier,
) {
    WithShellMiuixTheme {
        val density = LocalDensity.current
        val navBar = WindowInsets.navigationBars.getBottom(density)
        val gap = with(density) { MainToolbarDefaults.BottomGap.roundToPx() }
        val colors = MiuixTheme.colorScheme
        val labelStyle = MiuixTheme.textStyles.body2.copy(fontWeight = FontWeight.SemiBold)
        val measurer = rememberTextMeasurer()

        BoxWithConstraints(modifier) {
            // The current destination keeps its name only when the whole row still fits with a
            // margin either side. Settings, Calendar and People are in the shell but none of the
            // five: then no selected pill at all.
            val label = Destination.entries.firstOrNull { it.screen == current }?.label
            val labelWidth = label?.let { with(density) { measurer.measure(it, labelStyle).size.width.toDp() } }
            val needed = MainToolbarDefaults.toolbarWidth(labelWidth) +
                if (action != null) MainToolbarDefaults.ActionSpacing + MainToolbarDefaults.ActionSize else 0.dp
            val showLabel = needed <= maxWidth - MainToolbarDefaults.SideMargin * 2

            Row(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = MainToolbarDefaults.BottomGap)
                    .onSizeChanged { scroll.limitPx = (it.height + gap + navBar).toFloat() }
                    .offset { IntOffset(0, scroll.hiddenPx.roundToInt()) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MainToolbar(
                    current = current,
                    onSelect = onSelect,
                    showLabel = showLabel,
                    modifier = Modifier.testTag(MainToolbarDefaults.TestTag),
                )
                // Keep the last action alive while its exit animation finishes so the button
                // shrinks smoothly instead of vanishing on destination switch.
                var lastAction by remember { mutableStateOf(action) }
                if (action != null) lastAction = action
                var shown by remember { mutableStateOf(action != null) }
                LaunchedEffect(action != null) {
                    if (action != null) {
                        shown = true
                    } else {
                        withFrameNanos { }
                        withFrameNanos { }
                        shown = false
                    }
                }
                val enterSpatial = spring<IntSize>(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium)
                val enterScale = spring<Float>(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium)
                val exitSpatial = tween<IntSize>(durationMillis = 220, easing = FastOutSlowInEasing)
                val exitScale = tween<Float>(durationMillis = 220, easing = FastOutSlowInEasing)
                AnimatedVisibility(
                    visible = shown,
                    enter = expandHorizontally(enterSpatial, expandFrom = Alignment.Start, clip = false) +
                        scaleIn(enterScale, initialScale = 0.2f) +
                        fadeIn(tween(durationMillis = 150)),
                    exit = shrinkHorizontally(exitSpatial, shrinkTowards = Alignment.Start, clip = false) +
                        scaleOut(exitScale, targetScale = 0.2f) +
                        fadeOut(tween(durationMillis = 160)),
                ) {
                    lastAction?.let { shownAction ->
                        FloatingActionButton(
                            onClick = shownAction.onClick,
                            modifier = Modifier
                                .padding(start = MainToolbarDefaults.ActionSpacing)
                                .size(MainToolbarDefaults.ActionSize),
                            shape = CircleShape,
                            containerColor = colors.primary,
                            shadowElevation = MainToolbarDefaults.ActionShadowElevation,
                            minWidth = MainToolbarDefaults.ActionSize,
                            minHeight = MainToolbarDefaults.ActionSize,
                        ) {
                            Icon(
                                imageVector = shownAction.icon,
                                contentDescription = shownAction.description,
                                tint = colors.onPrimary,
                                modifier = Modifier.size(MainToolbarDefaults.ActionIconSize),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * The phone's five destinations in Miuix 0.9.4 HyperOS style: a restrained floating squircle bar
 * (`surfaceContainer` + hairline divider), the current destination highlighted as a tinted
 * squircle pill (`tertiaryContainer` / `onTertiaryContainer`), and the remaining destinations as
 * crisp icons (`onSurfaceVariantSummary`).
 */
@Composable
fun MainToolbar(
    current: CurrentScreen,
    onSelect: (CurrentScreen) -> Unit,
    modifier: Modifier = Modifier,
    showLabel: Boolean = true,
) {
    WithShellMiuixTheme {
        val colors = MiuixTheme.colorScheme
        FloatingToolbar(
            modifier = modifier.height(MainToolbarDefaults.Height),
            color = colors.surfaceContainer,
            cornerRadius = MainToolbarDefaults.CornerRadius,
            outSidePadding = PaddingValues(0.dp),
            shadowElevation = MainToolbarDefaults.ShadowElevation,
            showDivider = true,
        ) {
            Box(
                modifier = Modifier.height(MainToolbarDefaults.Height - MainToolbarDefaults.DividerWidth * 2),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = Modifier
                        .selectableGroup()
                        .padding(horizontal = MainToolbarDefaults.ContentPadding),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Destination.entries.forEach { destination ->
                        if (destination.screen == current) {
                            SelectedDestination(destination, showLabel)
                        } else {
                            IconButton(
                                onClick = { onSelect(destination.screen) },
                                modifier = Modifier.size(MainToolbarDefaults.ItemSize),
                                cornerRadius = MainToolbarDefaults.ItemCornerRadius,
                                minWidth = MainToolbarDefaults.ItemSize,
                                minHeight = MainToolbarDefaults.ItemSize,
                            ) {
                                Icon(
                                    imageVector = destination.icon,
                                    contentDescription = destination.label,
                                    tint = colors.onSurfaceVariantSummary,
                                    modifier = Modifier.size(MainToolbarDefaults.ItemIconSize),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** The current destination: icon and label inside a HyperOS squircle pill. */
@Composable
private fun SelectedDestination(destination: Destination, showLabel: Boolean) {
    val colors = MiuixTheme.colorScheme
    val labelStyle = MiuixTheme.textStyles.body2.copy(fontWeight = FontWeight.SemiBold)
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .height(MainToolbarDefaults.ItemSize)
            .widthIn(max = MainToolbarDefaults.MaxPillWidth)
            .squircleSurface(
                color = colors.tertiaryContainer,
                cornerRadius = MainToolbarDefaults.SelectedPillCornerRadius,
            )
            .selectable(
                selected = true,
                role = Role.Tab,
                interactionSource = interactionSource,
                indication = null,
                onClick = {},
            )
            .then(if (showLabel) Modifier else Modifier.semantics { contentDescription = destination.label })
            .padding(
                start = MainToolbarDefaults.PillStart,
                end = if (showLabel) MainToolbarDefaults.PillEnd else MainToolbarDefaults.PillStart,
            )
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = 0.85f,
                    stiffness = Spring.StiffnessMedium,
                ),
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = destination.selectedIcon,
            contentDescription = null,
            tint = colors.onTertiaryContainer,
            modifier = Modifier.size(MainToolbarDefaults.PillIcon),
        )
        if (showLabel) {
            Spacer(Modifier.width(MainToolbarDefaults.PillGap))
            Text(
                text = destination.label,
                color = colors.onTertiaryContainer,
                style = labelStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
