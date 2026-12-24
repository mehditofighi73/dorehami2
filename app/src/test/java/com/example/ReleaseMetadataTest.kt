package com.example

import com.example.updates.ReleaseAssetCandidate
import com.example.updates.ReleaseMetadata
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Test

class ReleaseMetadataTest {
    @Test
    fun compareVersionsUsesNumericSegments() {
        assertEquals(1, ReleaseMetadata.compareVersions("2.0.10", "2.0.9"))
        assertEquals(-1, ReleaseMetadata.compareVersions("2.1.0", "2.10.0"))
        assertEquals(0, ReleaseMetadata.compareVersions("v2.1.0", "2.1.0"))
    }

    @Test
    fun findsOnlyTheExpectedApkFromTheOfficialRepository() {
        val asset = ReleaseMetadata.findLatestAndroidAsset(
            tagName = "v2.1.0",
            draft = false,
            prerelease = false,
            assets = listOf(
                ReleaseAssetCandidate(
                    name = "patogh2-v2.1.0.apk",
                    downloadUrl = "https://github.com/mehditofighi73/dorehami2/releases/download/v2.1.0/patogh2-v2.1.0.apk",
                ),
                ReleaseAssetCandidate(
                    name = "patogh2-v2.1.0.apk.sha256",
                    downloadUrl = "https://github.com/mehditofighi73/dorehami2/releases/download/v2.1.0/patogh2-v2.1.0.apk.sha256",
                ),
            ),
        )

        assertNotNull(asset)
        assertEquals("2.1.0", asset?.version)
        assertEquals("patogh2-v2.1.0.apk", asset?.fileName)
    }

    @Test
    fun rejectsDraftPrereleaseAndUntrustedDownloadUrls() {
        val trustedAsset = ReleaseAssetCandidate(
            name = "patogh2-v2.1.0.apk",
            downloadUrl = "https://github.com/mehditofighi73/dorehami2/releases/download/v2.1.0/patogh2-v2.1.0.apk",
        )
        assertNull(
            ReleaseMetadata.findLatestAndroidAsset(
                tagName = "v2.1.0", draft = true, prerelease = false, assets = listOf(trustedAsset),
            ),
        )
        assertNull(
            ReleaseMetadata.findLatestAndroidAsset(
                tagName = "v2.1.0", draft = false, prerelease = true, assets = listOf(trustedAsset),
            ),
        )
        assertNull(
            ReleaseMetadata.findLatestAndroidAsset(
                tagName = "v2.1.0",
                draft = false,
                prerelease = false,
                assets = listOf(trustedAsset.copy(downloadUrl = "https://example.com/patogh2.apk")),
            ),
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsMalformedVersionStrings() {
        ReleaseMetadata.compareVersions("latest", "2.1.0")
    }
}
