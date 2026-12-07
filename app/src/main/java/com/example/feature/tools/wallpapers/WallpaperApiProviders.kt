package com.example.feature.tools.wallpapers

import com.example.BuildConfig
import com.example.data.local.PreferencesRepository
import com.example.data.local.WallpaperEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

data class WallpaperFetchOutcome(
    val items: List<WallpaperEntity>,
    val activeSource: WallpaperSourceId?,
    val healthSnapshot: List<SourceHealthStatus>,
    val note: String = ""
)

@Singleton
class WallpaperApiProviders @Inject constructor(
    private val okHttpClient: OkHttpClient,
    private val preferencesRepository: PreferencesRepository
) {
    private val healthMap = ConcurrentHashMap<WallpaperSourceId, SourceHealthStatus>().apply {
        WallpaperSourceId.entries.forEach { src ->
            put(src, SourceHealthStatus(source = src))
        }
    }

    fun getHealthSnapshot(): List<SourceHealthStatus> =
        WallpaperSourceId.entries.map { healthMap[it] ?: SourceHealthStatus(source = it) }

    suspend fun fetchFeed(
        category: WallpaperCategory,
        feedMode: WallpaperFeedMode,
        query: String,
        page: Int,
        qualityFilter: WallpaperQualityFilter = WallpaperQualityFilter.ALL,
        orientationFilter: WallpaperOrientationFilter = WallpaperOrientationFilter.ALL
    ): WallpaperFetchOutcome = withContext(Dispatchers.IO) {
        val (savedUnsplash, savedPexels, savedPixabay) = runCatching {
            preferencesRepository.getDecryptedWallpaperApiKeys()
        }.getOrDefault(Triple("", "", ""))

        val unsplashKey = savedUnsplash.ifBlank { BuildConfig.UNSPLASH_ACCESS_KEY }
        val pexelsKey = savedPexels.ifBlank { BuildConfig.PEXELS_API_KEY }
        val pixabayKey = savedPixabay.ifBlank { BuildConfig.PIXABAY_API_KEY }

        val effectiveQuery = query.trim().ifBlank { category.searchQuery }
        val collected = mutableListOf<WallpaperEntity>()
        val usedSources = mutableListOf<WallpaperSourceId>()
        val now = System.currentTimeMillis()

        // Priority order: keyed Unsplash/Pexels/Pixabay first if configured, then Wallhaven + Openverse + NASA/Wikimedia + Picsum fallback
        val providerOrder = buildList {
            if (unsplashKey.isNotBlank()) add(WallpaperSourceId.UNSPLASH) else markKeyMissing(WallpaperSourceId.UNSPLASH)
            if (pexelsKey.isNotBlank()) add(WallpaperSourceId.PEXELS) else markKeyMissing(WallpaperSourceId.PEXELS)
            if (pixabayKey.isNotBlank()) add(WallpaperSourceId.PIXABAY) else markKeyMissing(WallpaperSourceId.PIXABAY)
            add(WallpaperSourceId.WALLHAVEN)
            if (category == WallpaperCategory.SPACE) add(WallpaperSourceId.NASA)
            add(WallpaperSourceId.OPENVERSE)
            add(WallpaperSourceId.WIKIMEDIA)
            if (category != WallpaperCategory.SPACE) add(WallpaperSourceId.NASA)
            add(WallpaperSourceId.PICSUM)
        }

        for (source in providerOrder) {
            val currentHealth = healthMap[source]
            if (currentHealth != null && currentHealth.cooldownUntilMs > now) {
                continue
            }
            val result = when (source) {
                WallpaperSourceId.UNSPLASH -> fetchUnsplash(unsplashKey, effectiveQuery, category, feedMode, page)
                WallpaperSourceId.PEXELS -> fetchPexels(pexelsKey, effectiveQuery, category, feedMode, page)
                WallpaperSourceId.PIXABAY -> fetchPixabay(pixabayKey, effectiveQuery, category, feedMode, page)
                WallpaperSourceId.WALLHAVEN -> fetchWallhaven(query, category, feedMode, page, qualityFilter)
                WallpaperSourceId.OPENVERSE -> fetchOpenverse(effectiveQuery, category, feedMode, page)
                WallpaperSourceId.WIKIMEDIA -> fetchWikimedia(effectiveQuery, category, feedMode, page)
                WallpaperSourceId.NASA -> fetchNasa(if (category == WallpaperCategory.SPACE && query.isBlank()) "nebula galaxy cosmos" else effectiveQuery, category, feedMode, page)
                WallpaperSourceId.PICSUM -> fetchPicsum(category, feedMode, page)
            }

            if (result.isSuccess) {
                val rawItems = result.getOrDefault(emptyList())
                    .filter {
                        WallpaperParsingAndValidation.matchesQualityFilter(it, qualityFilter) &&
                            WallpaperParsingAndValidation.matchesOrientation(it.width, it.height, orientationFilter)
                    }
                if (rawItems.isNotEmpty()) {
                    collected += rawItems
                    usedSources += source
                    healthMap[source] = SourceHealthStatus(
                        source = source,
                        state = SourceState.OK,
                        itemCount = rawItems.size,
                        message = "Loaded ${rawItems.size} verified wallpapers",
                        lastCheckedMs = now
                    )
                } else {
                    healthMap[source] = SourceHealthStatus(
                        source = source,
                        state = SourceState.OK,
                        itemCount = 0,
                        message = "No matching items on this page; falling back",
                        lastCheckedMs = now
                    )
                }
            }
            // Stop cascading once we have enough diverse items from >= 1 primary source (or 2 sources if sparse)
            if (collected.size >= 18) break
        }

        val deduplicated = collected
            .distinctBy { it.fullUrl }
            .distinctBy { it.id }

        val note = when {
            deduplicated.isNotEmpty() -> {
                val names = usedSources.joinToString(" + ") { it.displayName }
                "Live from $names"
            }
            else -> "All online sources temporarily unavailable or filtered out. Showing cached wallpapers."
        }

        WallpaperFetchOutcome(
            items = deduplicated,
            activeSource = usedSources.firstOrNull(),
            healthSnapshot = getHealthSnapshot(),
            note = note
        )
    }

    suspend fun fetchRandomBatch(
        category: WallpaperCategory = WallpaperCategory.ALL,
        qualityFilter: WallpaperQualityFilter = WallpaperQualityFilter.ALL
    ): WallpaperFetchOutcome = withContext(Dispatchers.IO) {
        val page = (1..6).random()
        val outcome = fetchFeed(
            category = category,
            feedMode = WallpaperFeedMode.TRENDING,
            query = "",
            page = page,
            qualityFilter = qualityFilter
        )
        outcome.copy(items = outcome.items.shuffled())
    }

    suspend fun validateImageUrlReachable(url: String): Pair<Boolean, String?> = withContext(Dispatchers.IO) {
        if (!WallpaperParsingAndValidation.isValidImageUrl(url)) {
            return@withContext false to null
        }
        val parsed = url.toHttpUrlOrNull() ?: return@withContext false to null
        val headReq = Request.Builder()
            .url(parsed)
            .head()
            .header("User-Agent", USER_AGENT)
            .build()
        runCatching {
            okHttpClient.newCall(headReq).execute().use { resp ->
                if (resp.isSuccessful) {
                    val ct = resp.header("Content-Type")
                    val len = resp.header("Content-Length")?.toLongOrNull() ?: -1L
                    val okMime = WallpaperParsingAndValidation.isSupportedImageMime(ct)
                    val okSize = len == -1L || len >= 2048L
                    return@withContext (okMime && okSize) to ct
                }
            }
        }
        // Some CDNs block HEAD (405/403) while GET works; fallback to tiny Range GET
        val rangeReq = Request.Builder()
            .url(parsed)
            .header("User-Agent", USER_AGENT)
            .header("Range", "bytes=0-127")
            .build()
        runCatching {
            okHttpClient.newCall(rangeReq).execute().use { resp ->
                val ct = resp.header("Content-Type")
                val ok = (resp.code == 200 || resp.code == 206) && WallpaperParsingAndValidation.isSupportedImageMime(ct)
                ok to ct
            }
        }.getOrDefault(false to null)
    }

    private fun markKeyMissing(source: WallpaperSourceId) {
        healthMap[source] = SourceHealthStatus(
            source = source,
            state = SourceState.KEY_MISSING,
            message = "Add optional API key in Wallpaper Settings or Secrets",
            lastCheckedMs = System.currentTimeMillis()
        )
    }

    private fun fetchUnsplash(
        apiKey: String,
        query: String,
        category: WallpaperCategory,
        feedMode: WallpaperFeedMode,
        page: Int
    ): Result<List<WallpaperEntity>> {
        val isArrayEndpoint = query.isBlank() && category == WallpaperCategory.ALL
        val orderBy = when (feedMode) {
            WallpaperFeedMode.LATEST, WallpaperFeedMode.DAILY_NEW -> "latest"
            WallpaperFeedMode.TRENDING, WallpaperFeedMode.POPULAR -> "popular"
        }
        val url = if (isArrayEndpoint) {
            "https://api.unsplash.com/photos?page=$page&per_page=24&order_by=$orderBy"
        } else {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val sort = if (feedMode == WallpaperFeedMode.LATEST) "latest" else "relevant"
            "https://api.unsplash.com/search/photos?query=$encoded&page=$page&per_page=24&order_by=$sort&content_filter=high"
        }
        return executeGet(WallpaperSourceId.UNSPLASH, url, mapOf("Authorization" to "Client-ID $apiKey", "Accept-Version" to "v1")) { body ->
            WallpaperParsingAndValidation.parseUnsplashJson(body, category, feedMode, isArrayEndpoint)
        }
    }

    private fun fetchPexels(
        apiKey: String,
        query: String,
        category: WallpaperCategory,
        feedMode: WallpaperFeedMode,
        page: Int
    ): Result<List<WallpaperEntity>> {
        val url = if (feedMode == WallpaperFeedMode.DAILY_NEW && category == WallpaperCategory.ALL) {
            "https://api.pexels.com/v1/curated?page=$page&per_page=24"
        } else {
            val encoded = URLEncoder.encode(query, "UTF-8")
            "https://api.pexels.com/v1/search?query=$encoded&page=$page&per_page=24"
        }
        return executeGet(WallpaperSourceId.PEXELS, url, mapOf("Authorization" to apiKey)) { body ->
            WallpaperParsingAndValidation.parsePexelsJson(body, category, feedMode)
        }
    }

    private fun fetchPixabay(
        apiKey: String,
        query: String,
        category: WallpaperCategory,
        feedMode: WallpaperFeedMode,
        page: Int
    ): Result<List<WallpaperEntity>> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val order = if (feedMode == WallpaperFeedMode.LATEST || feedMode == WallpaperFeedMode.DAILY_NEW) "latest" else "popular"
        val url = "https://pixabay.com/api/?key=$apiKey&q=$encoded&image_type=photo&safesearch=true&order=$order&min_width=1080&per_page=24&page=$page"
        return executeGet(WallpaperSourceId.PIXABAY, url) { body ->
            WallpaperParsingAndValidation.parsePixabayJson(body, category, feedMode)
        }
    }

    private fun fetchWallhaven(
        rawQuery: String,
        category: WallpaperCategory,
        feedMode: WallpaperFeedMode,
        page: Int,
        qualityFilter: WallpaperQualityFilter
    ): Result<List<WallpaperEntity>> {
        val qText = rawQuery.trim().ifBlank { category.wallhavenQuery }
        val encoded = URLEncoder.encode(qText, "UTF-8")
        val sorting = when (feedMode) {
            WallpaperFeedMode.DAILY_NEW -> "toplist"
            WallpaperFeedMode.TRENDING -> "toplist"
            WallpaperFeedMode.LATEST -> "date_added"
            WallpaperFeedMode.POPULAR -> "favorites"
        }
        val topRange = if (feedMode == WallpaperFeedMode.DAILY_NEW) "&topRange=1d" else if (feedMode == WallpaperFeedMode.TRENDING) "&topRange=1w" else ""
        val atleast = when (qualityFilter) {
            WallpaperQualityFilter.UHD_4K -> "&atleast=3840x2160"
            WallpaperQualityFilter.QHD_2K -> "&atleast=2560x1440"
            WallpaperQualityFilter.FULL_HD -> "&atleast=1920x1080"
            else -> "&atleast=1280x720"
        }
        val colorParam = if (category.wallhavenColors.isNotBlank()) "&colors=${category.wallhavenColors}" else ""
        val url = "https://wallhaven.cc/api/v1/search?q=$encoded&categories=110&purity=100&sorting=$sorting$topRange$atleast$colorParam&page=$page"
        return executeGet(WallpaperSourceId.WALLHAVEN, url) { body ->
            WallpaperParsingAndValidation.parseWallhavenSearchJson(body, category, feedMode)
        }
    }

    private fun fetchOpenverse(
        query: String,
        category: WallpaperCategory,
        feedMode: WallpaperFeedMode,
        page: Int
    ): Result<List<WallpaperEntity>> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "https://api.openverse.org/v1/images/?q=$encoded&mature=false&page_size=24&page=$page&format=json"
        return executeGet(WallpaperSourceId.OPENVERSE, url) { body ->
            WallpaperParsingAndValidation.parseOpenverseSearchJson(body, category, feedMode)
        }
    }

    private fun fetchWikimedia(
        query: String,
        category: WallpaperCategory,
        feedMode: WallpaperFeedMode,
        page: Int
    ): Result<List<WallpaperEntity>> {
        val encoded = URLEncoder.encode("filetype:bitmap $query", "UTF-8")
        val offset = ((page - 1).coerceAtLeast(0)) * 20
        val url = "https://commons.wikimedia.org/w/api.php?action=query&generator=search&gsrnamespace=6&gsrsearch=$encoded&gsrlimit=20&gsroffset=$offset&prop=imageinfo&iiprop=url|size|mime|extmetadata&iiurlwidth=1400&format=json"
        return executeGet(WallpaperSourceId.WIKIMEDIA, url) { body ->
            WallpaperParsingAndValidation.parseWikimediaSearchJson(body, category, feedMode)
        }
    }

    private fun fetchNasa(
        query: String,
        category: WallpaperCategory,
        feedMode: WallpaperFeedMode,
        page: Int
    ): Result<List<WallpaperEntity>> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "https://images-api.nasa.gov/search?q=$encoded&media_type=image&page=$page&page_size=20"
        return executeGet(WallpaperSourceId.NASA, url) { body ->
            WallpaperParsingAndValidation.parseNasaSearchJson(body, category, feedMode)
        }
    }

    private fun fetchPicsum(
        category: WallpaperCategory,
        feedMode: WallpaperFeedMode,
        page: Int
    ): Result<List<WallpaperEntity>> {
        val url = "https://picsum.photos/v2/list?page=$page&limit=24"
        return executeGet(WallpaperSourceId.PICSUM, url) { body ->
            WallpaperParsingAndValidation.parsePicsumListJson(body, category, feedMode)
        }
    }

    private fun <T> executeGet(
        source: WallpaperSourceId,
        url: String,
        headers: Map<String, String> = emptyMap(),
        parser: (String) -> T
    ): Result<T> {
        val now = System.currentTimeMillis()
        val reqBuilder = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "application/json")
        headers.forEach { (k, v) -> reqBuilder.header(k, v) }

        return runCatching {
            okHttpClient.newCall(reqBuilder.build()).execute().use { resp ->
                if (resp.code == 429) {
                    val retrySec = resp.header("Retry-After")?.toLongOrNull()?.coerceIn(15L, 600L) ?: 60L
                    healthMap[source] = SourceHealthStatus(
                        source = source,
                        state = SourceState.RATE_LIMITED,
                        message = "Rate limit reached · cooling down ${retrySec}s",
                        lastCheckedMs = now,
                        cooldownUntilMs = now + retrySec * 1000L
                    )
                    error("HTTP 429 rate limited")
                }
                if (resp.code == 401 || resp.code == 403) {
                    healthMap[source] = SourceHealthStatus(
                        source = source,
                        state = SourceState.ERROR,
                        message = "Auth/rate error (HTTP ${resp.code})",
                        lastCheckedMs = now,
                        cooldownUntilMs = now + 45_000L
                    )
                    error("HTTP ${resp.code}")
                }
                if (!resp.isSuccessful) {
                    healthMap[source] = SourceHealthStatus(
                        source = source,
                        state = SourceState.ERROR,
                        message = "HTTP ${resp.code} unavailable",
                        lastCheckedMs = now,
                        cooldownUntilMs = now + 20_000L
                    )
                    error("HTTP ${resp.code}")
                }
                val bodyStr = resp.body?.string().orEmpty()
                if (bodyStr.isBlank()) error("Empty response")
                parser(bodyStr)
            }
        }.onFailure { err ->
            val prev = healthMap[source]
            if (prev?.state != SourceState.RATE_LIMITED) {
                healthMap[source] = SourceHealthStatus(
                    source = source,
                    state = SourceState.ERROR,
                    message = err.message?.take(60) ?: "Connection failed",
                    lastCheckedMs = now,
                    cooldownUntilMs = now + 15_000L
                )
            }
        }
    }

    companion object {
        private const val USER_AGENT = "A2Z-DroidHub/2.0 (Android Wallpaper Studio)"
    }
}
