package com.desarrollodroide.adventurelog.feature.detail.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adventurelog.china.contract.LodgingScenicExtUiModel
import com.adventurelog.china.ui.components.LodgingScenicExtCard
import com.desarrollodroide.adventurelog.core.common.utils.formatChineseDateTime24
import com.desarrollodroide.adventurelog.core.model.Attachment
import com.desarrollodroide.adventurelog.core.model.Category
import com.desarrollodroide.adventurelog.core.model.ChinaTripExtData
import com.desarrollodroide.adventurelog.core.model.City
import com.desarrollodroide.adventurelog.core.model.ContentImage
import com.desarrollodroide.adventurelog.core.model.Country
import com.desarrollodroide.adventurelog.core.model.Currencies
import com.desarrollodroide.adventurelog.core.model.Location
import com.desarrollodroide.adventurelog.core.model.Region
import com.desarrollodroide.adventurelog.core.model.UltraSlimCollection
import com.desarrollodroide.adventurelog.core.model.UserDetails
import com.desarrollodroide.adventurelog.core.model.Visit
import com.desarrollodroide.adventurelog.core.model.hasDisplayableFields
import com.desarrollodroide.adventurelog.core.model.preview.PreviewData
import com.desarrollodroide.adventurelog.core.model.tracks
import com.desarrollodroide.adventurelog.feature.detail.ui.components.AboutBody
import com.desarrollodroide.adventurelog.feature.detail.ui.components.AdventurePhotosCarousel
import com.desarrollodroide.adventurelog.feature.detail.ui.components.AttachmentsSection
import com.desarrollodroide.adventurelog.feature.detail.ui.components.CollectionsSection
import com.desarrollodroide.adventurelog.feature.detail.ui.components.CompactPlaceBar
import com.desarrollodroide.adventurelog.feature.detail.ui.components.DetailSection
import com.desarrollodroide.adventurelog.feature.detail.ui.components.DetailThemeHost
import com.desarrollodroide.adventurelog.feature.detail.ui.components.FactRow
import com.desarrollodroide.adventurelog.feature.detail.ui.components.MapBody
import com.desarrollodroide.adventurelog.feature.detail.ui.components.NoPhotoCard
import com.desarrollodroide.adventurelog.feature.detail.ui.components.PlaceActionsToolbar
import com.desarrollodroide.adventurelog.feature.detail.ui.components.PlaceFactsStrip
import com.desarrollodroide.adventurelog.feature.detail.ui.components.PlaceHeadline
import com.desarrollodroide.adventurelog.feature.detail.ui.components.PlacePhotoHero
import com.desarrollodroide.adventurelog.feature.detail.ui.components.TrailsSection
import com.desarrollodroide.adventurelog.feature.detail.ui.components.VisitsSection
import com.desarrollodroide.adventurelog.feature.detail.ui.components.longDate
import com.desarrollodroide.adventurelog.feature.detail.ui.components.placeFacts
import com.desarrollodroide.adventurelog.feature.detail.viewmodel.AdventureDetailViewModel
import com.desarrollodroide.adventurelog.feature.detail.viewmodel.LocationState
import com.desarrollodroide.adventurelog.feature.ui.components.FloatingBottomBarSnackbarHost
import com.desarrollodroide.adventurelog.feature.ui.components.PrivateLocationShareDialog
import com.desarrollodroide.adventurelog.feature.ui.components.HideShellChrome
import com.desarrollodroide.adventurelog.feature.ui.components.OpenInMapsSheet
import com.desarrollodroide.adventurelog.feature.ui.theme.ChinaMiuixTheme
import com.desarrollodroide.adventurelog.feature.ui.util.CANNOT_OPEN_LINK
import com.desarrollodroide.adventurelog.feature.ui.util.tryOpenWebLink
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun AdventureDetailScreenRoute(
    locationId: String,
    onBackClick: () -> Unit,
    onCollectionClick: (UltraSlimCollection) -> Unit = {},
    showBack: Boolean = true,
    /** 打开地点编辑表单；为 null 时隐藏编辑入口。 */
    onEditClick: ((Location) -> Unit)? = null,
    /** 打开地点编辑表单并定位到图片；为 null 时回退到 [onEditClick]。 */
    onAddPhotoClick: ((Location) -> Unit)? = null,
    /** 打开地点编辑表单并定位到到访日期；为 null 时隐藏“到访记录”入口。 */
    onAddVisitClick: ((Location) -> Unit)? = null,
) {
    val viewModel = koinViewModel<AdventureDetailViewModel>()
    if (showBack) HideShellChrome()

    LaunchedEffect(locationId) {
        viewModel.loadLocation(locationId)
    }

    val locationState by viewModel.locationState.collectAsStateWithLifecycle()
    val locationExt by viewModel.locationExt.collectAsStateWithLifecycle()
    val collections by viewModel.collections.collectAsStateWithLifecycle()
    val openingAttachmentId by viewModel.openingAttachmentId.collectAsStateWithLifecycle()
    val attachmentMessage by viewModel.attachmentMessage.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val cannotOpen: () -> Unit = { scope.launch { snackbarHostState.showSnackbar(CANNOT_OPEN_LINK) } }

    var mapsSheetLocation by remember { mutableStateOf<Location?>(null) }
    var privateShareTarget by remember { mutableStateOf<Location?>(null) }
    var showMapsSheet by remember { mutableStateOf(false) }

    LaunchedEffect(attachmentMessage) {
        attachmentMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearAttachmentMessage()
        }
    }

    DetailThemeHost {
        val colors = MiuixTheme.colorScheme
        when (val state = locationState) {
            is LocationState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.surface)
                        .navigationBarsPadding(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }

            is LocationState.Success -> {
                Box(modifier = Modifier.fillMaxSize()) {
                    AdventureDetailScreen(
                        location = state.location,
                        collections = collections,
                        locationExt = locationExt,
                        onBackClick = onBackClick,
                        onEditClick = onEditClick?.let { edit -> { edit(state.location) } },
                        onAddPhotoClick = (onAddPhotoClick ?: onEditClick)?.let { add -> { add(state.location) } },
                        onAddVisitClick = onAddVisitClick?.let { add -> { add(state.location) } },
                        onOpenMap = { _: String, _: String ->
                            mapsSheetLocation = state.location
                            showMapsSheet = true
                        },
                        onOpenLink = { url: String -> if (!uriHandler.tryOpenWebLink(url)) cannotOpen() },
                        openingAttachmentId = openingAttachmentId,
                        onOpenAttachment = viewModel::openAttachment,
                        onShareLocation = {
                            if (state.location.isPublic) {
                                viewModel.shareLocation(state.location)
                            } else {
                                privateShareTarget = state.location
                            }
                        },
                        onCollectionClick = onCollectionClick,
                        showBack = showBack,
                    )

                    mapsSheetLocation?.let { place ->
                        OpenInMapsSheet(
                            latitude = place.latitude.orEmpty(),
                            longitude = place.longitude.orEmpty(),
                            placeName = place.name,
                            address = place.location,
                            shareUrl = place.link?.takeIf { it.isNotBlank() },
                            show = showMapsSheet,
                            onDismiss = { showMapsSheet = false },
                            onCannotOpen = cannotOpen,
                        )
                    }

                    PrivateLocationShareDialog(
                        show = privateShareTarget != null,
                        onShareWithoutQr = {
                            val target = privateShareTarget
                            privateShareTarget = null
                            target?.let { viewModel.shareLocation(it, includeQr = false) }
                        },
                        onShareWithQr = {
                            val target = privateShareTarget
                            privateShareTarget = null
                            target?.let { viewModel.shareLocation(it, includeQr = true) }
                        },
                        onDismiss = { privateShareTarget = null },
                    )

                    FloatingBottomBarSnackbarHost(
                        state = snackbarHostState,
                        bottomBarClearance = 96.dp,
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }
            }

            is LocationState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.surface)
                        .navigationBarsPadding()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "无法加载该地点",
                            style = MiuixTheme.textStyles.title3,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = state.message,
                            style = MiuixTheme.textStyles.body2,
                            color = colors.onSurfaceVariantSummary,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        TextButton(
                            text = "返回",
                            onClick = onBackClick,
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AdventureDetailScreen(
    location: Location,
    collections: List<UltraSlimCollection> = emptyList(),
    locationExt: ChinaTripExtData.Location? = null,
    onBackClick: () -> Unit,
    onEditClick: (() -> Unit)? = null,
    onAddPhotoClick: (() -> Unit)? = onEditClick,
    onAddVisitClick: (() -> Unit)? = null,
    onOpenMap: (String, String) -> Unit,
    onOpenLink: (String) -> Unit,
    openingAttachmentId: String? = null,
    onOpenAttachment: (Attachment) -> Unit = {},
    onShareLocation: () -> Unit = {},
    onCollectionClick: (UltraSlimCollection) -> Unit = {},
    showBack: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    val colors = MiuixTheme.colorScheme
    val cover = location.images.firstOrNull()?.image?.takeIf { it.isNotBlank() }
    val lat = location.latitude
    val lon = location.longitude
    val hasCoordinates = !lat.isNullOrBlank() && !lon.isNullOrBlank()
    val link = location.link?.takeIf { it.isNotBlank() }
    val hasFloatingToolbar = hasCoordinates || link != null || onEditClick != null || onAddVisitClick != null

    CompositionLocalProvider(LocalContentColor provides colors.onSurface) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(colors.surface),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                if (cover == null) {
                    CompactPlaceBar(
                        onBackClick = onBackClick,
                        onShareClick = onShareLocation,
                        onEditClick = null,
                        showBack = showBack,
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState),
                ) {
                    if (cover != null) {
                        PlacePhotoHero(
                            images = location.images,
                            onBackClick = onBackClick,
                            onShareClick = onShareLocation,
                            showBack = showBack,
                            scrollOffset = { scrollState.value },
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp)
                            .padding(top = 16.dp, bottom = if (hasFloatingToolbar) 128.dp else 32.dp),
                        verticalArrangement = Arrangement.spacedBy(24.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            PlaceHeadline(location)
                            PlaceFactsStrip(
                                facts = placeFacts(location, collections),
                                onCollectionClick = onCollectionClick,
                            )
                        }

                        locationExt?.takeIf { it.hasDisplayableFields() }?.let { ext ->
                            LodgingScenicExtCard(
                                model = LodgingScenicExtUiModel(
                                    title = location.name,
                                    isLodging = false,
                                    roomTypeOrHours = ext.openingHours,
                                    phoneOrPlatform = ext.reservationPlatform,
                                    nearbyOrTicketNote = ext.ticketPriceNote,
                                    reservationRequired = ext.reservationRequired == true,
                                    reservationTimeText = ext.reservationTime
                                        ?.let(::formatChineseDateTime24)
                                        ?.takeIf { it.isNotBlank() },
                                ),
                            )
                        }

                        if (cover == null && onAddPhotoClick != null) {
                            NoPhotoCard(categoryIcon = location.category?.icon, onAddPhoto = onAddPhotoClick)
                        }

                        location.description?.takeIf { it.isNotBlank() }?.let { description ->
                            DetailSection(title = "关于") {
                                AboutBody(description = description)
                            }
                        }

                        if (location.images.size > 1) {
                            DetailSection(title = "照片 (${location.images.size})") {
                                AdventurePhotosCarousel(images = location.images)
                            }
                        }

                        val tracks = remember(location) { location.tracks }
                        if (hasCoordinates || tracks.isNotEmpty()) {
                            DetailSection(title = "地点") {
                                MapBody(
                                    latitude = lat,
                                    longitude = lon,
                                    emoji = location.category?.icon,
                                    visited = location.isVisited,
                                    tracks = tracks,
                                )
                            }
                        }

                        if (location.visits.isNotEmpty()) {
                            DetailSection(title = "到访") {
                                VisitsSection(visits = location.visits)
                            }
                        }

                        if (collections.size > 1) {
                            DetailSection(title = "行程") {
                                CollectionsSection(
                                    collections = collections,
                                    onCollectionClick = onCollectionClick,
                                )
                            }
                        }

                        if (location.attachments.isNotEmpty()) {
                            DetailSection(title = "附件") {
                                AttachmentsSection(
                                    attachments = location.attachments,
                                    openingAttachmentId = openingAttachmentId,
                                    onOpenAttachment = onOpenAttachment,
                                )
                            }
                        }

                        if (location.trails.isNotEmpty()) {
                            DetailSection(title = "轨迹") {
                                TrailsSection(trails = location.trails, onOpenTrail = onOpenLink)
                            }
                        }

                        DetailSection(title = "详情") {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 18.dp,
                                insideMargin = PaddingValues(0.dp),
                            ) {
                                location.price?.let { price ->
                                    val code = location.priceCurrency?.takeIf { it.isNotBlank() }
                                        ?: Currencies.DEFAULT
                                    FactRow(
                                        label = "价格",
                                        value = "${Currencies.formatAmount(price)} $code",
                                    )
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        color = colors.dividerLine.copy(alpha = 0.45f),
                                    )
                                }
                                FactRow(label = "已添加", value = longDate(location.createdAt))
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    color = colors.dividerLine.copy(alpha = 0.45f),
                                )
                                FactRow(label = "最近更新", value = longDate(location.updatedAt))
                            }
                        }
                    }
                }
            }

            if (cover != null) {
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .windowInsetsTopHeight(WindowInsets.statusBars)
                        .background(colors.surface),
                )
            }

            PlaceActionsToolbar(
                onOpenMaps = if (hasCoordinates) ({ onOpenMap(lat!!, lon!!) }) else null,
                onOpenWebsite = link?.let { url -> { onOpenLink(url) } },
                onEdit = onEditClick,
                onAddVisit = onAddVisitClick,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 24.dp),
            )
        }
    }
}

// 预览样例

private val mockUser = UserDetails(
    uuid = "user123",
    username = "previewUser",
    dateJoined = "2025-01-01T00:00:00Z",
)

private val mockCountry = Country(
    id = 1,
    name = "中国",
    countryCode = "CN",
    flagUrl = "",
    numRegions = 1,
    numVisits = 1,
    subregion = "东亚",
    capital = "北京",
    longitude = 104.0668,
    latitude = 30.5728,
)

private val mockRegion = Region(
    id = "region-sichuan",
    name = "四川省",
    countryName = "中国",
    numCities = 1,
    longitude = 104.0668,
    latitude = 30.5728,
    countryId = 1,
)

private val mockCity = City(
    id = "city-chengdu",
    name = "成都市",
    regionName = "四川省",
    countryName = "中国",
    longitude = 104.0668,
    latitude = 30.5728,
    regionId = "region-sichuan",
)

private fun createAdventureWithMultipleImages(): Location {
    val images = listOf(
        ContentImage(
            id = "img1",
            image = "https://images.unsplash.com/photo-1571896349842-33c89424de2d",
            isPrimary = true,
            user = "user123",
        ),
        ContentImage(
            id = "img2",
            image = "https://images.unsplash.com/photo-1566073771259-6a8506099945",
            isPrimary = false,
            user = "user123",
        ),
    )

    return Location(
        id = "adv1",
        user = mockUser,
        name = "青城山徒步",
        description = "幽静山林与古道相连，适合周末半日轻徒步与摄影。",
        rating = 4.5,
        tags = listOf("徒步", "自然", "摄影"),
        location = "四川省成都市都江堰市",
        isPublic = true,
        collections = emptyList(),
        createdAt = "2025-01-15T10:00:00.000Z",
        updatedAt = "2025-01-20T14:30:00.000Z",
        images = images,
        link = "https://example.com/qingcheng-mountain",
        longitude = "103.5694",
        latitude = "30.9009",
        visits = listOf(
            Visit(
                id = "visit1",
                location = "adv1",
                startDate = "2025-08-13T00:00:00Z",
                endDate = "2025-08-13T00:00:00Z",
                notes = "清晨入山空气极佳",
                timezone = "Asia/Shanghai",
                createdAt = "2025-08-13T00:00:00Z",
                updatedAt = "2025-08-13T00:00:00Z",
            ),
        ),
        isVisited = true,
        category = Category(
            id = "cat1",
            name = "hiking",
            displayName = "徒步",
            icon = "🥾",
            numAdventures = "10",
        ),
        attachments = emptyList(),
        city = mockCity,
        country = mockCountry,
        region = mockRegion,
    )
}

@org.jetbrains.compose.ui.tooling.preview.Preview
@Composable
private fun AdventureDetailScreenLightPreview() {
    val mockCollections = PreviewData.sampleUltraSlimCollections.take(2)

    ChinaMiuixTheme(colorSchemeMode = ColorSchemeMode.Light) {
        Surface(color = MiuixTheme.colorScheme.surface, modifier = Modifier.fillMaxSize()) {
            AdventureDetailScreen(
                location = createAdventureWithMultipleImages(),
                collections = mockCollections,
                onBackClick = {},
                onEditClick = {},
                onOpenMap = { _, _ -> },
                onOpenLink = {},
            )
        }
    }
}

@org.jetbrains.compose.ui.tooling.preview.Preview
@Composable
private fun AdventureDetailScreenDarkPreview() {
    ChinaMiuixTheme(colorSchemeMode = ColorSchemeMode.Dark) {
        Surface(color = MiuixTheme.colorScheme.surface, modifier = Modifier.fillMaxSize()) {
            AdventureDetailScreen(
                location = createAdventureWithMultipleImages().copy(
                    name = "川西观星营地",
                    description = "海拔三千米的银河与星空露营点。",
                    tags = listOf("摄影", "星空", "露营"),
                    isPublic = false,
                ),
                collections = emptyList(),
                onBackClick = {},
                onEditClick = {},
                onOpenMap = { _, _ -> },
                onOpenLink = {},
            )
        }
    }
}

@org.jetbrains.compose.ui.tooling.preview.Preview
@Composable
private fun AdventureDetailScreenNoImagePreview() {
    val adventureNoImage = createAdventureWithMultipleImages().copy(
        id = "no-img",
        name = "无封面地点预览",
        description = "暂无封面照片时的紧凑顶栏与添加照片引导卡片。",
        images = emptyList(),
        link = null,
        longitude = null,
        latitude = null,
        visits = emptyList(),
        isVisited = false,
        category = null,
    )

    ChinaMiuixTheme(colorSchemeMode = ColorSchemeMode.Light) {
        Surface(color = MiuixTheme.colorScheme.surface, modifier = Modifier.fillMaxSize()) {
            AdventureDetailScreen(
                location = adventureNoImage,
                collections = emptyList(),
                onBackClick = {},
                onEditClick = {},
                onOpenMap = { _, _ -> },
                onOpenLink = {},
            )
        }
    }
}
