package com.desarrollodroide.adventurelog.feature.settings.ui.screen

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.desarrollodroide.adventurelog.core.constants.ThemeMode
import com.desarrollodroide.adventurelog.core.domain.repository.SettingsRepository
import com.desarrollodroide.adventurelog.core.model.PublicUser
import com.desarrollodroide.adventurelog.feature.settings.ui.components.SettingsItemDivider
import com.desarrollodroide.adventurelog.feature.settings.ui.components.SettingsUserAvatar
import com.desarrollodroide.adventurelog.feature.settings.ui.components.localizeSettingsMessage
import com.desarrollodroide.adventurelog.feature.settings.ui.components.settingsInitialsOf
import com.desarrollodroide.adventurelog.feature.settings.viewmodel.ProfileState
import com.desarrollodroide.adventurelog.feature.settings.viewmodel.UsersViewModel
import com.desarrollodroide.adventurelog.feature.ui.components.ContentColumn
import com.desarrollodroide.adventurelog.feature.ui.components.HideShellChrome
import com.desarrollodroide.adventurelog.feature.ui.components.LocalShellActionHost
import com.desarrollodroide.adventurelog.feature.ui.components.LocalShellRailActionHost
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import com.desarrollodroide.adventurelog.feature.ui.theme.ChinaMiuixDefaultKeyColor
import com.desarrollodroide.adventurelog.feature.ui.theme.ChinaMiuixTheme
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TopAppBar
import com.desarrollodroide.adventurelog.feature.ui.components.TopLevelBottomSheet
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical

/**
 * 服务器上开启公开个人主页的旅伴列表（纯 Miuix 0.9.4 实现）。
 */
@Composable
fun UsersScreen(
    modifier: Modifier = Modifier,
    viewModel: UsersViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val settingsRepository: SettingsRepository = koinInject()
    val themeMode by settingsRepository.getThemeMode().collectAsStateWithLifecycle(initialValue = ThemeMode.AUTO)
    val dynamicColors by settingsRepository.getUseDynamicColors().collectAsStateWithLifecycle(initialValue = false)

    val onPhoneInShell = LocalShellActionHost.current != null
    val onWideInShell = LocalShellRailActionHost.current != null
    if (onPhoneInShell) {
        HideShellChrome()
    }
    val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher

    ChinaMiuixTheme(
        themeMode = themeMode,
        useDynamicColors = dynamicColors,
        keyColor = if (dynamicColors) null else ChinaMiuixDefaultKeyColor,
    ) {
        val scrollBehavior = MiuixScrollBehavior()
        val showMiuixTopBar = !onWideInShell

        Scaffold(
            modifier = modifier.fillMaxSize().navigationBarsPadding().imePadding(),
            topBar = {
                if (showMiuixTopBar) {
                    TopAppBar(
                        title = "旅伴主页",
                        largeTitle = "旅伴主页",
                        subtitle = if (state.isLoading) "正在加载公开主页…" else "${state.users.size} 个公开个人主页",
                        scrollBehavior = scrollBehavior,
                        defaultWindowInsetsPadding = false,
                        navigationIcon = {
                            if (onPhoneInShell && backDispatcher != null) {
                                IconButton(onClick = { backDispatcher.onBackPressed() }) {
                                    Icon(
                                        imageVector = ChinaIcons.Back,
                                        contentDescription = "返回",
                                        tint = MiuixTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        },
                    )
                }
            },
        ) { innerPadding ->
            when {
                state.isLoading -> Box(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }

                state.error != null -> UsersStateMessage(
                    icon = ChinaIcons.UploadCloud,
                    title = "无法加载用户列表",
                    body = localizeSettingsMessage(state.error),
                    isError = true,
                    modifier = Modifier.fillMaxSize().padding(innerPadding).padding(32.dp),
                ) {
                    TextButton(
                        text = "重试",
                        onClick = viewModel::load,
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                    )
                }

                else -> ContentColumn(modifier = Modifier.fillMaxSize()) {
                    val people = state.filtered
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (showMiuixTopBar) {
                                    Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
                                } else {
                                    Modifier
                                },
                            )
                            .overScrollVertical(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = innerPadding.calculateTopPadding() + 8.dp,
                            bottom = innerPadding.calculateBottomPadding() + 36.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (!showMiuixTopBar) {
                            item(key = "count") {
                                SmallTitle(
                                    text = "${state.users.size} 个公开个人主页",
                                    insideMargin = PaddingValues(start = 12.dp, end = 12.dp, bottom = 4.dp),
                                )
                            }
                        }

                        if (state.users.size > 8 || state.query.isNotBlank()) {
                            item(key = "search") {
                                TextField(
                                    value = state.query,
                                    onValueChange = viewModel::onQueryChange,
                                    label = "搜索旅伴昵称或用户名",
                                    singleLine = true,
                                    leadingIcon = {
                                        Icon(
                                            imageVector = ChinaIcons.Search,
                                            contentDescription = null,
                                            tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                            modifier = Modifier.padding(start = 14.dp, end = 4.dp).size(20.dp),
                                        )
                                    },
                                    trailingIcon = if (state.query.isNotEmpty()) {
                                        {
                                            IconButton(
                                                onClick = { viewModel.onQueryChange("") },
                                                modifier = Modifier.padding(end = 4.dp),
                                            ) {
                                                Icon(
                                                    imageVector = ChinaIcons.Clear,
                                                    contentDescription = "清除搜索",
                                                    tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                    } else {
                                        null
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }

                        if (state.users.isEmpty()) {
                            item(key = "empty") {
                                UsersStateMessage(
                                    icon = ChinaIcons.Community,
                                    title = "暂无公开个人主页",
                                    body = "当其他旅伴开启公开个人主页后，会显示在这里。",
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 48.dp),
                                )
                            }
                        } else if (people.isEmpty()) {
                            item(key = "noMatch") {
                                UsersStateMessage(
                                    icon = ChinaIcons.Search,
                                    title = "未找到匹配的旅伴",
                                    body = "请尝试更换关键词重新搜索。",
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 40.dp),
                                )
                            }
                        } else {
                            item(key = "usersCard") {
                                Card(modifier = Modifier.fillMaxWidth()) {
                                    people.forEachIndexed { index, person ->
                                        if (index > 0) SettingsItemDivider(insetStart = 72.dp)
                                        UserPreferenceRow(
                                            user = person,
                                            isSelected = state.profile?.person?.uuid == person.uuid,
                                            onClick = { viewModel.openProfile(person) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        ProfileSheet(
            profile = state.profile,
            onRetry = viewModel::retryProfile,
            onDismiss = viewModel::closeProfile,
        )
    }
}

@Composable
private fun UserPreferenceRow(
    user: PublicUser,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    ArrowPreference(
        title = user.displayName,
        summary = "@${user.username}",
        startAction = {
            Box(modifier = Modifier.padding(end = 6.dp)) {
                SettingsUserAvatar(
                    imageUrl = user.profilePic?.takeIf { it.isNotBlank() },
                    initials = settingsInitialsOf(user.displayName, user.username),
                    size = 44.dp,
                )
            }
        },
        holdDownState = isSelected,
        onClick = onClick,
    )
}

@Composable
private fun UsersStateMessage(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    action: (@Composable () -> Unit)? = null,
) {
    val accent = if (isError) MiuixTheme.colorScheme.error else MiuixTheme.colorScheme.primary
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .squircleBackground(color = accent.copy(alpha = 0.14f), cornerRadius = 22.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(34.dp),
            )
        }
        Text(
            text = title,
            style = MiuixTheme.textStyles.title3,
            fontWeight = FontWeight.SemiBold,
            color = MiuixTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        if (body.isNotBlank()) {
            Text(
                text = body,
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                textAlign = TextAlign.Center,
            )
        }
        if (action != null) {
            Spacer(Modifier.height(4.dp))
            action()
        }
    }
}

@Composable
private fun ProfileSheet(
    profile: ProfileState?,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    TopLevelBottomSheet(
        show = profile != null,
        title = "公开主页概览",
        onDismissRequest = onDismiss,
    ) {
        if (profile != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    SettingsUserAvatar(
                        imageUrl = profile.person.profilePic?.takeIf { it.isNotBlank() },
                        initials = settingsInitialsOf(profile.person.displayName, profile.person.username),
                        size = 60.dp,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = profile.person.displayName,
                            style = MiuixTheme.textStyles.title3,
                            fontWeight = FontWeight.Bold,
                            color = MiuixTheme.colorScheme.onBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "@${profile.person.username}",
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }

                val stats = profile.stats
                when {
                    profile.isLoading -> Box(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }

                    profile.error != null -> Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = localizeSettingsMessage(profile.error),
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                        )
                        TextButton(
                            text = "重试",
                            onClick = onRetry,
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                        )
                    }

                    stats != null -> Column(
                        modifier = Modifier.padding(bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ProfileNumber("地点", stats.locationCount.toString(), Modifier.weight(1f))
                            ProfileNumber("已去过", stats.visitedLocationCount.toString(), Modifier.weight(1f))
                            ProfileNumber("行程", stats.tripsCount.toString(), Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ProfileNumber("国家", stats.visitedCountryCount.toString(), Modifier.weight(1f))
                            ProfileNumber("省/州", stats.visitedRegionCount.toString(), Modifier.weight(1f))
                            ProfileNumber("城市", stats.visitedCityCount.toString(), Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileNumber(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        cornerRadius = 14.dp,
        insideMargin = PaddingValues(vertical = 14.dp, horizontal = 8.dp),
        colors = CardDefaults.defaultColors(
            color = MiuixTheme.colorScheme.secondaryContainer,
            contentColor = MiuixTheme.colorScheme.onBackground,
        ),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MiuixTheme.textStyles.title3,
                fontWeight = FontWeight.Bold,
                color = MiuixTheme.colorScheme.onBackground,
                maxLines = 1,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
    }
}
