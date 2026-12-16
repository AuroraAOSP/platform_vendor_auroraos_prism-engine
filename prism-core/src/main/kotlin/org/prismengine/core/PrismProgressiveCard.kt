// SPDX-License-Identifier: Apache-2.0
package org.prismengine.core

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Single quick-preset chip rendered inside the outer layer of [PrismProgressiveCard].
 */
@Immutable
data class PrismProgressivePreset(
    val id: String,
    val label: String,
    val selected: Boolean,
    val onSelect: () -> Unit,
    val enabled: Boolean = true,
)

/**
 * Progressive-disclosure card for Prism hosts (Settings, Prism Studio, etc.):
 * - Outer card shows the icon, title/subtitle, optional master switch, and 2..4 quick preset pills.
 * - Tapping the card or its advanced affordance either invokes [onOpenAdvanced] (to push a
 *   dedicated detail screen) or expands [expandableContent] inline.
 * - Automatically inherits [LocalPrismAppearance] and [LocalPrismRecipe] so every theme
 *   (MD3E, HyperOS Miuix, Win10 Metro, Liquid Glass) renders with its native geometry & controls.
 */
@Composable
fun PrismProgressiveCard(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: String? = null,
    iconContent: (@Composable () -> Unit)? = null,
    checked: Boolean? = null,
    onCheckedChange: ((Boolean) -> Unit)? = null,
    presets: List<PrismProgressivePreset> = emptyList(),
    advancedLabel: String = "高级调节",
    onOpenAdvanced: (() -> Unit)? = null,
    enabled: Boolean = true,
    initiallyExpanded: Boolean = false,
    expandableContent: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val appearance = LocalPrismAppearance.current
    val recipe = LocalPrismRecipe.current
    val colors = MaterialTheme.colorScheme
    val shape = remember(appearance.corner) { RoundedCornerShape(appearance.corner.dp) }
    val isAngular = recipe.controls == ControlStyle.AngularFlat
    val chipCorner = if (isAngular) 0.dp else (appearance.corner * 0.5f).coerceIn(8f, 20f).dp
    val chipShape = RoundedCornerShape(chipCorner)

    var expanded by rememberSaveable(title) { mutableStateOf(initiallyExpanded) }
    val hasInlineExpand = expandableContent != null
    val hasAdvancedAction = onOpenAdvanced != null || hasInlineExpand
    val onCardClick: (() -> Unit)? = when {
        onOpenAdvanced != null -> onOpenAdvanced
        hasInlineExpand -> { { expanded = !expanded } }
        checked != null && onCheckedChange != null -> { { onCheckedChange(!checked) } }
        else -> null
    }

    val containerBg = if (recipe.collection == CollectionTopology.GroupedCards) {
        colors.surfaceBright
    } else {
        colors.surfaceContainerLow
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.45f)
            .clip(shape)
            .background(containerBg)
            .then(
                if (isAngular) {
                    Modifier.border(BorderStroke(1.dp, colors.outlineVariant), shape)
                } else {
                    Modifier
                }
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 72.dp)
                .then(
                    if (onCardClick != null) {
                        Modifier.clickable(
                            enabled = enabled,
                            role = Role.Button,
                            onClick = onCardClick,
                        )
                    } else {
                        Modifier
                    }
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (iconContent != null) {
                Box(
                    modifier = Modifier.sizeIn(minWidth = 24.dp, minHeight = 24.dp, maxWidth = 44.dp, maxHeight = 44.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    iconContent()
                }
            } else {
                val resolvedIcon = resolvePrismIcon(icon)
                if (resolvedIcon != null) {
                    Text(
                        text = resolvedIcon.text,
                        fontSize = 22.sp,
                        fontFamily = resolvedIcon.fontFamily,
                        color = colors.onSurface,
                        maxLines = 1,
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = appearance.text.apply(title, TextScope.Title),
                    style = if (isAngular) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                    color = colors.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = appearance.text.apply(subtitle, TextScope.Subtitle),
                        style = if (isAngular) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (checked != null && onCheckedChange != null) {
                if (hasAdvancedAction) {
                    Box(
                        Modifier
                            .width(1.dp)
                            .height(32.dp)
                            .background(colors.outlineVariant),
                    )
                }
                val useNativeExpressive = recipe.controlRecipe == null && recipe.controls == ControlStyle.Expressive
                if (useNativeExpressive) {
                    UwuNativeMd3eSwitch(
                        checked = checked,
                        onCheckedChange = onCheckedChange,
                        enabled = enabled,
                    )
                } else {
                    val effectiveRecipe = recipe.controlRecipe ?: ControlRecipe.fromStyle(recipe.controls)
                    val toggleInteraction = remember { MutableInteractionSource() }
                    val pressed by toggleInteraction.collectIsPressedAsState()
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .toggleable(
                                value = checked,
                                enabled = enabled,
                                role = Role.Switch,
                                interactionSource = toggleInteraction,
                                indication = ripple(bounded = false),
                                onValueChange = onCheckedChange,
                            )
                            .padding(horizontal = 4.dp)
                            .semantics {
                                contentDescription = title
                                stateDescription = if (checked) "已开启" else "已关闭"
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        ParametricSwitch(
                            checked = checked,
                            enabled = enabled,
                            recipe = effectiveRecipe.switch,
                            pressed = pressed,
                        )
                    }
                }
            } else if (hasAdvancedAction) {
                val chevron = resolvePrismIcon("chevron_right")
                Text(
                    text = chevron?.text ?: "›",
                    fontSize = 20.sp,
                    fontFamily = chevron?.fontFamily,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }

        val showPresets = presets.isNotEmpty() && (checked != false)
        if (showPresets) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup()
                    .padding(start = 16.dp, end = 16.dp, bottom = if (hasAdvancedAction) 10.dp else 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                presets.forEach { preset ->
                    val presetEnabled = enabled && preset.enabled
                    val chipBg by animateColorAsState(
                        targetValue = if (preset.selected) colors.primaryContainer else colors.surfaceContainerHigh,
                        animationSpec = tween(150),
                        label = "progressive_preset_bg",
                    )
                    val chipFg by animateColorAsState(
                        targetValue = if (preset.selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                        animationSpec = tween(150),
                        label = "progressive_preset_fg",
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 36.dp)
                            .clip(chipShape)
                            .background(chipBg)
                            .then(
                                if (preset.selected || isAngular) {
                                    Modifier.border(
                                        BorderStroke(1.dp, if (preset.selected) colors.primary else colors.outlineVariant),
                                        chipShape,
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .selectable(
                                selected = preset.selected,
                                enabled = presetEnabled,
                                role = Role.RadioButton,
                                onClick = preset.onSelect,
                            )
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = appearance.text.apply(preset.label, TextScope.Button),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (preset.selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = chipFg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        if (hasAdvancedAction && (checked != null || presets.isNotEmpty())) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = enabled, role = Role.Button) {
                        if (onOpenAdvanced != null) onOpenAdvanced() else expanded = !expanded
                    }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = appearance.text.apply(
                        if (hasInlineExpand && onOpenAdvanced == null && expanded) "收起" else advancedLabel,
                        TextScope.Button,
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.primary,
                    maxLines = 1,
                )
                val arrowIcon = resolvePrismIcon(
                    if (hasInlineExpand && onOpenAdvanced == null) "expand_more" else "chevron_right",
                )
                Text(
                    text = arrowIcon?.text ?: if (hasInlineExpand && onOpenAdvanced == null) {
                        if (expanded) "▴" else "▾"
                    } else {
                        "›"
                    },
                    fontSize = 16.sp,
                    fontFamily = arrowIcon?.fontFamily,
                    color = colors.primary,
                    maxLines = 1,
                )
            }
        }

        if (expandableContent != null) {
            AnimatedVisibility(
                visible = expanded && (checked != false),
                enter = fadeIn(tween(150)) + expandVertically(tween(200)),
                exit = fadeOut(tween(120)) + shrinkVertically(tween(180)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    content = expandableContent,
                )
            }
        }
    }
}
