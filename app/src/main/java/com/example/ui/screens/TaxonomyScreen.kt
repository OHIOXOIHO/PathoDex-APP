package com.example.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeviceHub
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.model.Disease
import com.example.data.model.TaxCategoryNode
import com.example.data.model.TaxEntry
import com.example.data.model.buildTaxonomyTree
import com.example.data.model.expandToDepth
import com.example.data.model.flatten
import com.example.data.model.normalizeTaxonomyKey
import com.example.ui.components.PdEmptyState
import com.example.ui.components.PdFilterChip
import com.example.ui.components.PdLtrText
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.Pd
import com.example.ui.theme.PdMotion
import com.example.ui.theme.PdShapes
import com.example.ui.theme.PdSize
import com.example.ui.theme.PdSpacing
import com.example.ui.theme.PdType

/**
 * کاوشگر ۶ سطحی درخت تاکسونومی (دسته › شاخه › رده › راسته › خانواده › سرده › گونه).
 */
@Composable
fun TaxonomyScreen(
    allDiseases: List<Disease>,
    onOpenDossier: (Disease) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    val normalizedQuery = remember(query) { normalizeTaxonomyKey(query) }
    var openDepth by remember { mutableIntStateOf(1) }

    val tree = remember(allDiseases, normalizedQuery) {
        buildTaxonomyTree(allDiseases, normalizedQuery)
    }

    val expanded = remember(tree, normalizedQuery) {
        mutableStateMapOf<String, Boolean>().apply {
            val targetDepth = if (normalizedQuery.isBlank()) openDepth else 6
            putAll(expandToDepth(tree, targetDepth))
        }
    }

    val rows = flatten(tree, expanded)

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("taxonomy_screen")
    ) {
        TaxonomyHeader(
            query = query,
            onQueryChange = { query = it },
            tree = tree,
            openDepth = openDepth,
            onSelectDepth = { depth ->
                openDepth = depth
                expanded.putAll(expandToDepth(tree, depth))
            }
        )

        if (rows.isEmpty()) {
            PdEmptyState(
                icon = Icons.Default.SearchOff,
                title = "موردی مطابق با عبارت جستجو یافت نشد",
                message = "عبارت دیگری را امتحان کنید یا عبارت جستجو را پاک کنید.",
                modifier = Modifier.weight(1f)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    start = PdSpacing.md,
                    end = PdSpacing.md,
                    bottom = PdSpacing.lg
                )
            ) {
                items(rows, key = { it.stableKey }) { row ->
                    when (row) {
                        is TaxEntry.Category -> CategoryNodeRow(
                            node = row.node,
                            isExpanded = expanded[row.nodeKey] == true,
                            onToggle = {
                                expanded[row.nodeKey] = !(expanded[row.nodeKey] ?: false)
                            }
                        )

                        is TaxEntry.Phylum -> TreeNodeRow(
                            depth = row.depth,
                            title = row.node.titleFa,
                            subtitle = row.node.titleEn,
                            count = row.node.diseases.size,
                            isExpanded = expanded[row.nodeKey] == true,
                            onToggle = {
                                expanded[row.nodeKey] = !(expanded[row.nodeKey] ?: false)
                            },
                            tag = "tax_phylum_${row.node.key}",
                            prefix = "شاخه: ",
                            icon = Icons.Default.DeviceHub,
                            accent = Pd.palette.warning
                        )

                        is TaxEntry.Class -> TreeNodeRow(
                            depth = row.depth,
                            title = row.node.titleFa,
                            subtitle = row.node.titleEn,
                            count = row.node.diseases.size,
                            isExpanded = expanded[row.nodeKey] == true,
                            onToggle = {
                                expanded[row.nodeKey] = !(expanded[row.nodeKey] ?: false)
                            },
                            tag = "tax_class_${row.node.key}",
                            prefix = "رده: ",
                            icon = Icons.Default.Layers,
                            accent = MaterialTheme.colorScheme.primary
                        )

                        is TaxEntry.Order -> TreeNodeRow(
                            depth = row.depth,
                            title = row.node.titleFa,
                            subtitle = row.node.titleEn,
                            count = row.node.diseases.size,
                            isExpanded = expanded[row.nodeKey] == true,
                            onToggle = {
                                expanded[row.nodeKey] = !(expanded[row.nodeKey] ?: false)
                            },
                            tag = "tax_order_${row.node.key}",
                            prefix = "راسته: ",
                            icon = Icons.AutoMirrored.Filled.FormatListBulleted,
                            accent = Pd.palette.success
                        )

                        is TaxEntry.Family -> TreeNodeRow(
                            depth = row.depth,
                            title = row.node.titleFa,
                            subtitle = row.node.titleEn,
                            count = row.node.diseases.size,
                            isExpanded = expanded[row.nodeKey] == true,
                            onToggle = {
                                expanded[row.nodeKey] = !(expanded[row.nodeKey] ?: false)
                            },
                            tag = "tax_family_${row.node.key}",
                            prefix = "خانواده: ",
                            icon = Icons.Default.AccountTree,
                            accent = Pd.palette.info
                        )

                        is TaxEntry.Genus -> TreeNodeRow(
                            depth = row.depth,
                            title = row.node.titleFa,
                            subtitle = row.node.titleEn,
                            count = row.node.diseases.size,
                            isExpanded = expanded[row.nodeKey] == true,
                            onToggle = {
                                expanded[row.nodeKey] = !(expanded[row.nodeKey] ?: false)
                            },
                            tag = "tax_genus_${row.node.key}",
                            prefix = "سرده: ",
                            icon = Icons.Default.Biotech,
                            accent = CrimsonPrimary
                        )

                        is TaxEntry.Pathogen -> PathogenNodeRow(
                            disease = row.disease,
                            depth = row.depth,
                            onClick = { onOpenDossier(row.disease) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TaxonomyHeader(
    query: String,
    onQueryChange: (String) -> Unit,
    tree: List<TaxCategoryNode>,
    openDepth: Int,
    onSelectDepth: (Int) -> Unit
) {
    val totalCategories = tree.size
    val totalPhyla = tree.sumOf { it.phyla.size }
    val totalClasses = tree.sumOf { c -> c.phyla.sumOf { it.classes.size } }
    val totalOrders = tree.sumOf { c -> c.phyla.sumOf { p -> p.classes.sumOf { it.orders.size } } }
    val totalFamilies = tree.sumOf { c -> c.phyla.sumOf { p -> p.classes.sumOf { cl -> cl.orders.sumOf { it.families.size } } } }
    val totalGenera = tree.sumOf { c -> c.phyla.sumOf { p -> p.classes.sumOf { cl -> cl.orders.sumOf { o -> o.families.sumOf { it.genera.size } } } } }
    val totalPathogens = tree.sumOf { it.diseases.size }

    val depthOptions = listOf(
        0 to "بستن همه",
        1 to "دسته",
        2 to "شاخه",
        3 to "رده",
        4 to "راسته",
        5 to "خانواده",
        6 to "همه (گونه)"
    )

    Column(modifier = Modifier.padding(horizontal = PdSpacing.lg)) {
        Spacer(modifier = Modifier.height(PdSpacing.sm))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PdSpacing.sm)
        ) {
            Box(
                modifier = Modifier
                    .size(PdSize.iconTile)
                    .clip(PdShapes.md)
                    .background(CrimsonPrimary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.AccountTree,
                    contentDescription = null,
                    tint = CrimsonPrimary,
                    modifier = Modifier.size(PdSize.iconMd)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "درخت تاکسونومی",
                    fontSize = PdType.sp16,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "دسته › شاخه › رده › راسته › خانواده › سرده › گونه",
                    fontSize = PdType.sp10_5,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = { onSelectDepth(0) }) {
                Icon(
                    imageVector = Icons.Default.UnfoldLess,
                    contentDescription = "بستن همه",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(PdSize.iconSm)
                )
            }
            IconButton(onClick = { onSelectDepth(6) }) {
                Icon(
                    imageVector = Icons.Default.UnfoldMore,
                    contentDescription = "باز کردن همه",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(PdSize.iconSm)
                )
            }
        }

        Spacer(modifier = Modifier.height(PdSpacing.sm))

        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = {
                Text(
                    text = "جستجو در شاخه، رده، راسته، خانواده، سرده یا پاتوژن...",
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(
                    Icons.Default.Search,
                    contentDescription = null,
                    tint = CrimsonPrimary,
                    modifier = Modifier.size(PdSize.iconMd)
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            Icons.Default.Clear,
                            contentDescription = "پاک کردن",
                            modifier = Modifier.size(PdSize.iconSm)
                        )
                    }
                }
            },
            singleLine = true,
            shape = PdShapes.md,
            textStyle = MaterialTheme.typography.bodyMedium,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CrimsonPrimary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(PdSize.searchFieldHeight)
                .testTag("taxonomy_search_input")
        )

        Spacer(modifier = Modifier.height(PdSpacing.sm))

        Text(
            text = "$totalPathogens پاتوژن · $totalCategories دسته · $totalPhyla شاخه · $totalClasses رده · $totalOrders راسته · $totalFamilies خانواده · $totalGenera سرده",
            fontSize = PdType.sp10_5,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(PdSpacing.tight))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(PdSpacing.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            depthOptions.forEach { (depth, label) ->
                PdFilterChip(
                    selected = openDepth == depth,
                    onClick = { onSelectDepth(depth) },
                    label = {
                        Text(
                            text = label,
                            fontSize = PdType.sp10_5,
                            maxLines = 1
                        )
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(PdSpacing.xs))
    }
}

@Composable
private fun TreeRail(depth: Int, color: Color) {
    Canvas(modifier = Modifier.width(PdSpacing.treeIndent * depth)) {
        val step = PdSpacing.treeIndent.toPx()
        val stroke = 1.dp.toPx()

        for (i in 0 until depth) {
            val x = size.width - (i * step + step / 2f)
            drawLine(
                color = color,
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = stroke
            )
        }

        val y = size.height / 2f
        val xParent = size.width - ((depth - 1) * step + step / 2f)
        drawLine(
            color = color,
            start = Offset(xParent, y),
            end = Offset(size.width, y),
            strokeWidth = stroke
        )
    }
}

@Composable
private fun TreeChevron(expanded: Boolean, tint: Color, modifier: Modifier = Modifier) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val rotation by animateFloatAsState(
        targetValue = when {
            expanded -> 90f
            rtl -> 180f
            else -> 0f
        },
        animationSpec = tween(PdMotion.normal),
        label = "treeChevron"
    )
    Icon(
        imageVector = Icons.Default.ChevronRight,
        contentDescription = null,
        tint = tint,
        modifier = modifier
            .size(14.dp)
            .rotate(rotation)
    )
}

@Composable
private fun CategoryNodeRow(
    node: TaxCategoryNode,
    isExpanded: Boolean,
    onToggle: () -> Unit
) {
    val accent = CrimsonPrimary
    Surface(
        shape = PdShapes.lg,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = PdSpacing.xs)
            .animateContentSize(tween(PdMotion.normal))
            .clickable(onClick = onToggle)
            .testTag("tax_category_${node.key}")
    ) {
        Row(
            modifier = Modifier.padding(PdSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PdSpacing.sm)
        ) {
            TreeChevron(
                expanded = isExpanded,
                tint = if (isExpanded) accent else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = node.title,
                fontSize = PdType.sp14,
                fontWeight = FontWeight.Black,
                color = if (isExpanded) accent else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            CountBadge(
                count = node.diseases.size,
                highlighted = isExpanded,
                accent = accent
            )
        }
    }
}

@Composable
private fun TreeNodeRow(
    depth: Int,
    title: String,
    subtitle: String?,
    count: Int,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    tag: String,
    prefix: String,
    icon: ImageVector,
    accent: Color
) {
    val railColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.38f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .animateContentSize(tween(PdMotion.normal))
            .clickable(onClick = onToggle)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TreeRail(depth = depth, color = railColor)

        Row(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = PdSpacing.tight, horizontal = PdSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PdSpacing.xs)
        ) {
            TreeChevron(
                expanded = isExpanded,
                tint = if (isExpanded) accent else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(14.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = prefix + title,
                    fontSize = PdType.sp12,
                    fontWeight = FontWeight.Bold,
                    color = if (isExpanded) accent else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    PdLtrText(
                        text = subtitle,
                        fontSize = PdType.sp9_5,
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            CountBadge(count = count, highlighted = isExpanded, accent = accent)
        }
    }
}

@Composable
private fun PathogenNodeRow(
    disease: Disease,
    depth: Int,
    onClick: () -> Unit
) {
    val railColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.38f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clickable(onClick = onClick)
            .testTag("tax_disease_${disease.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TreeRail(depth = depth, color = railColor)

        Surface(
            shape = PdShapes.md,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 3.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = PdSpacing.sm, vertical = PdSpacing.tight),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(PdSpacing.sm)
            ) {
                Box(
                    modifier = Modifier
                        .size(PdSize.treeDot)
                        .clip(CircleShape)
                        .background(CrimsonPrimary.copy(alpha = 0.75f))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = disease.name_fa,
                        fontSize = PdType.sp11_5,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = disease.agent_fa,
                        fontSize = PdType.sp10,
                        color = CrimsonPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!disease.agent_en.isNullOrBlank()) {
                        PdLtrText(
                            text = disease.agent_en,
                            fontSize = PdType.sp9_5,
                            fontStyle = FontStyle.Italic,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    text = "#${disease.id}",
                    fontSize = PdType.sp9_5,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CountBadge(count: Int, highlighted: Boolean, accent: Color = CrimsonPrimary) {
    Surface(
        shape = CircleShape,
        color = if (highlighted) accent.copy(alpha = 0.16f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
    ) {
        Text(
            text = count.toString(),
            fontSize = PdType.sp10,
            fontWeight = FontWeight.Bold,
            color = if (highlighted) accent else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = PdSpacing.sm, vertical = PdSpacing.xxs)
        )
    }
}
