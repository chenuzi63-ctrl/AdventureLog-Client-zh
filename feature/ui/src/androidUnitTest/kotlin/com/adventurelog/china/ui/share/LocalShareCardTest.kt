package com.adventurelog.china.ui.share

import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LocalShareCardTest {

    @Test
    fun offscreenSizeAllowsTallPostersButRejectsIncompleteLayouts() {
        checkShareCardSize(1080, 1080, 7200)
        assertFailsWith<IllegalStateException> { checkShareCardSize(1080, 1, 1) }
        assertFailsWith<IllegalStateException> { checkShareCardSize(960, 960, 0) }
        assertFailsWith<IllegalStateException> { checkShareCardSize(0, 0, 1200) }
        assertFailsWith<IllegalStateException> { checkShareCardSize(65536, 65536, 65536) }
    }

    @Test
    fun `location card truncates long title and note and falls back when cover is missing`() {
        val longTitle = "这是一段非常长的中国古镇风景名胜区地点标题用于验证截断逻辑是否正常生效且不会撑爆排版"
        val longNote = "清晨六点到达古城南门，雾气还未散去，石板路泛着微光。".repeat(8)

        val formatted = formatLocationShareCard(
            LocationShareCardData(
                name = longTitle,
                categoryLabel = "人文古迹",
                regionOrAddress = "云南省丽江市古城区大研古镇",
                rating = 4.85,
                visitedDate = "2026-10-03",
                note = longNote,
                coverImageUri = "   ",
            ),
        )

        assertTrue(formatted.displayTitle.length <= MAX_SHARE_TITLE_CHARS)
        assertTrue(formatted.displayTitle.endsWith("…"))
        assertTrue(formatted.noteText!!.length <= MAX_SHARE_NOTE_CHARS)
        assertTrue(formatted.noteText!!.endsWith("…"))
        assertFalse(formatted.hasCoverImage)
        assertNull(formatted.coverImageUri)
        assertEquals("4.9 分", formatted.ratingText)
        assertEquals(SHARE_CARD_BRAND_FOOTER, formatted.footerText)
    }

    @Test
    fun `location card uses fallback title and ignores non-positive or NaN rating`() {
        val formatted = formatLocationShareCard(
            LocationShareCardData(
                name = "   \n  ",
                rating = Double.NaN,
                coverImageUri = "file:///data/user/0/app/cover.jpg",
            ),
        )

        assertEquals("未命名地点", formatted.displayTitle)
        assertNull(formatted.ratingText)
        assertTrue(formatted.hasCoverImage)
        assertEquals("file:///data/user/0/app/cover.jpg", formatted.coverImageUri)
        assertEquals("旅迹 · 本地记录", formatted.footerText)
    }

    @Test
    fun `trip card caps timeline to 6 stops and computes overflow count`() {
        val stops = (1..9).map { idx ->
            TripShareStopData(
                title = "第 $idx 站：川西风景打卡点",
                subtitle = "四川省甘孜州",
                dateLabel = "10/0$idx",
            )
        }

        val formatted = formatTripShareCard(
            TripShareCardData(
                title = "川西金秋环线自驾",
                startDate = "2026-10-01",
                endDate = "2026-10-09",
                dayCount = 9,
                stops = stops,
            ),
        )

        assertEquals(MAX_TRIP_TIMELINE_STOPS, formatted.visibleStops.size)
        assertEquals(listOf(1, 2, 3, 4, 5, 6), formatted.visibleStops.map { it.index })
        assertEquals(9, formatted.locationCount)
        assertEquals(3, formatted.overflowStopCount)
        assertEquals("还有 3 站未展开", formatted.overflowBadgeText)
        assertEquals("2026-10-01 — 2026-10-09", formatted.dateRangeText)
        assertEquals("共 9 个地点 · 9 天", formatted.summaryLine)
        assertEquals("旅迹 · 本地记录", formatted.footerText)
    }

    @Test
    fun `trip card respects explicit totalLocationCount larger than provided stops`() {
        val stops = (1..4).map { idx -> TripShareStopData(title = "站点 $idx") }

        val formatted = formatTripShareCard(
            TripShareCardData(
                title = "周末短途游",
                startDate = "2026-11-12",
                endDate = "2026-11-12",
                dayCount = 1,
                stops = stops,
                totalLocationCount = 10,
            ),
        )

        assertEquals("2026-11-12", formatted.dateRangeText)
        assertEquals(4, formatted.visibleStops.size)
        assertEquals(10, formatted.locationCount)
        assertEquals(6, formatted.overflowStopCount)
        assertEquals("还有 6 站未展开", formatted.overflowBadgeText)
    }

    @Test
    fun `exporter cache path authority and share plan resolution match spec`() = runBlocking {
        val fileName = shareCardFileName(
            kind = ShareCardKind.LOCATION,
            rawSlug = "../West Lake 杭州!",
            timestampMillis = 1700000000000L,
        )
        assertEquals("location_west_lake_1700000000000.png", fileName)

        val cacheFile = shareCardCacheFile(File("D:/tmp/cache"), fileName)
        assertEquals(SHARE_CARDS_CACHE_DIR, cacheFile.parentFile?.name)
        assertEquals(fileName, cacheFile.name)

        assertEquals(
            "com.desarrollodroide.adventurelog.provider",
            shareCardFileProviderAuthority("com.desarrollodroide.adventurelog"),
        )

        val imageResolution = resolveLocalSharePlan(
            subject = "西湖",
            text = "西湖 · 旅迹",
            chooserTitle = ShareCardKind.LOCATION.chooserTitle,
        ) {
            "content://com.desarrollodroide.adventurelog.provider/share_cards/$fileName"
        }
        assertEquals(LocalShareMode.IMAGE_PNG, imageResolution.intentSpec.mode)
        assertEquals(SHARE_CARD_MIME_PNG, imageResolution.intentSpec.mimeType)
        assertTrue(imageResolution.intentSpec.grantReadUriPermission)
        assertNull(imageResolution.fallbackMessage)

        val fallbackResolution = resolveLocalSharePlan(
            subject = "西湖",
            text = "西湖 · 旅迹",
            chooserTitle = ShareCardKind.LOCATION.chooserTitle,
        ) {
            error("Simulated OOM or IO error")
        }
        assertEquals(LocalShareMode.TEXT_FALLBACK, fallbackResolution.intentSpec.mode)
        assertEquals(SHARE_CARD_MIME_TEXT, fallbackResolution.intentSpec.mimeType)
        assertFalse(fallbackResolution.intentSpec.grantReadUriPermission)
        assertNull(fallbackResolution.intentSpec.streamUri)
        assertEquals(SHARE_CARD_FALLBACK_NOTICE, fallbackResolution.fallbackMessage)
    }

    @Test
    fun `bitmap render plan keeps normal posters unscaled and scales oversized bitmaps within budget`() {
        val normal = computeShareBitmapRenderPlan(width = 1080, height = 2400)
        assertEquals(1080, normal.bitmapWidth)
        assertEquals(2400, normal.bitmapHeight)
        assertEquals(1f, normal.scale)

        val tallOverDim = computeShareBitmapRenderPlan(width = 1080, height = 20_000)
        assertTrue(tallOverDim.scale < 1f)
        assertTrue(tallOverDim.bitmapWidth in 1..SHARE_CARD_MAX_BITMAP_DIMENSION_PX)
        assertTrue(tallOverDim.bitmapHeight in 1..SHARE_CARD_MAX_BITMAP_DIMENSION_PX)
        assertTrue(tallOverDim.bitmapWidth.toLong() * tallOverDim.bitmapHeight.toLong() <= SHARE_CARD_MAX_BITMAP_PIXELS)

        val wideOverPixels = computeShareBitmapRenderPlan(width = 5000, height = 5000)
        assertTrue(wideOverPixels.scale < 1f)
        assertTrue(wideOverPixels.bitmapWidth.toLong() * wideOverPixels.bitmapHeight.toLong() <= SHARE_CARD_MAX_BITMAP_PIXELS)
    }

    @Test
    fun `pruneShareCardCache removes expired temp and excess files and atomic write cleans up temp`() {
        val tempRoot = kotlin.io.path.createTempDirectory("share-card-cache-test").toFile()
        try {
            val cacheDir = File(tempRoot, SHARE_CARDS_CACHE_DIR).apply { mkdirs() }
            val now = 1_700_000_000_000L
            val expired = File(cacheDir, "old.png").apply {
                writeText("expired")
                setLastModified(now - SHARE_CARD_CACHE_MAX_AGE_MS - 60_000L)
            }
            val orphanTmp = File(cacheDir, "broken.png.123.tmp").apply {
                writeText("tmp")
                setLastModified(now - 1_000L)
            }
            val retained = (1..4).map { idx ->
                File(cacheDir, "card_$idx.png").apply {
                    writeText("card-$idx")
                    setLastModified(now - (5 - idx) * 60_000L)
                }
            }

            val deleted = pruneShareCardCache(
                cacheDir = tempRoot,
                nowMillis = now,
                maxAgeMillis = SHARE_CARD_CACHE_MAX_AGE_MS,
                maxFiles = 2,
            )
            assertEquals(4, deleted)
            assertFalse(expired.exists())
            assertFalse(orphanTmp.exists())
            assertFalse(retained[0].exists())
            assertFalse(retained[1].exists())
            assertTrue(retained[2].exists())
            assertTrue(retained[3].exists())

            val target = File(cacheDir, "atomic.png")
            writeFileAtomically(target) { it.write("png-bytes".toByteArray()) }
            assertEquals("png-bytes", target.readText())
            assertTrue(cacheDir.listFiles().orEmpty().none { it.name.endsWith(".tmp") })

            assertFailsWith<IllegalStateException> {
                writeFileAtomically(target) {
                    it.write("partial".toByteArray())
                    error("simulated write failure")
                }
            }
            assertEquals("png-bytes", target.readText())
            assertTrue(cacheDir.listFiles().orEmpty().none { it.name.endsWith(".tmp") })
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun `dispatchLocalShareResolution returns explicit failure when text fallback also fails`() {
        val imageResolution = LocalShareResolution(
            intentSpec = buildLocalImageShareIntentSpec(
                subject = "西湖",
                text = "西湖 · 旅迹",
                imageContentUri = "content://provider/share_cards/a.png",
                chooserTitle = ShareCardKind.LOCATION.chooserTitle,
            ),
            fallbackMessage = null,
        )
        val bothFailed = dispatchLocalShareResolution(
            resolution = imageResolution,
            subject = "西湖",
            shareText = "西湖 · 旅迹",
            chooserTitle = ShareCardKind.LOCATION.chooserTitle,
        ) { false }
        assertEquals(LocalShareMode.TEXT_FALLBACK, bothFailed.intentSpec.mode)
        assertEquals(SHARE_CARD_TEXT_FALLBACK_FAILED_NOTICE, bothFailed.fallbackMessage)

        val fallbackSucceeded = dispatchLocalShareResolution(
            resolution = imageResolution,
            subject = "西湖",
            shareText = "西湖 · 旅迹",
            chooserTitle = ShareCardKind.LOCATION.chooserTitle,
        ) { spec -> spec.mode == LocalShareMode.TEXT_FALLBACK }
        assertEquals(LocalShareMode.TEXT_FALLBACK, fallbackSucceeded.intentSpec.mode)
        assertEquals(SHARE_CARD_FALLBACK_NOTICE, fallbackSucceeded.fallbackMessage)

        val directTextFailed = dispatchLocalShareResolution(
            resolution = LocalShareResolution(
                intentSpec = buildLocalTextFallbackIntentSpec("西湖", "西湖 · 旅迹", ShareCardKind.LOCATION.chooserTitle),
                fallbackMessage = SHARE_CARD_FALLBACK_NOTICE,
            ),
            subject = "西湖",
            shareText = "西湖 · 旅迹",
            chooserTitle = ShareCardKind.LOCATION.chooserTitle,
        ) { false }
        assertEquals(SHARE_CARD_TEXT_FALLBACK_FAILED_NOTICE, directTextFailed.fallbackMessage)
    }
}
