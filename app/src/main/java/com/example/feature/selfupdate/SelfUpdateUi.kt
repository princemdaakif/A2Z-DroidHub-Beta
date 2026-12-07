package com.example.feature.selfupdate

import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.ui.CleanCard
import com.example.core.ui.SubtleStatusChip
import com.example.feature.store.PlayProtectBlockedSheet
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

@Composable
fun SelfUpdateDialogHost(
    selfUpdateManager: SelfUpdateManager,
    migrationBackupManager: MigrationBackupManager,
    onFeedbackMessage: (String) -> Unit = {}
) {
    val state by selfUpdateManager.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showLogDialog by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = migrationBackupManager.exportToUri(uri)
                onFeedbackMessage(res.getOrElse { it.message ?: "Backup export failed." })
            }
        }
    }

    if (state.showUpdateDialog) {
        val candidate = state.candidate
        AlertDialog(
            onDismissRequest = { selfUpdateManager.dismissDialog() },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdateAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = candidate?.let { "A2Z DroidHub ${it.versionName}" } ?: "A2Z DroidHub Update",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    if (candidate != null) {
                        SubtleStatusChip(if (candidate.isPrerelease) "${candidate.flavorLabel} · Beta" else candidate.flavorLabel)
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val (installedName, installedCode) = remember { selfUpdateManager.getInstalledVersionInfo() }
                    if (candidate != null) {
                        Text(
                            text = "Installed: $installedName ($installedCode)  ->  New: ${candidate.versionName} (${candidate.versionCode})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        val sizeText = Formatter.formatShortFileSize(context, candidate.assetSizeBytes)
                        Text(
                            text = "Package: ${candidate.assetName} ($sizeText)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Release Notes",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = candidate.releaseNotes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else if (state.statusMessage.isNotBlank()) {
                        Text(
                            text = state.statusMessage,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    if (state.stage == SelfUpdateStage.DOWNLOADING) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            LinearProgressIndicator(
                                progress = { state.downloadProgress },
                                modifier = Modifier.fillMaxWidth()
                            )
                            val dl = Formatter.formatShortFileSize(context, state.downloadedBytes)
                            val tot = if (state.totalBytes > 0L) Formatter.formatShortFileSize(context, state.totalBytes) else "..."
                            Text(
                                text = "Downloading $dl / $tot (${(state.downloadProgress * 100).toInt()}%)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else if (state.stage == SelfUpdateStage.VERIFYING || state.stage == SelfUpdateStage.INSTALLING) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Text(
                                text = state.statusMessage,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    state.verification?.let { report ->
                        VerificationTicksCard(report = report)
                    }

                    if (state.stage == SelfUpdateStage.FAILED || state.failureType != SelfUpdateFailureType.NONE) {
                        FailureGuidanceCard(
                            failureType = state.failureType,
                            detail = state.statusMessage,
                            verification = state.verification,
                            shizukuReady = selfUpdateManager.isShizukuReady(),
                            onRetry = { selfUpdateManager.retryInstall() },
                            onOpenPlayProtectGuide = { selfUpdateManager.openPlayProtectSheet() },
                            onInstallViaPro = { selfUpdateManager.launchProInstall() },
                            onOpenMigrationAssistant = { selfUpdateManager.openMigrationAssistant() }
                        )
                    }

                    if (state.stage == SelfUpdateStage.SUCCEEDED) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = state.statusMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    if (com.example.core.flavor.FlavorFeatures.isFullVersion && state.stage != SelfUpdateStage.SUCCEEDED) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "The Lite build installs more smoothly. It has no SMS, notification or accessibility tools.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                FilledTonalButton(
                                    enabled = state.stage != SelfUpdateStage.DOWNLOADING &&
                                        state.stage != SelfUpdateStage.VERIFYING &&
                                        state.stage != SelfUpdateStage.INSTALLING,
                                    onClick = { selfUpdateManager.switchToLiteBuild() },
                                    modifier = Modifier.fillMaxWidth().testTag("self_update_switch_to_lite_btn")
                                ) {
                                    Text("Switch to Lite")
                                }
                            }
                        }
                    }

                    if (state.installLog.isNotEmpty()) {
                        TextButton(
                            onClick = { showLogDialog = true },
                            modifier = Modifier.testTag("self_update_view_log_btn")
                        ) {
                            Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Install log (${state.installLog.size})")
                        }
                    }
                }
            },
            confirmButton = {
                val busy = state.stage == SelfUpdateStage.DOWNLOADING ||
                    state.stage == SelfUpdateStage.VERIFYING ||
                    state.stage == SelfUpdateStage.INSTALLING
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = { selfUpdateManager.openReleaseOnGitHub() },
                        modifier = Modifier.testTag("self_update_github_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("GitHub")
                    }
                    if (candidate != null && state.stage != SelfUpdateStage.SUCCEEDED) {
                        Button(
                            enabled = !busy,
                            onClick = {
                                if (state.stage == SelfUpdateStage.FAILED) {
                                    selfUpdateManager.retryInstall()
                                } else {
                                    selfUpdateManager.downloadAndVerifySelected()
                                }
                            },
                            modifier = Modifier.testTag("self_update_now_btn")
                        ) {
                            Text(
                                when {
                                    state.stage == SelfUpdateStage.FAILED -> "Retry"
                                    state.stage == SelfUpdateStage.READY_TO_INSTALL -> "Install now"
                                    else -> "Update now"
                                }
                            )
                        }
                    }
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (state.candidate != null) {
                        TextButton(
                            onClick = { selfUpdateManager.skipCurrentVersion() },
                            modifier = Modifier.testTag("self_update_skip_btn")
                        ) {
                            Text("Skip this version")
                        }
                    }
                    TextButton(
                        onClick = { selfUpdateManager.remindLater() },
                        modifier = Modifier.testTag("self_update_later_btn")
                    ) {
                        Text("Remind me later")
                    }
                }
            }
        )
    }

    if (state.hasPendingUserAction) {
        AlertDialog(
            onDismissRequest = { selfUpdateManager.dismissPendingUserAction() },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.SystemUpdateAlt, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Confirm update in place", style = MaterialTheme.typography.titleLarge)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Android needs one quick tap to confirm replacing A2Z DroidHub with the verified update. Your settings, saved apps, notes, and tools stay untouched.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Once A2Z DroidHub installs an update itself, future updates on Android 12+ can complete with little or no prompt.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { selfUpdateManager.proceedWithPendingUserAction() },
                    modifier = Modifier.testTag("self_update_confirm_system_prompt_btn")
                ) {
                    Text("Continue")
                }
            },
            dismissButton = {
                TextButton(onClick = { selfUpdateManager.dismissPendingUserAction() }) {
                    Text("Not now")
                }
            }
        )
    }

    if (state.showMigrationAssistant) {
        MigrationAssistantDialog(
            verification = state.verification,
            onExportJson = {
                exportLauncher.launch(selfUpdateManager.suggestedMigrationFileName())
            },
            onOpenUninstall = { selfUpdateManager.openSystemUninstall() },
            onDismiss = { selfUpdateManager.dismissMigrationAssistant() }
        )
    }

    if (state.showPlayProtectSheet) {
        PlayProtectBlockedSheet(
            title = "Play Protect blocked self-update",
            subtitle = state.statusMessage.takeIf { it.isNotBlank() },
            onRetry = { selfUpdateManager.retryInstall() },
            onDismiss = { selfUpdateManager.dismissPlayProtectSheet() }
        )
    }

    if (showLogDialog) {
        SelfUpdateInstallLogDialog(
            entries = state.installLog,
            onClear = { selfUpdateManager.clearInstallLog() },
            onDismiss = { showLogDialog = false }
        )
    }
}

@Composable
private fun VerificationTicksCard(report: SelfUpdateVerificationReport) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Pre-Install Verification",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            VerificationRow(
                ok = report.sha256Status == Sha256CheckStatus.VERIFIED,
                warnOnly = report.sha256Status == Sha256CheckStatus.MISSING_CHECKSUMS,
                label = when (report.sha256Status) {
                    Sha256CheckStatus.VERIFIED -> "SHA-256 checksum verified"
                    Sha256CheckStatus.MISSING_CHECKSUMS -> "SHA256SUMS.txt not attached (archive checked)"
                    Sha256CheckStatus.MISMATCH -> "SHA-256 checksum mismatch"
                }
            )
            VerificationRow(
                ok = report.packageNameMatches,
                label = if (report.packageNameMatches) "Package ID matches (${report.parsedPackageName})" else "Package ID mismatch (${report.parsedPackageName ?: "unknown"})"
            )
            VerificationRow(
                ok = report.versionNewer,
                label = "Version ${report.archiveVersionName ?: "?"} (${report.archiveVersionCode}) > ${report.installedVersionCode}"
            )
            VerificationRow(
                ok = report.fitsPhone,
                label = "Fits device (minSdk ${report.minSdkRequired}, ABIs: ${report.supportedAbisInApk.ifEmpty { listOf("universal") }.joinToString()})"
            )
            VerificationRow(
                ok = report.sameSigningKey,
                label = if (report.sameSigningKey) {
                    "Signing key matches (${report.installedKeyShort})"
                } else {
                    "Different key: installed ${report.installedKeyShort} vs APK ${report.apkKeyShort}"
                }
            )
        }
    }
}

@Composable
private fun VerificationRow(
    ok: Boolean,
    warnOnly: Boolean = false,
    label: String
) {
    val icon = when {
        ok -> Icons.Rounded.CheckCircle
        warnOnly -> Icons.Rounded.Info
        else -> Icons.Rounded.ErrorOutline
    }
    val tint = when {
        ok -> MaterialTheme.colorScheme.primary
        warnOnly -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.error
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = if (ok || warnOnly) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error
        )
    }
}

@Composable
private fun FailureGuidanceCard(
    failureType: SelfUpdateFailureType,
    detail: String,
    verification: SelfUpdateVerificationReport?,
    shizukuReady: Boolean,
    onRetry: () -> Unit,
    onOpenPlayProtectGuide: () -> Unit,
    onInstallViaPro: () -> Unit,
    onOpenMigrationAssistant: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = failureType.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
            if (detail.isNotBlank()) {
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
            if (failureType == SelfUpdateFailureType.DIFFERENT_SIGNING_KEY && verification != null) {
                Text(
                    text = "Installed key: ${verification.installedKeyShort}  |  Update key: ${verification.apkKeyShort}",
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
            if (failureType.plainFix.isNotBlank()) {
                Text(
                    text = failureType.plainFix,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }

            when (failureType) {
                SelfUpdateFailureType.DIFFERENT_SIGNING_KEY -> {
                    Button(
                        onClick = onOpenMigrationAssistant,
                        modifier = Modifier.fillMaxWidth().testTag("self_update_migration_btn")
                    ) {
                        Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Open Migration Assistant")
                    }
                }
                SelfUpdateFailureType.PLAY_PROTECT_BLOCKED -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilledTonalButton(
                            onClick = onOpenPlayProtectGuide,
                            modifier = Modifier.fillMaxWidth().testTag("self_update_pp_guide_btn")
                        ) {
                            Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Play Protect step-by-step fix")
                        }
                        if (shizukuReady) {
                            Button(
                                onClick = onInstallViaPro,
                                modifier = Modifier.fillMaxWidth().testTag("self_update_pro_skip_btn")
                            ) {
                                Text("Install skipping scan once (Pro)")
                            }
                        }
                    }
                }
                else -> {
                    OutlinedButton(
                        onClick = onRetry,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Try again")
                    }
                }
            }
        }
    }
}

@Composable
fun MigrationAssistantDialog(
    verification: SelfUpdateVerificationReport?,
    onExportJson: () -> Unit,
    onOpenUninstall: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Signing-Key Migration Assistant", style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (verification != null && !verification.sameSigningKey) {
                    Text(
                        text = "Installed key ${verification.installedKeyShort} differs from release APK key ${verification.apkKeyShort}. Android requires uninstalling the old build before installing one signed with a new key.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                } else {
                    Text(
                        text = "Move all your settings, notes, clipboard, DNS rules, saved apps, and Edge Panel layout to a new build signed with another key.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Step 1 · Export complete JSON backup", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelLarge)
                        Text(
                            "Saves settings, notes, clipboard, DNS & automation rules, saved apps, and Edge Panel layout to your Downloads/Documents.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onExportJson,
                            modifier = Modifier.fillMaxWidth().testTag("migration_export_json_btn")
                        ) {
                            Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export migration backup (.json)")
                        }
                    }
                }

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Step 2 · Uninstall this build & install the new APK", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelLarge)
                        Text(
                            "After saving your backup JSON above, uninstall the current build, install the downloaded update APK from Files/GitHub, then open it.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FilledTonalButton(
                            onClick = onOpenUninstall,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("migration_uninstall_btn")
                        ) {
                            Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open Uninstall Screen")
                        }
                    }
                }

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Step 3 · Tap 'Restore backup' on first launch", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelLarge)
                        Text(
                            "The new A2Z DroidHub build shows a 'Restore backup' card right on the Dashboard and in Settings -> About & Community.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun SelfUpdateInstallLogDialog(
    entries: List<SelfUpdateInstallLogEntry>,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Self-Update Install Log") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (entries.isEmpty()) {
                    Text(
                        "No self-update install attempts recorded yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    val fmt = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }
                    entries.forEachIndexed { idx, entry ->
                        if (idx > 0) HorizontalDivider()
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${entry.versionName} (${entry.versionCode}) · ${entry.status}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = fmt.format(Date(entry.timestampMs)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (entry.failureType != SelfUpdateFailureType.NONE) {
                                Text(
                                    text = "Type: ${entry.failureType.title}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            Text(
                                text = entry.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
        dismissButton = {
            if (entries.isNotEmpty()) {
                TextButton(onClick = onClear) { Text("Clear log") }
            }
        }
    )
}

@Composable
fun FirstRunRestoreCard(
    onRestoreClick: () -> Unit,
    onDismissClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    CleanCard(modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Restore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Migrating from an older build?",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Restore your settings, notes, clipboard, DNS rules, saved apps & Edge Panel layout.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismissClick,
                    modifier = Modifier.testTag("first_run_restore_dismiss_btn")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Dismiss restore prompt")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onRestoreClick,
                    modifier = Modifier.testTag("first_run_restore_backup_btn")
                ) {
                    Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Restore backup")
                }
                TextButton(onClick = onDismissClick) {
                    Text("Not now")
                }
            }
        }
    }
}
