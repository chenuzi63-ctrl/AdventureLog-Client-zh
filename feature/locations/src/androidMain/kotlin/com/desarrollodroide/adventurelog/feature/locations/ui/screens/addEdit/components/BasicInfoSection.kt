package com.desarrollodroide.adventurelog.feature.locations.ui.screens.addEdit.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.core.model.Category
import com.desarrollodroide.adventurelog.feature.locations.ui.components.LocationsIconBadge
import com.desarrollodroide.adventurelog.feature.locations.ui.components.LocationsSectionCard
import com.desarrollodroide.adventurelog.feature.locations.ui.components.LocationsTextField
import com.desarrollodroide.adventurelog.feature.locations.ui.screens.addEdit.data.LocationFormData
import com.desarrollodroide.adventurelog.feature.ui.components.ImagePicker
import com.desarrollodroide.adventurelog.feature.ui.data.ImageFormData
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.BankCards
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun BasicInfoSection(
    formData: LocationFormData,
    categories: List<Category>,
    onFormDataChange: (LocationFormData) -> Unit,
    onNavigateBack: (() -> Unit)? = null,
    onAddCategory: (name: String, icon: String) -> Unit = { _, _ -> },
) {
    var expanded by remember { mutableStateOf(true) }
    var linkError by remember { mutableStateOf("") }

    fun validateUrl(url: String): Boolean {
        if (url.isBlank()) {
            linkError = ""
            return true
        }
        val hasProtocol = url.startsWith("http://", ignoreCase = true) ||
            url.startsWith("https://", ignoreCase = true)
        return if (!hasProtocol) {
            linkError = "链接必须以 http:// 或 https:// 开头"
            false
        } else {
            linkError = ""
            true
        }
    }

    LocationsSectionCard(
        title = "基本信息",
        icon = ChinaIcons.Notes,
        expanded = expanded,
        onExpandedChange = { expanded = it },
        leadingContent = onNavigateBack?.let { back ->
            {
                IconButton(onClick = back) {
                    Icon(
                        imageVector = ChinaIcons.Back,
                        contentDescription = "返回",
                        tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            LocationsTextField(
                value = formData.name,
                onValueChange = { onFormDataChange(formData.copy(name = it)) },
                label = "地点名称",
                leadingIcon = ChinaIcons.Edit,
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )

            CategoryChips(
                categories = categories,
                selectedCategory = formData.category,
                onCategorySelected = { onFormDataChange(formData.copy(category = it)) },
                onAddCategory = onAddCategory,
            )

            PriceField(
                price = formData.price,
                currency = formData.priceCurrency,
                onPriceChange = { onFormDataChange(formData.copy(price = it)) },
                onCurrencyChange = { onFormDataChange(formData.copy(priceCurrency = it)) },
            )

            LocationsRatingBar(
                rating = formData.rating,
                onRatingChanged = { onFormDataChange(formData.copy(rating = it)) },
            )

            QuickAddPhotoTile(
                photoCount = formData.images.size,
                onPhotoPicked = { picked ->
                    onFormDataChange(
                        formData.copy(
                            images = formData.images + picked.copy(isPrimary = formData.images.isEmpty()),
                        ),
                    )
                },
            )

            LocationsTextField(
                value = formData.link,
                onValueChange = { newValue ->
                    onFormDataChange(formData.copy(link = newValue))
                    validateUrl(newValue)
                },
                label = "网站链接",
                leadingIcon = ChinaIcons.Link,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Next,
                ),
                isError = linkError.isNotEmpty(),
                errorMessage = linkError,
            )

            LocationsTextField(
                value = formData.description,
                onValueChange = { onFormDataChange(formData.copy(description = it)) },
                label = "地点简介与游记备注",
                leadingIcon = ChinaIcons.Notes,
                singleLine = false,
                minLines = 3,
                maxLines = 6,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
            )

            PublicLocationToggleRow(
                checked = formData.isPublic,
                onCheckedChange = { onFormDataChange(formData.copy(isPublic = it)) },
            )
        }
    }
}

/**
 * 地点费用输入：国内版隐藏多币种下拉选择器，默认锁定 `CNY`（保留已有记录币种字段以兼容服务端）。
 */
@Composable
private fun PriceField(
    price: String,
    @Suppress("UNUSED_PARAMETER") currency: String,
    onPriceChange: (String) -> Unit,
    @Suppress("UNUSED_PARAMETER") onCurrencyChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LocationsTextField(
        value = price,
        onValueChange = onPriceChange,
        inputFilter = { typed ->
            val cleaned = typed.filter { it.isDigit() || it == '.' || it == ',' }.replace(',', '.')
            if (cleaned.count { it == '.' } <= 1) cleaned else price
        },
        label = "价格 (CNY)",
        leadingIcon = MiuixIcons.BankCards,
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Decimal,
            imeAction = ImeAction.Next,
        ),
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
private fun LocationsRatingBar(
    rating: Int,
    onRatingChanged: (Int) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "评分",
                style = MiuixTheme.textStyles.footnote1,
                fontWeight = FontWeight.Medium,
                color = colors.onSurfaceVariantSummary,
            )
            Text(
                text = if (rating > 0) "$rating / 5 分" else "未评分",
                style = MiuixTheme.textStyles.footnote1,
                color = if (rating > 0) colors.primary else colors.onSurfaceVariantSummary,
            )
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 14.dp,
            colors = CardDefaults.defaultColors(
                color = colors.surfaceContainerHigh,
                contentColor = colors.onSurfaceContainer,
            ),
            insideMargin = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (star in 1..5) {
                    val active = star <= rating
                    IconButton(
                        onClick = { onRatingChanged(if (rating == star) 0 else star) },
                    ) {
                        Icon(
                            imageVector = if (active) ChinaIcons.FavoritesFill else ChinaIcons.Favorites,
                            contentDescription = "评分 $star 星",
                            tint = if (active) colors.primary else colors.onSurfaceVariantActions,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickAddPhotoTile(
    photoCount: Int,
    onPhotoPicked: (ImageFormData) -> Unit,
) {
    var picking by remember { mutableStateOf(false) }
    val colors = MiuixTheme.colorScheme

    Surface(
        onClick = { picking = true },
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceContainerHigh,
        border = BorderStroke(1.dp, colors.dividerLine.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LocationsIconBadge(icon = ChinaIcons.Photos)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (photoCount == 0) "快速添加照片" else "已添加 $photoCount 张照片",
                    style = MiuixTheme.textStyles.body1,
                    fontWeight = FontWeight.Medium,
                    color = colors.onSurfaceContainer,
                )
                Text(
                    text = "从相册选择图片，首张将自动设为封面",
                    style = MiuixTheme.textStyles.footnote1,
                    color = colors.onSurfaceVariantSummary,
                )
            }
            Icon(
                imageVector = ChinaIcons.Add,
                contentDescription = "添加照片",
                tint = colors.primary,
                modifier = Modifier.size(20.dp),
            )
        }
    }

    if (picking) {
        ImagePicker(
            onImageSelected = { picked ->
                picking = false
                onPhotoPicked(picked)
            },
            onDismiss = { picking = false },
        )
    }
}

@Composable
private fun PublicLocationToggleRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 14.dp,
        colors = CardDefaults.defaultColors(
            color = colors.surfaceContainerHigh,
            contentColor = colors.onSurfaceContainer,
        ),
        insideMargin = PaddingValues(0.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(value = checked, onValueChange = onCheckedChange, role = Role.Switch)
                .heightIn(min = 60.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LocationsIconBadge(
                icon = if (checked) ChinaIcons.Unlock else ChinaIcons.Lock,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "公开地点",
                    style = MiuixTheme.textStyles.body1,
                    fontWeight = FontWeight.Medium,
                    color = colors.onSurfaceContainer,
                )
                Text(
                    text = if (checked) "其他用户可在公开页面看到此地点" else "仅自己可见",
                    style = MiuixTheme.textStyles.footnote1,
                    color = colors.onSurfaceVariantSummary,
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = null,
            )
        }
    }
}
