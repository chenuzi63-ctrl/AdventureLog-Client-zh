package com.desarrollodroide.adventurelog.feature.locations.local

import kotlin.test.Test
import kotlinx.datetime.TimeZone
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LocalPlacesStateTest {

    private val samplePlaces = listOf(
        LocalPlaceRecord(
            id = "p-1",
            name = "西湖断桥",
            description = "杭州清晨散步",
            categoryId = "builtin-sight",
            latitude = 30.259,
            longitude = 120.151,
            address = "浙江省杭州市西湖区",
            rating = 4.8,
            isVisited = true,
            isFavorite = true,
            createdAt = 1_000L,
            updatedAt = 3_000L,
        ),
        LocalPlaceRecord(
            id = "p-2",
            name = "成都宽窄巷子",
            description = "火锅与茶馆",
            categoryId = "builtin-food",
            latitude = 30.663,
            longitude = 104.053,
            address = "四川省成都市青羊区",
            rating = 4.5,
            isVisited = false,
            isFavorite = false,
            createdAt = 2_000L,
            updatedAt = 5_000L,
        ),
        LocalPlaceRecord(
            id = "p-3",
            name = "故宫博物院",
            description = "紫禁城红墙",
            categoryId = "builtin-sight",
            address = "北京市东城区",
            rating = 5.0,
            isVisited = true,
            isFavorite = false,
            createdAt = 2_500L,
            updatedAt = 4_000L,
        ),
    )

    @Test
    fun filterLocalPlacesCombinesKeywordCategoryVisitedAndFavorites() {
        val allOrdered = filterLocalPlaces(samplePlaces, LocalPlaceFilter())
        assertEquals(listOf("p-2", "p-3", "p-1"), allOrdered.map { it.id })

        val byKeyword = filterLocalPlaces(samplePlaces, LocalPlaceFilter(keyword = "杭州"))
        assertEquals(listOf("p-1"), byKeyword.map { it.id })

        val byCategoryAndVisited = filterLocalPlaces(
            samplePlaces,
            LocalPlaceFilter(categoryId = "builtin-sight", visitedFilter = LocalVisitedFilter.VISITED),
        )
        assertEquals(listOf("p-3", "p-1"), byCategoryAndVisited.map { it.id })

        val unvisitedOnly = filterLocalPlaces(
            samplePlaces,
            LocalPlaceFilter(visitedFilter = LocalVisitedFilter.UNVISITED),
        )
        assertEquals(listOf("p-2"), unvisitedOnly.map { it.id })

        val favoritesOnly = filterLocalPlaces(
            samplePlaces,
            LocalPlaceFilter(favoritesOnly = true),
        )
        assertEquals(listOf("p-1"), favoritesOnly.map { it.id })
    }

    @Test
    fun editorDraftValidationRejectsInvalidValuesAndParsesValidInput() {
        val blankName = LocalPlaceEditorDraft(name = "   ").validate()
        assertFalse(blankName.isValid)
        assertNotNull(blankName.nameError)

        val outOfRange = LocalPlaceEditorDraft(
            name = "测试点",
            latitudeText = "91.5",
            longitudeText = "-200",
            ratingText = "6.0",
        ).validate()
        assertFalse(outOfRange.isValid)
        assertNotNull(outOfRange.latitudeError)
        assertNotNull(outOfRange.longitudeError)
        assertNotNull(outOfRange.ratingError)

        val valid = LocalPlaceEditorDraft(
            name = "  黄山光明顶 ",
            categoryId = "builtin-sight",
            address = "安徽省黄山市",
            latitudeText = "30.1325",
            longitudeText = "118.1686",
            ratingText = "4.9",
            description = "云海日出",
            isVisited = true,
            isFavorite = true,
        ).validate()
        assertTrue(valid.isValid)
        val input = assertNotNull(valid.input)
        assertEquals("黄山光明顶", input.name)
        assertEquals(30.1325, input.latitude)
        assertEquals(118.1686, input.longitude)
        assertEquals(4.9, input.rating)
        assertTrue(input.isVisited)
        assertTrue(input.isFavorite)
    }

    @Test
    fun crudStateHelpersUpsertToggleAndDeletePlaces() {
        val inserted = LocalPlaceRecord(
            id = "p-4",
            name = "鼓浪屿",
            updatedAt = 9_000L,
        )
        val afterInsert = applyPlaceUpsert(samplePlaces, inserted)
        assertEquals("p-4", afterInsert.first().id)

        val afterEdit = applyPlaceUpsert(afterInsert, inserted.copy(name = "鼓浪屿日光岩", updatedAt = 10_000L))
        assertEquals("鼓浪屿日光岩", afterEdit.first().name)
        assertEquals(4, afterEdit.size)

        val afterFavorite = applyFavoriteToggle(afterEdit, "p-2", now = 11_000L)
        assertTrue(afterFavorite.first { it.id == "p-2" }.isFavorite)

        val afterVisited = applyVisitedToggle(afterFavorite, "p-2", now = 12_000L)
        assertTrue(afterVisited.first { it.id == "p-2" }.isVisited)

        val afterDelete = applyPlaceDelete(afterVisited, "p-2")
        assertNull(afterDelete.firstOrNull { it.id == "p-2" })
        assertEquals(3, afterDelete.size)
    }

    @Test
    fun detailMapsToShareableLocationWithPrimaryCoverAndLatestVisit() {
        val visitMillis = assertNotNull(parseIsoDateToEpochMillis("2026-10-05"))
        assertEquals("2026-10-05", formatEpochMillisAsIsoDate(visitMillis))
        assertNull(parseIsoDateToEpochMillis("2026-02-30"))

        val detail = LocalPlaceDetail(
            place = samplePlaces.first(),
            category = LocalCategoryRecord("builtin-sight", "sight", "景点", "landmark", true),
            visits = listOf(
                LocalVisitRecord(
                    id = "v-1",
                    locationId = "p-1",
                    startDateMillis = visitMillis,
                    notes = "清晨人少",
                    createdAt = visitMillis,
                    updatedAt = visitMillis,
                ),
            ),
            media = listOf(
                LocalMediaRecord(
                    id = "m-1",
                    ownerType = "location",
                    ownerId = "p-1",
                    mediaType = "image",
                    relPath = "media/images/a.jpg",
                    resolvedUri = "file:///data/media/images/a.jpg",
                    isPrimary = false,
                ),
                LocalMediaRecord(
                    id = "m-2",
                    ownerType = "location",
                    ownerId = "p-1",
                    mediaType = "image",
                    relPath = "media/images/b.jpg",
                    resolvedUri = "file:///data/media/images/b.jpg",
                    isPrimary = true,
                ),
            ),
        )

        val shareable = detail.toShareableLocation()
        assertEquals("西湖断桥", shareable.name)
        assertEquals("景点", shareable.category?.displayName)
        assertEquals("浙江省杭州市西湖区", shareable.location)
        assertEquals(4.8, shareable.rating)
        assertEquals("file:///data/media/images/b.jpg", shareable.images.single().image)
        assertEquals("2026-10-05", shareable.visits.single().startDate)
    }

    @Test
    fun sortLocalCategoriesPlacesOtherAlwaysLastAndOrdersCoreCategories() {
        val mixed = listOf(
            LocalCategoryRecord("builtin-other", "other", "其他", "tag", true),
            LocalCategoryRecord("builtin-hotel", "lodging", "住宿", "bed", true),
            LocalCategoryRecord("custom-cafe", "cafe", "咖啡馆", "cup", false),
            LocalCategoryRecord("builtin-sight", "sight", "景点", "landmark", true),
            LocalCategoryRecord("builtin-food", "food", "美食", "utensils", true),
        )
        val sorted = LocalPlacesUiState(categories = mixed).sortedCategories
        assertEquals(
            listOf("景点", "美食", "住宿", "咖啡馆", "其他"),
            sorted.map { it.displayName },
        )
    }

    @Test
    fun poiSelectionAndReverseGeocodeUpdateDraftAndValidateAdcode() {
        val base = LocalPlaceEditorDraft(name = "旧名称", address = "旧地址", adcode = "110101")
        val afterPoi = applyPoiSelection(
            draft = base,
            name = "杭州西湖",
            address = "浙江省杭州市西湖区龙井路1号",
            latitude = 30.2429,
            longitude = 120.1487,
            adcode = "330106",
        )
        assertEquals("杭州西湖", afterPoi.name)
        assertEquals("浙江省杭州市西湖区龙井路1号", afterPoi.address)
        assertEquals("30.2429", afterPoi.latitudeText)
        assertEquals("120.1487", afterPoi.longitudeText)
        assertEquals("330106", afterPoi.adcode)

        val validated = afterPoi.validate()
        assertTrue(validated.isValid)
        assertEquals("330106", validated.input?.adcode)

        val afterRev = applyReverseGeocode(
            draft = afterPoi.copy(adcode = null),
            displayName = "浙江省杭州市西湖区断桥残雪",
            adcode = "330106",
        )
        assertEquals("浙江省杭州市西湖区断桥残雪", afterRev.address)
        assertEquals("330106", afterRev.adcode)

        val invalidAdcode = afterRev.copy(adcode = "abc").validate()
        assertTrue(invalidAdcode.isValid)
        assertNull(invalidAdcode.input?.adcode)
    }

    @Test
    fun formatAndParseIsoDateRespectTimeZoneForBeijingEarlyMorning() {
        val utcZone = TimeZone.UTC
        val beijingZone = TimeZone.of("Asia/Shanghai")
        val april30UtcStart = assertNotNull(parseIsoDateToEpochMillis("2026-04-30", utcZone))
        val beijingEarlyMorningMillis = april30UtcStart + (16L * 3600L + 30L * 60L) * 1000L

        assertEquals("2026-04-30", formatEpochMillisAsIsoDate(beijingEarlyMorningMillis, utcZone))
        assertEquals("2026-05-01", formatEpochMillisAsIsoDate(beijingEarlyMorningMillis, beijingZone))

        val may1BeijingStart = assertNotNull(parseIsoDateToEpochMillis("2026-05-01", beijingZone))
        assertEquals("2026-05-01", formatEpochMillisAsIsoDate(may1BeijingStart, beijingZone))
        assertEquals("2026-04-30", formatEpochMillisAsIsoDate(may1BeijingStart, utcZone))
    }

    @Test
    fun validateRejectsNonFiniteCoordinatesAndManualEditClearsAdcode() {
        val nanLat = LocalPlaceEditorDraft(name = "测试", latitudeText = "NaN", longitudeText = "120.0").validate()
        assertFalse(nanLat.isValid)
        assertNotNull(nanLat.latitudeError)

        val infLng = LocalPlaceEditorDraft(name = "测试", latitudeText = "30.0", longitudeText = "Infinity").validate()
        assertFalse(infLng.isValid)
        assertNotNull(infLng.longitudeError)

        val nanRating = LocalPlaceEditorDraft(name = "测试", ratingText = "NaN").validate()
        assertFalse(nanRating.isValid)
        assertNotNull(nanRating.ratingError)

        val draftWithAdcode = LocalPlaceEditorDraft(
            name = "西湖",
            latitudeText = "30.25",
            longitudeText = "120.14",
            adcode = "330106",
        )
        val editedLat = draftWithAdcode.withManualLatitude("30.26")
        assertNull(editedLat.adcode)
        assertFalse(editedLat.matchesCoordinates(30.25, 120.14))
        assertTrue(editedLat.matchesCoordinates(30.26, 120.14))

        val editedLng = draftWithAdcode.withManualLongitude("120.15")
        assertNull(editedLng.adcode)
        assertTrue(editedLng.matchesCoordinates(30.25, 120.15))
    }
}
