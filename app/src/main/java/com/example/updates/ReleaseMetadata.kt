package com.example.updates

data class ReleaseAssetCandidate(
    val name: String,
    val downloadUrl: String,
)

data class AndroidReleaseAsset(
    val version: String,
    val fileName: String,
    val downloadUrl: String,
)

object ReleaseMetadata {
    private val versionPattern = Regex("^v?(0|[1-9]\\d*)\\.(0|[1-9]\\d*)\\.(0|[1-9]\\d*)$")

    fun compareVersions(left: String, right: String): Int {
        val leftParts = parseVersion(left)
        val rightParts = parseVersion(right)
        for (index in 0..2) {
            val comparison = leftParts[index].compareTo(rightParts[index])
            if (comparison != 0) return comparison
        }
        return 0
    }

    fun findLatestAndroidAsset(
        tagName: String,
        draft: Boolean,
        prerelease: Boolean,
        assets: List<ReleaseAssetCandidate>,
    ): AndroidReleaseAsset? {
        if (draft || prerelease) return null
        val version = tagName.removePrefix("v")
        if (!versionPattern.matches(version)) return null

        val fileName = "patogh2-v$version.apk"
        val expectedUrl = "https://github.com/mehditofighi73/dorehami2/releases/download/$tagName/$fileName"
        val asset = assets.firstOrNull { it.name == fileName && it.downloadUrl == expectedUrl } ?: return null
        return AndroidReleaseAsset(
            version = version,
            fileName = asset.name,
            downloadUrl = asset.downloadUrl,
        )
    }

    private fun parseVersion(value: String): List<Int> {
        val normalized = value.removePrefix("v")
        require(versionPattern.matches(normalized)) { "Invalid semantic version: $value" }
        return normalized.split('.').map(String::toInt)
    }
}
