package com.adventurelog.china.contract

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class ChinaContractsTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun batch1ModelsRoundTripAndDefaults() {
        assertEquals("高铁", ChinaTransportMode.HIGH_SPEED_RAIL.label)
        assertEquals("飞机", ChinaTransportMode.FLIGHT.label)

        val boardingFull = BoardingCardUiModel(
            id = "trans_001",
            mode = ChinaTransportMode.HIGH_SPEED_RAIL,
            code = "G79",
            fromName = "北京南站",
            toName = "上海虹桥站",
            departureTimeText = "08:30",
            arrivalTimeText = "16:45",
            dateText = "2026年12月25日",
            waitingArea = "二楼候车厅",
            gate = "12A",
            seat = "05车 12F",
            note = "12306 已出票，刷身份证进站",
        )
        assertEquals(boardingFull, json.decodeFromString<BoardingCardUiModel>(json.encodeToString(boardingFull)))

        val boardingMinimal = BoardingCardUiModel(
            id = "trans_002",
            mode = ChinaTransportMode.FLIGHT,
            code = "MU5701",
            fromName = "首都机场",
            toName = "长水机场",
            departureTimeText = "09:05",
            arrivalTimeText = "12:40",
            dateText = "2026年12月26日",
        )
        assertNull(boardingMinimal.waitingArea)
        assertNull(boardingMinimal.gate)
        assertNull(boardingMinimal.seat)
        assertNull(boardingMinimal.note)

        val weather = WeatherCardUiModel(
            city = "玉溪市",
            currentTempC = 16,
            currentWeather = "多云",
            humidityPct = 52,
            updatedText = "10:00",
            forecasts = listOf(
                WeatherForecastItem("2026-12-18", "周五", "晴", 20, 7),
                WeatherForecastItem("2026-12-19", "周六", "多云", 19, 8),
            ),
            outOfRangeTip = null,
        )
        assertEquals(weather, json.decodeFromString<WeatherCardUiModel>(json.encodeToString(weather)))

        val nextTrip = NextTripCardUiModel(
            tripId = "trip_2026_yuxi",
            title = "玉溪抚仙湖冬日环湖四日",
            destination = "云南省玉溪市",
            dateRangeText = "12月25日 - 12月30日",
            statusBadge = "还有 7 天",
            checklistDone = 6,
            checklistTotal = 10,
            weatherSummary = "16° 多云",
        )
        assertEquals(nextTrip, json.decodeFromString<NextTripCardUiModel>(json.encodeToString(nextTrip)))
    }

    @Test
    fun batch2ModelsRoundTripAndDefaults() {
        val template = PackingTemplateUiModel(
            id = "tpl_domestic",
            name = "国内长途出行",
            category = "通用",
            items = listOf("身份证", "驾照", "现金"),
        )
        assertEquals(template, json.decodeFromString<PackingTemplateUiModel>(json.encodeToString(template)))

        val emptyFootprint = FootprintSummaryUiModel(
            provincesCount = 0,
            citiesCount = 0,
            districtsCount = 0,
            scenic5ACount = 0,
        )
        assertEquals(34, emptyFootprint.provincesTotal)
        assertEquals(emptyFootprint, json.decodeFromString<FootprintSummaryUiModel>(json.encodeToString(emptyFootprint)))

        val budget = TripBudgetSummaryUiModel(
            totalBudgetCents = 800_000L,
            totalSpentCents = 452_050L,
            slices = listOf(
                BudgetCategorySlice("交通", 180_000L, 0xFF3482FF),
                BudgetCategorySlice("住宿", 150_000L, 0xFF129C8E),
            ),
        )
        assertEquals(budget, json.decodeFromString<TripBudgetSummaryUiModel>(json.encodeToString(budget)))
    }

    @Test
    fun batch3ModelsRoundTripAndDefaults() {
        val poiDefaultProvider = ChinaPoiSearchItemUiModel(
            id = "poi_2",
            name = "阿婆情纳西腊排骨火锅",
            address = "云南省丽江市古城区七星街 88 号",
            categoryLabel = "美食",
            distanceText = "860 m",
        )
        assertEquals("高德", poiDefaultProvider.providerLabel)
        assertEquals(poiDefaultProvider, json.decodeFromString<ChinaPoiSearchItemUiModel>(json.encodeToString(poiDefaultProvider)))

        val expense = TripExpenseItemUiModel(
            id = "exp_1",
            title = "丽江 → 大理 高铁二等座",
            categoryLabel = "交通",
            categoryColorHex = 0xFF3482FF,
            amountCents = 12_800L,
            dateText = "12月25日",
            note = "12306 订单已出票",
        )
        assertEquals(expense, json.decodeFromString<TripExpenseItemUiModel>(json.encodeToString(expense)))

        val spot = ScenicSpotItemUiModel(
            id = "spot_2",
            name = "玉龙雪山景区",
            levelLabel = "4A",
            regionText = "云南省 · 丽江市",
        )
        assertFalse(spot.checkedIn)
        assertNull(spot.checkInDateText)
        assertEquals(spot, json.decodeFromString<ScenicSpotItemUiModel>(json.encodeToString(spot)))
    }

    @Test
    fun batch4ModelsRoundTripAndDefaults() {
        val lodgingExtMinimal = LodgingScenicExtUiModel(
            title = "丽江古城漫心酒店",
            isLodging = true,
        )
        assertFalse(lodgingExtMinimal.reservationRequired)
        assertNull(lodgingExtMinimal.roomTypeOrHours)
        assertNull(lodgingExtMinimal.phoneOrPlatform)
        assertNull(lodgingExtMinimal.nearbyOrTicketNote)
        assertNull(lodgingExtMinimal.reservationTimeText)
        assertNull(lodgingExtMinimal.extraNote)
        assertEquals(
            lodgingExtMinimal,
            json.decodeFromString<LodgingScenicExtUiModel>(json.encodeToString(lodgingExtMinimal)),
        )

        val lodgingExtFull = LodgingScenicExtUiModel(
            title = "故宫博物院",
            isLodging = false,
            roomTypeOrHours = "08:30–17:00（周一闭馆）",
            phoneOrPlatform = "官方小程序「故宫博物院」",
            nearbyOrTicketNote = "旺季门票 60 元，淡季 40 元",
            reservationRequired = true,
            reservationTimeText = "提前 7 天 20:00 放票",
            extraNote = "午门入院，神武门出院",
        )
        assertEquals(
            lodgingExtFull,
            json.decodeFromString<LodgingScenicExtUiModel>(json.encodeToString(lodgingExtFull)),
        )

        val transportLineMinimal = TransportLineItemUiModel(
            code = "G318",
            name = "318 国道",
            isHighSpeedRail = false,
            subtitle = "川藏南线",
        )
        assertFalse(transportLineMinimal.checkedIn)
        assertNull(transportLineMinimal.checkInDateText)
        assertEquals(
            transportLineMinimal,
            json.decodeFromString<TransportLineItemUiModel>(json.encodeToString(transportLineMinimal)),
        )

        val transportLineFull = TransportLineItemUiModel(
            code = "HSR_JINGHU",
            name = "京沪高铁",
            isHighSpeedRail = true,
            subtitle = "北京南 ↔ 上海虹桥",
            checkedIn = true,
            checkInDateText = "2026-10-02",
        )
        assertEquals(
            transportLineFull,
            json.decodeFromString<TransportLineItemUiModel>(json.encodeToString(transportLineFull)),
        )

        val posterMinimal = AnnualFootprintPosterUiModel(year = 2026)
        assertEquals(0, posterMinimal.newProvincesCount)
        assertEquals(0, posterMinimal.newCitiesCount)
        assertEquals(0, posterMinimal.newScenicCount)
        assertEquals(0, posterMinimal.newLinesCount)
        assertEquals(0, posterMinimal.travelDays)
        assertEquals(emptyList<String>(), posterMinimal.topProvinces)
        assertEquals(
            posterMinimal,
            json.decodeFromString<AnnualFootprintPosterUiModel>(json.encodeToString(posterMinimal)),
        )

        val posterFull = AnnualFootprintPosterUiModel(
            year = 2026,
            newProvincesCount = 5,
            newCitiesCount = 12,
            newScenicCount = 18,
            newLinesCount = 4,
            travelDays = 26,
            topProvinces = listOf("云南省", "四川省", "北京市"),
        )
        assertEquals(
            posterFull,
            json.decodeFromString<AnnualFootprintPosterUiModel>(json.encodeToString(posterFull)),
        )
    }
}
