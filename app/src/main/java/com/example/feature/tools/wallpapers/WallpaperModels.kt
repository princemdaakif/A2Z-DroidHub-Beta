package com.example.feature.tools.wallpapers

import androidx.compose.runtime.Immutable
import com.example.data.local.WallpaperEntity
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

enum class WallpaperCategory(
    val displayName: String,
    val searchQuery: String,
    val wallhavenQuery: String = searchQuery,
    val wallhavenColors: String = "",
    val gradientColors: Pair<Long, Long>
) {
    ALL(
        displayName = "All",
        searchQuery = "scenic landscape minimal photography",
        wallhavenQuery = "landscape minimal aesthetic",
        gradientColors = 0xFF6366F1L to 0xFF06B6D4L
    ),
    NATURE(
        displayName = "Nature",
        searchQuery = "nature mountain forest waterfall",
        wallhavenQuery = "nature landscape mountains",
        gradientColors = 0xFF059669L to 0xFF10B981L
    ),
    AMOLED(
        displayName = "AMOLED",
        searchQuery = "dark black neon minimal",
        wallhavenQuery = "amoled dark black",
        wallhavenColors = "000000",
        gradientColors = 0xFF18181BL to 0xFF6D28D9L
    ),
    ABSTRACT(
        displayName = "Abstract",
        searchQuery = "abstract geometric digital art",
        wallhavenQuery = "abstract 3d gradient",
        gradientColors = 0xFFEC4899L to 0xFF8B5CF6L
    ),
    CARS(
        displayName = "Cars",
        searchQuery = "sports car supercar automobile",
        wallhavenQuery = "supercar sports car",
        gradientColors = 0xFFEF4444L to 0xFFF97316L
    ),
    BIKES(
        displayName = "Bikes",
        searchQuery = "motorcycle superbike motorbike",
        wallhavenQuery = "motorcycle sportbike",
        gradientColors = 0xFFF59E0BL to 0xFFEA580CL
    ),
    ANIME(
        displayName = "Anime",
        searchQuery = "anime scenery illustration night sky",
        wallhavenQuery = "anime scenery",
        gradientColors = 0xFFA855F7L to 0xFF3B82F6L
    ),
    GAMING(
        displayName = "Gaming",
        searchQuery = "cyberpunk neon sci fi city",
        wallhavenQuery = "gaming cyberpunk",
        gradientColors = 0xFF7C3AEDL to 0xFF06B6D4L
    ),
    TECHNOLOGY(
        displayName = "Technology",
        searchQuery = "technology futuristic circuit server",
        wallhavenQuery = "technology futuristic",
        gradientColors = 0xFF0284C7L to 0xFF22D3EEL
    ),
    SPACE(
        displayName = "Space",
        searchQuery = "nebula galaxy cosmos stars earth",
        wallhavenQuery = "space nebula galaxy",
        gradientColors = 0xFF312E81L to 0xFF7C3AEDL
    ),
    ANIMALS(
        displayName = "Animals",
        searchQuery = "wildlife lion wolf eagle tiger",
        wallhavenQuery = "wildlife animal",
        gradientColors = 0xFFD97706L to 0xFF65A30DL
    ),
    MINIMAL(
        displayName = "Minimal",
        searchQuery = "minimalist clean monochrome pastel",
        wallhavenQuery = "minimalism clean",
        gradientColors = 0xFF475569L to 0xFF0EA5E9L
    ),
    ARCHITECTURE(
        displayName = "Architecture",
        searchQuery = "modern architecture skyscraper bridge",
        wallhavenQuery = "architecture skyline",
        gradientColors = 0xFF334155L to 0xFF6366F1L
    );

    companion object {
        val browsableCategories: List<WallpaperCategory> = entries.filter { it != ALL }
    }
}

enum class WallpaperFeedMode(val label: String) {
    DAILY_NEW("Daily New"),
    TRENDING("Trending"),
    LATEST("Latest"),
    POPULAR("Most Popular")
}

enum class WallpaperQualityFilter(val label: String, val badge: String, val minLongEdgePx: Int) {
    ALL("All Qualities", "ALL", 720),
    HD("HD+", "HD", 1280),
    FULL_HD("Full HD+", "FHD", 1920),
    QHD_2K("2K QHD+", "2K", 2560),
    UHD_4K("4K UHD", "4K", 3840)
}

enum class WallpaperOrientationFilter(val label: String) {
    ALL("Any Aspect"),
    PORTRAIT("Portrait"),
    LANDSCAPE("Landscape")
}

enum class WallpaperSubTab(val label: String) {
    DISCOVER("Discover"),
    CATEGORIES("Categories"),
    COLLECTIONS("Saved"),
    HISTORY("History"),
    SETTINGS("Settings")
}

enum class WallpaperTarget(val label: String) {
    HOME("Home Screen"),
    LOCK("Lock Screen"),
    BOTH("Home & Lock")
}

enum class WallpaperSourceId(
    val displayName: String,
    val requiresApiKey: Boolean,
    val licenseSummary: String
) {
    UNSPLASH("Unsplash", true, "Unsplash License · Photographer Attribution"),
    PEXELS("Pexels", true, "Pexels License · Free to Use"),
    PIXABAY("Pixabay", true, "Pixabay Content License"),
    WALLHAVEN("Wallhaven", false, "Public Wallhaven Archive (SFW)"),
    OPENVERSE("Openverse", false, "Creative Commons / Public Domain"),
    WIKIMEDIA("Wikimedia Commons", false, "CC0 / CC-BY / Public Domain"),
    NASA("NASA Images", false, "NASA Public Domain"),
    PICSUM("Picsum Curated", false, "Unsplash Photographer Archive")
}

enum class SourceState { READY, OK, RATE_LIMITED, KEY_MISSING, ERROR }

@Immutable
data class SourceHealthStatus(
    val source: WallpaperSourceId,
    val state: SourceState = if (source.requiresApiKey) SourceState.KEY_MISSING else SourceState.READY,
    val itemCount: Int = 0,
    val message: String = if (source.requiresApiKey) "Optional API key not set" else "Available",
    val lastCheckedMs: Long = 0L,
    val cooldownUntilMs: Long = 0L
)

object WallpaperParsingAndValidation {

    private val htmlTagRegex = Regex("<[^>]*>")
    private val supportedMimeTypes = setOf("image/jpeg", "image/jpg", "image/png", "image/webp")

    fun classifyQualityTier(width: Int, height: Int): String {
        val longEdge = max(width, height)
        val shortEdge = min(width, height)
        return when {
            longEdge >= 3800 || shortEdge >= 2160 -> "UHD_4K"
            longEdge >= 2500 || shortEdge >= 1440 -> "QHD_2K"
            longEdge >= 1900 || shortEdge >= 1080 -> "FULL_HD"
            else -> "HD"
        }
    }

    fun qualityBadgeLabel(tier: String): String = when (tier) {
        "UHD_4K" -> "4K"
        "QHD_2K" -> "2K"
        "FULL_HD" -> "FHD"
        else -> "HD"
    }

    fun qualityRank(tier: String): Int = when (tier) {
        "UHD_4K" -> 4
        "QHD_2K" -> 3
        "FULL_HD" -> 2
        else -> 1
    }

    fun isValidImageUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val trimmed = url.trim()
        if (!trimmed.startsWith("https://") && !trimmed.startsWith("http://")) return false
        val lower = trimmed.lowercase(Locale.ROOT)
        if (lower.endsWith(".svg") || lower.endsWith(".ico") || lower.endsWith(".pdf") || lower.endsWith(".mp4")) {
            return false
        }
        return trimmed.length in 12..1024 && !lower.contains("placeholder")
    }

    fun isSupportedImageMime(mime: String?): Boolean {
        if (mime.isNullOrBlank()) return true
        val cleaned = mime.substringBefore(';').trim().lowercase(Locale.ROOT)
        return cleaned in supportedMimeTypes || cleaned.startsWith("image/") && !cleaned.contains("svg") && !cleaned.contains("tiff")
    }

    fun meetsMinResolution(width: Int, height: Int, minLongEdge: Int = 1080): Boolean {
        if (width <= 0 || height <= 0) return true
        val longEdge = max(width, height)
        val shortEdge = min(width, height)
        return longEdge >= minLongEdge && shortEdge >= 640
    }

    fun matchesQualityFilter(entity: WallpaperEntity, filter: WallpaperQualityFilter): Boolean {
        if (filter == WallpaperQualityFilter.ALL) return true
        if (entity.width <= 0 || entity.height <= 0) {
            return qualityRank(entity.qualityTier) >= when (filter) {
                WallpaperQualityFilter.ALL -> 0
                WallpaperQualityFilter.HD -> 1
                WallpaperQualityFilter.FULL_HD -> 2
                WallpaperQualityFilter.QHD_2K -> 3
                WallpaperQualityFilter.UHD_4K -> 4
            }
        }
        return max(entity.width, entity.height) >= filter.minLongEdgePx
    }

    fun matchesOrientation(width: Int, height: Int, filter: WallpaperOrientationFilter): Boolean {
        if (filter == WallpaperOrientationFilter.ALL || width <= 0 || height <= 0) return true
        return when (filter) {
            WallpaperOrientationFilter.ALL -> true
            WallpaperOrientationFilter.PORTRAIT -> height >= width
            WallpaperOrientationFilter.LANDSCAPE -> width > height
        }
    }

    fun formatResolutionLabel(width: Int, height: Int): String =
        if (width > 0 && height > 0) "${width} × ${height}" else "High-Res"

    fun formatFileSizeLabel(bytes: Long): String = when {
        bytes <= 0L -> "Unknown"
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> "${bytes / 1024L} KB"
        else -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
    }

    private fun cleanText(raw: String?): String =
        raw.orEmpty().replace(htmlTagRegex, " ").replace(Regex("\\s+"), " ").trim()

    fun parseWallhavenSearchJson(
        rawJson: String,
        category: WallpaperCategory,
        feedMode: WallpaperFeedMode,
        nowMs: Long = System.currentTimeMillis()
    ): List<WallpaperEntity> {
        val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return emptyList()
        val data = root.optJSONArray("data") ?: return emptyList()
        val out = ArrayList<WallpaperEntity>(data.length())
        for (i in 0 until data.length()) {
            val item = data.optJSONObject(i) ?: continue
            if (item.optString("purity", "sfw") != "sfw") continue
            val fullUrl = item.optString("path")
            val thumbs = item.optJSONObject("thumbs")
            val thumbUrl = thumbs?.optString("large").orEmpty().ifBlank { thumbs?.optString("small").orEmpty() }.ifBlank { fullUrl }
            val previewUrl = thumbs?.optString("original").orEmpty().ifBlank { thumbUrl }
            val mime = item.optString("file_type", "image/jpeg")
            val w = item.optInt("dimension_x", 0)
            val h = item.optInt("dimension_y", 0)
            if (!isValidImageUrl(fullUrl) || !isValidImageUrl(thumbUrl) || !isSupportedImageMime(mime)) continue
            if (!meetsMinResolution(w, h, 1080)) continue

            val colorsArr = item.optJSONArray("colors")
            val dominantHex = colorsArr?.optString(0)?.takeIf { it.startsWith("#") } ?: "#141824"
            val whId = item.optString("id").ifBlank { fullUrl.hashCode().toString() }
            val views = item.optLong("views", 0L)
            val favs = item.optLong("favorites", 0L)
            val tier = classifyQualityTier(w, h)
            val resLabel = item.optString("resolution").ifBlank { formatResolutionLabel(w, h) }
            val title = "${category.displayName} ${qualityBadgeLabel(tier)} · $resLabel"

            out += WallpaperEntity(
                id = "wh_$whId",
                sourceProvider = WallpaperSourceId.WALLHAVEN.name,
                title = title,
                author = "Wallhaven Contributor",
                authorUrl = item.optString("short_url").ifBlank { item.optString("url") },
                sourcePageUrl = item.optString("url"),
                licenseName = WallpaperSourceId.WALLHAVEN.licenseSummary,
                licenseUrl = item.optString("url"),
                category = category.displayName,
                tagsCsv = category.displayName.lowercase(Locale.ROOT),
                dominantColorHex = dominantHex,
                thumbUrl = thumbUrl,
                previewUrl = previewUrl,
                fullUrl = fullUrl,
                width = w,
                height = h,
                fileSizeBytes = item.optLong("file_size", 0L),
                mimeType = mime,
                qualityTier = tier,
                feedTag = feedMode.name,
                popularityScore = views + favs * 12L,
                isDailyNew = feedMode == WallpaperFeedMode.DAILY_NEW,
                isTrending = feedMode == WallpaperFeedMode.TRENDING || favs >= 25L,
                isLatest = feedMode == WallpaperFeedMode.LATEST,
                validatedAtMs = nowMs,
                cachedAtMs = nowMs
            )
        }
        return out
    }

    fun parseUnsplashJson(
        rawJson: String,
        category: WallpaperCategory,
        feedMode: WallpaperFeedMode,
        isArrayRoot: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ): List<WallpaperEntity> {
        val arr = runCatching {
            if (isArrayRoot) JSONArray(rawJson) else JSONObject(rawJson).optJSONArray("results")
        }.getOrNull() ?: return emptyList()
        val out = ArrayList<WallpaperEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val urls = item.optJSONObject("urls") ?: continue
            val fullUrl = urls.optString("full").ifBlank { urls.optString("raw") }
            val previewUrl = urls.optString("regular").ifBlank { fullUrl }
            val thumbUrl = urls.optString("small").ifBlank { previewUrl }
            val w = item.optInt("width", 0)
            val h = item.optInt("height", 0)
            if (!isValidImageUrl(fullUrl) || !isValidImageUrl(thumbUrl) || !meetsMinResolution(w, h, 1080)) continue

            val user = item.optJSONObject("user")
            val links = item.optJSONObject("links")
            val userLinks = user?.optJSONObject("links")
            val author = user?.optString("name").orEmpty().ifBlank { "Unsplash Photographer" }
            val desc = cleanText(item.optString("alt_description").ifBlank { item.optString("description") })
                .replaceFirstChar { it.uppercase() }
                .take(56)
                .ifBlank { "${category.displayName} Photography" }
            val likes = item.optLong("likes", 0L)
            val tier = classifyQualityTier(w, h)

            out += WallpaperEntity(
                id = "un_${item.optString("id")}",
                sourceProvider = WallpaperSourceId.UNSPLASH.name,
                title = desc,
                author = author,
                authorUrl = userLinks?.optString("html").orEmpty(),
                sourcePageUrl = links?.optString("html").orEmpty(),
                downloadCallbackUrl = links?.optString("download_location").orEmpty(),
                licenseName = WallpaperSourceId.UNSPLASH.licenseSummary,
                licenseUrl = "https://unsplash.com/license",
                category = category.displayName,
                tagsCsv = category.displayName.lowercase(Locale.ROOT),
                dominantColorHex = item.optString("color").takeIf { it.startsWith("#") } ?: "#161B26",
                thumbUrl = thumbUrl,
                previewUrl = previewUrl,
                fullUrl = fullUrl,
                width = w,
                height = h,
                qualityTier = tier,
                feedTag = feedMode.name,
                popularityScore = likes * 10L + 500L,
                isDailyNew = feedMode == WallpaperFeedMode.DAILY_NEW,
                isTrending = feedMode == WallpaperFeedMode.TRENDING || likes > 100L,
                isLatest = feedMode == WallpaperFeedMode.LATEST,
                validatedAtMs = nowMs,
                cachedAtMs = nowMs
            )
        }
        return out
    }

    fun parsePexelsJson(
        rawJson: String,
        category: WallpaperCategory,
        feedMode: WallpaperFeedMode,
        nowMs: Long = System.currentTimeMillis()
    ): List<WallpaperEntity> {
        val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return emptyList()
        val arr = root.optJSONArray("photos") ?: return emptyList()
        val out = ArrayList<WallpaperEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val src = item.optJSONObject("src") ?: continue
            val fullUrl = src.optString("original").ifBlank { src.optString("large2x") }
            val previewUrl = src.optString("large2x").ifBlank { src.optString("large") }.ifBlank { fullUrl }
            val thumbUrl = src.optString("medium").ifBlank { previewUrl }
            val w = item.optInt("width", 0)
            val h = item.optInt("height", 0)
            if (!isValidImageUrl(fullUrl) || !isValidImageUrl(thumbUrl) || !meetsMinResolution(w, h, 1080)) continue

            val title = cleanText(item.optString("alt")).take(56).ifBlank { "${category.displayName} Studio Photo" }
            val tier = classifyQualityTier(w, h)
            out += WallpaperEntity(
                id = "px_${item.optLong("id")}",
                sourceProvider = WallpaperSourceId.PEXELS.name,
                title = title,
                author = item.optString("photographer").ifBlank { "Pexels Artist" },
                authorUrl = item.optString("photographer_url"),
                sourcePageUrl = item.optString("url"),
                licenseName = WallpaperSourceId.PEXELS.licenseSummary,
                licenseUrl = "https://www.pexels.com/license/",
                category = category.displayName,
                tagsCsv = category.displayName.lowercase(Locale.ROOT),
                dominantColorHex = item.optString("avg_color").takeIf { it.startsWith("#") } ?: "#161B26",
                thumbUrl = thumbUrl,
                previewUrl = previewUrl,
                fullUrl = fullUrl,
                width = w,
                height = h,
                qualityTier = tier,
                feedTag = feedMode.name,
                popularityScore = 600L - i * 5L,
                isDailyNew = feedMode == WallpaperFeedMode.DAILY_NEW,
                isTrending = feedMode == WallpaperFeedMode.TRENDING,
                isLatest = feedMode == WallpaperFeedMode.LATEST,
                validatedAtMs = nowMs,
                cachedAtMs = nowMs
            )
        }
        return out
    }

    fun parsePixabayJson(
        rawJson: String,
        category: WallpaperCategory,
        feedMode: WallpaperFeedMode,
        nowMs: Long = System.currentTimeMillis()
    ): List<WallpaperEntity> {
        val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return emptyList()
        val arr = root.optJSONArray("hits") ?: return emptyList()
        val out = ArrayList<WallpaperEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val fullUrl = item.optString("fullHDURL").ifBlank { item.optString("largeImageURL") }
            val previewUrl = item.optString("largeImageURL").ifBlank { fullUrl }
            val thumbUrl = item.optString("webformatURL").ifBlank { previewUrl }
            val w = item.optInt("imageWidth", 0)
            val h = item.optInt("imageHeight", 0)
            if (!isValidImageUrl(fullUrl) || !isValidImageUrl(thumbUrl) || !meetsMinResolution(w, h, 1080)) continue

            val tags = item.optString("tags")
            val title = tags.split(",").firstOrNull()?.trim()?.replaceFirstChar { it.uppercase() }
                ?.takeIf { it.isNotBlank() } ?: "${category.displayName} Backdrop"
            val tier = classifyQualityTier(w, h)
            val score = item.optLong("views", 0L) / 10L + item.optLong("likes", 0L) * 5L

            out += WallpaperEntity(
                id = "pb_${item.optLong("id")}",
                sourceProvider = WallpaperSourceId.PIXABAY.name,
                title = title,
                author = item.optString("user").ifBlank { "Pixabay Creator" },
                sourcePageUrl = item.optString("pageURL"),
                licenseName = WallpaperSourceId.PIXABAY.licenseSummary,
                licenseUrl = "https://pixabay.com/service/license-summary/",
                category = category.displayName,
                tagsCsv = tags,
                thumbUrl = thumbUrl,
                previewUrl = previewUrl,
                fullUrl = fullUrl,
                width = w,
                height = h,
                fileSizeBytes = item.optLong("imageSize", 0L),
                qualityTier = tier,
                feedTag = feedMode.name,
                popularityScore = score,
                isDailyNew = feedMode == WallpaperFeedMode.DAILY_NEW,
                isTrending = feedMode == WallpaperFeedMode.TRENDING,
                isLatest = feedMode == WallpaperFeedMode.LATEST,
                validatedAtMs = nowMs,
                cachedAtMs = nowMs
            )
        }
        return out
    }

    fun parseWikimediaSearchJson(
        rawJson: String,
        category: WallpaperCategory,
        feedMode: WallpaperFeedMode,
        nowMs: Long = System.currentTimeMillis()
    ): List<WallpaperEntity> {
        val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return emptyList()
        val pages = root.optJSONObject("query")?.optJSONObject("pages") ?: return emptyList()
        val keys = pages.keys()
        val out = ArrayList<WallpaperEntity>()
        while (keys.hasNext()) {
            val key = keys.next()
            val page = pages.optJSONObject(key) ?: continue
            val info = page.optJSONArray("imageinfo")?.optJSONObject(0) ?: continue
            val mime = info.optString("mime")
            if (!isSupportedImageMime(mime) || mime.contains("tiff") || mime.contains("svg")) continue
            val fullUrl = info.optString("url")
            val thumbUrl = info.optString("thumburl").ifBlank { fullUrl }
            val w = info.optInt("width", 0)
            val h = info.optInt("height", 0)
            if (!isValidImageUrl(fullUrl) || !isValidImageUrl(thumbUrl) || !meetsMinResolution(w, h, 1080)) continue

            val ext = info.optJSONObject("extmetadata")
            val rawTitle = page.optString("title").removePrefix("File:")
                .substringBeforeLast('.')
                .replace('_', ' ')
                .take(54)
                .ifBlank { "${category.displayName} Commons" }
            val artist = cleanText(ext?.optJSONObject("Artist")?.optString("value")).take(40)
                .ifBlank { "Wikimedia Contributor" }
            val license = cleanText(ext?.optJSONObject("LicenseShortName")?.optString("value"))
                .ifBlank { "Creative Commons / PD" }
            val licenseUrl = ext?.optJSONObject("LicenseUrl")?.optString("value").orEmpty()
            val pageUrl = info.optString("descriptionurl")
            val tier = classifyQualityTier(w, h)

            out += WallpaperEntity(
                id = "wm_${key}",
                sourceProvider = WallpaperSourceId.WIKIMEDIA.name,
                title = rawTitle,
                author = artist,
                sourcePageUrl = pageUrl,
                licenseName = license,
                licenseUrl = licenseUrl.ifBlank { pageUrl },
                category = category.displayName,
                tagsCsv = category.displayName.lowercase(Locale.ROOT),
                thumbUrl = thumbUrl,
                previewUrl = thumbUrl,
                fullUrl = fullUrl,
                width = w,
                height = h,
                fileSizeBytes = info.optLong("size", 0L),
                mimeType = mime.ifBlank { "image/jpeg" },
                qualityTier = tier,
                feedTag = feedMode.name,
                popularityScore = (w.toLong() * h.toLong()) / 20_000L,
                isDailyNew = feedMode == WallpaperFeedMode.DAILY_NEW,
                isTrending = feedMode == WallpaperFeedMode.TRENDING,
                isLatest = feedMode == WallpaperFeedMode.LATEST,
                validatedAtMs = nowMs,
                cachedAtMs = nowMs
            )
        }
        return out
    }

    fun parseNasaSearchJson(
        rawJson: String,
        category: WallpaperCategory,
        feedMode: WallpaperFeedMode,
        nowMs: Long = System.currentTimeMillis()
    ): List<WallpaperEntity> {
        val items = runCatching {
            JSONObject(rawJson).optJSONObject("collection")?.optJSONArray("items")
        }.getOrNull() ?: return emptyList()
        val out = ArrayList<WallpaperEntity>(items.length())
        for (i in 0 until items.length()) {
            val item = items.optJSONObject(i) ?: continue
            val meta = item.optJSONArray("data")?.optJSONObject(0) ?: continue
            val nasaId = meta.optString("nasa_id").takeIf { it.isNotBlank() } ?: continue
            val links = item.optJSONArray("links") ?: continue
            var previewUrl = ""
            for (j in 0 until links.length()) {
                val linkObj = links.optJSONObject(j) ?: continue
                if (linkObj.optString("render") == "image") {
                    previewUrl = linkObj.optString("href")
                    break
                }
            }
            if (!isValidImageUrl(previewUrl)) continue
            val highResUrl = if (previewUrl.contains("~thumb.")) {
                previewUrl.replace("~thumb.", "~medium.")
            } else {
                previewUrl
            }
            val title = cleanText(meta.optString("title")).take(56).ifBlank { "NASA Space Frame" }
            val photographer = cleanText(meta.optString("photographer")).ifBlank { "NASA Public Domain" }
            out += WallpaperEntity(
                id = "nasa_$nasaId",
                sourceProvider = WallpaperSourceId.NASA.name,
                title = title,
                author = photographer,
                sourcePageUrl = "https://images.nasa.gov/details/$nasaId",
                licenseName = WallpaperSourceId.NASA.licenseSummary,
                licenseUrl = "https://www.nasa.gov/multimedia/guidelines/index.html",
                category = category.displayName,
                tagsCsv = "space,cosmos,nasa",
                dominantColorHex = "#0B1026",
                thumbUrl = previewUrl,
                previewUrl = highResUrl,
                fullUrl = highResUrl,
                width = 1920,
                height = 1080,
                qualityTier = "FULL_HD",
                feedTag = feedMode.name,
                popularityScore = 450L - i * 4L,
                isDailyNew = feedMode == WallpaperFeedMode.DAILY_NEW,
                isTrending = feedMode == WallpaperFeedMode.TRENDING,
                isLatest = feedMode == WallpaperFeedMode.LATEST,
                validatedAtMs = nowMs,
                cachedAtMs = nowMs
            )
        }
        return out
    }

    fun parseOpenverseSearchJson(
        rawJson: String,
        category: WallpaperCategory,
        feedMode: WallpaperFeedMode,
        nowMs: Long = System.currentTimeMillis()
    ): List<WallpaperEntity> {
        val results = runCatching {
            JSONObject(rawJson).optJSONArray("results")
        }.getOrNull() ?: return emptyList()
        val out = ArrayList<WallpaperEntity>(results.length())
        for (i in 0 until results.length()) {
            val item = results.optJSONObject(i) ?: continue
            val fullUrl = item.optString("url")
            val thumbUrl = item.optString("thumbnail").ifBlank { fullUrl }
            val w = item.optInt("width", 0)
            val h = item.optInt("height", 0)
            if (!isValidImageUrl(fullUrl) || !isValidImageUrl(thumbUrl) || !meetsMinResolution(w, h, 1080)) continue

            val title = cleanText(item.optString("title")).take(56).ifBlank { "${category.displayName} Open Photo" }
            val creator = cleanText(item.optString("creator")).ifBlank { "Openverse Creator" }
            val license = item.optString("license", "cc0").uppercase(Locale.ROOT)
            val tier = classifyQualityTier(w, h)

            out += WallpaperEntity(
                id = "ov_${item.optString("id")}",
                sourceProvider = WallpaperSourceId.OPENVERSE.name,
                title = title,
                author = creator,
                authorUrl = item.optString("creator_url"),
                sourcePageUrl = item.optString("foreign_landing_url"),
                licenseName = "Openverse $license",
                licenseUrl = item.optString("license_url"),
                category = category.displayName,
                tagsCsv = category.displayName.lowercase(Locale.ROOT),
                thumbUrl = thumbUrl,
                previewUrl = thumbUrl,
                fullUrl = fullUrl,
                width = w,
                height = h,
                qualityTier = tier,
                feedTag = feedMode.name,
                popularityScore = 400L - i * 3L,
                isDailyNew = feedMode == WallpaperFeedMode.DAILY_NEW,
                isTrending = feedMode == WallpaperFeedMode.TRENDING,
                isLatest = feedMode == WallpaperFeedMode.LATEST,
                validatedAtMs = nowMs,
                cachedAtMs = nowMs
            )
        }
        return out
    }

    fun parsePicsumListJson(
        rawJson: String,
        category: WallpaperCategory,
        feedMode: WallpaperFeedMode,
        nowMs: Long = System.currentTimeMillis()
    ): List<WallpaperEntity> {
        val arr = runCatching { JSONArray(rawJson) }.getOrNull() ?: return emptyList()
        val out = ArrayList<WallpaperEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val pid = item.optString("id").takeIf { it.isNotBlank() } ?: continue
            val w = item.optInt("width", 0)
            val h = item.optInt("height", 0)
            val fullUrl = item.optString("download_url")
            if (!isValidImageUrl(fullUrl) || !meetsMinResolution(w, h, 1080)) continue
            val thumbUrl = "https://picsum.photos/id/$pid/640/960"
            val previewUrl = "https://picsum.photos/id/$pid/1200/1800"
            val author = item.optString("author").ifBlank { "Unsplash Artist" }
            val tier = classifyQualityTier(w, h)

            out += WallpaperEntity(
                id = "ps_$pid",
                sourceProvider = WallpaperSourceId.PICSUM.name,
                title = "Studio Frame #$pid · $author",
                author = author,
                sourcePageUrl = item.optString("url"),
                licenseName = WallpaperSourceId.PICSUM.licenseSummary,
                licenseUrl = item.optString("url"),
                category = category.displayName,
                tagsCsv = "curated,photography",
                thumbUrl = thumbUrl,
                previewUrl = previewUrl,
                fullUrl = fullUrl,
                width = w,
                height = h,
                qualityTier = tier,
                feedTag = feedMode.name,
                popularityScore = 300L - i * 2L,
                isDailyNew = feedMode == WallpaperFeedMode.DAILY_NEW,
                isTrending = feedMode == WallpaperFeedMode.TRENDING,
                isLatest = feedMode == WallpaperFeedMode.LATEST,
                validatedAtMs = nowMs,
                cachedAtMs = nowMs
            )
        }
        return out
    }
}
