package com.example.core.version

data class ParsedReleaseVersion(
    val major: Int,
    val minor: Int,
    val patch: Int,
    val buildNumber: Int,
    val versionName: String,
    val versionCode: Int
)

/**
 * Single shared versioning logic used by Gradle (`buildSrc`), in-app self-updater, and unit tests.
 *
 * Accepted tags (optional leading 'v'/'V'):
 * - MAJOR.MINOR (e.g. v2.1 -> 2010000)
 * - MAJOR.MINOR.PATCH (e.g. v2.0.0 -> 2000000, v2.2.0 -> 2020000)
 * - Optional '-build.N' suffix (e.g. v2.0.0-build.6 -> 2000006, v2.2.1-build.3 -> 2020103)
 *
 * Formula: MAJOR * 1_000_000 + MINOR * 10_000 + PATCH * 100 + N
 */
object ReleaseVersioning {

    const val DEFAULT_VERSION_NAME = "2.0.0"
    const val DEFAULT_VERSION_CODE = 2_000_000

    private val TAG_REGEX = Regex(
        """^[vV]?(\d+)\.(\d+)(?:\.(\d+))?(?:-build\.(\d+))?$"""
    )

    private val FLAVOR_SUFFIX_REGEX = Regex("""-(lite|full)$""", RegexOption.IGNORE_CASE)

    fun parseTagOrNull(rawTag: String?): ParsedReleaseVersion? {
        val trimmed = rawTag?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        val match = TAG_REGEX.matchEntire(trimmed) ?: return null

        val major = match.groupValues[1].toIntOrNull() ?: return null
        val minor = match.groupValues[2].toIntOrNull() ?: return null
        val patch = match.groupValues[3].takeIf { it.isNotEmpty() }?.toIntOrNull() ?: 0
        val buildNum = match.groupValues[4].takeIf { it.isNotEmpty() }?.toIntOrNull() ?: 0

        if (major < 0 || minor !in 0..99 || patch !in 0..99 || buildNum !in 0..99) {
            return null
        }

        val cleanedTag = trimmed.removePrefix("v").removePrefix("V")
        val code = computeVersionCode(major, minor, patch, buildNum)
        return ParsedReleaseVersion(
            major = major,
            minor = minor,
            patch = patch,
            buildNumber = buildNum,
            versionName = cleanedTag,
            versionCode = code
        )
    }

    fun computeVersionCode(major: Int, minor: Int, patch: Int, buildNumber: Int = 0): Int =
        major * 1_000_000 + minor * 10_000 + patch * 100 + buildNumber

    fun parseTag(rawTag: String?): ParsedReleaseVersion {
        return parseTagOrNull(rawTag) ?: ParsedReleaseVersion(
            major = 2,
            minor = 0,
            patch = 0,
            buildNumber = 0,
            versionName = DEFAULT_VERSION_NAME,
            versionCode = DEFAULT_VERSION_CODE
        )
    }

    fun parseInstalledVersionName(versionName: String?): ParsedReleaseVersion {
        val stripped = versionName?.trim().orEmpty().replace(FLAVOR_SUFFIX_REGEX, "")
        return parseTag(stripped)
    }

    fun fromEnv(envTag: String? = System.getenv("RELEASE_TAG")): ParsedReleaseVersion =
        parseTag(envTag)
}
