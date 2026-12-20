package com.desarrollodroide.adventurelog.feature.world.ui.poster

import com.desarrollodroide.adventurelog.core.model.AnnualFootprintReport
import com.desarrollodroide.adventurelog.core.model.FootprintTopProvince
import com.desarrollodroide.adventurelog.feature.world.ui.state.toShareText
import kotlinx.coroutines.test.runTest
import java.io.File
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 年度足迹海报文件名生成、分享 Intent 构建与失败降级逻辑的 JVM 单元测试。 */
class AnnualFootprintPosterShareTest {

    private val sampleReport = AnnualFootprintReport(
        year = 2026,
        newProvincesCount = 4,
        newCitiesCount = 7,
        newDistrictsCount = 11,
        newScenicCount = 3,
        newLinesCount = 5,
        travelDays = 18,
        topProvinces = listOf(
            FootprintTopProvince("510000", "四川省", 6, 8),
            FootprintTopProvince("530000", "云南省", 4, 5),
            FootprintTopProvince("330000", "浙江省", 2, 3),
        ),
    )

    @Test
    fun posterFileNameFormatsYearAndClampsOutOfRangeValues() {
        assertEquals("annual_footprint_2026.png", posterFileName(2026))
        assertEquals("annual_footprint_2025.png", posterFileName(2025))
        assertEquals("annual_footprint_2000.png", posterFileName(2000))
        assertEquals("annual_footprint_2000.png", posterFileName(0))
        assertEquals("annual_footprint_2000.png", posterFileName(-2026))
        assertEquals("annual_footprint_9999.png", posterFileName(12345))
    }

    @Test
    fun posterCacheFileLivesUnderSharedPostersSubdirectory() {
        val fakeCacheDir = File("app-cache")
        val target = posterCacheFile(fakeCacheDir, 2026)

        assertEquals(SHARED_POSTERS_DIR, target.parentFile?.name)
        assertEquals("app-cache", target.parentFile?.parentFile?.name)
        assertEquals("annual_footprint_2026.png", target.name)
    }

    @Test
    fun fileProviderAuthorityMatchesManifestConventionForDebugAndRelease() {
        assertEquals(
            "com.desarrollodroide.adventurelog.provider",
            fileProviderAuthority("com.desarrollodroide.adventurelog"),
        )
        assertEquals(
            "com.desarrollodroide.adventurelog.debug.provider",
            fileProviderAuthority("com.desarrollodroide.adventurelog.debug"),
        )
    }

    @Test
    fun buildImageShareIntentSpecSetsPngStreamPermissionAndAggregateText() {
        val uri = "content://com.desarrollodroide.adventurelog.provider/shared_posters/annual_footprint_2026.png"

        val spec = buildImageShareIntentSpec(sampleReport, uri)

        assertEquals(ACTION_SEND, spec.action)
        assertEquals(MIME_TYPE_PNG, spec.mimeType)
        assertEquals(uri, spec.streamUri)
        assertTrue(spec.grantReadUriPermission)
        assertEquals(PosterShareMode.IMAGE_PNG, spec.mode)
        assertEquals("我的 2026 中国旅行年度足迹", spec.subject)
        assertEquals(sampleReport.toShareText(), spec.text)
        assertEquals(SHARE_CHOOSER_TITLE, spec.chooserTitle)
    }

    @Test
    fun buildTextFallbackShareIntentSpecClearsStreamAndUsesPlainText() {
        val spec = buildTextFallbackShareIntentSpec(sampleReport)

        assertEquals(ACTION_SEND, spec.action)
        assertEquals(MIME_TYPE_PLAIN_TEXT, spec.mimeType)
        assertNull(spec.streamUri)
        assertFalse(spec.grantReadUriPermission)
        assertEquals(PosterShareMode.TEXT_FALLBACK, spec.mode)
        assertEquals("我的 2026 中国旅行年度足迹", spec.subject)
        assertEquals(sampleReport.toShareText(), spec.text)
    }

    @Test
    fun resolvePosterSharePlanUsesImageShareWhenExportSucceeds() = runTest {
        val contentUri =
            "content://com.desarrollodroide.adventurelog.provider/shared_posters/annual_footprint_2026.png"

        val resolution = resolvePosterSharePlan(sampleReport) { contentUri }

        assertEquals(PosterShareMode.IMAGE_PNG, resolution.intentSpec.mode)
        assertEquals(MIME_TYPE_PNG, resolution.intentSpec.mimeType)
        assertEquals(contentUri, resolution.intentSpec.streamUri)
        assertTrue(resolution.intentSpec.grantReadUriPermission)
        assertEquals(sampleReport.toShareText(), resolution.intentSpec.text)
        assertNull(resolution.fallbackMessage)
    }

    @Test
    fun resolvePosterSharePlanFallsBackToPlainTextWhenCaptureThrows() = runTest {
        val resolution = resolvePosterSharePlan(sampleReport) {
            throw IllegalStateException("海报尚未完成绘制")
        }

        assertEquals(PosterShareMode.TEXT_FALLBACK, resolution.intentSpec.mode)
        assertEquals(MIME_TYPE_PLAIN_TEXT, resolution.intentSpec.mimeType)
        assertNull(resolution.intentSpec.streamUri)
        assertFalse(resolution.intentSpec.grantReadUriPermission)
        assertEquals(sampleReport.toShareText(), resolution.intentSpec.text)
        assertEquals(FALLBACK_TO_TEXT_NOTICE, resolution.fallbackMessage)
    }

    @Test
    fun resolvePosterSharePlanFallsBackToPlainTextWhenCacheWriteThrowsIoException() = runTest {
        val resolution = resolvePosterSharePlan(sampleReport) {
            throw IOException("磁盘空间不足")
        }

        assertEquals(PosterShareMode.TEXT_FALLBACK, resolution.intentSpec.mode)
        assertEquals(MIME_TYPE_PLAIN_TEXT, resolution.intentSpec.mimeType)
        assertNull(resolution.intentSpec.streamUri)
        assertEquals(FALLBACK_TO_TEXT_NOTICE, resolution.fallbackMessage)
    }

    @Test
    fun resolvePosterSharePlanFallsBackToPlainTextWhenUriIsNullOrBlank() = runTest {
        val nullResolution = resolvePosterSharePlan(sampleReport) { null }
        val blankResolution = resolvePosterSharePlan(sampleReport) { "   " }

        assertEquals(PosterShareMode.TEXT_FALLBACK, nullResolution.intentSpec.mode)
        assertEquals(FALLBACK_TO_TEXT_NOTICE, nullResolution.fallbackMessage)

        assertEquals(PosterShareMode.TEXT_FALLBACK, blankResolution.intentSpec.mode)
        assertEquals(FALLBACK_TO_TEXT_NOTICE, blankResolution.fallbackMessage)
    }

    @Test
    fun galleryExportConstantsMatchExpectedDirectoryAndSimplifiedChineseNotice() {
        assertEquals("Pictures/AdventureLog", GALLERY_RELATIVE_PATH)
        assertEquals("shared_posters", SHARED_POSTERS_DIR)
        assertTrue(SAVE_POSTER_SUCCESS_NOTICE.contains("相册"))
        assertTrue(FALLBACK_TO_TEXT_NOTICE.contains("纯文本"))
    }
}
