package com.example.feature.selfupdate

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.provider.Settings
import androidx.work.WorkManager
import com.example.core.flavor.FlavorFeatures
import com.example.core.version.ReleaseVersioning
import com.example.data.local.PreferencesRepository
import com.example.data.remote.GitHubReleaseDto
import com.example.feature.shizuku.ShizukuManager
import com.example.feature.shizuku.ShizukuStatus
import com.example.feature.store.ShizukuInstallerHelper
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.DateFormat
import java.util.Date
import javax.inject.Inject
import javax.inject.Singleton

@EntryPoint
@InstallIn(SingletonComponent::class)
interface SelfUpdateEntryPoint {
    fun selfUpdateManager(): SelfUpdateManager
    fun selfUpdatePreferences(): SelfUpdatePreferences
    fun preferencesRepository(): PreferencesRepository
    fun edgePanelPreferences(): com.example.feature.tools.edgepanel.EdgePanelPreferences
    fun automationScheduler(): com.example.feature.automation.AutomationScheduler
}

sealed interface BackgroundUpdateOutcome {
    data object Skipped : BackgroundUpdateOutcome
    data object UpToDate : BackgroundUpdateOutcome
    data class NotifyOnlyAvailable(val candidate: SelfUpdateCandidate) : BackgroundUpdateOutcome
    data class ReadyToInstall(val candidate: SelfUpdateCandidate) : BackgroundUpdateOutcome
    data class AutoInstallStarted(val candidate: SelfUpdateCandidate) : BackgroundUpdateOutcome
    data class Failed(val detail: String) : BackgroundUpdateOutcome
}

class SelfUpdateInstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val statusMessage = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)

        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            @Suppress("DEPRECATION")
            val confirmIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
            } else {
                intent.getParcelableExtra(Intent.EXTRA_INTENT)
            }
            val pendingResult = goAsync()
            val appContext = context.applicationContext
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val mgr = EntryPointAccessors.fromApplication(
                        appContext,
                        SelfUpdateEntryPoint::class.java
                    ).selfUpdateManager()
                    mgr.handlePendingUserAction(confirmIntent)
                } finally {
                    pendingResult.finish()
                }
            }
            return
        }

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val mgr = EntryPointAccessors.fromApplication(
                    appContext,
                    SelfUpdateEntryPoint::class.java
                ).selfUpdateManager()
                mgr.handleInstallCallback(status, statusMessage)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

@Singleton
class SelfUpdateManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val okHttpClient: OkHttpClient,
    private val moshi: Moshi,
    private val preferencesRepository: PreferencesRepository,
    private val selfUpdatePreferences: SelfUpdatePreferences,
    private val migrationBackupManager: MigrationBackupManager
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _uiState = MutableStateFlow(SelfUpdateUiState())
    val uiState: StateFlow<SelfUpdateUiState> = _uiState.asStateFlow()

    @Volatile
    private var pendingConfirmIntent: Intent? = null

    private val releaseListType = Types.newParameterizedType(List::class.java, GitHubReleaseDto::class.java)

    init {
        scope.launch {
            selfUpdatePreferences.snapshotFlow.collectLatest { snap ->
                _uiState.update { cur ->
                    cur.copy(
                        mode = snap.mode,
                        wifiOnly = snap.wifiOnly,
                        chargingOnly = snap.chargingOnly,
                        includeBeta = snap.includeBeta,
                        lastCheckedMs = snap.lastCheckMs,
                        installLog = snap.installLog
                    )
                }
            }
        }
    }

    fun getInstalledVersionInfo(): Pair<String, Int> {
        val pkgInfo = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
        }.getOrNull()
        val versionName = pkgInfo?.versionName ?: com.example.BuildConfig.VERSION_NAME
        val versionCode = if (pkgInfo != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pkgInfo.longVersionCode.toInt()
        } else {
            @Suppress("DEPRECATION")
            pkgInfo?.versionCode ?: com.example.BuildConfig.VERSION_CODE
        }
        return versionName to versionCode
    }

    /**
     * Checks at app start (throttled to at most every 6 hours) respecting update mode,
     * Offline mode, Wi-Fi only, and Only while charging constraints.
     */
    suspend fun checkIfDueOnAppStart(): SelfUpdateCandidate? {
        val appPrefs = runCatching { preferencesRepository.getSnapshot() }.getOrNull()
        if (appPrefs?.offlineModeEnabled == true) return null

        val snap = selfUpdatePreferences.getSnapshot()
        if (snap.mode == SelfUpdateMode.OFF) return null

        val now = System.currentTimeMillis()
        if (snap.lastCheckMs > 0L && (now - snap.lastCheckMs) < APP_START_COOLDOWN_MS) {
            return null
        }
        if (!meetsNetworkAndPowerConstraints(snap.wifiOnly, snap.chargingOnly)) {
            return null
        }

        val outcome = runBackgroundUpdateCycle(isAppStart = true)
        return when (outcome) {
            is BackgroundUpdateOutcome.NotifyOnlyAvailable -> {
                _uiState.update { it.copy(showUpdateDialog = true) }
                outcome.candidate
            }
            is BackgroundUpdateOutcome.ReadyToInstall -> {
                if (appPrefs?.updateNotificationsEnabled != false) {
                    SelfUpdateWorker.postUpdateReadyNotification(context, outcome.candidate)
                }
                _uiState.update { it.copy(showUpdateDialog = true) }
                outcome.candidate
            }
            is BackgroundUpdateOutcome.AutoInstallStarted -> outcome.candidate
            else -> null
        }
    }

    suspend fun checkNow(manual: Boolean = true): SelfUpdateCandidate? {
        return checkNowInternal(
            manual = manual,
            targetFullFlavor = FlavorFeatures.isFullVersion,
            allowSameVersion = false
        )
    }

    /**
     * Runs the full automatic update cycle used by WorkManager (twice daily) and app start (6h max).
     */
    suspend fun runBackgroundUpdateCycle(isAppStart: Boolean = false): BackgroundUpdateOutcome =
        withContext(Dispatchers.IO) {
            val appPrefs = runCatching { preferencesRepository.getSnapshot() }.getOrNull()
            if (appPrefs?.offlineModeEnabled == true) return@withContext BackgroundUpdateOutcome.Skipped

            val snap = selfUpdatePreferences.getSnapshot()
            if (snap.mode == SelfUpdateMode.OFF) return@withContext BackgroundUpdateOutcome.Skipped
            if (!meetsNetworkAndPowerConstraints(snap.wifiOnly, snap.chargingOnly)) {
                return@withContext BackgroundUpdateOutcome.Skipped
            }

            val candidate = checkNowInternal(
                manual = false,
                targetFullFlavor = FlavorFeatures.isFullVersion,
                allowSameVersion = false
            ) ?: return@withContext BackgroundUpdateOutcome.UpToDate

            if (candidate.versionCode == snap.skippedVersionCode) {
                return@withContext BackgroundUpdateOutcome.Skipped
            }

            if (snap.mode == SelfUpdateMode.NOTIFY_ONLY) {
                return@withContext BackgroundUpdateOutcome.NotifyOnlyAvailable(candidate)
            }

            // DOWNLOAD_WIFI_ASK or INSTALL_AUTO: check if already downloaded & verified on disk
            val existingFile = snap.readyApkPath.takeIf { it.isNotBlank() }?.let(::File)
            val alreadyVerified = snap.readyVersionCode == candidate.versionCode &&
                existingFile != null && existingFile.exists()

            val apkFile: File
            val report: SelfUpdateVerificationReport
            if (alreadyVerified && existingFile != null) {
                apkFile = existingFile
                report = SelfUpdateVerifier.inspectAndVerifyApk(
                    context = context,
                    apkFile = apkFile,
                    expectedSha256 = null,
                    allowSameVersion = false
                )
            } else {
                val dl = downloadAndVerifySync(candidate, allowSameVersion = false)
                if (dl == null) {
                    return@withContext BackgroundUpdateOutcome.Failed(_uiState.value.statusMessage)
                }
                apkFile = dl.first
                report = dl.second
            }

            if (!report.allPassed) {
                return@withContext BackgroundUpdateOutcome.Failed(report.errorReason ?: report.failureType.title)
            }

            selfUpdatePreferences.saveReadyDownloadedApk(candidate, apkFile.absolutePath)
            _uiState.update {
                it.copy(
                    stage = SelfUpdateStage.READY_TO_INSTALL,
                    candidate = candidate,
                    cachedApkPath = apkFile.absolutePath,
                    verification = report,
                    failureType = SelfUpdateFailureType.NONE,
                    statusMessage = "Update ${candidate.versionName} verified and ready to install."
                )
            }

            if (snap.mode == SelfUpdateMode.INSTALL_AUTO) {
                val shizukuReady = isShizukuReady()
                val (silentAllowed, _) = SelfUpdateVerifier.evaluateSilentUpdateSupport(context, shizukuReady)
                if (shizukuReady) {
                    val ok = installViaProSync(candidate, apkFile, fromUserScreen = false)
                    if (ok) return@withContext BackgroundUpdateOutcome.AutoInstallStarted(candidate)
                } else if (silentAllowed) {
                    val committed = commitPackageInstallerSession(
                        candidate = candidate,
                        apkFile = apkFile,
                        fromUserScreen = false
                    )
                    if (committed) {
                        return@withContext BackgroundUpdateOutcome.AutoInstallStarted(candidate)
                    }
                }
            }

            BackgroundUpdateOutcome.ReadyToInstall(candidate)
        }

    /**
     * Called when the user taps an "Update ready: tap to install" notification.
     * Restores the pre-downloaded verified APK directly so no re-download is needed.
     */
    suspend fun openPromptFromNotification() = withContext(Dispatchers.IO) {
        val snap = selfUpdatePreferences.getSnapshot()
        val (_, installedCode) = getInstalledVersionInfo()
        val readyFile = snap.readyApkPath.takeIf { it.isNotBlank() }?.let(::File)
        if (snap.readyVersionCode > installedCode && readyFile != null && readyFile.exists()) {
            val report = SelfUpdateVerifier.inspectAndVerifyApk(
                context = context,
                apkFile = readyFile,
                expectedSha256 = null,
                allowSameVersion = false
            )
            if (report.allPassed) {
                val readyCandidate = SelfUpdateCandidate(
                    tagName = "v${snap.readyVersionName}",
                    versionName = snap.readyVersionName,
                    versionCode = snap.readyVersionCode,
                    isPrerelease = false,
                    releaseNotes = snap.readyReleaseNotes.ifBlank { "Verified update ready to install." },
                    releaseUrl = snap.readyReleaseUrl.ifBlank { SelfUpdateVerifier.RELEASES_WEB_URL },
                    publishedAt = "",
                    assetName = snap.readyAssetName.ifBlank { readyFile.name },
                    assetDownloadUrl = "",
                    assetSizeBytes = readyFile.length(),
                    checksumsUrl = null,
                    flavorLabel = if (FlavorFeatures.isFullVersion) "Full" else "Lite"
                )
                _uiState.update {
                    it.copy(
                        stage = SelfUpdateStage.READY_TO_INSTALL,
                        candidate = readyCandidate,
                        cachedApkPath = readyFile.absolutePath,
                        verification = report,
                        failureType = SelfUpdateFailureType.NONE,
                        statusMessage = "Update ${readyCandidate.versionName} is downloaded, verified, and ready to install.",
                        showUpdateDialog = true
                    )
                }
                return@withContext
            }
        }
        _uiState.update { it.copy(showUpdateDialog = true) }
        if (_uiState.value.candidate == null) {
            checkNow(manual = true)
        }
    }

    private suspend fun fetchReleasesFromGitHub(): Pair<List<GitHubReleaseDto>, String?> = withContext(Dispatchers.IO) {
        val appPrefs = runCatching { preferencesRepository.getSnapshot() }.getOrNull()
        if (appPrefs?.offlineModeEnabled == true) {
            return@withContext emptyList<GitHubReleaseDto>() to
                "Offline mode is enabled. Turn off Offline mode in Settings to check GitHub releases."
        }

        val snap = selfUpdatePreferences.getSnapshot()
        val token = runCatching { preferencesRepository.getDecryptedGitHubToken() }.getOrNull()
            ?.takeIf { it.isNotBlank() }

        val reqBuilder = Request.Builder()
            .url(SelfUpdateVerifier.RELEASES_API_URL)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "A2Z-DroidHub-SelfUpdater")
        if (snap.etag.isNotBlank() && snap.cachedReleasesJson.isNotBlank()) {
            reqBuilder.header("If-None-Match", snap.etag)
        }
        if (token != null) {
            reqBuilder.header("Authorization", "Bearer $token")
        }

        val rawJson: String = runCatching {
            okHttpClient.newCall(reqBuilder.build()).execute().use { resp ->
                val code = resp.code
                val remaining = resp.header("X-RateLimit-Remaining")
                val resetEpoch = resp.header("X-RateLimit-Reset")
                val newEtag = resp.header("ETag")
                when (code) {
                    304 -> {
                        selfUpdatePreferences.saveFetchCache(
                            checkMs = System.currentTimeMillis(),
                            etag = newEtag ?: snap.etag,
                            cachedJson = null
                        )
                        snap.cachedReleasesJson
                    }
                    200 -> {
                        val body = resp.body?.string().orEmpty()
                        selfUpdatePreferences.saveFetchCache(
                            checkMs = System.currentTimeMillis(),
                            etag = newEtag.orEmpty(),
                            cachedJson = body
                        )
                        body
                    }
                    403, 429 -> {
                        return@withContext emptyList<GitHubReleaseDto>() to
                            SelfUpdateVerifier.formatRateLimitError(remaining, resetEpoch)
                    }
                    else -> {
                        return@withContext emptyList<GitHubReleaseDto>() to
                            "GitHub returned HTTP $code while checking releases."
                    }
                }
            }
        }.getOrElse { err ->
            return@withContext emptyList<GitHubReleaseDto>() to
                "Network error while checking updates: ${err.message ?: "Unable to connect"}"
        }

        val adapter = moshi.adapter<List<GitHubReleaseDto>>(releaseListType)
        val releases = runCatching { adapter.fromJson(rawJson) }.getOrNull().orEmpty()
        releases to null
    }

    private suspend fun checkNowInternal(
        manual: Boolean,
        targetFullFlavor: Boolean,
        allowSameVersion: Boolean
    ): SelfUpdateCandidate? = withContext(Dispatchers.IO) {
        val snap = selfUpdatePreferences.getSnapshot()
        _uiState.update {
            it.copy(
                stage = SelfUpdateStage.CHECKING,
                failureType = SelfUpdateFailureType.NONE,
                isSwitchingToLite = !targetFullFlavor && FlavorFeatures.isFullVersion,
                statusMessage = if (!targetFullFlavor && FlavorFeatures.isFullVersion) {
                    "Looking up Lite release on GitHub..."
                } else {
                    "Checking GitHub releases..."
                }
            )
        }

        val (releases, fetchError) = fetchReleasesFromGitHub()
        if (fetchError != null) {
            _uiState.update {
                it.copy(
                    stage = SelfUpdateStage.FAILED,
                    failureType = SelfUpdateFailureType.NETWORK_OR_RATE_LIMIT,
                    statusMessage = fetchError
                )
            }
            return@withContext null
        }

        val (_, installedCode) = getInstalledVersionInfo()
        val candidate = SelfUpdateVerifier.selectBestUpdate(
            releases = releases,
            installedVersionCode = installedCode,
            includeBeta = snap.includeBeta,
            isFullFlavor = targetFullFlavor,
            allowSameVersion = allowSameVersion
        )

        if (candidate == null) {
            _uiState.update {
                it.copy(
                    stage = SelfUpdateStage.UP_TO_DATE,
                    candidate = null,
                    verification = null,
                    failureType = SelfUpdateFailureType.NONE,
                    isSwitchingToLite = false,
                    statusMessage = "You are on the latest ${if (targetFullFlavor) "Full" else "Lite"} release."
                )
            }
            return@withContext null
        }

        _uiState.update {
            it.copy(
                stage = SelfUpdateStage.UPDATE_AVAILABLE,
                candidate = candidate,
                verification = null,
                cachedApkPath = null,
                failureType = SelfUpdateFailureType.NONE,
                statusMessage = if (!targetFullFlavor && FlavorFeatures.isFullVersion) {
                    "Lite build ${candidate.versionName} is ready to download and install."
                } else {
                    "Update ${candidate.versionName} (${candidate.flavorLabel}) is available."
                },
                showUpdateDialog = if (manual) true else it.showUpdateDialog
            )
        }
        candidate
    }

    /**
     * Allows Full-build users to switch smoothly to the Lite APK (same package ID & signing key).
     */
    fun switchToLiteBuild() {
        if (!FlavorFeatures.isFullVersion) return
        scope.launch {
            val candidate = checkNowInternal(
                manual = true,
                targetFullFlavor = false,
                allowSameVersion = true
            ) ?: return@launch
            downloadAndVerifySelected(allowSameVersion = true)
        }
    }

    fun downloadAndVerifySelected(allowSameVersion: Boolean = _uiState.value.isSwitchingToLite) {
        val candidate = _uiState.value.candidate ?: return
        scope.launch {
            // If already downloaded & verified on disk, install directly without re-downloading
            val existingPath = _uiState.value.cachedApkPath
            if (existingPath != null && File(existingPath).exists() && _uiState.value.verification?.allPassed == true) {
                launchStandardInstall(fromUserScreen = true)
                return@launch
            }
            val result = downloadAndVerifySync(candidate, allowSameVersion = allowSameVersion) ?: return@launch
            val (apkFile, report) = result
            if (!report.allPassed) return@launch

            selfUpdatePreferences.saveReadyDownloadedApk(candidate, apkFile.absolutePath)
            _uiState.update {
                it.copy(
                    stage = SelfUpdateStage.READY_TO_INSTALL,
                    cachedApkPath = apkFile.absolutePath,
                    verification = report,
                    failureType = SelfUpdateFailureType.NONE,
                    statusMessage = "Verified and ready to install."
                )
            }
            launchStandardInstall(fromUserScreen = true)
        }
    }

    private suspend fun downloadAndVerifySync(
        candidate: SelfUpdateCandidate,
        allowSameVersion: Boolean
    ): Pair<File, SelfUpdateVerificationReport>? = withContext(Dispatchers.IO) {
        val updatesDir = context.getExternalFilesDir("self_updates")
            ?: File(context.filesDir, "self_updates")
        if (!updatesDir.exists()) updatesDir.mkdirs()

        updatesDir.listFiles()?.forEach { f ->
            if (f.name != candidate.assetName && f.name.endsWith(".apk")) {
                runCatching { f.delete() }
            }
        }

        val apkFile = File(updatesDir, candidate.assetName)
        val tmpFile = File(updatesDir, "${candidate.assetName}.part")

        _uiState.update {
            it.copy(
                stage = SelfUpdateStage.DOWNLOADING,
                downloadProgress = 0f,
                downloadedBytes = 0L,
                totalBytes = candidate.assetSizeBytes,
                verification = null,
                failureType = SelfUpdateFailureType.NONE,
                statusMessage = "Downloading ${candidate.assetName}..."
            )
        }

        val expectedSha = candidate.checksumsUrl?.let { url ->
            runCatching {
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "A2Z-DroidHub-SelfUpdater")
                    .build()
                okHttpClient.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        SelfUpdateVerifier.parseSha256Sums(resp.body?.string(), candidate.assetName)
                    } else null
                }
            }.getOrNull()
        }

        val downloadResult = runCatching {
            val req = Request.Builder()
                .url(candidate.assetDownloadUrl)
                .header("User-Agent", "A2Z-DroidHub-SelfUpdater")
                .build()
            okHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    error("HTTP ${resp.code} downloading ${candidate.assetName}")
                }
                val body = resp.body ?: error("Empty APK response body")
                val total = body.contentLength().takeIf { it > 0L } ?: candidate.assetSizeBytes
                var downloaded = 0L
                body.byteStream().use { input ->
                    FileOutputStream(tmpFile).use { output ->
                        val buf = ByteArray(32 * 1024)
                        var read: Int
                        while (input.read(buf).also { read = it } != -1) {
                            output.write(buf, 0, read)
                            downloaded += read
                            val pct = if (total > 0L) (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                            _uiState.update { st ->
                                st.copy(
                                    downloadProgress = pct,
                                    downloadedBytes = downloaded,
                                    totalBytes = total
                                )
                            }
                        }
                    }
                }
            }
            if (apkFile.exists()) apkFile.delete()
            if (!tmpFile.renameTo(apkFile)) {
                tmpFile.copyTo(apkFile, overwrite = true)
                tmpFile.delete()
            }
        }

        if (downloadResult.isFailure) {
            runCatching { tmpFile.delete() }
            val err = downloadResult.exceptionOrNull()
            val msg = "Download failed: ${err?.message ?: "Connection error"}"
            selfUpdatePreferences.appendLog(
                SelfUpdateInstallLogEntry(
                    timestampMs = System.currentTimeMillis(),
                    versionName = candidate.versionName,
                    versionCode = candidate.versionCode,
                    status = "DOWNLOAD_FAILED",
                    failureType = SelfUpdateFailureType.NETWORK_OR_RATE_LIMIT,
                    detail = msg
                )
            )
            _uiState.update {
                it.copy(
                    stage = SelfUpdateStage.FAILED,
                    failureType = SelfUpdateFailureType.NETWORK_OR_RATE_LIMIT,
                    statusMessage = msg
                )
            }
            return@withContext null
        }

        _uiState.update {
            it.copy(
                stage = SelfUpdateStage.VERIFYING,
                cachedApkPath = apkFile.absolutePath,
                statusMessage = "Verifying SHA-256, package, ABI & signing certificate..."
            )
        }

        val report = SelfUpdateVerifier.inspectAndVerifyApk(
            context = context,
            apkFile = apkFile,
            expectedSha256 = expectedSha,
            allowSameVersion = allowSameVersion
        )

        if (!report.allPassed) {
            selfUpdatePreferences.appendLog(
                SelfUpdateInstallLogEntry(
                    timestampMs = System.currentTimeMillis(),
                    versionName = candidate.versionName,
                    versionCode = candidate.versionCode,
                    status = "VERIFICATION_FAILED",
                    failureType = report.failureType,
                    detail = report.errorReason ?: report.failureType.title
                )
            )
            _uiState.update {
                it.copy(
                    stage = SelfUpdateStage.FAILED,
                    verification = report,
                    failureType = report.failureType,
                    statusMessage = report.errorReason ?: report.failureType.title,
                    showMigrationAssistant = report.failureType == SelfUpdateFailureType.DIFFERENT_SIGNING_KEY
                )
            }
            return@withContext apkFile to report
        }

        apkFile to report
    }

    fun launchStandardInstall(fromUserScreen: Boolean = true) {
        val candidate = _uiState.value.candidate ?: return
        val apkPath = _uiState.value.cachedApkPath ?: return
        val apkFile = File(apkPath)
        if (!apkFile.exists()) {
            _uiState.update {
                it.copy(
                    stage = SelfUpdateStage.FAILED,
                    failureType = SelfUpdateFailureType.CORRUPTED_FILE,
                    statusMessage = "Downloaded APK file is no longer cached. Tap Retry to download again."
                )
            }
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }
            _uiState.update {
                it.copy(
                    stage = SelfUpdateStage.FAILED,
                    failureType = SelfUpdateFailureType.UNKNOWN,
                    statusMessage = "Allow 'Install unknown apps' for A2Z DroidHub in system settings, then tap Retry."
                )
            }
            return
        }

        scope.launch {
            commitPackageInstallerSession(candidate, apkFile, fromUserScreen)
        }
    }

    private suspend fun commitPackageInstallerSession(
        candidate: SelfUpdateCandidate,
        apkFile: File,
        fromUserScreen: Boolean
    ): Boolean = withContext(Dispatchers.IO) {
        selfUpdatePreferences.markPendingInstallMetadata(
            wasInUpdateScreen = fromUserScreen,
            versionName = candidate.versionName,
            releaseNotes = candidate.releaseNotes
        )

        _uiState.update {
            it.copy(
                stage = SelfUpdateStage.INSTALLING,
                failureType = SelfUpdateFailureType.NONE,
                hasPendingUserAction = false,
                statusMessage = "Installing update over existing version..."
            )
        }

        val commitResult = runCatching {
            val installer = context.packageManager.packageInstaller
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                setAppPackageName(context.packageName)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    setPackageSource(PackageInstaller.PACKAGE_SOURCE_STORE)
                }
            }
            val sessionId = installer.createSession(params)
            val session = installer.openSession(sessionId)
            try {
                session.openWrite("base.apk", 0, apkFile.length()).use { out ->
                    FileInputStream(apkFile).use { input ->
                        input.copyTo(out)
                    }
                    session.fsync(out)
                }
                val callbackIntent = Intent(context, SelfUpdateInstallReceiver::class.java).apply {
                    action = ACTION_SELF_UPDATE_INSTALL_STATUS
                }
                val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
                } else {
                    PendingIntent.FLAG_UPDATE_CURRENT
                }
                val pending = PendingIntent.getBroadcast(context, sessionId, callbackIntent, flags)
                session.commit(pending.intentSender)
            } catch (t: Throwable) {
                runCatching { session.abandon() }
                throw t
            } finally {
                session.close()
            }
        }

        if (commitResult.isFailure) {
            val msg = commitResult.exceptionOrNull()?.message ?: "Unable to start PackageInstaller session"
            selfUpdatePreferences.appendLog(
                SelfUpdateInstallLogEntry(
                    timestampMs = System.currentTimeMillis(),
                    versionName = candidate.versionName,
                    versionCode = candidate.versionCode,
                    status = "SESSION_ERROR",
                    failureType = SelfUpdateFailureType.UNKNOWN,
                    detail = msg
                )
            )
            _uiState.update {
                it.copy(
                    stage = SelfUpdateStage.FAILED,
                    failureType = SelfUpdateFailureType.UNKNOWN,
                    statusMessage = msg
                )
            }
            return@withContext false
        }

        true
    }

    /**
     * Handles PackageInstaller.STATUS_PENDING_USER_ACTION.
     * Shows a clear explanation screen first when the update dialog is visible,
     * or posts a single tap-to-install notification if running in the background.
     */
    suspend fun handlePendingUserAction(confirmIntent: Intent?) {
        if (confirmIntent == null) return
        pendingConfirmIntent = confirmIntent
        val candidate = _uiState.value.candidate
        selfUpdatePreferences.appendLog(
            SelfUpdateInstallLogEntry(
                timestampMs = System.currentTimeMillis(),
                versionName = candidate?.versionName ?: "update",
                versionCode = candidate?.versionCode ?: 0,
                status = "PENDING_USER_ACTION",
                failureType = SelfUpdateFailureType.NONE,
                detail = "Android requested 1-tap confirmation to finish updating in place."
            )
        )
        if (_uiState.value.showUpdateDialog) {
            _uiState.update {
                it.copy(
                    stage = SelfUpdateStage.READY_TO_INSTALL,
                    hasPendingUserAction = true,
                    statusMessage = "Android needs one quick tap to confirm replacing the app. Your data and settings stay intact."
                )
            }
        } else if (candidate != null) {
            _uiState.update {
                it.copy(
                    stage = SelfUpdateStage.READY_TO_INSTALL,
                    hasPendingUserAction = true
                )
            }
            val appPrefs = runCatching { preferencesRepository.getSnapshot() }.getOrNull()
            if (appPrefs?.updateNotificationsEnabled != false) {
                SelfUpdateWorker.postUpdateReadyNotification(context, candidate)
            }
        }
    }

    fun proceedWithPendingUserAction() {
        val intent = pendingConfirmIntent ?: return
        pendingConfirmIntent = null
        _uiState.update {
            it.copy(
                hasPendingUserAction = false,
                stage = SelfUpdateStage.INSTALLING,
                statusMessage = "Waiting for Android installer confirmation..."
            )
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }.onFailure { err ->
            _uiState.update {
                it.copy(
                    stage = SelfUpdateStage.FAILED,
                    failureType = SelfUpdateFailureType.UNKNOWN,
                    statusMessage = "Could not open Android confirmation dialog: ${err.message}"
                )
            }
        }
    }

    fun dismissPendingUserAction() {
        pendingConfirmIntent = null
        _uiState.update {
            it.copy(
                hasPendingUserAction = false,
                stage = SelfUpdateStage.READY_TO_INSTALL,
                statusMessage = "Update is verified and ready whenever you want to install."
            )
        }
    }

    fun launchProInstall() {
        val candidate = _uiState.value.candidate ?: return
        val apkPath = _uiState.value.cachedApkPath ?: return
        val apkFile = File(apkPath)
        if (!apkFile.exists()) return
        scope.launch {
            installViaProSync(candidate, apkFile, fromUserScreen = true)
        }
    }

    private suspend fun installViaProSync(
        candidate: SelfUpdateCandidate,
        apkFile: File,
        fromUserScreen: Boolean
    ): Boolean = withContext(Dispatchers.IO) {
        selfUpdatePreferences.markPendingInstallMetadata(
            wasInUpdateScreen = fromUserScreen,
            versionName = candidate.versionName,
            releaseNotes = candidate.releaseNotes
        )
        _uiState.update {
            it.copy(
                stage = SelfUpdateStage.INSTALLING,
                failureType = SelfUpdateFailureType.NONE,
                statusMessage = "Installing silently via Pro mode (Shizuku)..."
            )
        }
        val result = ShizukuInstallerHelper.installWithShizuku(
            context = context,
            apkFiles = listOf(apkFile),
            skipInstallScanPro = true
        )
        if (result.success) {
            selfUpdatePreferences.appendLog(
                SelfUpdateInstallLogEntry(
                    timestampMs = System.currentTimeMillis(),
                    versionName = candidate.versionName,
                    versionCode = candidate.versionCode,
                    status = "PRO_INSTALL_SUCCESS",
                    failureType = SelfUpdateFailureType.NONE,
                    detail = result.message
                )
            )
            _uiState.update {
                it.copy(
                    stage = SelfUpdateStage.SUCCEEDED,
                    failureType = SelfUpdateFailureType.NONE,
                    statusMessage = result.message
                )
            }
            true
        } else {
            val failure = if (result.stillBlockedByPlayProtect) {
                SelfUpdateFailureType.PLAY_PROTECT_BLOCKED
            } else {
                SelfUpdateVerifier.classifyInstallResult(
                    PackageInstaller.STATUS_FAILURE,
                    result.message
                )
            }
            selfUpdatePreferences.appendLog(
                SelfUpdateInstallLogEntry(
                    timestampMs = System.currentTimeMillis(),
                    versionName = candidate.versionName,
                    versionCode = candidate.versionCode,
                    status = "PRO_INSTALL_FAILED",
                    failureType = failure,
                    detail = result.message
                )
            )
            _uiState.update {
                it.copy(
                    stage = SelfUpdateStage.FAILED,
                    failureType = failure,
                    statusMessage = result.message,
                    showPlayProtectSheet = failure == SelfUpdateFailureType.PLAY_PROTECT_BLOCKED
                )
            }
            false
        }
    }

    suspend fun handleInstallCallback(status: Int, statusMessage: String?) {
        pendingConfirmIntent = null
        val candidate = _uiState.value.candidate
        val versionName = candidate?.versionName ?: "update"
        val versionCode = candidate?.versionCode ?: 0
        if (status == PackageInstaller.STATUS_SUCCESS) {
            selfUpdatePreferences.appendLog(
                SelfUpdateInstallLogEntry(
                    timestampMs = System.currentTimeMillis(),
                    versionName = versionName,
                    versionCode = versionCode,
                    status = "SUCCESS",
                    failureType = SelfUpdateFailureType.NONE,
                    detail = "Update installed cleanly over previous version."
                )
            )
            _uiState.update {
                it.copy(
                    stage = SelfUpdateStage.SUCCEEDED,
                    hasPendingUserAction = false,
                    failureType = SelfUpdateFailureType.NONE,
                    statusMessage = "Updated to $versionName successfully."
                )
            }
            return
        }

        val failureType = SelfUpdateVerifier.classifyInstallResult(status, statusMessage)
        val detail = statusMessage?.takeIf { it.isNotBlank() } ?: failureType.title
        selfUpdatePreferences.appendLog(
            SelfUpdateInstallLogEntry(
                timestampMs = System.currentTimeMillis(),
                versionName = versionName,
                versionCode = versionCode,
                status = "FAILED_$status",
                failureType = failureType,
                detail = detail
            )
        )
        _uiState.update {
            it.copy(
                stage = SelfUpdateStage.FAILED,
                hasPendingUserAction = false,
                failureType = failureType,
                statusMessage = detail,
                showPlayProtectSheet = failureType == SelfUpdateFailureType.PLAY_PROTECT_BLOCKED,
                showMigrationAssistant = failureType == SelfUpdateFailureType.DIFFERENT_SIGNING_KEY
            )
        }
    }

    /**
     * Diagnostics snapshot for Settings > About > Update test.
     */
    suspend fun buildSelfTestSnapshot(refreshRemote: Boolean = true): UpdateSelfTestSnapshot =
        withContext(Dispatchers.IO) {
            val (installedName, installedCode) = getInstalledVersionInfo()
            val certSha = SelfUpdateVerifier.getInstalledCertSha256(context)
            val (installerPkg, installerDisplay) = SelfUpdateVerifier.getInstallerInfo(context)
            val lastUpdateMs = SelfUpdateVerifier.getLastUpdateTimeMs(context)
            val canInstall = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
            } else true
            val hasNoActionPerm = SelfUpdateVerifier.hasUpdateWithoutUserActionPermission(context)
            val shizukuReady = isShizukuReady()
            val (silentAllowed, silentReason) = SelfUpdateVerifier.evaluateSilentUpdateSupport(context, shizukuReady)

            val snap = selfUpdatePreferences.getSnapshot()
            var remoteNote = "Using cached release metadata"
            val releases: List<GitHubReleaseDto> = if (refreshRemote) {
                val (fetched, err) = fetchReleasesFromGitHub()
                if (err != null) {
                    remoteNote = err
                    parseCachedReleases(snap.cachedReleasesJson)
                } else {
                    remoteNote = "Fetched ${fetched.size} releases from GitHub"
                    fetched
                }
            } else {
                parseCachedReleases(snap.cachedReleasesJson)
            }

            // Pick latest matching flavor (even if same version, so user sees what GitHub hosts)
            val latestAny = SelfUpdateVerifier.selectBestUpdate(
                releases = releases,
                installedVersionCode = 0,
                includeBeta = snap.includeBeta,
                isFullFlavor = FlavorFeatures.isFullVersion,
                allowSameVersion = true
            )

            // Signature match status from latest verification report if present
            val report = _uiState.value.verification
            val sigMatchStatus = when {
                report != null && report.sameSigningKey ->
                    "MATCH (${report.installedKeyShort} == ${report.apkKeyShort})"
                report != null && !report.sameSigningKey ->
                    "MISMATCH (installed ${report.installedKeyShort} vs APK ${report.apkKeyShort})"
                else -> "Ready to verify on APK download (installed key ${certSha.replace(":", "").take(8)})"
            }

            val fmt = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
            val last10Logs = snap.installLog.take(10).map { e ->
                val ts = if (e.timestampMs > 0L) fmt.format(Date(e.timestampMs)) else "-"
                "[$ts] ${e.versionName} (${e.versionCode}) · ${e.status} · ${e.detail}"
            }

            UpdateSelfTestSnapshot(
                installedVersionName = installedName,
                installedVersionCode = installedCode,
                installedFlavor = if (FlavorFeatures.isFullVersion) "Full" else "Lite",
                installedCertSha256 = certSha,
                installerPackage = installerPkg,
                installerDisplayName = installerDisplay,
                lastUpdateTimeMs = lastUpdateMs,
                canRequestPackageInstalls = canInstall,
                updateWithoutUserActionPermission = hasNoActionPerm,
                shizukuReady = shizukuReady,
                silentUpdateAllowed = silentAllowed,
                silentUpdateReason = silentReason,
                latestTagFound = latestAny?.tagName,
                latestVersionName = latestAny?.versionName,
                latestVersionCode = latestAny?.versionCode,
                assetChosen = latestAny?.assetName,
                signatureMatchStatus = sigMatchStatus,
                installLogLines = last10Logs,
                checkedAtMs = System.currentTimeMillis(),
                remoteCheckNote = remoteNote
            )
        }

    fun formatSelfTestReport(s: UpdateSelfTestSnapshot): String = buildString {
        val fmt = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
        appendLine("A2Z DroidHub — Update Self-Test")
        appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE}, API ${Build.VERSION.SDK_INT})")
        appendLine("Installed: ${s.installedVersionName} (versionCode ${s.installedVersionCode}, ${s.installedFlavor})")
        appendLine("Signing cert SHA-256: ${s.installedCertSha256}")
        appendLine("Installer of record: ${s.installerDisplayName} [${s.installerPackage ?: "none"}]")
        appendLine("Last updated: ${if (s.lastUpdateTimeMs > 0L) fmt.format(Date(s.lastUpdateTimeMs)) else "Unknown"}")
        appendLine("Install unknown apps permission: ${if (s.canRequestPackageInstalls) "Granted" else "Not granted"}")
        appendLine("UPDATE_PACKAGES_WITHOUT_USER_ACTION: ${if (s.updateWithoutUserActionPermission) "Granted" else "Not granted / < Android 12"}")
        appendLine("Pro mode (Shizuku): ${if (s.shizukuReady) "Ready" else "Not active"}")
        appendLine("Silent update allowed: ${if (s.silentUpdateAllowed) "Yes" else "No"} — ${s.silentUpdateReason}")
        appendLine("Latest GitHub release: ${s.latestTagFound ?: "None found"} (versionCode ${s.latestVersionCode ?: 0})")
        appendLine("Asset chosen: ${s.assetChosen ?: "None"}")
        appendLine("Signature match: ${s.signatureMatchStatus}")
        appendLine("Remote check: ${s.remoteCheckNote}")
        appendLine()
        appendLine("Last ${s.installLogLines.size} install log lines:")
        if (s.installLogLines.isEmpty()) {
            appendLine("(none recorded yet)")
        } else {
            s.installLogLines.forEach { appendLine(it) }
        }
    }

    private fun parseCachedReleases(rawJson: String): List<GitHubReleaseDto> {
        if (rawJson.isBlank()) return emptyList()
        val adapter = moshi.adapter<List<GitHubReleaseDto>>(releaseListType)
        return runCatching { adapter.fromJson(rawJson) }.getOrNull().orEmpty()
    }

    private fun meetsNetworkAndPowerConstraints(wifiOnly: Boolean, chargingOnly: Boolean): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val net = cm?.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) return false
        if (wifiOnly && !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) &&
            !caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        ) {
            return false
        }
        if (chargingOnly) {
            val batteryStatus = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val status = batteryStatus?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            if (!charging) return false
        }
        return true
    }

    fun isShizukuReady(): Boolean = ShizukuManager.refreshStatus(context) == ShizukuStatus.READY

    fun retryInstall() {
        val path = _uiState.value.cachedApkPath
        if (path != null && File(path).exists() && _uiState.value.verification?.allPassed == true) {
            launchStandardInstall(fromUserScreen = true)
        } else {
            downloadAndVerifySelected()
        }
    }

    fun setMode(mode: SelfUpdateMode) {
        scope.launch {
            selfUpdatePreferences.setMode(mode)
            resyncWorkerSchedule()
        }
    }

    fun setWifiOnly(enabled: Boolean) {
        scope.launch {
            selfUpdatePreferences.setWifiOnly(enabled)
            resyncWorkerSchedule()
        }
    }

    fun setChargingOnly(enabled: Boolean) {
        scope.launch {
            selfUpdatePreferences.setChargingOnly(enabled)
            resyncWorkerSchedule()
        }
    }

    fun setIncludeBeta(enabled: Boolean) {
        scope.launch {
            selfUpdatePreferences.setIncludeBeta(enabled)
        }
    }

    private suspend fun resyncWorkerSchedule() {
        val snap = selfUpdatePreferences.getSnapshot()
        runCatching {
            SelfUpdateWorker.syncSchedule(WorkManager.getInstance(context), snap)
        }
    }

    fun openDialog() {
        _uiState.update { it.copy(showUpdateDialog = true) }
    }

    fun dismissDialog() {
        _uiState.update { it.copy(showUpdateDialog = false) }
    }

    fun remindLater() {
        _uiState.update { it.copy(showUpdateDialog = false) }
    }

    fun skipCurrentVersion() {
        val vc = _uiState.value.candidate?.versionCode ?: return
        scope.launch {
            selfUpdatePreferences.setSkippedVersionCode(vc)
            _uiState.update { it.copy(showUpdateDialog = false, candidate = null, stage = SelfUpdateStage.IDLE) }
        }
    }

    fun openReleaseOnGitHub() {
        val url = _uiState.value.candidate?.releaseUrl ?: SelfUpdateVerifier.RELEASES_WEB_URL
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun openPlayProtectSheet() {
        _uiState.update { it.copy(showPlayProtectSheet = true) }
    }

    fun dismissPlayProtectSheet() {
        _uiState.update { it.copy(showPlayProtectSheet = false) }
    }

    fun openMigrationAssistant() {
        _uiState.update { it.copy(showMigrationAssistant = true) }
    }

    fun dismissMigrationAssistant() {
        _uiState.update { it.copy(showMigrationAssistant = false) }
    }

    fun clearInstallLog() {
        scope.launch { selfUpdatePreferences.clearLog() }
    }

    fun suggestedMigrationFileName(): String {
        val (name, _) = getInstalledVersionInfo()
        return "a2z-droidhub-backup-${ReleaseVersioning.parseInstalledVersionName(name)}.json"
    }

    suspend fun exportMigrationBackup(uri: Uri): Result<String> = migrationBackupManager.exportToUri(uri)

    fun openSystemUninstall(): Boolean = migrationBackupManager.openSystemUninstallScreen()

    companion object {
        private const val APP_START_COOLDOWN_MS = 6L * 60L * 60L * 1000L
        const val ACTION_SELF_UPDATE_INSTALL_STATUS = "com.deviceinfo.aakif.SELF_UPDATE_INSTALL_STATUS"
    }
}
