package com.example.feature.store

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GetApp
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.R
import com.example.core.ui.CleanEmptyState
import com.example.core.ui.DesignTokens
import com.example.core.ui.DsErrorState
import com.example.core.ui.SubtleShimmerBox
import com.example.core.ui.SubtleStatusChip
import com.example.feature.home.formatBytes
import com.example.feature.shizuku.ShizukuManager
import com.example.feature.shizuku.ShizukuStatus
import kotlinx.coroutines.flow.Flow

internal object PlayStoreColors {
    val Background = Color(0xFF131314)
    val Surface = Color(0xFF1E1F22)
    val SurfaceHigh = Color(0xFF282A2E)
    val PrimaryBlue = Color(0xFFA8C7FA)
    val OnPrimaryBlue = Color(0xFF062E6F)
    val BlueContainer = Color(0xFF0842A0)
    val OnBlueContainer = Color(0xFFD3E3FD)
    val TextPrimary = Color(0xFFE3E3E3)
    val TextSecondary = Color(0xFFC4C7C5)
    val Divider = Color(0xFF282A2E)
    val Track = Color(0xFF33353A)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StoreScreen(
    viewModel: StoreViewModel,
    focusUpdates: Boolean = false,
    onBack: () -> Unit = {},
    onOpenAppDetail: (String) -> Unit = {},
    onOpenUpdateLog: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val listState = rememberLazyListState()

    var hasNotifPerm by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        )
    }
    var isNotifBlocked by remember { mutableStateOf(isNotificationsBlockedOrMuted(context)) }
    var showNotifRationale by remember { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var topMenuExpanded by remember { mutableStateOf(false) }
    var selectedOnlineDetail by remember { mutableStateOf<OnlineSearchAppResult?>(null) }
    var gmsStripDismissed by rememberSaveable { mutableStateOf(false) }
    var gmsStripExpanded by rememberSaveable { mutableStateOf(false) }

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted
        isNotifBlocked = isNotificationsBlockedOrMuted(context)
    }

    val settingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        hasNotifPerm = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        isNotifBlocked = isNotificationsBlockedOrMuted(context)
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.onScreenResumed()
        hasNotifPerm = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        isNotifBlocked = isNotificationsBlockedOrMuted(context)
    }

    LaunchedEffect(Unit) {
        viewModel.ensureNotificationChannel()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPerm) {
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        viewModel.pendingActivityIntents.collect { intent ->
            runCatching { context.startActivity(intent) }
        }
    }

    LaunchedEffect(focusUpdates, state.totalUpdatesCount) {
        if (focusUpdates && state.totalUpdatesCount > 0) {
            listState.animateScrollToItem(1)
        }
    }

    val installPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.onReturnedFromInstallPermissionSettings()
    }

    val isOnlineQueryActive = state.searchQuery.trim().length >= 2
    val showEditorialShowcases = !isOnlineQueryActive &&
        state.selectedFilter == "All" &&
        state.searchQuery.isBlank()

    val showMicroGSection = state.selectedFilter != "My apps" &&
        state.microGApps.isNotEmpty()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = PlayStoreColors.Background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            PlayStoreTopChrome(
                query = state.searchQuery,
                onQueryChange = viewModel::onQueryChange,
                isSyncing = state.isSyncing,
                filters = state.filters,
                selectedFilter = state.selectedFilter,
                totalUpdatesCount = state.totalUpdatesCount,
                topMenuExpanded = topMenuExpanded,
                onTopMenuExpandedChange = { topMenuExpanded = it },
                onBack = onBack,
                onCheckNow = { viewModel.checkNow() },
                onOpenUpdateLog = onOpenUpdateLog,
                onSelectFilter = viewModel::selectFilter
            )
        }
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .background(PlayStoreColors.Background)
                .padding(innerPadding)
                .testTag("apps_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // 1. Clean Play Store "Manage apps & device" Updates Overview Header + Sort Bar
            item(key = "apps_check_status") {
                val checkedSubtitle = if (state.isSyncing) {
                    "Checking for updates..."
                } else {
                    "Checked ${formatLastChecked(state.lastUpdateCheckMs)} • ${state.allCatalogItems.size} apps"
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .testTag("apps_check_status_bar"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (state.totalUpdatesCount > 0) {
                                        "Updates available (${state.totalUpdatesCount})"
                                    } else {
                                        "No updates available"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PlayStoreColors.TextPrimary
                                )
                                if (state.totalUpdatesCount > 0) {
                                    Surface(
                                        shape = CircleShape,
                                        color = PlayStoreColors.BlueContainer,
                                        modifier = Modifier.testTag("apps_updates_badge")
                                    ) {
                                        Text(
                                            text = state.totalUpdatesCount.toString(),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = PlayStoreColors.OnBlueContainer,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = checkedSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = PlayStoreColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(Modifier.width(12.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (!isOnlineQueryActive && state.totalUpdatesCount > 0) {
                                Button(
                                    onClick = viewModel::updateAll,
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = PlayStoreColors.PrimaryBlue,
                                        contentColor = PlayStoreColors.OnPrimaryBlue
                                    ),
                                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .height(36.dp)
                                        .testTag("apps_update_all_btn")
                                ) {
                                    Text(
                                        text = "Update all",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            Box {
                                Surface(
                                    onClick = { sortMenuExpanded = true },
                                    shape = CircleShape,
                                    color = PlayStoreColors.Surface,
                                    modifier = Modifier.testTag("apps_sort_btn")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.Sort,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp),
                                            tint = PlayStoreColors.PrimaryBlue
                                        )
                                        Text(
                                            text = state.sortOption.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = PlayStoreColors.TextPrimary
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = sortMenuExpanded,
                                    onDismissRequest = { sortMenuExpanded = false }
                                ) {
                                    StoreSortOption.entries.forEach { option ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = if (option == state.sortOption) "✓ ${option.label}" else option.label
                                                )
                                            },
                                            onClick = {
                                                sortMenuExpanded = false
                                                viewModel.selectSortOption(option)
                                            },
                                            modifier = Modifier.testTag("apps_sort_option_${option.name.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Compact Single-Row Material 3 List Tile for "Skip install scan (Pro)"
            if (ShizukuManager.isShizukuInstalled(context) || state.skipInstallScanPro) {
                item(key = "pro_skip_scan_card") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(PlayStoreColors.Surface)
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("store_pro_skip_scan_card"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = "Skip install scan (Pro)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = PlayStoreColors.TextPrimary
                            )
                            Text(
                                text = "Temporarily bypasses Play Protect verification via Shizuku",
                                style = MaterialTheme.typography.labelSmall,
                                color = PlayStoreColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Switch(
                            checked = state.skipInstallScanPro,
                            onCheckedChange = { enable ->
                                if (enable && ShizukuManager.refreshStatus(context) != ShizukuStatus.READY) {
                                    ShizukuManager.requestPermission()
                                }
                                viewModel.setSkipInstallScanPro(enable)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = PlayStoreColors.OnPrimaryBlue,
                                checkedTrackColor = PlayStoreColors.PrimaryBlue,
                                uncheckedThumbColor = PlayStoreColors.TextSecondary,
                                uncheckedTrackColor = PlayStoreColors.SurfaceHigh
                            ),
                            modifier = Modifier.testTag("store_skip_scan_pro_switch")
                        )
                    }
                }
            }

            // 3. Slim Notification Opt-In Strip
            if (isNotifBlocked) {
                item(key = "apps_checks_warning") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = PlayStoreColors.Surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("apps_warning_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = PlayStoreColors.PrimaryBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "Turn on update notifications",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = PlayStoreColors.TextPrimary
                                )
                                Text(
                                    text = "Get alerted when new releases are available",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PlayStoreColors.TextSecondary
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            TextButton(
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPerm) {
                                        notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                        }
                                        runCatching { settingsLauncher.launch(intent) }
                                    }
                                },
                                modifier = Modifier.testTag("apps_warning_fix_btn")
                            ) {
                                Text("Enable", color = PlayStoreColors.PrimaryBlue)
                            }
                        }
                    }
                }
            }

            // Status / offline message
            state.snackbarMessage?.let { msg ->
                item(key = "apps_banner") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = PlayStoreColors.Surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = PlayStoreColors.TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = viewModel::dismissSnackbar) {
                                Text("Dismiss", color = PlayStoreColors.PrimaryBlue)
                            }
                        }
                    }
                }
            }

            // Active 2-Step MicroG -> YouTube Installation Strip
            state.twoStepFlow?.let { flow ->
                val activeDownloadId = if (flow.step == 1) flow.microGApp.id else flow.targetYouTubeApp.entity.id
                item(key = "two_step_banner") {
                    TwoStepInstallStrip(
                        flow = flow,
                        downloadFlow = remember(activeDownloadId) { viewModel.observeDownload(activeDownloadId) },
                        onContinueStep2 = viewModel::continueToStep2Manually,
                        onCancel = viewModel::cancelTwoStepFlow
                    )
                }
            }

            // ONLINE SEARCH RESULTS SECTION
            if (isOnlineQueryActive) {
                item(key = "online_search_header") {
                    Column(
                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PlayStoreSectionTitle("Online results (GitHub & F-Droid)")
                            if (state.onlineSearch.fromCache) {
                                SubtleStatusChip("Cached")
                            }
                        }
                        Text(
                            text = "Public open-source releases • Verified via HTTPS",
                            style = MaterialTheme.typography.labelSmall,
                            color = PlayStoreColors.TextSecondary
                        )
                    }
                }

                if (state.onlineSearch.gitHubRateLimited) {
                    item(key = "online_rate_limit") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = PlayStoreColors.Surface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "GitHub API rate limit reached. Showing cached & F-Droid results.",
                                style = MaterialTheme.typography.bodySmall,
                                color = PlayStoreColors.TextSecondary,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                when {
                    state.onlineSearch.isSearching -> {
                        items(3, key = { "online_shimmer_$it" }) {
                            SubtleShimmerBox(Modifier.fillMaxWidth().height(72.dp))
                        }
                    }
                    state.onlineSearch.errorMessage != null -> {
                        item(key = "online_error") {
                            DsErrorState(
                                message = state.onlineSearch.errorMessage!!,
                                onRetry = viewModel::retryOnlineSearch
                            )
                        }
                    }
                    state.onlineSearch.results.isEmpty() -> {
                        item(key = "online_empty") {
                            CleanEmptyState(
                                icon = Icons.Rounded.Search,
                                title = "No APK releases found",
                                subtitle = "No matching GitHub APK release or F-Droid package for \"${state.searchQuery.trim()}\"."
                            )
                        }
                    }
                    else -> {
                        items(state.onlineSearch.results, key = { "online_${it.id}" }) { app ->
                            OnlineSearchAppRow(
                                app = app,
                                isSaved = app.id in state.savedAppIds,
                                downloadFlow = remember(app.id) { viewModel.observeDownload(app.id) },
                                onOpenDetails = { selectedOnlineDetail = app },
                                onInstall = { viewModel.installOnlineApp(app) },
                                onPause = { viewModel.pauseDownload(app.id) },
                                onResume = { viewModel.installOnlineApp(app) },
                                onCancel = { viewModel.cancelDownload(app.id) },
                                onRetry = { viewModel.retryInstall(app.id) },
                                onUninstallAndRetry = { viewModel.uninstallAndRetryInstall(app.id) },
                                onOpenInstallHelp = { viewModel.openInstallHelp(app.id) },
                                onOpenUnknownSources = {
                                    runCatching { installPermLauncher.launch(viewModel.createInstallPermissionIntent()) }
                                },
                                onOpenConfirmPrompt = { viewModel.relaunchConfirmationPrompt(app.id) },
                                onToggleSave = { viewModel.toggleSaveOnlineApp(app) }
                            )
                        }
                    }
                }
            }

            // 4. Play Store Editorial Featured Carousel
            if (showEditorialShowcases && state.featuredApps.isNotEmpty()) {
                item(key = "featured_header") {
                    Column(
                        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        PlayStoreSectionTitle("Featured for you")
                        Text(
                            text = "Verified open-source & patched builds",
                            style = MaterialTheme.typography.labelSmall,
                            color = PlayStoreColors.TextSecondary
                        )
                    }
                }
                item(key = "featured_carousel") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                        modifier = Modifier.testTag("apps_featured_carousel")
                    ) {
                        items(state.featuredApps, key = { "feat_${it.entity.id}" }) { app ->
                            FeaturedAppCard(
                                item = app,
                                downloadFlow = remember(app.entity.id) { viewModel.observeDownload(app.entity.id) },
                                onOpenDetail = { onOpenAppDetail(app.entity.id) },
                                onPrimaryAction = { viewModel.onPrimaryAction(app) }
                            )
                        }
                    }
                }
            }

            // 5. Fresh Releases Carousel
            if (showEditorialShowcases && state.recentlyUpdatedApps.isNotEmpty()) {
                item(key = "recent_updates_header") {
                    Box(Modifier.padding(top = 8.dp, bottom = 2.dp)) {
                        PlayStoreSectionTitle("Recently updated")
                    }
                }
                item(key = "recent_updates_row") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                        modifier = Modifier.testTag("apps_recent_carousel")
                    ) {
                        items(state.recentlyUpdatedApps, key = { "rec_${it.entity.id}" }) { app ->
                            RecentReleaseCard(
                                item = app,
                                onOpenDetail = { onOpenAppDetail(app.entity.id) }
                            )
                        }
                    }
                }
            }

            // 6. MY APPS
            if ((state.selectedFilter == "My apps" || (state.selectedFilter == "All" && !isOnlineQueryActive)) &&
                state.savedApps.isNotEmpty()
            ) {
                item(key = "header_my_apps") {
                    Box(Modifier.padding(top = 10.dp, bottom = 2.dp)) {
                        PlayStoreSectionTitle("My apps")
                    }
                }
                items(state.savedApps, key = { "saved_${it.entity.id}" }) { saved ->
                    SavedUserAppRow(
                        item = saved,
                        downloadFlow = remember(saved.entity.id) { viewModel.observeDownload(saved.entity.id) },
                        onPrimaryClick = { viewModel.installSavedApp(saved) },
                        onPause = { viewModel.pauseDownload(saved.entity.id) },
                        onResume = { viewModel.installSavedApp(saved) },
                        onCancel = { viewModel.cancelDownload(saved.entity.id) },
                        onRetry = { viewModel.retryInstall(saved.entity.id) },
                        onUninstallAndRetry = { viewModel.uninstallAndRetryInstall(saved.entity.id) },
                        onOpenInstallHelp = { viewModel.openInstallHelp(saved.entity.id) },
                        onOpenUnknownSources = {
                            runCatching { installPermLauncher.launch(viewModel.createInstallPermissionIntent()) }
                        },
                        onOpenConfirmPrompt = { viewModel.relaunchConfirmationPrompt(saved.entity.id) },
                        onRemove = { viewModel.removeSavedApp(saved.entity.id) }
                    )
                }
            } else if (state.selectedFilter == "My apps" && state.savedApps.isEmpty()) {
                item(key = "my_apps_empty") {
                    CleanEmptyState(
                        icon = Icons.Rounded.StarOutline,
                        title = "No saved apps yet",
                        subtitle = "Search GitHub or F-Droid above and tap the star on any app to track updates in My apps."
                    )
                }
            }

            if (state.isLoading) {
                items(5) { SubtleShimmerBox(Modifier.fillMaxWidth().height(72.dp)) }
            } else if (
                state.selectedFilter != "My apps" &&
                !isOnlineQueryActive &&
                state.microGApps.isEmpty() &&
                state.youtubeApps.isEmpty() &&
                state.essentialApps.isEmpty()
            ) {
                item(key = "apps_empty") {
                    CleanEmptyState(
                        icon = Icons.Rounded.GetApp,
                        title = "No apps found",
                        subtitle = "Try a different search term or switch back to For you."
                    )
                }
            } else if (state.selectedFilter != "My apps") {
                // 7. COMBINED MICROG SECTION
                val activeMicroG = state.combinedMicroG.activeItem
                if (showMicroGSection && activeMicroG != null) {
                    item(key = "header_microg") {
                        Box(Modifier.padding(top = 10.dp, bottom = 2.dp)) {
                            PlayStoreSectionTitle("MicroG companion")
                        }
                    }

                    // Slim, dismissible/collapsible tonal info strip for Google Play Services notice
                    val gmsMsg = state.combinedMicroG.gmsInfoMessage
                    if (gmsMsg != null && !gmsStripDismissed) {
                        item(key = "microg_gms_info") {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = PlayStoreColors.Surface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { gmsStripExpanded = !gmsStripExpanded }
                                    .testTag("apps_gms_info_banner")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Info,
                                        contentDescription = null,
                                        tint = PlayStoreColors.PrimaryBlue,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = if (gmsStripExpanded) {
                                            gmsMsg
                                        } else {
                                            "Play Services active • Using isolated MicroG for patched apps"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PlayStoreColors.TextSecondary,
                                        maxLines = if (gmsStripExpanded) 4 else 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = if (gmsStripExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = if (gmsStripExpanded) "Collapse notice" else "Expand notice",
                                        tint = PlayStoreColors.TextSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    IconButton(
                                        onClick = { gmsStripDismissed = true },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Dismiss notice",
                                            tint = PlayStoreColors.TextSecondary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(key = "card_microg_combined") {
                        CombinedMicroGCard(
                            combined = state.combinedMicroG,
                            active = activeMicroG,
                            downloadFlow = remember(activeMicroG.entity.id) { viewModel.observeDownload(activeMicroG.entity.id) },
                            onSelectMode = { mode, id -> viewModel.setMicroGSelection(mode, id) },
                            onOpenDetail = { onOpenAppDetail(activeMicroG.entity.id) },
                            onPrimaryClick = { viewModel.onPrimaryAction(activeMicroG) },
                            onPause = { viewModel.pauseDownload(activeMicroG.entity.id) },
                            onResume = { viewModel.installOrUpdate(activeMicroG) },
                            onCancel = { viewModel.cancelDownload(activeMicroG.entity.id) },
                            onRetry = { viewModel.retryInstall(activeMicroG.entity.id) },
                            onUninstallAndRetry = { viewModel.uninstallAndRetryInstall(activeMicroG.entity.id) },
                            onOpenInstallHelp = { viewModel.openInstallHelp(activeMicroG.entity.id) },
                            onOpenUnknownSources = {
                                runCatching { installPermLauncher.launch(viewModel.createInstallPermissionIntent()) }
                            },
                            onOpenConfirmPrompt = { viewModel.relaunchConfirmationPrompt(activeMicroG.entity.id) }
                        )
                    }

                    val standAlone = state.combinedMicroG.standAloneMicroGItem
                    if (!state.combinedMicroG.isGooglePlayServicesPresent && standAlone != null &&
                        state.microGApps.any { it.entity.id == standAlone.entity.id }
                    ) {
                        item(key = "card_microg_standalone") {
                            PlayStoreAppRow(
                                item = standAlone,
                                downloadFlow = remember(standAlone.entity.id) { viewModel.observeDownload(standAlone.entity.id) },
                                showBuildDate = false,
                                showDescriptionLine = true,
                                onOpenDetail = { onOpenAppDetail(standAlone.entity.id) },
                                onPrimaryClick = { viewModel.onPrimaryAction(standAlone) },
                                onPause = { viewModel.pauseDownload(standAlone.entity.id) },
                                onResume = { viewModel.installOrUpdate(standAlone) },
                                onCancel = { viewModel.cancelDownload(standAlone.entity.id) },
                                onRetry = { viewModel.retryInstall(standAlone.entity.id) },
                                onUninstallAndRetry = { viewModel.uninstallAndRetryInstall(standAlone.entity.id) },
                                onOpenInstallHelp = { viewModel.openInstallHelp(standAlone.entity.id) },
                                onOpenUnknownSources = {
                                    runCatching { installPermLauncher.launch(viewModel.createInstallPermissionIntent()) }
                                },
                                onOpenConfirmPrompt = { viewModel.relaunchConfirmationPrompt(standAlone.entity.id) },
                                onUninstall = { viewModel.uninstallApp(standAlone.entity.packageName) },
                                onReleaseNotes = { viewModel.showReleaseNotes(standAlone) },
                                onVersionRollback = { viewModel.openVersionRollback(standAlone) },
                                onToggleFavorite = { viewModel.toggleFavorite(standAlone) },
                                onIgnoreVersion = { viewModel.ignoreCurrentVersion(standAlone) },
                                onToggleMute = { viewModel.toggleMuteUpdates(standAlone) }
                            )
                        }
                    }
                }

                // 8. YOUTUBE GROUP (Clean Play Store list rows)
                if (state.youtubeApps.isNotEmpty()) {
                    item(key = "header_youtube") {
                        Column(
                            modifier = Modifier.padding(top = 12.dp, bottom = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            PlayStoreSectionTitle("YouTube")
                            Text(
                                text = "Tap any app for release notes, build history & ABI assets",
                                style = MaterialTheme.typography.labelSmall,
                                color = PlayStoreColors.TextSecondary
                            )
                        }
                    }

                    items(state.youtubeApps, key = { "yt_${it.entity.id}" }) { app ->
                        PlayStoreAppRow(
                            item = app,
                            downloadFlow = remember(app.entity.id) { viewModel.observeDownload(app.entity.id) },
                            showBuildDate = true,
                            showDescriptionLine = false,
                            onOpenDetail = { onOpenAppDetail(app.entity.id) },
                            onPrimaryClick = { viewModel.onPrimaryAction(app) },
                            onPause = { viewModel.pauseDownload(app.entity.id) },
                            onResume = { viewModel.installOrUpdate(app) },
                            onCancel = { viewModel.cancelDownload(app.entity.id) },
                            onRetry = { viewModel.retryInstall(app.entity.id) },
                            onUninstallAndRetry = { viewModel.uninstallAndRetryInstall(app.entity.id) },
                            onOpenInstallHelp = { viewModel.openInstallHelp(app.entity.id) },
                            onOpenUnknownSources = {
                                runCatching { installPermLauncher.launch(viewModel.createInstallPermissionIntent()) }
                            },
                            onOpenConfirmPrompt = { viewModel.relaunchConfirmationPrompt(app.entity.id) },
                            onUninstall = { viewModel.uninstallApp(app.entity.packageName) },
                            onReleaseNotes = { viewModel.showReleaseNotes(app) },
                            onVersionRollback = { viewModel.openVersionRollback(app) },
                            onToggleFavorite = { viewModel.toggleFavorite(app) },
                            onIgnoreVersion = { viewModel.ignoreCurrentVersion(app) },
                            onToggleMute = { viewModel.toggleMuteUpdates(app) }
                        )
                    }
                }

                // 9. ESSENTIALS GROUP (Clean Play Store list rows)
                if (state.essentialApps.isNotEmpty()) {
                    item(key = "header_essentials") {
                        Box(Modifier.padding(top = 12.dp, bottom = 2.dp)) {
                            PlayStoreSectionTitle("All apps & essentials")
                        }
                    }

                    items(state.essentialApps, key = { "ess_${it.entity.id}" }) { app ->
                        PlayStoreAppRow(
                            item = app,
                            downloadFlow = remember(app.entity.id) { viewModel.observeDownload(app.entity.id) },
                            showBuildDate = false,
                            showDescriptionLine = false,
                            onOpenDetail = { onOpenAppDetail(app.entity.id) },
                            onPrimaryClick = { viewModel.onPrimaryAction(app) },
                            onPause = { viewModel.pauseDownload(app.entity.id) },
                            onResume = { viewModel.installOrUpdate(app) },
                            onCancel = { viewModel.cancelDownload(app.entity.id) },
                            onRetry = { viewModel.retryInstall(app.entity.id) },
                            onUninstallAndRetry = { viewModel.uninstallAndRetryInstall(app.entity.id) },
                            onOpenInstallHelp = { viewModel.openInstallHelp(app.entity.id) },
                            onOpenUnknownSources = {
                                runCatching { installPermLauncher.launch(viewModel.createInstallPermissionIntent()) }
                            },
                            onOpenConfirmPrompt = { viewModel.relaunchConfirmationPrompt(app.entity.id) },
                            onUninstall = { viewModel.uninstallApp(app.entity.packageName) },
                            onReleaseNotes = { viewModel.showReleaseNotes(app) },
                            onVersionRollback = { viewModel.openVersionRollback(app) },
                            onToggleFavorite = { viewModel.toggleFavorite(app) },
                            onIgnoreVersion = { viewModel.ignoreCurrentVersion(app) },
                            onToggleMute = { viewModel.toggleMuteUpdates(app) }
                        )
                    }
                }
            }

            item(key = "apps_nav_spacer") {
                Spacer(
                    Modifier
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .height(16.dp)
                )
            }
        }
    }

    // Online App Detail Dialog
    selectedOnlineDetail?.let { onlineApp ->
        AlertDialog(
            onDismissRequest = { selectedOnlineDetail = null },
            title = { Text(onlineApp.name) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${onlineApp.source.label} · ${onlineApp.repoOrPkg}",
                        style = MaterialTheme.typography.labelMedium,
                        color = PlayStoreColors.PrimaryBlue
                    )
                    Text(
                        text = onlineApp.description,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    HorizontalDivider()
                    Text(
                        text = "Version: ${VersionComparator.normalize(onlineApp.latestVersion)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Package: ${onlineApp.packageName}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (onlineApp.apkSizeBytes > 0L) {
                        Text(
                            text = "Size: ${formatBytes(onlineApp.apkSizeBytes)}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val target = onlineApp
                    selectedOnlineDetail = null
                    viewModel.installOnlineApp(target)
                }) {
                    Text("Install")
                }
            },
            dismissButton = {
                Row {
                    val saved = onlineApp.id in state.savedAppIds
                    TextButton(onClick = { viewModel.toggleSaveOnlineApp(onlineApp) }) {
                        Text(if (saved) "Saved" else "Save")
                    }
                    TextButton(onClick = { selectedOnlineDetail = null }) {
                        Text("Close")
                    }
                }
            }
        )
    }

    // Release Notes Dialog
    state.releaseNotesApp?.let { app ->
        AlertDialog(
            onDismissRequest = { viewModel.showReleaseNotes(null) },
            title = { Text(app.entity.name) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = "${app.entity.githubRepo} · ${app.entity.latestVersion ?: "Latest"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = PlayStoreColors.PrimaryBlue
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = app.entity.releaseNotes?.ifBlank { null }
                            ?: "No release notes published for this tag.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.showReleaseNotes(null) }) { Text("Close") }
            },
            dismissButton = {
                app.entity.releaseHtmlUrl?.let { url ->
                    TextButton(onClick = { openUrl(context, url) }) { Text("GitHub") }
                }
            }
        )
    }

    // Friendly REQUEST_INSTALL_PACKAGES Rationale Dialog
    if (state.showInstallPermissionDialog) {
        AlertDialog(
            onDismissRequest = viewModel::dismissInstallPermissionDialog,
            title = { Text("Allow app installs") },
            text = {
                Text("A2Z DroidHub downloads APKs directly from GitHub releases and F-Droid, verifying SHA-256 checksums when published. Please allow installing unknown apps to continue.")
            },
            confirmButton = {
                TextButton(onClick = {
                    runCatching { installPermLauncher.launch(viewModel.createInstallPermissionIntent()) }
                }) { Text("Open settings") }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissInstallPermissionDialog) { Text("Cancel") }
            }
        )
    }

    // Version Rollback Dialog
    state.rollbackApp?.let { app ->
        AlertDialog(
            onDismissRequest = viewModel::dismissRollback,
            title = { Text("Version rollback — ${app.entity.name}") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (state.isLoadingRollback) {
                        Text("Loading GitHub releases…", style = MaterialTheme.typography.bodyMedium)
                    } else if (state.rollbackOptions.isEmpty()) {
                        Text("No older APK releases available.", style = MaterialTheme.typography.bodyMedium)
                    } else {
                        state.rollbackOptions.forEach { opt ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(opt.tag, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        listOfNotNull(opt.publishedAt, formatBytes(opt.sizeBytes)).joinToString(" · "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                FilledTonalButton(onClick = { viewModel.installRollbackOption(app, opt) }) {
                                    Text("Install")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::dismissRollback) { Text("Close") }
            }
        )
    }

    // Friendly Android 13+ POST_NOTIFICATIONS Rationale Dialog
    if (showNotifRationale && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        AlertDialog(
            onDismissRequest = { showNotifRationale = false },
            title = { Text("Allow update notifications") },
            text = {
                Text("DroidHub checks for app updates in the background and shows one clean summary notification only when a new version is available. You can mute individual apps or configure quiet hours anytime in Settings.")
            },
            confirmButton = {
                TextButton(onClick = {
                    showNotifRationale = false
                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }) { Text("Allow") }
            },
            dismissButton = {
                TextButton(onClick = { showNotifRationale = false }) { Text("Not now") }
            }
        )
    }

    // Optional "Ask before install" confirmation dialog
    state.confirmInstallApp?.let { app ->
        AlertDialog(
            onDismissRequest = viewModel::dismissConfirmInstallDialog,
            title = { Text("Install ${app.entity.name}?") },
            text = {
                Text(
                    "Download ${app.entity.latestVersion ?: "latest"} from ${app.entity.githubRepo} and verify SHA-256 checksum when available?"
                )
            },
            confirmButton = {
                Button(onClick = viewModel::confirmPendingCatalogInstall) {
                    Text(if (app.status == AppInstallStatus.UPDATE_AVAILABLE) "Update" else "Install")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissConfirmInstallDialog) { Text("Cancel") }
            }
        )
    }

    state.confirmOnlineInstall?.let { app ->
        AlertDialog(
            onDismissRequest = viewModel::dismissConfirmInstallDialog,
            title = { Text("Install ${app.name}?") },
            text = {
                Text(
                    "Download ${app.latestVersion} from ${app.source.label} (${app.repoOrPkg})? Install only apps you trust."
                )
            },
            confirmButton = {
                Button(onClick = viewModel::confirmPendingOnlineInstall) { Text("Install") }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissConfirmInstallDialog) { Text("Cancel") }
            }
        )
    }

    // Install Help Dialog
    state.installHelpAppId?.let { helpAppId ->
        val dl = state.downloads[helpAppId]
        AlertDialog(
            onDismissRequest = viewModel::dismissInstallHelp,
            title = { Text("Install help") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "If Android did not finish installing the app, check these common items:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "1. Allow 'Install unknown apps' for A2Z DroidHub in system settings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "2. Keep the system install prompt on screen until it completes. On some devices (MIUI/HyperOS/ColorOS), check if a Play Protect or security prompt appeared behind the screen.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "3. If a version with a different signing key is installed, uninstall the existing app first and retry.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "4. Make sure you have enough free storage space for APK extraction.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    dl?.statusDetails?.takeIf { it.isNotBlank() }?.let { raw ->
                        Text(
                            text = "System detail: $raw",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.dismissInstallHelp()
                    viewModel.retryInstall(helpAppId)
                }) {
                    Text("Retry install")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    viewModel.dismissInstallHelp()
                    runCatching { installPermLauncher.launch(viewModel.createInstallPermissionIntent()) }
                }) {
                    Text("Unknown apps settings")
                }
            }
        )
    }

    // Play Protect Blocked Sheet
    state.playProtectBlockedAppId?.let { ppAppId ->
        PlayProtectBlockedSheet(
            title = if (state.playProtectStillBlocked) "This phone still blocks the install" else "Play Protect blocked this install",
            subtitle = state.downloads[ppAppId]?.statusDetails,
            onRetry = { viewModel.retryInstall(ppAppId) },
            onDismiss = viewModel::dismissPlayProtectHelp
        )
    }

    // Post-Installation Morphe YouTube Recommended Settings Instructions
    if (state.showMorphePostInstallDialog) {
        MorphePostInstallDialog(
            isInstalled = true,
            onDismiss = viewModel::dismissMorphePostInstallDialog
        )
    }
}

@Composable
private fun PlayStoreSectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = PlayStoreColors.TextPrimary
    )
}

@Composable
private fun TwoStepInstallStrip(
    flow: TwoStepInstallFlow,
    downloadFlow: Flow<DownloadTaskState?>,
    onContinueStep2: () -> Unit,
    onCancel: () -> Unit
) {
    val dl by downloadFlow.collectAsStateWithLifecycle(initialValue = null)
    val animatedProgress by animateFloatAsState(
        targetValue = (dl?.progress ?: 0f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
        label = "twoStepProgress"
    )
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = PlayStoreColors.Surface,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("microg_two_step_card")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = flow.label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = PlayStoreColors.TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = CircleShape,
                    color = PlayStoreColors.BlueContainer
                ) {
                    Text(
                        text = "Step ${flow.step}/2",
                        style = MaterialTheme.typography.labelSmall,
                        color = PlayStoreColors.OnBlueContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = formatPlayStoreDownloadSubtitle(dl)
                    ?: (dl?.message ?: "Preparing required MicroG component..."),
                style = MaterialTheme.typography.bodySmall,
                color = PlayStoreColors.PrimaryBlue
            )
            if (dl != null && dl?.phase == DownloadPhase.DOWNLOADING) {
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    color = PlayStoreColors.PrimaryBlue,
                    trackColor = PlayStoreColors.Track,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (flow.step == 1) {
                    FilledTonalButton(
                        onClick = onContinueStep2,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = PlayStoreColors.BlueContainer,
                            contentColor = PlayStoreColors.OnBlueContainer
                        )
                    ) {
                        Text("Continue to Step 2")
                    }
                }
                TextButton(onClick = onCancel) {
                    Text("Cancel", color = PlayStoreColors.PrimaryBlue)
                }
            }
        }
    }
}

@Composable
private fun PlayStoreTopChrome(
    query: String,
    onQueryChange: (String) -> Unit,
    isSyncing: Boolean,
    filters: List<String>,
    selectedFilter: String,
    totalUpdatesCount: Int,
    topMenuExpanded: Boolean,
    onTopMenuExpandedChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    onCheckNow: () -> Unit,
    onOpenUpdateLog: () -> Unit,
    onSelectFilter: (String) -> Unit
) {
    Surface(
        color = PlayStoreColors.Background,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
        ) {
            // Official Google Play Store Pill Search Bar (#1E1F22)
            Surface(
                shape = CircleShape,
                color = PlayStoreColors.Surface,
                tonalElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .height(50.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("feature_top_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = PlayStoreColors.TextPrimary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (query.isEmpty()) {
                            Text(
                                text = "Search apps & packages",
                                style = MaterialTheme.typography.bodyLarge,
                                color = PlayStoreColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = onQueryChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = PlayStoreColors.TextPrimary
                            ),
                            cursorBrush = SolidColor(PlayStoreColors.PrimaryBlue),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("apps_search_field")
                        )
                    }
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_clear),
                                tint = PlayStoreColors.TextSecondary
                            )
                        }
                    }
                    IconButton(
                        onClick = onCheckNow,
                        enabled = !isSyncing,
                        modifier = Modifier.testTag("apps_check_now_btn")
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = PlayStoreColors.PrimaryBlue
                            )
                        } else {
                            Icon(
                                Icons.Rounded.Refresh,
                                contentDescription = "Check updates",
                                tint = PlayStoreColors.TextSecondary
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenUpdateLog,
                        modifier = Modifier.testTag("apps_open_log_btn")
                    ) {
                        Icon(
                            Icons.Rounded.History,
                            contentDescription = "Update check log",
                            tint = PlayStoreColors.TextSecondary
                        )
                    }
                    Box {
                        IconButton(
                            onClick = { onTopMenuExpandedChange(true) },
                            modifier = Modifier.testTag("apps_top_menu_btn")
                        ) {
                            Icon(
                                Icons.Rounded.MoreVert,
                                contentDescription = stringResource(R.string.cd_more_options),
                                tint = PlayStoreColors.TextSecondary
                            )
                        }
                        DropdownMenu(
                            expanded = topMenuExpanded,
                            onDismissRequest = { onTopMenuExpandedChange(false) }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Check for updates now") },
                                onClick = {
                                    onTopMenuExpandedChange(false)
                                    onCheckNow()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Update check log") },
                                onClick = {
                                    onTopMenuExpandedChange(false)
                                    onOpenUpdateLog()
                                },
                                modifier = Modifier.testTag("apps_menu_update_log_item")
                            )
                        }
                    }
                }
            }

            // Google Play Store Scrollable Underline Tab Strip
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(filters, key = { it }) { chip ->
                    val selected = selectedFilter == chip
                    val label = if (chip == "All") "For you" else chip
                    val indicatorWidth by animateDpAsState(
                        targetValue = if (selected) 32.dp else 0.dp,
                        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                        label = "tabIndicator_$chip"
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                            .clickable { onSelectFilter(chip) }
                            .padding(horizontal = 4.dp)
                            .testTag("apps_filter_$chip")
                    ) {
                        Row(
                            modifier = Modifier.height(44.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) {
                                    PlayStoreColors.PrimaryBlue
                                } else {
                                    PlayStoreColors.TextSecondary
                                }
                            )
                            if (chip == "Updates" && totalUpdatesCount > 0) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (selected) {
                                        PlayStoreColors.PrimaryBlue
                                    } else {
                                        PlayStoreColors.SurfaceHigh
                                    }
                                ) {
                                    Text(
                                        text = totalUpdatesCount.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) {
                                            PlayStoreColors.OnPrimaryBlue
                                        } else {
                                            PlayStoreColors.TextPrimary
                                        },
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .height(3.dp)
                                .width(indicatorWidth)
                                .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                                .background(
                                    if (selected) PlayStoreColors.PrimaryBlue else Color.Transparent
                                )
                        )
                    }
                }
            }
            HorizontalDivider(
                thickness = 1.dp,
                color = PlayStoreColors.Divider
            )
        }
    }
}

private data class BrandIconStyle(
    val icon: ImageVector,
    val startColor: Color,
    val endColor: Color
)

private fun resolveBrandStyle(item: StoreAppItem): BrandIconStyle {
    val id = item.entity.id.lowercase()
    val category = item.entity.category.lowercase()
    val group = item.entity.group.uppercase()

    return when {
        id.contains("music") -> BrandIconStyle(
            icon = Icons.Rounded.MusicNote,
            startColor = Color(0xFFE91E63),
            endColor = Color(0xFF9C27B0)
        )
        group == "YOUTUBE" || id.contains("youtube") -> BrandIconStyle(
            icon = Icons.Rounded.PlayArrow,
            startColor = Color(0xFFFF1744),
            endColor = Color(0xFFC62828)
        )
        group == "MICROG" || id.contains("microg") || id.contains("gmscore") -> BrandIconStyle(
            icon = Icons.Rounded.VerifiedUser,
            startColor = Color(0xFF00897B),
            endColor = Color(0xFF00BFA5)
        )
        category.contains("privacy") || category.contains("network") || category.contains("browser") -> BrandIconStyle(
            icon = Icons.Rounded.Security,
            startColor = Color(0xFF3949AB),
            endColor = Color(0xFF1E88E5)
        )
        category.contains("media") || category.contains("video") || category.contains("audio") -> BrandIconStyle(
            icon = Icons.Rounded.DownloadForOffline,
            startColor = Color(0xFFEF6C00),
            endColor = Color(0xFFFF8F00)
        )
        category.contains("store") || category.contains("tool") -> BrandIconStyle(
            icon = Icons.Rounded.Explore,
            startColor = Color(0xFF6A1B9A),
            endColor = Color(0xFF00ACC1)
        )
        else -> BrandIconStyle(
            icon = Icons.Rounded.Apps,
            startColor = Color(0xFF1976D2),
            endColor = Color(0xFF26A69A)
        )
    }
}

@Composable
internal fun AppBrandAvatar(
    item: StoreAppItem,
    size: Dp = 48.dp,
    cornerRadius: Dp = 12.dp,
    modifier: Modifier = Modifier
) {
    val brand = remember(item.entity.id, item.entity.category, item.entity.group) {
        resolveBrandStyle(item)
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .drawWithCache {
                val gradient = Brush.linearGradient(
                    colors = listOf(brand.startColor, brand.endColor),
                    start = Offset.Zero,
                    end = Offset(this.size.width, this.size.height)
                )
                onDrawBehind {
                    drawRect(brush = gradient)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = brand.icon,
            contentDescription = item.entity.name,
            tint = Color.White,
            modifier = Modifier.size(size * 0.56f)
        )
    }
}

/**
 * Signature Google Play Store App Icon with Animated Progress Ring.
 * Scopes `download` state observation strictly inside this composable so
 * 100ms progress ticks only recompose the icon ring — never the whole card or LazyColumn.
 */
@Composable
internal fun PlayStoreAnimatedBrandIcon(
    item: StoreAppItem,
    downloadFlow: Flow<DownloadTaskState?>,
    size: Dp = 48.dp,
    cornerRadius: Dp = 12.dp,
    modifier: Modifier = Modifier
) {
    val download by downloadFlow.collectAsStateWithLifecycle(initialValue = null)
    PlayStoreIconRingContainer(
        download = download,
        size = size,
        modifier = modifier
    ) { scaledModifier ->
        AppBrandAvatar(
            item = item,
            size = size,
            cornerRadius = cornerRadius,
            modifier = scaledModifier
        )
    }
}

@Composable
internal fun PlayStoreAnimatedUrlIcon(
    iconUrl: String?,
    fallbackText: String,
    downloadFlow: Flow<DownloadTaskState?>,
    size: Dp = 48.dp,
    cornerRadius: Dp = 12.dp,
    modifier: Modifier = Modifier
) {
    val download by downloadFlow.collectAsStateWithLifecycle(initialValue = null)
    PlayStoreIconRingContainer(
        download = download,
        size = size,
        modifier = modifier
    ) { scaledModifier ->
        AppAvatarIcon(
            iconUrl = iconUrl,
            fallbackText = fallbackText,
            size = size,
            cornerRadius = cornerRadius,
            modifier = scaledModifier
        )
    }
}

@Composable
internal fun PlayStoreIconRingContainer(
    download: DownloadTaskState?,
    size: Dp = 48.dp,
    modifier: Modifier = Modifier,
    iconContent: @Composable (Modifier) -> Unit
) {
    val phase = download?.phase ?: DownloadPhase.IDLE
    val isActiveRing = phase == DownloadPhase.DOWNLOADING ||
        phase == DownloadPhase.PAUSED ||
        phase == DownloadPhase.VERIFYING ||
        phase == DownloadPhase.INSTALLING

    val isIndeterminate = (phase == DownloadPhase.DOWNLOADING &&
        (download?.isConnecting == true || (download?.totalBytes ?: 0L) <= 0L || (download?.progress ?: 0f) <= 0.01f)) ||
        phase == DownloadPhase.VERIFYING ||
        phase == DownloadPhase.INSTALLING

    val iconScale by animateFloatAsState(
        targetValue = if (isActiveRing) 0.72f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "playStoreIconScale"
    )

    val rawProgress = (download?.progress ?: 0f).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
        label = "playStoreDeterminateRing"
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        if (isActiveRing) {
            if (isIndeterminate) {
                CircularProgressIndicator(
                    modifier = Modifier.fillMaxSize(),
                    color = PlayStoreColors.PrimaryBlue,
                    trackColor = PlayStoreColors.Track,
                    strokeWidth = 2.75.dp,
                    strokeCap = StrokeCap.Round
                )
            } else {
                CircularProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier.fillMaxSize(),
                    color = PlayStoreColors.PrimaryBlue,
                    trackColor = PlayStoreColors.Track,
                    strokeWidth = 2.75.dp,
                    strokeCap = StrokeCap.Round
                )
            }
        }

        iconContent(
            Modifier.graphicsLayer {
                scaleX = iconScale
                scaleY = iconScale
            }
        )
    }
}

internal fun formatPlayStoreDownloadSubtitle(download: DownloadTaskState?): String? {
    if (download == null || download.phase == DownloadPhase.IDLE) return null
    return when (download.phase) {
        DownloadPhase.DOWNLOADING -> {
            val isReDownloading = download.message?.contains("Re-downloading", ignoreCase = true) == true ||
                download.message?.contains("Checksum", ignoreCase = true) == true
            if (download.isConnecting || (download.downloadedBytes <= 0L && download.progress <= 0.01f)) {
                if (isReDownloading) download.message else "Pending..."
            } else {
                val pct = (download.progress * 100f).toInt().coerceIn(0, 100)
                val totalStr = if (download.totalBytes > 0L) {
                    formatBytes(download.totalBytes)
                } else {
                    formatBytes(download.downloadedBytes)
                }
                val speedStr = if (download.speedBytesPerSec > 0L) {
                    " • ${formatBytes(download.speedBytesPerSec)}/s"
                } else {
                    ""
                }
                if (isReDownloading) {
                    "Re-downloading • $pct% of $totalStr$speedStr"
                } else {
                    "$pct% of $totalStr$speedStr"
                }
            }
        }
        DownloadPhase.PAUSED -> {
            val pct = (download.progress * 100f).toInt().coerceIn(0, 100)
            val total = download.totalBytes.coerceAtLeast(download.downloadedBytes)
            if (total > 0L) {
                "Paused • $pct% of ${formatBytes(total)}"
            } else {
                "Paused"
            }
        }
        DownloadPhase.VERIFYING -> "Verifying..."
        DownloadPhase.INSTALLING -> {
            if (download.awaitingUninstallRetry) {
                "Uninstall existing version to continue..."
            } else {
                "Installing..."
            }
        }
        DownloadPhase.COMPLETED -> "Installed"
        DownloadPhase.ERROR -> download.message ?: "Install failed"
    }
}

/**
 * Isolated recomposition subtitle for an app row.
 * Reads `downloadFlow` strictly inside this leaf composable so 100ms progress ticks
 * only recompose this single `Text` node.
 */
@Composable
private fun PlayStoreLiveSubtitle(
    downloadFlow: Flow<DownloadTaskState?>,
    idleText: String,
    isUpdateAvailable: Boolean
) {
    val download by downloadFlow.collectAsStateWithLifecycle(initialValue = null)
    val liveText = formatPlayStoreDownloadSubtitle(download)
    if (liveText != null) {
        val color = when (download?.phase) {
            DownloadPhase.ERROR -> MaterialTheme.colorScheme.error
            DownloadPhase.DOWNLOADING,
            DownloadPhase.VERIFYING,
            DownloadPhase.INSTALLING -> PlayStoreColors.PrimaryBlue
            else -> PlayStoreColors.TextSecondary
        }
        Text(
            text = liveText,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    } else {
        Text(
            text = idleText,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (isUpdateAvailable) FontWeight.SemiBold else FontWeight.Normal,
            color = if (isUpdateAvailable) PlayStoreColors.PrimaryBlue else PlayStoreColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PlayStoreRowActionControls(
    appId: String,
    status: AppInstallStatus,
    isMutedOrIgnored: Boolean,
    downloadFlow: Flow<DownloadTaskState?>,
    onPrimaryClick: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    onOpenConfirmPrompt: () -> Unit,
    actionTestTag: String = "app_action_$appId"
) {
    val download by downloadFlow.collectAsStateWithLifecycle(initialValue = null)
    when (download?.phase) {
        DownloadPhase.DOWNLOADING -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = onPause,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        Icons.Rounded.Pause,
                        contentDescription = "Pause download",
                        tint = PlayStoreColors.TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                OutlinedButton(
                    onClick = onCancel,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, PlayStoreColors.Track),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                    modifier = Modifier
                        .height(34.dp)
                        .testTag(actionTestTag)
                ) {
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.labelMedium,
                        color = PlayStoreColors.PrimaryBlue
                    )
                }
            }
        }
        DownloadPhase.PAUSED -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = onCancel,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Cancel download",
                        tint = PlayStoreColors.TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                OutlinedButton(
                    onClick = onResume,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, PlayStoreColors.PrimaryBlue.copy(alpha = 0.6f)),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                    modifier = Modifier
                        .height(34.dp)
                        .testTag(actionTestTag)
                ) {
                    Text(
                        text = "Resume",
                        style = MaterialTheme.typography.labelMedium,
                        color = PlayStoreColors.PrimaryBlue
                    )
                }
            }
        }
        DownloadPhase.VERIFYING,
        DownloadPhase.INSTALLING -> {
            if (download?.confirmIntent != null) {
                Button(
                    onClick = onOpenConfirmPrompt,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PlayStoreColors.PrimaryBlue,
                        contentColor = PlayStoreColors.OnPrimaryBlue
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                    modifier = Modifier
                        .height(34.dp)
                        .testTag(actionTestTag)
                ) {
                    Text("Confirm", style = MaterialTheme.typography.labelMedium)
                }
            } else {
                OutlinedButton(
                    onClick = {},
                    enabled = false,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, PlayStoreColors.Track),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                    modifier = Modifier
                        .height(34.dp)
                        .testTag(actionTestTag)
                ) {
                    Text(
                        text = "Installing",
                        style = MaterialTheme.typography.labelMedium,
                        color = PlayStoreColors.TextSecondary
                    )
                }
            }
        }
        else -> {
            val effectiveInstalled = status == AppInstallStatus.INSTALLED || download?.phase == DownloadPhase.COMPLETED
            when {
                status == AppInstallStatus.SYSTEM_CONFLICT -> {
                    OutlinedButton(
                        onClick = onPrimaryClick,
                        enabled = false,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag(actionTestTag)
                    ) {
                        Text("Install", style = MaterialTheme.typography.labelMedium)
                    }
                }
                status == AppInstallStatus.UPDATE_AVAILABLE && !effectiveInstalled -> {
                    if (!isMutedOrIgnored) {
                        OutlinedButton(
                            onClick = onPrimaryClick,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, PlayStoreColors.PrimaryBlue.copy(alpha = 0.7f)),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                            modifier = Modifier
                                .height(34.dp)
                                .testTag(actionTestTag)
                        ) {
                            Text(
                                text = "Update",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = PlayStoreColors.PrimaryBlue
                            )
                        }
                    } else {
                        OutlinedButton(
                            onClick = onPrimaryClick,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, PlayStoreColors.Track),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                            modifier = Modifier
                                .height(34.dp)
                                .testTag(actionTestTag)
                        ) {
                            Text(
                                text = "Update",
                                style = MaterialTheme.typography.labelMedium,
                                color = PlayStoreColors.TextSecondary
                            )
                        }
                    }
                }
                effectiveInstalled -> {
                    FilledTonalButton(
                        onClick = onPrimaryClick,
                        shape = CircleShape,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = PlayStoreColors.SurfaceHigh,
                            contentColor = PlayStoreColors.PrimaryBlue
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag(actionTestTag)
                    ) {
                        Text(
                            text = "Open",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                status == AppInstallStatus.VERSION_UNKNOWN -> {
                    OutlinedButton(
                        onClick = onPrimaryClick,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, PlayStoreColors.Track),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag(actionTestTag)
                    ) {
                        Text(
                            text = "Update",
                            style = MaterialTheme.typography.labelMedium,
                            color = PlayStoreColors.PrimaryBlue
                        )
                    }
                }
                else -> {
                    FilledTonalButton(
                        onClick = onPrimaryClick,
                        shape = CircleShape,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = PlayStoreColors.SurfaceHigh,
                            contentColor = PlayStoreColors.PrimaryBlue
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag(actionTestTag)
                    ) {
                        Text(
                            text = "Install",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayStoreErrorActionStrip(
    downloadFlow: Flow<DownloadTaskState?>,
    onRetry: () -> Unit,
    onUninstallAndRetry: () -> Unit,
    onOpenInstallHelp: () -> Unit,
    onOpenUnknownSources: () -> Unit
) {
    val download by downloadFlow.collectAsStateWithLifecycle(initialValue = null)
    if (download == null || download?.phase != DownloadPhase.ERROR) return
    val dl = download ?: return

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
    ) {
        if (!dl.statusDetails.isNullOrBlank()) {
            Text(
                text = "Reason: ${dl.statusDetails}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("install_error_detail_${dl.appId}")
            )
            Spacer(Modifier.height(4.dp))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            when (dl.failureType) {
                InstallFailureType.CONFLICT -> {
                    FilledTonalButton(
                        onClick = onUninstallAndRetry,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text("Uninstall", style = MaterialTheme.typography.labelSmall)
                    }
                    TextButton(onClick = onRetry) {
                        Text("Retry", style = MaterialTheme.typography.labelSmall, color = PlayStoreColors.PrimaryBlue)
                    }
                }
                InstallFailureType.VERSION_DOWNGRADE -> {
                    FilledTonalButton(
                        onClick = onUninstallAndRetry,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text("Uninstall & install", style = MaterialTheme.typography.labelSmall)
                    }
                }
                InstallFailureType.PERMISSION_REQUIRED -> {
                    FilledTonalButton(
                        onClick = onOpenUnknownSources,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text("Open settings", style = MaterialTheme.typography.labelSmall)
                    }
                }
                InstallFailureType.PLAY_PROTECT_BLOCKED -> {
                    FilledTonalButton(
                        onClick = onOpenInstallHelp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(32.dp)
                            .testTag("play_protect_help_btn")
                    ) {
                        Text("Fix Play Protect block", style = MaterialTheme.typography.labelSmall)
                    }
                    TextButton(onClick = onRetry) {
                        Text("Retry", style = MaterialTheme.typography.labelSmall, color = PlayStoreColors.PrimaryBlue)
                    }
                }
                else -> {
                    FilledTonalButton(
                        onClick = onRetry,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text("Retry", style = MaterialTheme.typography.labelSmall)
                    }
                    TextButton(onClick = onOpenInstallHelp) {
                        Text("Install help", style = MaterialTheme.typography.labelSmall, color = PlayStoreColors.PrimaryBlue)
                    }
                }
            }
        }
    }
}

@Composable
private fun FeaturedAppCard(
    item: StoreAppItem,
    downloadFlow: Flow<DownloadTaskState?>,
    onOpenDetail: () -> Unit,
    onPrimaryAction: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(264.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpenDetail)
            .testTag("featured_card_${item.entity.id}"),
        shape = RoundedCornerShape(16.dp),
        color = PlayStoreColors.Surface,
        border = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PlayStoreAnimatedBrandIcon(
                    item = item,
                    downloadFlow = downloadFlow,
                    size = 48.dp,
                    cornerRadius = 12.dp
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = item.entity.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = PlayStoreColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = item.entity.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = PlayStoreColors.TextSecondary
                    )
                }
            }
            Text(
                text = item.entity.description,
                style = MaterialTheme.typography.bodySmall,
                color = PlayStoreColors.TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val version = item.entity.latestVersion?.let { VersionComparator.normalize(it) } ?: "Latest"
                val sizeStr = if (item.entity.apkSizeBytes > 0L) " • ${formatBytes(item.entity.apkSizeBytes)}" else ""
                Box(Modifier.weight(1f)) {
                    PlayStoreLiveSubtitle(
                        downloadFlow = downloadFlow,
                        idleText = "$version$sizeStr",
                        isUpdateAvailable = item.status == AppInstallStatus.UPDATE_AVAILABLE
                    )
                }
                Spacer(Modifier.width(8.dp))
                val ctaLabel = when (item.status) {
                    AppInstallStatus.UPDATE_AVAILABLE -> "Update"
                    AppInstallStatus.INSTALLED -> "Open"
                    AppInstallStatus.VERSION_UNKNOWN -> "Update"
                    else -> "Install"
                }
                FilledTonalButton(
                    onClick = onPrimaryAction,
                    shape = CircleShape,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (item.status == AppInstallStatus.UPDATE_AVAILABLE) {
                            PlayStoreColors.PrimaryBlue
                        } else {
                            PlayStoreColors.SurfaceHigh
                        },
                        contentColor = if (item.status == AppInstallStatus.UPDATE_AVAILABLE) {
                            PlayStoreColors.OnPrimaryBlue
                        } else {
                            PlayStoreColors.PrimaryBlue
                        }
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text(ctaLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun RecentReleaseCard(
    item: StoreAppItem,
    onOpenDetail: () -> Unit
) {
    val date = remember(item.entity.releasePublishedAt) {
        VersionComparator.formatBuildDate(item.entity.releasePublishedAt) ?: "Recent"
    }
    Surface(
        modifier = Modifier
            .width(192.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onOpenDetail)
            .testTag("recent_card_${item.entity.id}"),
        shape = RoundedCornerShape(14.dp),
        color = PlayStoreColors.Surface,
        border = null
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AppBrandAvatar(item = item, size = 42.dp, cornerRadius = 10.dp)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.entity.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = PlayStoreColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.entity.latestVersion?.let { VersionComparator.normalize(it) } ?: "—",
                    style = MaterialTheme.typography.labelSmall,
                    color = PlayStoreColors.PrimaryBlue,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = date,
                    style = MaterialTheme.typography.labelSmall,
                    color = PlayStoreColors.TextSecondary
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CombinedMicroGCard(
    combined: CombinedMicroGState,
    active: StoreAppItem,
    downloadFlow: Flow<DownloadTaskState?>,
    onSelectMode: (String, String) -> Unit,
    onOpenDetail: () -> Unit,
    onPrimaryClick: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onUninstallAndRetry: () -> Unit,
    onOpenInstallHelp: () -> Unit,
    onOpenUnknownSources: () -> Unit,
    onOpenConfirmPrompt: () -> Unit
) {
    var showVariants by rememberSaveable { mutableStateOf(true) }

    val installedNorm = active.installedVersion?.let { VersionComparator.normalize(it) }
    val latestNorm = active.entity.latestVersion?.let { VersionComparator.normalize(it) }
    val versionLine = when {
        installedNorm != null && latestNorm != null && active.status == AppInstallStatus.UPDATE_AVAILABLE ->
            "$installedNorm → $latestNorm • ${combined.reason}"
        installedNorm != null ->
            "Installed $installedNorm • ${combined.reason}"
        latestNorm != null ->
            "Latest $latestNorm • ${combined.reason}"
        else -> combined.reason
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onOpenDetail)
            .padding(vertical = 8.dp, horizontal = 2.dp)
            .testTag("apps_microg_combined_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlayStoreAnimatedBrandIcon(
                item = active,
                downloadFlow = downloadFlow,
                size = 48.dp,
                cornerRadius = 12.dp
            )
            Spacer(Modifier.width(14.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = active.entity.name,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = PlayStoreColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isDevBuildRelease(active)) {
                        SubtleStatusChip("Dev")
                    }
                }
                PlayStoreLiveSubtitle(
                    downloadFlow = downloadFlow,
                    idleText = versionLine,
                    isUpdateAvailable = active.status == AppInstallStatus.UPDATE_AVAILABLE
                )
            }
            Spacer(Modifier.width(8.dp))
            IconButton(
                onClick = { showVariants = !showVariants },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = "Toggle MicroG variant selector",
                    tint = if (showVariants) PlayStoreColors.PrimaryBlue else PlayStoreColors.TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            PlayStoreRowActionControls(
                appId = active.entity.id,
                status = active.status,
                isMutedOrIgnored = active.isMuted || active.isVersionIgnored,
                downloadFlow = downloadFlow,
                onPrimaryClick = onPrimaryClick,
                onPause = onPause,
                onResume = onResume,
                onCancel = onCancel,
                onOpenConfirmPrompt = onOpenConfirmPrompt
            )
        }

        AnimatedVisibility(
            visible = showVariants,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            FlowRow(
                modifier = Modifier.padding(start = 62.dp, top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val chipColors = FilterChipDefaults.filterChipColors(
                    containerColor = PlayStoreColors.Surface,
                    labelColor = PlayStoreColors.TextSecondary,
                    selectedContainerColor = PlayStoreColors.BlueContainer,
                    selectedLabelColor = PlayStoreColors.OnBlueContainer
                )
                FilterChip(
                    selected = combined.selectionMode == "AUTO",
                    onClick = { onSelectMode("AUTO", combined.selectedId) },
                    label = { Text("Auto", fontSize = 12.sp) },
                    colors = chipColors,
                    border = null,
                    modifier = Modifier
                        .height(28.dp)
                        .testTag("microg_mode_auto")
                )
                FilterChip(
                    selected = combined.selectionMode == "MANUAL" && combined.selectedId == "revanced-gmscore",
                    onClick = { onSelectMode("MANUAL", "revanced-gmscore") },
                    label = { Text("ReVanced GmsCore", fontSize = 12.sp) },
                    colors = chipColors,
                    border = null,
                    modifier = Modifier
                        .height(28.dp)
                        .testTag("microg_mode_revanced")
                )
                FilterChip(
                    selected = combined.selectionMode == "MANUAL" && combined.selectedId == "morphe-microg-re",
                    onClick = { onSelectMode("MANUAL", "morphe-microg-re") },
                    label = { Text("Morphe MicroG-RE", fontSize = 12.sp) },
                    colors = chipColors,
                    border = null,
                    modifier = Modifier
                        .height(28.dp)
                        .testTag("microg_mode_morphe")
                )
            }
        }

        PlayStoreErrorActionStrip(
            downloadFlow = downloadFlow,
            onRetry = onRetry,
            onUninstallAndRetry = onUninstallAndRetry,
            onOpenInstallHelp = onOpenInstallHelp,
            onOpenUnknownSources = onOpenUnknownSources
        )
    }
}

@Composable
private fun OnlineSearchAppRow(
    app: OnlineSearchAppResult,
    isSaved: Boolean,
    downloadFlow: Flow<DownloadTaskState?>,
    onOpenDetails: () -> Unit,
    onInstall: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onUninstallAndRetry: () -> Unit,
    onOpenInstallHelp: () -> Unit,
    onOpenUnknownSources: () -> Unit,
    onOpenConfirmPrompt: () -> Unit,
    onToggleSave: () -> Unit
) {
    val meta = buildString {
        append(app.source.label)
        append(" • ")
        append(VersionComparator.normalize(app.latestVersion))
        if (app.apkSizeBytes > 0L) {
            append(" • ")
            append(formatBytes(app.apkSizeBytes))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onOpenDetails)
            .padding(vertical = 8.dp, horizontal = 2.dp)
            .testTag("online_app_row_${app.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlayStoreAnimatedUrlIcon(
                iconUrl = app.iconUrl,
                fallbackText = app.name.take(2).uppercase(),
                downloadFlow = downloadFlow,
                size = 48.dp,
                cornerRadius = 12.dp
            )
            Spacer(Modifier.width(14.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = app.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = PlayStoreColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = app.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = PlayStoreColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                PlayStoreLiveSubtitle(
                    downloadFlow = downloadFlow,
                    idleText = meta,
                    isUpdateAvailable = false
                )
            }
            IconButton(
                onClick = onToggleSave,
                modifier = Modifier
                    .size(36.dp)
                    .testTag("online_save_${app.id}")
            ) {
                Icon(
                    imageVector = if (isSaved) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                    contentDescription = if (isSaved) "Remove from My apps" else "Save to my list",
                    tint = if (isSaved) PlayStoreColors.PrimaryBlue else PlayStoreColors.TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            PlayStoreRowActionControls(
                appId = app.id,
                status = AppInstallStatus.NOT_INSTALLED,
                isMutedOrIgnored = false,
                downloadFlow = downloadFlow,
                onPrimaryClick = onInstall,
                onPause = onPause,
                onResume = onResume,
                onCancel = onCancel,
                onOpenConfirmPrompt = onOpenConfirmPrompt,
                actionTestTag = "online_install_${app.id}"
            )
        }
        PlayStoreErrorActionStrip(
            downloadFlow = downloadFlow,
            onRetry = onRetry,
            onUninstallAndRetry = onUninstallAndRetry,
            onOpenInstallHelp = onOpenInstallHelp,
            onOpenUnknownSources = onOpenUnknownSources
        )
    }
}

@Composable
private fun SavedUserAppRow(
    item: SavedUserAppItem,
    downloadFlow: Flow<DownloadTaskState?>,
    onPrimaryClick: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onUninstallAndRetry: () -> Unit,
    onOpenInstallHelp: () -> Unit,
    onOpenUnknownSources: () -> Unit,
    onOpenConfirmPrompt: () -> Unit,
    onRemove: () -> Unit
) {
    val sourceLabel = if (item.entity.source == AppSource.FDROID.name) "F-Droid" else "GitHub"
    val ver = buildString {
        append(sourceLabel)
        append(" • ")
        append(item.installedVersion?.let { VersionComparator.normalize(it) } ?: "Saved")
        append(" • Latest ")
        append(item.entity.latestVersion?.let { VersionComparator.normalize(it) } ?: "—")
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp, horizontal = 2.dp)
            .testTag("saved_app_row_${item.entity.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlayStoreAnimatedUrlIcon(
                iconUrl = item.entity.iconUrl,
                fallbackText = item.entity.name.take(2).uppercase(),
                downloadFlow = downloadFlow,
                size = 48.dp,
                cornerRadius = 12.dp
            )
            Spacer(Modifier.width(14.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.entity.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = PlayStoreColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                PlayStoreLiveSubtitle(
                    downloadFlow = downloadFlow,
                    idleText = ver,
                    isUpdateAvailable = item.status == AppInstallStatus.UPDATE_AVAILABLE
                )
            }
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = "Remove from My apps",
                    tint = PlayStoreColors.TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            PlayStoreRowActionControls(
                appId = item.entity.id,
                status = item.status,
                isMutedOrIgnored = false,
                downloadFlow = downloadFlow,
                onPrimaryClick = onPrimaryClick,
                onPause = onPause,
                onResume = onResume,
                onCancel = onCancel,
                onOpenConfirmPrompt = onOpenConfirmPrompt
            )
        }
        PlayStoreErrorActionStrip(
            downloadFlow = downloadFlow,
            onRetry = onRetry,
            onUninstallAndRetry = onUninstallAndRetry,
            onOpenInstallHelp = onOpenInstallHelp,
            onOpenUnknownSources = onOpenUnknownSources
        )
    }
}

@Composable
private fun AppAvatarIcon(
    iconUrl: String?,
    fallbackText: String,
    size: Dp = 48.dp,
    cornerRadius: Dp = 12.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val imageRequest = remember(iconUrl, context) {
        iconUrl?.takeIf { it.isNotBlank() }?.let { url ->
            ImageRequest.Builder(context)
                .data(url)
                .crossfade(true)
                .memoryCachePolicy(CachePolicy.ENABLED)
                .diskCachePolicy(CachePolicy.ENABLED)
                .build()
        }
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(PlayStoreColors.SurfaceHigh),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = fallbackText,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = DesignTokens.WeightStrong,
            color = PlayStoreColors.PrimaryBlue
        )
        if (imageRequest != null) {
            AsyncImage(
                model = imageRequest,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PlayStoreAppRow(
    item: StoreAppItem,
    downloadFlow: Flow<DownloadTaskState?>,
    showBuildDate: Boolean,
    showDescriptionLine: Boolean,
    onOpenDetail: () -> Unit,
    onPrimaryClick: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onUninstallAndRetry: () -> Unit,
    onOpenInstallHelp: () -> Unit,
    onOpenUnknownSources: () -> Unit,
    onOpenConfirmPrompt: () -> Unit,
    onUninstall: () -> Unit,
    onReleaseNotes: () -> Unit,
    onVersionRollback: () -> Unit,
    onToggleFavorite: () -> Unit,
    onIgnoreVersion: () -> Unit,
    onToggleMute: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var showMorpheSettingsDialog by remember { mutableStateOf(false) }
    val buildDate = remember(item.entity.releasePublishedAt) {
        VersionComparator.formatBuildDate(item.entity.releasePublishedAt)
    }

    val idleSubtitle = remember(
        item.status,
        item.installedVersion,
        item.installedBuildTag,
        item.entity.latestVersion,
        item.entity.remoteBuildTag,
        item.entity.apkSizeBytes,
        item.entity.sourceUnavailable,
        item.isMuted,
        item.isVersionIgnored,
        buildDate,
        showBuildDate
    ) {
        buildIdleVersionSubtitle(item, buildDate, showBuildDate)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(
                onClick = onOpenDetail,
                onLongClick = { menuExpanded = true }
            )
            .padding(vertical = 8.dp, horizontal = 2.dp)
            .testTag("app_row_${item.entity.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlayStoreAnimatedBrandIcon(
                item = item,
                downloadFlow = downloadFlow,
                size = 48.dp,
                cornerRadius = 12.dp
            )
            Spacer(Modifier.width(14.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.entity.name,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = PlayStoreColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (item.entity.isFavorite) {
                        Icon(
                            Icons.Rounded.Star,
                            contentDescription = "Favorite",
                            tint = PlayStoreColors.PrimaryBlue,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    if (isDevBuildRelease(item)) {
                        SubtleStatusChip("Dev")
                    }
                }

                if (showDescriptionLine) {
                    Text(
                        text = item.entity.description,
                        style = MaterialTheme.typography.labelSmall,
                        color = PlayStoreColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                PlayStoreLiveSubtitle(
                    downloadFlow = downloadFlow,
                    idleText = idleSubtitle,
                    isUpdateAvailable = item.status == AppInstallStatus.UPDATE_AVAILABLE
                )
            }
            Spacer(Modifier.width(8.dp))

            PlayStoreRowActionControls(
                appId = item.entity.id,
                status = item.status,
                isMutedOrIgnored = item.isMuted || item.isVersionIgnored,
                downloadFlow = downloadFlow,
                onPrimaryClick = onPrimaryClick,
                onPause = onPause,
                onResume = onResume,
                onCancel = onCancel,
                onOpenConfirmPrompt = onOpenConfirmPrompt
            )

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        Icons.Rounded.MoreVert,
                        contentDescription = stringResource(R.string.cd_more_options),
                        tint = PlayStoreColors.TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text("App details") },
                        onClick = {
                            menuExpanded = false
                            onOpenDetail()
                        }
                    )
                    if (item.entity.id == MorpheSettingsPreset.MORPHE_YOUTUBE_APP_ID && item.installedVersion != null) {
                        DropdownMenuItem(
                            text = { Text("Import Recommended Morphe Settings") },
                            onClick = {
                                menuExpanded = false
                                showMorpheSettingsDialog = true
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(if (item.entity.isFavorite) "Remove from favorites" else "Add to favorites") },
                        onClick = {
                            menuExpanded = false
                            onToggleFavorite()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Release notes") },
                        onClick = {
                            menuExpanded = false
                            onReleaseNotes()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Version rollback") },
                        onClick = {
                            menuExpanded = false
                            onVersionRollback()
                        }
                    )
                    if (!item.entity.latestVersion.isNullOrBlank()) {
                        DropdownMenuItem(
                            text = { Text(if (item.isVersionIgnored) "Unignore this version" else "Ignore this version") },
                            onClick = {
                                menuExpanded = false
                                onIgnoreVersion()
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(if (item.isMuted) "Unmute updates for this app" else "Mute updates for this app") },
                        onClick = {
                            menuExpanded = false
                            onToggleMute()
                        }
                    )
                    if (item.installedVersion != null && item.status != AppInstallStatus.SYSTEM_CONFLICT) {
                        DropdownMenuItem(
                            text = { Text("Uninstall") },
                            onClick = {
                                menuExpanded = false
                                onUninstall()
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Cancel download") },
                        onClick = {
                            menuExpanded = false
                            onCancel()
                        }
                    )
                }
            }
        }

        PlayStoreErrorActionStrip(
            downloadFlow = downloadFlow,
            onRetry = onRetry,
            onUninstallAndRetry = onUninstallAndRetry,
            onOpenInstallHelp = onOpenInstallHelp,
            onOpenUnknownSources = onOpenUnknownSources
        )
    }

    if (showMorpheSettingsDialog) {
        MorphePostInstallDialog(
            isInstalled = item.installedVersion != null,
            onDismiss = { showMorpheSettingsDialog = false }
        )
    }
}

private fun buildIdleVersionSubtitle(
    item: StoreAppItem,
    buildDate: String?,
    showBuildDate: Boolean
): String {
    val sizeSuffix = if (item.entity.apkSizeBytes > 0L) " • ${formatBytes(item.entity.apkSizeBytes)}" else ""
    if (item.status == AppInstallStatus.SYSTEM_CONFLICT) {
        return item.systemConflictTitle ?: "System services present"
    }
    if (item.entity.sourceUnavailable && item.entity.latestVersion == null) {
        return (item.installedVersion?.let { "Installed ${VersionComparator.normalize(it)} • " } ?: "") +
            "Sync pending"
    }
    val instVer = item.installedVersion?.let { VersionComparator.normalize(it) }
    val remoteVer = item.entity.latestVersion?.let { VersionComparator.normalize(it) }
    val base = when {
        instVer != null && remoteVer != null && item.status == AppInstallStatus.UPDATE_AVAILABLE ->
            "$instVer → $remoteVer$sizeSuffix"
        instVer != null && remoteVer != null ->
            "Installed $instVer$sizeSuffix"
        instVer != null ->
            "Installed $instVer$sizeSuffix"
        remoteVer != null ->
            "${item.entity.category} • $remoteVer$sizeSuffix"
        else ->
            "${item.entity.category}$sizeSuffix"
    }
    return buildString {
        append(base)
        if (showBuildDate && buildDate != null) {
            append(" • $buildDate")
        }
        if (item.isMuted) {
            append(" • Muted")
        } else if (item.isVersionIgnored) {
            append(" • Ignored")
        }
    }
}

private fun isNotificationsBlockedOrMuted(context: Context): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    ) {
        return true
    }
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    if (!nm.areNotificationsEnabled()) return true
    val ch = nm.getNotificationChannel(AppUpdateNotificationManager.CHANNEL_ID)
    return ch != null && ch.importance == NotificationManager.IMPORTANCE_NONE
}
