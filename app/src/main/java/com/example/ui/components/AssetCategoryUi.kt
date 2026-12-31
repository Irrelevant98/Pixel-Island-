package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AssetCategory
import com.example.data.model.PixelAsset
import com.example.ui.theme.LocalAccessibilityPrefs

/**
 * Pure UI grouping of existing [AssetCategory] values so editors can organize
 * related categories into collapsible sections and grouped dropdown menus
 * without altering any underlying asset model or storage.
 */
enum class AssetCategoryGroup(
    val label: String,
    val subtitle: String,
    val categories: List<AssetCategory>
) {
    CHARACTERS_STYLE(
        label = "Characters & Style",
        subtitle = "Sprites, portraits, hair, clothing & accessories",
        categories = listOf(
            AssetCategory.CHARACTER_SPRITE,
            AssetCategory.PORTRAIT,
            AssetCategory.HAIRSTYLE,
            AssetCategory.CLOTHING,
            AssetCategory.ACCESSORY
        )
    ),
    BUILDINGS_FURNITURE(
        label = "Buildings & Furniture",
        subtitle = "Houses, indoor furniture & cozy decor",
        categories = listOf(
            AssetCategory.BUILDING,
            AssetCategory.FURNITURE,
            AssetCategory.DECORATION
        )
    ),
    NATURE_WORLD(
        label = "Nature & World",
        subtitle = "Plants, pets, vehicles & scenery",
        categories = listOf(
            AssetCategory.PLANT,
            AssetCategory.PET,
            AssetCategory.VEHICLE,
            AssetCategory.ENVIRONMENT
        )
    );

    companion object {
        fun of(category: AssetCategory): AssetCategoryGroup =
            entries.firstOrNull { category in it.categories } ?: NATURE_WORLD
    }
}

/**
 * Consistent M3-styled dropdown trigger + menu used across Studio, Pixel Editor,
 * Animation Editor, Island Builder, House Interior, and Shop interfaces.
 */
@Composable
fun <T> CozyDropdownSelector(
    selectedLabel: String,
    options: List<T>,
    selectedOption: T,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    prefix: String? = null,
    optionCount: ((T) -> Int)? = null,
    groupHeaderOf: ((T) -> String?)? = null,
    buttonTestTag: String? = null
) {
    var expanded by remember { mutableStateOf(false) }
    val reducedMotion = LocalAccessibilityPrefs.current.reducedMotion
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(),
        label = "dropdown_arrow_rotation"
    )

    Box(modifier = modifier) {
        Surface(
            onClick = { expanded = true },
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            border = BorderStroke(
                width = if (expanded) 2.dp else 1.dp,
                color = if (expanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .then(if (buttonTestTag != null) Modifier.testTag(buttonTestTag) else Modifier)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (prefix != null) {
                    Text(
                        text = prefix,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                Text(
                    text = selectedLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Open $selectedLabel menu",
                    modifier = Modifier
                        .size(20.dp)
                        .rotate(if (reducedMotion) (if (expanded) 180f else 0f) else arrowRotation),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 380.dp)
        ) {
            var lastHeader: String? = null
            options.forEach { option ->
                val header = groupHeaderOf?.invoke(option)
                if (header != null && header != lastHeader) {
                    if (lastHeader != null) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    }
                    Text(
                        text = header,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                    lastHeader = header
                }
                val isSelected = option == selectedOption
                val count = optionCount?.invoke(option)
                DropdownMenuItem(
                    text = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = optionLabel(option),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (count != null) {
                                Text(
                                    text = "$count",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    trailingIcon = if (isSelected) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    } else null,
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

/**
 * Convenience dropdown specifically for choosing an [AssetCategory] (with optional "All")
 * organized under [AssetCategoryGroup] section headers.
 */
@Composable
fun AssetCategoryDropdown(
    selectedCategory: AssetCategory?,
    onSelect: (AssetCategory?) -> Unit,
    modifier: Modifier = Modifier,
    includeAll: Boolean = true,
    categories: List<AssetCategory> = AssetCategory.entries,
    counts: Map<AssetCategory, Int>? = null,
    prefix: String? = "Category:",
    buttonTestTag: String? = null
) {
    val orderedCategories = remember(categories) {
        AssetCategoryGroup.entries.flatMap { group ->
            group.categories.filter { it in categories }
        }
    }
    val options: List<AssetCategory?> = remember(includeAll, orderedCategories) {
        if (includeAll) listOf<AssetCategory?>(null) + orderedCategories else orderedCategories
    }
    val totalCount = remember(counts, orderedCategories) {
        counts?.let { map -> orderedCategories.sumOf { map[it] ?: 0 } }
    }
    val selectedText = when {
        selectedCategory == null -> if (totalCount != null) "All ($totalCount)" else "All"
        counts != null -> "${selectedCategory.label} (${counts[selectedCategory] ?: 0})"
        else -> selectedCategory.label
    }

    CozyDropdownSelector(
        selectedLabel = selectedText,
        options = options,
        selectedOption = selectedCategory,
        optionLabel = { it?.label ?: "All Categories" },
        onSelect = onSelect,
        prefix = prefix,
        optionCount = if (counts != null) {
            { cat -> if (cat == null) totalCount ?: 0 else counts[cat] ?: 0 }
        } else null,
        groupHeaderOf = { cat -> cat?.let { AssetCategoryGroup.of(it).label } },
        buttonTestTag = buttonTestTag,
        modifier = modifier
    )
}

/**
 * Reusable collapsible card section with a clear count badge, summary subtitle,
 * smooth animated expand/collapse, and a 48dp+ clickable header row.
 */
@Composable
fun CollapsibleAssetSection(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    count: Int? = null,
    trailingAction: (@Composable () -> Unit)? = null,
    headerTestTag: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val reducedMotion = LocalAccessibilityPrefs.current.reducedMotion
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(),
        label = "section_arrow_rotation"
    )
    val hc = LocalAccessibilityPrefs.current.highContrast

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = if (hc) 0.dp else 1.5.dp,
        border = BorderStroke(
            width = if (hc) 2.dp else 1.dp,
            color = if (expanded && !hc) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .then(if (headerTestTag != null) Modifier.testTag(headerTestTag) else Modifier)
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(if (reducedMotion) (if (expanded) 180f else 0f) else arrowRotation),
                    tint = if (expanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (count != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (expanded) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = "$count",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (expanded) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (trailingAction != null) {
                    trailingAction()
                }
            }

            if (reducedMotion) {
                if (expanded) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        content = content
                    )
                }
            } else {
                AnimatedVisibility(
                    visible = expanded,
                    enter = expandVertically(animationSpec = spring()),
                    exit = shrinkVertically(animationSpec = spring())
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            content = content
                        )
                    }
                }
            }
        }
    }
}

/**
 * Compact consistent thumbnail tile for selecting a [PixelAsset] inside pickers.
 */
@Composable
fun AssetThumbnailTile(
    asset: PixelAsset,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showCheckerboard: Boolean = false,
    thumbnailSizeDp: Int = 38,
    widthDp: Int = 74
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .width(widthDp.dp)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            PixelSpriteImage(
                asset = asset,
                contentDescription = asset.name,
                showCheckerboard = showCheckerboard,
                modifier = Modifier.size(thumbnailSizeDp.dp)
            )
            Text(
                text = asset.name,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
