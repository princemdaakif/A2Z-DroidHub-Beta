package com.example.feature.dashboard

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.ui.AnimatedSymbolIcon
import com.example.core.ui.AppSymbols
import com.example.core.ui.DesignTokens
import com.example.core.ui.DsColors
import com.example.core.ui.DsIcon
import com.example.core.ui.DsRadius
import com.example.core.ui.DsSectionHeader
import com.example.core.ui.DsSpace
import com.example.core.ui.DsSurfaceCard
import com.example.core.ui.DsToolListRow
import com.example.core.ui.DsType
import com.example.core.ui.DsUpdateBadge
import com.example.core.ui.TonalIconTile
import com.example.core.ui.categoryTonalScheme
import com.example.core.ui.rememberSpringPressInteraction
import com.example.data.local.UserSettings
import com.example.feature.tools.ToolCategory
import kotlin.math.roundToInt

private data class QuickAccessCandidate(
    val id: String,
    val label: String,
    val subtitle: String,
    val icon: ImageVector,
    val testTag: String
)

/**
 * Refreshed DroidHub v2.0 Home Screen — Bento Control Center Layout:
 * 1) Editorial header with live status pill, interactive Search pill, Widgets & Settings buttons.
 * 2) Elevated atmospheric "My phone" Bento Telemetry Card (92dp battery arc + 2x2 live progress/telemetry tiles + quick strip).
 * 3) Live App Updates Banner when updates exist.
 * 4) 3-column Bento Quick Launch Favorites Grid (up to 6 tiles) + Recent chips.
 * 5) Sculpted Hero Trio + 2-column Bento Categories Grid with varied tonal containers.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onOpenDeviceInfo: () -> Unit,
    onOpenApps: (updateAll: Boolean) -> Unit,
    onOpenTransfer: () -> Unit,
    onOpenClone: () -> Unit = onOpenTransfer,
    onOpenAutomation: () -> Unit,
    onOpenWidgets: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCategory: (ToolCategory) -> Unit,
    onOpenTool: (ToolRegistryEntry) -> Unit,
    onOpenRoute: (String) -> Unit = {},
    showFirstRunRestore: Boolean = false,
    onRestoreBackupClick: () -> Unit = {},
    onDismissRestorePrompt: () -> Unit = {},
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val settings by viewModel.userSettings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    var showEditQuickAccess by remember { mutableStateOf(false) }

    val reduceAnimations = settings.reduceAnimations
    val simpleMode = settings.simpleModeEnabled

    val batteryPct = if (state.isLoaded) state.snapshot.battery.percentage else (state.cachedSummary?.batteryPct ?: 0)
    val batteryStatus = if (state.isLoaded) {
        state.snapshot.battery.statusText
    } else {
        state.cachedSummary?.batteryStatus?.ifBlank { "Reading…" } ?: "Reading…"
    }
    val ramPct = if (state.isLoaded) {
        (state.snapshot.ram.usedFraction * 100f).roundToInt().coerceIn(0, 100)
    } else {
        state.cachedSummary?.ramUsedPct ?: 0
    }
    val storagePct = if (state.isLoaded) {
        (state.snapshot.storage.internalUsedFraction * 100f).roundToInt().coerceIn(0, 100)
    } else {
        state.cachedSummary?.storageUsedPct ?: 0
    }
    val tempC = if (state.isLoaded) {
        state.snapshot.battery.temperatureC
    } else {
        state.cachedSummary?.batteryTempC ?: 0f
    }
    val currentHz = if (state.isLoaded) {
        state.snapshot.device.refreshInfo.currentHz
    } else {
        state.cachedSummary?.refreshHz ?: 60
    }
    val maxHz = if (state.isLoaded) {
        state.snapshot.device.refreshInfo.maxHz
    } else {
        state.cachedSummary?.maxRefreshHz ?: currentHz
    }

    val allCandidates = remember {
        buildList {
            add(
                QuickAccessCandidate(
                    id = "transfer",
                    label = "Transfer",
                    subtitle = "Quick Share & Phone Clone",
                    icon = Icons.Rounded.NearMe,
                    testTag = "quick_action_transfer"
                )
            )
            add(
                QuickAccessCandidate(
                    id = "apps",
                    label = "App Store",
                    subtitle = "Open Source · catalog & updates",
                    icon = AppSymbols.Apps,
                    testTag = "quick_action_apps"
                )
            )
            add(
                QuickAccessCandidate(
                    id = "video_downloader",
                    label = "Downloader",
                    subtitle = "Video & audio saver",
                    icon = Icons.Rounded.Download,
                    testTag = "quick_action_downloader"
                )
            )
            add(
                QuickAccessCandidate(
                    id = "pc_link",
                    label = "PC Link",
                    subtitle = "Wi-Fi browser & FTP server",
                    icon = Icons.Rounded.Lan,
                    testTag = "quick_action_pc_link"
                )
            )
            add(
                QuickAccessCandidate(
                    id = "private_dns",
                    label = "Private DNS",
                    subtitle = "Ad-blocking DNS switcher",
                    icon = Icons.Rounded.Dns,
                    testTag = "quick_action_dns"
                )
            )
            add(
                QuickAccessCandidate(
                    id = "phone_health",
                    label = "Health",
                    subtitle = "One-tap phone health check",
                    icon = Icons.Rounded.HealthAndSafety,
                    testTag = "quick_action_health"
                )
            )
            val preAdded = setOf("transfer", "apps", "transfer_hub", "apps_store", "video_downloader", "pc_link", "private_dns", "phone_health")
            ToolRegistry.allTools.filterNot { it.id in preAdded }.forEach { tool ->
                add(
                    QuickAccessCandidate(
                        id = tool.id,
                        label = tool.name,
                        subtitle = tool.description,
                        icon = tool.icon,
                        testTag = "quick_action_${tool.id}"
                    )
                )
            }
        }
    }

    val activeQuickTiles = remember(settings.quickAccessIds, allCandidates) {
        val byId = allCandidates.associateBy { it.id }
        val resolved = settings.quickAccessIds.mapNotNull { raw ->
            byId[raw] ?: when (raw) {
                "transfer_hub" -> byId["transfer"]
                "apps_store" -> byId["apps"]
                else -> null
            }
        }
        if (resolved.isNotEmpty()) resolved.take(6)
        else UserSettings.DEFAULT_QUICK_ACCESS_IDS.mapNotNull { byId[it] }
    }

    val categoryRows = remember(simpleMode) {
        val cats = if (simpleMode) {
            listOf(
                ToolCategory.TRANSFER_SHARE,
                ToolCategory.APPS_PACKAGES,
                ToolCategory.NETWORK_PRIVACY,
                ToolCategory.DEVICE_HEALTH,
                ToolCategory.STORAGE_CLEANER,
                ToolCategory.UTILITIES
            )
        } else {
            ToolCategory.entries
        }
        cats.chunked(2)
    }
    val isSearching = state.searchQuery.isNotBlank()

    fun launchQuickTile(id: String) {
        when (id) {
            "transfer", "transfer_hub" -> onOpenTransfer()
            "apps", "apps_store" -> onOpenApps(false)
            "automation_hub" -> onOpenAutomation()
            else -> {
                ToolRegistry.findById(id)?.let { entry ->
                    viewModel.recordToolOpened(entry.id)
                    onOpenTool(entry)
                }
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .testTag("dashboard_list"),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1) Modern Editorial Header + Floating Pill Search Launcher
            item(key = "dash_editorial_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "A2Z DroidHub",
                                style = DsType.display,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                                Text(
                                    text = if (state.updatesCount > 0) {
                                        "${state.updatesCount} app updates ready · ${ToolRegistry.allTools.size} tools"
                                    } else {
                                        "Control Center · ${ToolRegistry.allTools.size} tools ready"
                                    },
                                    style = DsType.label,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                IconButton(
                                    onClick = onOpenWidgets,
                                    modifier = Modifier.testTag("dashboard_widgets_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Widgets,
                                        contentDescription = "Widgets",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                IconButton(
                                    onClick = onOpenSettings,
                                    modifier = Modifier.testTag("dashboard_settings_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = "Settings",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Always-accessible Floating Pill Search Bar
                    if (!searchExpanded && !isSearching) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .clip(CircleShape)
                                .clickable { searchExpanded = true }
                                .testTag("dashboard_search_toggle_btn"),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = "Search",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Search tools, App Store or settings…",
                                    style = DsType.bodySecondary,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                if (state.updatesCount > 0) {
                                    DsUpdateBadge(count = state.updatesCount)
                                }
                            }
                        }
                    }
                }
            }

            if (searchExpanded || isSearching) {
                item(key = "dash_search_bar") {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = viewModel::onSearchQueryChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_search_input"),
                        placeholder = {
                            Text(
                                text = "Search tools, App Store or settings",
                                style = DsType.bodySecondary
                            )
                        },
                        singleLine = true,
                        shape = CircleShape,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            unfocusedBorderColor = Color.Transparent
                        ),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    if (state.searchQuery.isNotEmpty()) {
                                        viewModel.onSearchQueryChange("")
                                    } else {
                                        searchExpanded = false
                                    }
                                },
                                modifier = Modifier.testTag("dashboard_search_close_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    )
                }
            }

            if (isSearching) {
                if (state.matchedTools.isNotEmpty()) {
                    val groupedMatches = state.matchedTools.groupBy { it.category }
                    groupedMatches.forEach { (category, tools) ->
                        item(key = "search_cat_${category.name}") {
                            Column(verticalArrangement = Arrangement.spacedBy(DesignTokens.SpaceXs)) {
                                DsSectionHeader("${category.title} (${tools.size})")
                                DsSurfaceCard(contentPadding = PaddingValues(vertical = DesignTokens.SpaceXs)) {
                                    tools.forEachIndexed { idx, entry ->
                                        DsToolListRow(
                                            icon = entry.icon,
                                            name = entry.name,
                                            description = entry.description,
                                            isFavorite = entry.id in state.favoriteToolIds,
                                            onClick = {
                                                viewModel.recordToolOpened(entry.id)
                                                onOpenTool(entry)
                                            },
                                            onToggleFavorite = { viewModel.toggleFavoriteTool(entry.id) }
                                        )
                                        if (idx < tools.lastIndex) {
                                            HorizontalDivider(
                                                modifier = Modifier.padding(horizontal = DesignTokens.Spacing),
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (state.matchedApps.isNotEmpty()) {
                    item(key = "search_apps_hdr") { DsSectionHeader("App Store (Open Source) (${state.matchedApps.size})") }
                    item(key = "search_apps_card") {
                        DsSurfaceCard(contentPadding = PaddingValues(vertical = DesignTokens.SpaceXs)) {
                            state.matchedApps.take(8).forEachIndexed { idx, app ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenApps(false) }
                                        .padding(horizontal = DesignTokens.Spacing, vertical = DesignTokens.SpaceMd),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(DsIcon.boxSize)
                                            .clip(DesignTokens.IconContainerShape)
                                            .background(DesignTokens.tonalAccentContainer().copy(alpha = 0.75f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = app.entity.iconCode,
                                            style = DsType.body.copy(fontWeight = DesignTokens.WeightStrong),
                                            color = DesignTokens.accent()
                                        )
                                    }
                                    Spacer(Modifier.width(DesignTokens.SpaceMd))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = app.entity.name,
                                            style = DsType.body.copy(fontWeight = DesignTokens.WeightStrong),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = app.entity.description,
                                            style = DsType.bodySecondary,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = null,
                                        modifier = Modifier.size(DsIcon.size),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (idx < state.matchedApps.take(8).lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = DesignTokens.Spacing),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                    )
                                }
                            }
                        }
                    }
                }

                if (state.matchedSettings.isNotEmpty()) {
                    item(key = "search_settings_hdr") { DsSectionHeader("Settings (${state.matchedSettings.size})") }
                    item(key = "search_settings_card") {
                        DsSurfaceCard(contentPadding = PaddingValues(vertical = DesignTokens.SpaceXs)) {
                            state.matchedSettings.forEachIndexed { idx, setting ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            when (setting.route) {
                                                "widgets" -> onOpenWidgets()
                                                "settings" -> onOpenSettings()
                                                else -> onOpenRoute(setting.route)
                                            }
                                        }
                                        .padding(horizontal = DesignTokens.Spacing, vertical = DesignTokens.SpaceMd),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = null,
                                        modifier = Modifier.size(DsIcon.size),
                                        tint = DesignTokens.accent()
                                    )
                                    Spacer(Modifier.width(DesignTokens.SpaceMd))
                                    Column(Modifier.weight(1f)) {
                                        Text(setting.title, style = DsType.body.copy(fontWeight = DesignTokens.WeightStrong))
                                        Text(
                                            setting.subtitle,
                                            style = DsType.bodySecondary,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = null,
                                        modifier = Modifier.size(DsIcon.size),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (idx < state.matchedSettings.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = DesignTokens.Spacing),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                    )
                                }
                            }
                        }
                    }
                }

                if (state.matchedTools.isEmpty() && state.matchedApps.isEmpty() && state.matchedSettings.isEmpty()) {
                    item(key = "search_empty") {
                        DsSurfaceCard {
                            Text(
                                text = "No matching tools, apps, or settings for \"${state.searchQuery.trim()}\".",
                                style = DsType.bodySecondary,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                if (showFirstRunRestore) {
                    item(key = "first_run_restore_card") {
                        com.example.feature.selfupdate.FirstRunRestoreCard(
                            onRestoreClick = onRestoreBackupClick,
                            onDismissClick = onDismissRestorePrompt
                        )
                    }
                }
                // 2) Elevated Bento "My phone" Card with Atmospheric Canvas Glow
                if (!simpleMode) {
                    item(key = "hero_device_status") {
                        MyPhoneBentoCard(
                            batteryPct = batteryPct,
                            batteryState = batteryStatus,
                            ramPct = ramPct,
                            storagePct = storagePct,
                            tempC = tempC,
                            currentHz = currentHz,
                            maxHz = maxHz,
                            updatesCount = state.updatesCount,
                            reduceAnimations = reduceAnimations,
                            onOpenDeviceInfo = onOpenDeviceInfo,
                            onOpenApps = { onOpenApps(true) }
                        )
                    }
                }

                // 2b) Spotlight App Updates Banner when updates exist
                if (state.updatesCount > 0) {
                    item(key = "dashboard_updates_spotlight") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(DesignTokens.BoxShape)
                                .clickable { onOpenApps(false) },
                            shape = DesignTokens.BoxShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SystemUpdate,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = "${state.updatesCount} app updates available",
                                        style = DsType.titleSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "Review releases or update all in App Store (Open Source)",
                                        style = DsType.bodySecondary,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                                FilledTonalButton(
                                    onClick = { onOpenApps(true) },
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Text("Update")
                                }
                            }
                        }
                    }
                }

                // 3) Favorites Quick Access Row (up to 6) + optional Recent tools when enabled
                item(key = "favorites_row_section") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        DsSectionHeader(
                            title = "Favorites",
                            subtitle = "Hold any tile to customize",
                            trailing = {
                                FilledTonalButton(
                                    onClick = { showEditQuickAccess = true },
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("quick_access_edit_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("Edit", style = DsType.label.copy(fontWeight = DesignTokens.WeightStrong))
                                }
                            }
                        )

                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quick_access_row")
                        ) {
                            val tileRows = activeQuickTiles.chunked(3)
                            tileRows.forEachIndexed { rowIdx, rowTiles ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowTiles.forEachIndexed { colIdx, tile ->
                                        val badge = if (tile.id == "apps") state.updatesCount else 0
                                        val toneIdx = rowIdx * 3 + colIdx
                                        BentoFavoriteTile(
                                            icon = tile.icon,
                                            label = tile.label,
                                            badgeCount = badge,
                                            toneIndex = toneIdx,
                                            reduceAnimations = reduceAnimations,
                                            onClick = { launchQuickTile(tile.id) },
                                            onLongClick = { showEditQuickAccess = true },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag(tile.testTag)
                                        )
                                    }
                                    repeat(3 - rowTiles.size) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(visible = settings.saveRecentHistory && !simpleMode && state.recentTools.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Spacer(Modifier.height(2.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Recent",
                                        style = DsType.label.copy(fontWeight = DesignTokens.WeightStrong),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("recent_tools_row")
                                    ) {
                                        items(state.recentTools, key = { it.id }) { tool ->
                                            val isFav = tool.id in state.favoriteToolIds
                                            AssistChip(
                                                onClick = {
                                                    viewModel.recordToolOpened(tool.id)
                                                    onOpenTool(tool)
                                                },
                                                label = {
                                                    Text(
                                                        text = tool.name,
                                                        style = DsType.label,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = if (isFav) Icons.Rounded.Star else tool.icon,
                                                        contentDescription = null,
                                                        tint = DesignTokens.accent(),
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                },
                                                shape = CircleShape
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 3b) Dedicated Price Tracker Card
                item(key = "dashboard_price_tracker_card") {
                    PriceTrackerDashboardCard(
                        summary = state.priceTrackerSummary,
                        reduceAnimations = reduceAnimations,
                        onOpenPriceTracker = {
                            viewModel.recordToolOpened("price_tracker")
                            onOpenRoute("tool/price_tracker")
                        },
                        modifier = Modifier.testTag("dashboard_price_tracker_card")
                    )
                }

                // 3c) Dedicated Wallpaper Studio Card (completely independent)
                item(key = "dashboard_wallpapers_card") {
                    WallpapersDashboardCard(
                        summary = state.wallpapersSummary,
                        reduceAnimations = reduceAnimations,
                        onOpenWallpapers = {
                            viewModel.recordToolOpened("wallpapers_hub")
                            onOpenRoute("tool/wallpapers_hub")
                        },
                        modifier = Modifier.testTag("dashboard_wallpapers_card")
                    )
                }

                // 4) Categories: Unified 2-Column Tonal Category Grid
                item(key = "categories_header") {
                    DsSectionHeader(
                        title = if (simpleMode) "Essential categories" else "Categories",
                        subtitle = if (simpleMode) null else "Organized by capability"
                    )
                }

                items(categoryRows, key = { pair -> "grid_row_${pair.first().name}" }) { rowCats ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(DesignTokens.SpaceMd)
                    ) {
                        rowCats.forEach { cat ->
                            val count = remember(cat) { ToolRegistry.toolsForCategory(cat).size }
                            val sharedMod = sharedBoundsModifier(
                                key = "category_box_${cat.name}",
                                reduceAnimations = reduceAnimations,
                                sharedTransitionScope = sharedTransitionScope,
                                animatedVisibilityScope = animatedVisibilityScope
                            )
                            GridCategoryBox(
                                category = cat,
                                title = if (cat == ToolCategory.APPS_PACKAGES) "App Store" else cat.title,
                                subtitleTag = if (cat == ToolCategory.APPS_PACKAGES) "Open Source" else null,
                                subtitle = dashboardCategorySubtitle(cat),
                                count = count,
                                badgeCount = if (cat == ToolCategory.APPS_PACKAGES) state.updatesCount else 0,
                                reduceAnimations = reduceAnimations,
                                onClick = { onOpenCategory(cat) },
                                modifier = Modifier
                                    .weight(1f)
                                    .then(sharedMod)
                                    .testTag("category_tile_${cat.name.lowercase()}")
                            )
                        }
                        if (rowCats.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }

                // 5) Footer
                item(key = "dashboard_dev_footer") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Developed by Mohammed Aakif",
                            style = DsType.label,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "@princemdaakif",
                            style = DsType.label.copy(fontWeight = DesignTokens.WeightStrong),
                            color = DesignTokens.accent(),
                            modifier = Modifier
                                .clip(DesignTokens.ChipShape)
                                .clickable { openInstagramDeveloper(context) }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("dashboard_developer_handle")
                        )
                    }
                }
            }
        }
    }

    if (showEditQuickAccess) {
        EditFavoritesDialog(
            allCandidates = allCandidates,
            currentIds = activeQuickTiles.map { it.id },
            onSave = { newIds ->
                viewModel.setQuickAccessIds(newIds)
                showEditQuickAccess = false
            },
            onReset = {
                viewModel.setQuickAccessIds(UserSettings.DEFAULT_QUICK_ACCESS_IDS)
                showEditQuickAccess = false
            },
            onDismiss = { showEditQuickAccess = false }
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun sharedBoundsModifier(
    key: String,
    reduceAnimations: Boolean,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?
): Modifier {
    if (reduceAnimations || sharedTransitionScope == null || animatedVisibilityScope == null) {
        return Modifier
    }
    return with(sharedTransitionScope) {
        Modifier.sharedBounds(
            sharedContentState = rememberSharedContentState(key = key),
            animatedVisibilityScope = animatedVisibilityScope
        )
    }
}

@Composable
private fun MyPhoneBentoCard(
    batteryPct: Int,
    batteryState: String,
    ramPct: Int,
    storagePct: Int,
    tempC: Float,
    currentHz: Int,
    maxHz: Int,
    updatesCount: Int,
    reduceAnimations: Boolean,
    onOpenDeviceInfo: () -> Unit,
    onOpenApps: () -> Unit
) {
    val (interactionSource, scale) = rememberSpringPressInteraction(
        reduceAnimations = reduceAnimations,
        pressedScale = 0.985f
    )
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val ringColor = MaterialTheme.colorScheme.primary
    val secondaryGlow = MaterialTheme.colorScheme.tertiary
    val animatedProgress by animateFloatAsState(
        targetValue = (batteryPct / 100f).coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "battery_ring_progress"
    )
    val sweepFraction = if (reduceAnimations) (batteryPct / 100f).coerceIn(0f, 1f) else animatedProgress

    val hzText = remember(currentHz, maxHz) {
        if (currentHz <= 0) "—" else "${currentHz}/${maxHz}Hz"
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(DesignTokens.BoxShape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                role = Role.Button,
                onClick = onOpenDeviceInfo
            )
            .testTag("hero_device_status_card"),
        shape = DesignTokens.BoxShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawWithCache {
                    val primaryGlowBrush = Brush.radialGradient(
                        colors = listOf(
                            ringColor.copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.16f, size.height * 0.48f),
                        radius = size.width * 0.55f
                    )
                    val tertiaryGlowBrush = Brush.radialGradient(
                        colors = listOf(
                            secondaryGlow.copy(alpha = 0.10f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.92f, size.height * 0.15f),
                        radius = size.width * 0.42f
                    )
                    onDrawBehind {
                        drawCircle(
                            brush = primaryGlowBrush,
                            radius = size.width * 0.55f,
                            center = Offset(size.width * 0.16f, size.height * 0.48f)
                        )
                        drawCircle(
                            brush = tertiaryGlowBrush,
                            radius = size.width * 0.42f,
                            center = Offset(size.width * 0.92f, size.height * 0.15f)
                        )
                    }
                }
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Devices,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "My phone",
                        style = DsType.sectionTitle,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (updatesCount > 0) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(onClick = onOpenApps)
                                .testTag("dashboard_updates_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SystemUpdate,
                                    contentDescription = "Updates available",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "$updatesCount updates",
                                    style = DsType.labelSmall.copy(fontWeight = DesignTokens.WeightStrong),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.7f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Details",
                                style = DsType.labelSmall.copy(fontWeight = DesignTokens.WeightStrong),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Open Device Information",
                                modifier = Modifier.size(13.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier.size(92.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeWidth = 8.5.dp.toPx()
                            drawArc(
                                color = trackColor,
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = ringColor,
                                startAngle = -90f,
                                sweepAngle = 360f * sweepFraction,
                                useCenter = false,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (batteryPct > 0) "$batteryPct%" else "—",
                                style = DsType.mono.copy(fontSize = DsType.screenTitle.fontSize),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "BATTERY",
                                style = DsType.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Text(
                            text = batteryState,
                            style = DsType.labelSmall.copy(fontWeight = DesignTokens.WeightStrong),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TelemetryBentoCell(
                            label = "RAM",
                            value = if (ramPct > 0) "$ramPct%" else "—",
                            progress = if (ramPct > 0) ramPct / 100f else null,
                            modifier = Modifier.weight(1f)
                        )
                        TelemetryBentoCell(
                            label = "Storage",
                            value = if (storagePct > 0) "$storagePct%" else "—",
                            progress = if (storagePct > 0) storagePct / 100f else null,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TelemetryBentoCell(
                            label = "Temp",
                            value = if (tempC > 0f) {
                                val tempF = tempC * 9f / 5f + 32f
                                "${"%.1f".format(tempC)}°C · ${"%.0f".format(tempF)}°F"
                            } else "—",
                            progress = null,
                            modifier = Modifier.weight(1f)
                        )
                        TelemetryBentoCell(
                            label = "Display",
                            value = hzText,
                            progress = null,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryBentoCell(
    label: String,
    value: String,
    progress: Float?,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = null
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = label,
                style = DsType.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = DsType.mono.copy(fontSize = DsType.titleSmall.fontSize),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (progress != null) {
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(CircleShape),
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BentoFavoriteTile(
    icon: ImageVector,
    label: String,
    badgeCount: Int,
    toneIndex: Int,
    reduceAnimations: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (interactionSource, scale) = rememberSpringPressInteraction(
        reduceAnimations = reduceAnimations,
        pressedScale = 0.94f
    )
    val iconContainer = when (toneIndex % 3) {
        0 -> MaterialTheme.colorScheme.primaryContainer
        1 -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.tertiaryContainer
    }
    val iconTint = when (toneIndex % 3) {
        0 -> MaterialTheme.colorScheme.onPrimaryContainer
        1 -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onTertiaryContainer
    }

    Surface(
        modifier = modifier
            .scale(scale)
            .clip(DesignTokens.BoxShape)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick
            ),
        shape = DesignTokens.BoxShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(contentAlignment = Alignment.TopEnd) {
                TonalIconTile(
                    idleIcon = icon,
                    contentDescription = label,
                    tileSize = 48.dp,
                    iconSize = DesignTokens.StandardIconSize,
                    containerColor = iconContainer,
                    iconTint = iconTint
                )
                if (badgeCount > 0) {
                    DsUpdateBadge(
                        count = badgeCount,
                        modifier = Modifier.testTag("quick_action_apps_badge")
                    )
                }
            }
            Text(
                text = label,
                style = DsType.label.copy(fontWeight = DesignTokens.WeightStrong),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun GridCategoryBox(
    category: ToolCategory,
    title: String,
    subtitleTag: String? = null,
    subtitle: String,
    count: Int,
    badgeCount: Int = 0,
    reduceAnimations: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (interactionSource, scale) = rememberSpringPressInteraction(
        reduceAnimations = reduceAnimations,
        pressedScale = 0.96f
    )
    val scheme = categoryTonalScheme(category)
    val symbolPair = remember(category) { AppSymbols.categoryPair(category) }

    Surface(
        modifier = modifier
            .scale(scale)
            .clip(DesignTokens.BoxShape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                role = Role.Button,
                onClick = onClick
            ),
        shape = DesignTokens.BoxShape,
        color = scheme.cardContainer,
        border = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 160.dp)
                .padding(DesignTokens.Spacing),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                TonalIconTile(
                    idleIcon = symbolPair.idle,
                    selectedIcon = symbolPair.selected,
                    tileSize = DesignTokens.IconTileContainerSize,
                    iconSize = DesignTokens.LargeIconSize,
                    containerColor = scheme.tileContainer,
                    iconTint = scheme.iconTint
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DesignTokens.SpaceXs)
                ) {
                    if (badgeCount > 0) {
                        DsUpdateBadge(
                            count = badgeCount,
                            modifier = Modifier.testTag("dashboard_apps_category_badge")
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.78f)
                    ) {
                        Text(
                            text = "$count",
                            style = DsType.labelSmall.copy(fontWeight = DesignTokens.WeightStrong),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(DesignTokens.SpaceMd))
            Column(verticalArrangement = Arrangement.spacedBy(DesignTokens.SpaceXs)) {
                Text(
                    text = title,
                    style = DsType.sectionTitle,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitleTag.isNullOrBlank()) {
                    Text(
                        text = subtitleTag,
                        style = DsType.label.copy(fontWeight = DesignTokens.WeightStrong),
                        color = scheme.iconTint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = subtitle,
                    style = DsType.label,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun EditFavoritesDialog(
    allCandidates: List<QuickAccessCandidate>,
    currentIds: List<String>,
    onSave: (List<String>) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val selected = remember { mutableStateListOf<String>().apply { addAll(currentIds) } }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Edit quick actions (${selected.size}/6)", style = DsType.sectionTitle)
                Text(
                    text = "Choose up to 6 tiles for your home grid",
                    style = DsType.label,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(DsSpace.xs)
            ) {
                items(allCandidates, key = { it.id }) { item ->
                    val isChecked = item.id in selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(DsRadius.shapeSm)
                            .clickable {
                                if (isChecked) {
                                    if (selected.size > 1) selected.remove(item.id)
                                } else if (selected.size < 6) {
                                    selected.add(item.id)
                                }
                            }
                            .padding(horizontal = DsSpace.sm, vertical = DsSpace.xs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isChecked,
                            onCheckedChange = { want ->
                                if (want && !isChecked && selected.size < 6) {
                                    selected.add(item.id)
                                } else if (!want && isChecked && selected.size > 1) {
                                    selected.remove(item.id)
                                }
                            }
                        )
                        Spacer(Modifier.width(DsSpace.sm))
                        Icon(
                            imageVector = item.icon,
                            contentDescription = null,
                            tint = DesignTokens.accent(),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(DsSpace.sm))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.label, style = DsType.body.copy(fontWeight = DesignTokens.WeightStrong), maxLines = 1)
                            Text(
                                item.subtitle,
                                style = DsType.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(selected.toList()) }) {
                Text("Save")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                TextButton(onClick = onReset) { Text("Reset") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}

fun dashboardCategoryIcon(category: ToolCategory): ImageVector = when (category) {
    ToolCategory.TRANSFER_SHARE -> Icons.Rounded.SwapHoriz
    ToolCategory.APPS_PACKAGES -> Icons.Rounded.Apps
    ToolCategory.NETWORK_PRIVACY -> Icons.Rounded.Shield
    ToolCategory.DEVICE_HEALTH -> Icons.Rounded.Devices
    ToolCategory.BATTERY_POWER -> Icons.Rounded.BatteryChargingFull
    ToolCategory.STORAGE_CLEANER -> Icons.Rounded.CleaningServices
    ToolCategory.MEDIA_DOWNLOADER -> Icons.Rounded.Download
    ToolCategory.AUTOMATION_GAMING -> Icons.Rounded.AutoAwesome
    ToolCategory.PRO_SHIZUKU -> Icons.Rounded.Security
    ToolCategory.CUSTOMIZE -> Icons.Rounded.Palette
    ToolCategory.UTILITIES -> Icons.Rounded.Build
}

fun dashboardCategorySubtitle(category: ToolCategory): String = when (category) {
    ToolCategory.TRANSFER_SHARE -> "Quick Share, Phone Clone & PC Link"
    ToolCategory.APPS_PACKAGES -> "App catalog, Debloater, Freezer & APK"
    ToolCategory.NETWORK_PRIVACY -> "Firewall, Local VPN, DNS & Wi-Fi"
    ToolCategory.DEVICE_HEALTH -> "Health check, specs & hardware tests"
    ToolCategory.BATTERY_POWER -> "Charger wattage, battery & thermal log"
    ToolCategory.STORAGE_CLEANER -> "Junk cleaner, duplicates & file manager"
    ToolCategory.MEDIA_DOWNLOADER -> "Downloader, trimmer, audio & camera"
    ToolCategory.AUTOMATION_GAMING -> "Smart automation rules & FPS overlay"
    ToolCategory.PRO_SHIZUKU -> "Shizuku system & background power tools"
    ToolCategory.CUSTOMIZE -> "Widgets, themes, screen & shortcuts"
    ToolCategory.UTILITIES -> "Price Tracker, QR, OCR, clipboard & calc"
}

fun dashboardWhatYouCanDoHere(category: ToolCategory): String = when (category) {
    ToolCategory.TRANSFER_SHARE -> "Send files wirelessly at full Wi-Fi speed, clone a whole phone, or browse storage from your PC."
    ToolCategory.APPS_PACKAGES -> "Update apps, inspect packages, freeze background apps, or safely debloat unwanted preloads."
    ToolCategory.NETWORK_PRIVACY -> "Block background data with App Firewall or Local VPN, switch Private DNS, and analyze Wi-Fi."
    ToolCategory.DEVICE_HEALTH -> "Run hardware diagnostics, check device health, compare specs, and test displays or sensors."
    ToolCategory.BATTERY_POWER -> "Measure real charger wattage, monitor battery health, and track thermal temperatures over time."
    ToolCategory.STORAGE_CLEANER -> "Clean junk and leftovers, deduplicate files, manage archives, and shred sensitive items."
    ToolCategory.MEDIA_DOWNLOADER -> "Save videos and audio, trim GIFs, remove photo backgrounds, compress media, and check cameras."
    ToolCategory.AUTOMATION_GAMING -> "Build 3-step WHEN-IF-THEN phone rules and monitor live FPS, CPU, and RAM while gaming."
    ToolCategory.PRO_SHIZUKU -> "Unlock ADB-level controls when opened, with Pro badges, undo snapshots, and safety guards."
    ToolCategory.CUSTOMIZE -> "Add home screen widgets, pick themes or AMOLED dark mode, switch Simple Mode, and tweak display."
    ToolCategory.UTILITIES -> "Scan QR codes and text offline, manage clipboard snippets, take quick notes, and convert units."
}

fun shortCategoryLabel(category: ToolCategory): String = when (category) {
    ToolCategory.TRANSFER_SHARE -> "Transfer"
    ToolCategory.APPS_PACKAGES -> "App Store"
    ToolCategory.NETWORK_PRIVACY -> "Network"
    ToolCategory.DEVICE_HEALTH -> "Device"
    ToolCategory.BATTERY_POWER -> "Battery"
    ToolCategory.STORAGE_CLEANER -> "Storage"
    ToolCategory.MEDIA_DOWNLOADER -> "Media"
    ToolCategory.AUTOMATION_GAMING -> "Automation"
    ToolCategory.PRO_SHIZUKU -> "Pro"
    ToolCategory.CUSTOMIZE -> "Customize"
    ToolCategory.UTILITIES -> "Utilities"
}

private fun openInstagramDeveloper(context: Context) {
    val appIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://instagram.com/_u/princemdaakif")).apply {
        setPackage("com.instagram.android")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val launched = runCatching { context.startActivity(appIntent); true }.getOrDefault(false)
    if (!launched) {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://instagram.com/princemdaakif"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}

@Composable
private fun PriceTrackerDashboardCard(
    summary: PriceTrackerDashboardSummary,
    reduceAnimations: Boolean,
    onOpenPriceTracker: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (interactionSource, scale) = rememberSpringPressInteraction(
        reduceAnimations = reduceAnimations,
        pressedScale = 0.985f
    )
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(DesignTokens.BoxShape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                role = Role.Button,
                onClick = onOpenPriceTracker
            ),
        shape = DesignTokens.BoxShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ShoppingBag,
                        contentDescription = "Price Tracker",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Price Tracker",
                            style = DsType.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (summary.targetReachedCount > 0) {
                            Surface(
                                shape = CircleShape,
                                color = DsColors.Success.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "${summary.targetReachedCount} TARGET HIT",
                                    style = DsType.monoLabel,
                                    color = DsColors.Success,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        } else if (summary.droppedCount > 0) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.tertiaryContainer
                            ) {
                                Text(
                                    text = "${summary.droppedCount} DROP${if (summary.droppedCount > 1) "S" else ""}",
                                    style = DsType.monoLabel,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "Amazon IN · Flipkart · Myntra · Croma · Reliance · Tata CLiQ",
                        style = DsType.bodySecondary,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FilledTonalButton(
                    onClick = onOpenPriceTracker,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("dashboard_price_tracker_open_btn")
                ) {
                    Text(if (summary.trackedCount > 0) "View" else "Open", style = DsType.label.copy(fontWeight = DesignTokens.WeightStrong))
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PriceTrackerMiniStat(
                    label = "TRACKED",
                    value = summary.trackedCount.toString(),
                    modifier = Modifier.weight(1f)
                )
                PriceTrackerMiniStat(
                    label = "WATCHLIST",
                    value = summary.watchlistCount.toString(),
                    modifier = Modifier.weight(1f)
                )
                PriceTrackerMiniStat(
                    label = "DROPS",
                    value = summary.droppedCount.toString(),
                    valueColor = if (summary.droppedCount > 0) DsColors.Success else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }

            if (!summary.topDropTitle.isNullOrBlank() && summary.topDropPct > 0) {
                Text(
                    text = "Top drop: ${summary.topDropTitle} (-${summary.topDropPct}% · ${summary.topDropPriceLabel.orEmpty()})",
                    style = DsType.bodySecondary,
                    color = DsColors.Success,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PriceTrackerMiniStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = label,
            style = DsType.monoLabel,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Text(
            text = value,
            style = DsType.mono,
            color = valueColor,
            maxLines = 1
        )
    }
}

@Composable
private fun WallpapersDashboardCard(
    summary: WallpapersDashboardSummary,
    reduceAnimations: Boolean,
    onOpenWallpapers: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (interactionSource, scale) = rememberSpringPressInteraction(
        reduceAnimations = reduceAnimations,
        pressedScale = 0.985f
    )
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(DesignTokens.BoxShape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                role = Role.Button,
                onClick = onOpenWallpapers
            ),
        shape = DesignTokens.BoxShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Wallpaper,
                        contentDescription = "Wallpaper Studio",
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Wallpaper Studio",
                            style = DsType.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = if (summary.dailyNewCount > 0) "${summary.dailyNewCount} DAILY" else "4K · AMOLED",
                                style = DsType.monoLabel,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = "Nature · AMOLED · Cars · Anime · Space · Multi-Source Live",
                        style = DsType.bodySecondary,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FilledTonalButton(
                    onClick = onOpenWallpapers,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("dashboard_wallpapers_open_btn")
                ) {
                    Text(
                        if (summary.cachedCount > 0) "Explore" else "Open",
                        style = DsType.label.copy(fontWeight = DesignTokens.WeightStrong)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PriceTrackerMiniStat(
                    label = "CACHED",
                    value = summary.cachedCount.toString(),
                    modifier = Modifier.weight(1f)
                )
                PriceTrackerMiniStat(
                    label = "FAVORITES",
                    value = summary.favoritesCount.toString(),
                    modifier = Modifier.weight(1f)
                )
                PriceTrackerMiniStat(
                    label = "SAVED",
                    value = summary.downloadedCount.toString(),
                    valueColor = if (summary.downloadedCount > 0) DsColors.Success else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }

            if (!summary.spotlightTitle.isNullOrBlank()) {
                Text(
                    text = "Spotlight: ${summary.spotlightTitle}",
                    style = DsType.bodySecondary,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}


