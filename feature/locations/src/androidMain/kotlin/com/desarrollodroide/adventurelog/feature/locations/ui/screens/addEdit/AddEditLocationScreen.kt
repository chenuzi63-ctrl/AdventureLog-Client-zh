package com.desarrollodroide.adventurelog.feature.locations.ui.screens.addEdit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.desarrollodroide.adventurelog.core.model.Category
import com.desarrollodroide.adventurelog.core.model.ChinaTripExtData
import com.desarrollodroide.adventurelog.core.model.City
import com.desarrollodroide.adventurelog.core.model.Country
import com.desarrollodroide.adventurelog.core.model.Currencies
import com.desarrollodroide.adventurelog.core.model.GeocodeSearchResult
import com.desarrollodroide.adventurelog.core.model.Location
import com.desarrollodroide.adventurelog.core.model.Region
import com.desarrollodroide.adventurelog.core.model.ReverseGeocodeResult
import com.desarrollodroide.adventurelog.core.model.UserDetails
import com.desarrollodroide.adventurelog.core.model.Visit
import com.desarrollodroide.adventurelog.feature.locations.localizeLocationMessage
import com.desarrollodroide.adventurelog.feature.locations.ui.components.LocationsDiscardDialog
import com.desarrollodroide.adventurelog.feature.locations.ui.components.LocationsThemeHost
import com.desarrollodroide.adventurelog.feature.locations.ui.screens.addEdit.components.BasicInfoSection
import com.desarrollodroide.adventurelog.feature.locations.ui.screens.addEdit.components.DateSection
import com.desarrollodroide.adventurelog.feature.locations.ui.screens.addEdit.components.LocationSection
import com.desarrollodroide.adventurelog.feature.locations.ui.screens.addEdit.components.LocationsImagesSection
import com.desarrollodroide.adventurelog.feature.locations.ui.screens.addEdit.components.ScenicChinaExtSection
import com.desarrollodroide.adventurelog.feature.locations.ui.screens.addEdit.components.TagsSection
import com.desarrollodroide.adventurelog.feature.locations.ui.screens.addEdit.components.TrailsSection
import com.desarrollodroide.adventurelog.feature.locations.ui.screens.addEdit.data.LocationFormData
import com.desarrollodroide.adventurelog.feature.locations.ui.screens.addEdit.data.LocationFormSaver
import com.desarrollodroide.adventurelog.feature.locations.viewmodel.AddEditAdventureViewModel
import com.desarrollodroide.adventurelog.feature.ui.components.ContentColumn
import com.desarrollodroide.adventurelog.feature.ui.components.HideShellChrome
import com.desarrollodroide.adventurelog.feature.ui.components.MaxContentWidth
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import com.desarrollodroide.adventurelog.feature.ui.platform.PlatformBackHandler
import com.desarrollodroide.adventurelog.feature.ui.theme.ChinaMiuixTheme
import kotlinx.coroutines.launch
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import com.desarrollodroide.adventurelog.feature.ui.components.FloatingBottomBarSnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt

@Composable
fun AddEditLocationScreen(
    locationId: String?,
    location: Location?,
    onNavigateBack: () -> Unit,
    /** Open on the images section, scrolled to it: the form was reached by "Add photo". */
    openImages: Boolean = false,
    /** Open on the dates, for the place page's "Visit". */
    openVisits: Boolean = false,
    /** A new place started from a trip goes into that trip. */
    intoCollectionId: String? = null,
) {
    val viewModel = koinViewModel<AddEditAdventureViewModel> {
        parametersOf(locationId, location)
    }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) {
            onNavigateBack()
            viewModel.clearSavedState()
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { message ->
            snackbarHostState.showSnackbar(localizeLocationMessage(message))
            viewModel.clearError()
        }
    }

    LocationsThemeHost {
        AddEditLocationContent(
            openImages = openImages,
            openVisits = openVisits,
            isEditMode = locationId != null,
            existingLocation = uiState.existingLocation,
            existingLocationExt = uiState.existingLocationExt,
            chinaExtLoaded = uiState.chinaExtLoaded,
            categories = uiState.categories,
            isLoading = uiState.isLoading,
            isSaving = uiState.isSavingLocation,
            loadError = uiState.loadError,
            onRetryLoad = viewModel::retryLoad,
            onNavigateBack = onNavigateBack,
            onSave = { formData ->
                viewModel.saveLocation(formData, intoCollectionId)
            },
            locationSearchResults = uiState.locationSearchResults,
            locationSearchCity = uiState.locationSearchCity,
            locationSearchDegraded = uiState.locationSearchDegraded,
            locationSearchDegradedMessage = uiState.locationSearchDegradedMessage,
            isSearchingLocation = uiState.isSearchingLocation,
            onSearchCityChange = { city ->
                viewModel.updateSearchCity(city)
            },
            onSearchLocation = { query ->
                viewModel.searchLocations(query, uiState.locationSearchCity)
            },
            onSearchLocationNow = { query ->
                viewModel.searchLocationsNow(query, uiState.locationSearchCity)
            },
            onClearLocationSearch = {
                viewModel.clearLocationSearch()
            },
            onAddressCopied = {
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("已复制地址")
                }
            },
            onReverseGeocode = { lat, lon ->
                viewModel.reverseGeocode(lat, lon)
            },
            reverseGeocodeResult = uiState.reverseGeocodeResult,
            onAddCategory = { name, icon ->
                viewModel.createCategory(name = name, icon = icon)
            },
            defaultCurrency = viewModel.defaultCurrency,
            snackbarHostState = snackbarHostState,
        )
    }
}

@Composable
fun AddEditLocationContent(
    openImages: Boolean = false,
    /** Open on the dates, for the place page's "Visit". */
    openVisits: Boolean = false,
    isEditMode: Boolean = false,
    existingLocation: Location? = null,
    existingLocationExt: ChinaTripExtData.Location? = null,
    chinaExtLoaded: Boolean = true,
    categories: List<Category>,
    isLoading: Boolean = false,
    isSaving: Boolean = false,
    loadError: String? = null,
    onRetryLoad: () -> Unit = {},
    onNavigateBack: () -> Unit,
    onSave: (adventureData: LocationFormData) -> Unit,
    locationSearchResults: List<GeocodeSearchResult> = emptyList(),
    locationSearchCity: String = "",
    locationSearchDegraded: Boolean = false,
    locationSearchDegradedMessage: String? = null,
    isSearchingLocation: Boolean = false,
    onSearchCityChange: (String) -> Unit = {},
    onSearchLocation: (String) -> Unit = {},
    onSearchLocationNow: (String) -> Unit = onSearchLocation,
    onClearLocationSearch: () -> Unit = {},
    onAddressCopied: (String) -> Unit = {},
    onReverseGeocode: (Double, Double) -> Unit = { _, _ -> },
    reverseGeocodeResult: ReverseGeocodeResult? = null,
    onAddCategory: (name: String, icon: String) -> Unit = { _, _ -> },
    defaultCurrency: String = Currencies.DEFAULT,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState? = null,
) {
    val colors = MiuixTheme.colorScheme
    val resolvedSnackbarState = snackbarHostState ?: remember { SnackbarHostState() }

    if (isEditMode && (existingLocation == null || !chinaExtLoaded)) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = colors.surface,
            contentWindowInsets = WindowInsets(0),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (loadError == null) {
                    CircularProgressIndicator(size = 32.dp)
                } else {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 20.dp,
                        insideMargin = PaddingValues(20.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Text(
                                text = localizeLocationMessage(loadError),
                                style = MiuixTheme.textStyles.body1,
                                color = colors.onSurfaceContainer,
                                textAlign = TextAlign.Center,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                TextButton(
                                    text = "返回",
                                    onClick = onNavigateBack,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(
                                    text = "重试",
                                    onClick = onRetryLoad,
                                    colors = ButtonDefaults.textButtonColorsPrimary(),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }
        return
    }

    var formData by rememberSaveable(existingLocation?.id, existingLocationExt, stateSaver = LocationFormSaver) {
        mutableStateOf(locationFormOf(existingLocation, defaultCurrency, existingLocationExt))
    }

    LaunchedEffect(reverseGeocodeResult) {
        reverseGeocodeResult?.displayName?.let { displayName ->
            if (formData.location.isEmpty()) {
                formData = formData.copy(location = displayName)
            }
        }
    }

    val initialFormData = remember(existingLocation, existingLocationExt) {
        locationFormOf(existingLocation, defaultCurrency, existingLocationExt)
    }
    var confirmDiscard by remember { mutableStateOf(false) }
    val hasChanges = formData != initialFormData

    fun leave() {
        if (hasChanges) confirmDiscard = true else onNavigateBack()
    }

    PlatformBackHandler(enabled = hasChanges) { confirmDiscard = true }
    HideShellChrome()

    val scrollState = rememberScrollState()
    var imagesTop by remember { mutableStateOf<Int?>(null) }
    var scrolledToImages by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(imagesTop) {
        val top = imagesTop
        if (openImages && !scrolledToImages && top != null) {
            scrollState.animateScrollTo(top)
            scrolledToImages = true
        }
    }
    var visitsTop by remember { mutableStateOf<Int?>(null) }
    var scrolledToVisits by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(visitsTop) {
        val top = visitsTop
        if (openVisits && !scrolledToVisits && top != null) {
            scrollState.animateScrollTo(top)
            scrolledToVisits = true
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("addEditLocationRoot"),
        containerColor = colors.surface,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            SmallTopAppBar(
                title = if (isEditMode) "编辑地点" else "新建地点",
                defaultWindowInsetsPadding = false,
                navigationIcon = {
                    IconButton(onClick = { leave() }) {
                        Icon(
                            imageVector = ChinaIcons.Close,
                            contentDescription = "关闭",
                            tint = colors.onSurface,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                },
            )
        },
        bottomBar = {
            Surface(
                modifier = Modifier
                    .testTag("addEditLocationBottomBar")
                    .navigationBarsPadding()
                    .imePadding(),
                color = colors.surface,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = colors.dividerLine.copy(alpha = 0.45f))
                    // ContentColumn fills the maximum available height. In a Scaffold bottom-bar
                    // slot that becomes a full-screen Surface which covers the whole form.
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Row(
                            modifier = Modifier
                                .widthIn(max = MaxContentWidth)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            TextButton(
                                text = "取消",
                                onClick = { leave() },
                                enabled = !isSaving,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                text = when {
                                    isSaving -> "保存中…"
                                    isEditMode -> "保存修改"
                                    else -> "创建地点"
                                },
                                onClick = { onSave(formData) },
                                enabled = !isSaving,
                                colors = ButtonDefaults.textButtonColorsPrimary(),
                                modifier = Modifier.weight(1.4f),
                            )
                        }
                    }
                }
            }
        },
        snackbarHost = {
            FloatingBottomBarSnackbarHost(
                state = resolvedSnackbarState,
                bottomBarClearance = 16.dp,
            )
        },
    ) { paddingValues ->
        ContentColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("addEditLocationForm")
                    .verticalScroll(scrollState),
            ) {
                Spacer(modifier = Modifier.height(6.dp))

                BasicInfoSection(
                    formData = formData,
                    categories = categories,
                    onFormDataChange = { formData = it },
                    onAddCategory = onAddCategory,
                )

                LocationSection(
                    formData = formData,
                    onFormDataChange = { formData = it },
                    locationSearchResults = locationSearchResults,
                    locationSearchCity = locationSearchCity,
                    locationSearchDegraded = locationSearchDegraded,
                    locationSearchDegradedMessage = locationSearchDegradedMessage,
                    isSearchingLocation = isSearchingLocation,
                    onSearchCityChange = onSearchCityChange,
                    onSearchLocation = onSearchLocation,
                    onSearchLocationNow = onSearchLocationNow,
                    onClearLocationSearch = onClearLocationSearch,
                    onAddressCopied = onAddressCopied,
                    onReverseGeocode = onReverseGeocode,
                )

                ScenicChinaExtSection(
                    formData = formData,
                    onFormDataChange = { formData = it },
                )

                TagsSection(
                    formData = formData,
                    onFormDataChange = { formData = it },
                )

                TrailsSection(
                    formData = formData,
                    onFormDataChange = { formData = it },
                )

                Box(Modifier.onPlaced { imagesTop = it.positionInParent().y.roundToInt() }) {
                    LocationsImagesSection(
                        images = formData.images,
                        onImagesChange = { updatedImages ->
                            formData = formData.copy(images = updatedImages)
                        },
                        initiallyExpanded = openImages,
                    )
                }

                Box(Modifier.onPlaced { visitsTop = it.positionInParent().y.roundToInt() }) {
                    DateSection(
                        formData = formData,
                        onFormDataChange = { formData = it },
                        initiallyExpanded = openVisits,
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }

        LocationsDiscardDialog(
            show = confirmDiscard,
            isEditing = isEditMode,
            onDiscard = {
                confirmDiscard = false
                onNavigateBack()
            },
            onKeepEditing = { confirmDiscard = false },
        )
    }
}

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
    longitude = 116.397128,
    latitude = 39.916527,
)
private val mockRegion = Region(
    id = "region-beijing",
    name = "北京市",
    countryName = "中国",
    numCities = 1,
    longitude = 116.397128,
    latitude = 39.916527,
    countryId = 1,
)
private val mockCity = City(
    id = "city-beijing",
    name = "北京市",
    regionName = "北京市",
    countryName = "中国",
    longitude = 116.397128,
    latitude = 39.916527,
    regionId = "region-beijing",
)

@Preview
@Composable
private fun AddEditLocationScreenPreview() {
    ChinaMiuixTheme(colorSchemeMode = ColorSchemeMode.Light) {
        AddEditLocationContent(
            categories = listOf(
                Category("1", "general", "General", "🌍", "0"),
                Category("2", "hotel", "住宿", "🏨", "0"),
                Category("3", "museum", "博物馆", "🏛️", "0"),
            ),
            onNavigateBack = {},
            onSave = {},
            onSearchLocation = {},
            onClearLocationSearch = {},
            onReverseGeocode = { _, _ -> },
        )
    }
}

@Preview
@Composable
private fun AddEditLocationScreenWithDataPreview() {
    val sampleLocation = Location(
        id = "1",
        user = mockUser,
        name = "故宫博物院",
        description = "世界五大宫之首，感受紫禁城的历史气息。",
        category = Category("3", "museum", "博物馆", "🏛️", "0"),
        rating = 5.0,
        link = "https://www.dpm.org.cn",
        location = "北京市东城区景山前街4号",
        latitude = "39.9163",
        longitude = "116.3972",
        isPublic = true,
        tags = listOf("文化", "博物馆", "北京"),
        visits = listOf(
            Visit(
                id = "1",
                location = "1",
                startDate = "2026-01-15",
                endDate = "2026-01-15",
                timezone = "Asia/Shanghai",
                notes = "建议提前在官方小程序预约上午场",
                createdAt = "2026-01-15T10:00:00Z",
                updatedAt = "2026-01-15T10:00:00Z",
            ),
        ),
        createdAt = "2026-01-10T10:00:00Z",
        updatedAt = "2026-01-11T10:00:00Z",
        images = emptyList(),
        collections = emptyList(),
        isVisited = true,
        attachments = emptyList(),
        city = mockCity,
        country = mockCountry,
        region = mockRegion,
    )

    ChinaMiuixTheme(colorSchemeMode = ColorSchemeMode.Light) {
        AddEditLocationContent(
            isEditMode = true,
            existingLocation = sampleLocation,
            categories = listOf(
                Category("1", "general", "General", "🌍", "0"),
                Category("2", "hotel", "住宿", "🏨", "0"),
                Category("3", "museum", "博物馆", "🏛️", "0"),
            ),
            onNavigateBack = {},
            onSave = {},
            onSearchLocation = {},
            onClearLocationSearch = {},
            onReverseGeocode = { _, _ -> },
        )
    }
}

@Preview
@Composable
private fun AddEditLocationScreenDarkPreview() {
    ChinaMiuixTheme(colorSchemeMode = ColorSchemeMode.Dark) {
        AddEditLocationContent(
            categories = listOf(
                Category("1", "general", "General", "🌍", "0"),
                Category("2", "hotel", "住宿", "🏨", "0"),
                Category("3", "museum", "博物馆", "🏛️", "0"),
            ),
            onNavigateBack = {},
            onSave = {},
            onSearchLocation = {},
            onClearLocationSearch = {},
            onReverseGeocode = { _, _ -> },
        )
    }
}
