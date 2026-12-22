package com.desarrollodroide.adventurelog.feature.world.ui.poster

import android.app.Activity
import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.content.FileProvider
import com.desarrollodroide.adventurelog.core.model.AnnualFootprintReport
import com.desarrollodroide.adventurelog.feature.world.ui.state.WorldUiState
import com.desarrollodroide.adventurelog.feature.world.ui.state.toShareText
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

internal const val SHARED_POSTERS_DIR = "shared_posters"
internal const val MIME_TYPE_PNG = "image/png"
internal const val MIME_TYPE_PLAIN_TEXT = "text/plain"
internal const val ACTION_SEND = "android.intent.action.SEND"
internal const val GALLERY_RELATIVE_PATH = "Pictures/AdventureLog"
internal const val SHARE_CHOOSER_TITLE = "分享年度足迹"
internal const val FALLBACK_TO_TEXT_NOTICE = "海报图片生成失败，已切换为纯文本分享"
internal const val SAVE_POSTER_SUCCESS_NOTICE = "已保存海报到相册（Pictures/AdventureLog）"
internal const val SAVE_POSTER_FAILED_NOTICE = "保存海报失败，请稍后重试"

private const val MAX_POSTER_YEAR = 9999

internal enum class PosterShareMode {
    IMAGE_PNG,
    TEXT_FALLBACK,
}

/**
 * 纯 JVM 可测的年度足迹分享 Intent 描述，隔离 Android SDK Stub 以便在 `testDebugUnitTest` 中验证
 * 图片分享与纯文本降级逻辑。
 */
internal data class PosterShareIntentSpec(
    val action: String,
    val mimeType: String,
    val subject: String,
    val text: String,
    val streamUri: String?,
    val grantReadUriPermission: Boolean,
    val chooserTitle: String,
    val mode: PosterShareMode,
)

internal data class PosterShareResolution(
    val intentSpec: PosterShareIntentSpec,
    val fallbackMessage: String? = null,
)

/**
 * 生成年度足迹海报文件名：`annual_footprint_<year>.png`。
 *
 * 将异常年份收敛至有效 4 位年份区间，防止非法字符或负数进入文件名。
 */
internal fun posterFileName(year: Int): String {
    val safeYear = year.coerceIn(WorldUiState.MIN_REPORT_YEAR, MAX_POSTER_YEAR)
    return "annual_footprint_$safeYear.png"
}

/** 返回应用私有缓存目录 `cacheDir/shared_posters/annual_footprint_<year>.png`。 */
internal fun posterCacheFile(cacheDir: File, year: Int): File =
    File(File(cacheDir, SHARED_POSTERS_DIR), posterFileName(year))

/** 返回与 `AndroidManifest.xml` 中一致的 `FileProvider` authority。 */
internal fun fileProviderAuthority(packageName: String): String =
    "${packageName.trim()}.provider"

internal fun posterShareSubject(year: Int): String = "我的 $year 中国旅行年度足迹"

internal fun buildImageShareIntentSpec(
    report: AnnualFootprintReport,
    imageContentUri: String,
): PosterShareIntentSpec = PosterShareIntentSpec(
    action = ACTION_SEND,
    mimeType = MIME_TYPE_PNG,
    subject = posterShareSubject(report.year),
    text = report.toShareText(),
    streamUri = imageContentUri,
    grantReadUriPermission = true,
    chooserTitle = SHARE_CHOOSER_TITLE,
    mode = PosterShareMode.IMAGE_PNG,
)

internal fun buildTextFallbackShareIntentSpec(
    report: AnnualFootprintReport,
): PosterShareIntentSpec = PosterShareIntentSpec(
    action = ACTION_SEND,
    mimeType = MIME_TYPE_PLAIN_TEXT,
    subject = posterShareSubject(report.year),
    text = report.toShareText(),
    streamUri = null,
    grantReadUriPermission = false,
    chooserTitle = SHARE_CHOOSER_TITLE,
    mode = PosterShareMode.TEXT_FALLBACK,
)

/**
 * 解析年度足迹分享策略：
 * - [exportPosterUri] 返回非空 `content://` URI 时，构建 `image/png` + `EXTRA_STREAM` + 聚合文案分享；
 * - 若图片捕获或写入抛出异常或返回空值，自动降级为 `text/plain` 纯文本分享并返回中文轻提示。
 */
internal suspend fun resolvePosterSharePlan(
    report: AnnualFootprintReport,
    exportPosterUri: suspend () -> String?,
): PosterShareResolution {
    val contentUri = try {
        exportPosterUri()
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
    } catch (ce: CancellationException) {
        throw ce
    } catch (_: Throwable) {
        null
    }

    return if (contentUri != null) {
        PosterShareResolution(
            intentSpec = buildImageShareIntentSpec(report = report, imageContentUri = contentUri),
            fallbackMessage = null,
        )
    } else {
        PosterShareResolution(
            intentSpec = buildTextFallbackShareIntentSpec(report = report),
            fallbackMessage = FALLBACK_TO_TEXT_NOTICE,
        )
    }
}

/**
 * 在 [ioDispatcher] 上将 [bitmap] 无损压缩为 PNG 写入 `cacheDir/shared_posters/annual_footprint_<year>.png`。
 * 仅使用应用私有缓存目录，无需任何存储权限。
 */
internal suspend fun writePosterPngToCache(
    bitmap: Bitmap,
    cacheDir: File,
    year: Int,
    ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
): File = withContext(ioDispatcher) {
    val softwareBitmap = bitmap.toSoftwareBitmapIfNeeded()
    val targetFile = posterCacheFile(cacheDir = cacheDir, year = year)
    targetFile.parentFile?.mkdirs()
    try {
        FileOutputStream(targetFile).use { stream ->
            if (!softwareBitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                throw IOException("海报 PNG 编码失败")
            }
            stream.flush()
        }
        targetFile
    } finally {
        if (softwareBitmap !== bitmap) {
            softwareBitmap.recycle()
        }
    }
}

internal suspend fun exportPosterToFileProviderUri(
    context: Context,
    bitmap: Bitmap,
    year: Int,
    ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
): Uri {
    val file = writePosterPngToCache(
        bitmap = bitmap,
        cacheDir = context.cacheDir,
        year = year,
        ioDispatcher = ioDispatcher,
    )
    return FileProvider.getUriForFile(
        context,
        fileProviderAuthority(context.packageName),
        file,
    )
}

internal fun buildAndroidShareChooserIntent(
    context: Context,
    spec: PosterShareIntentSpec,
    streamUri: Uri?,
): Intent {
    val sendIntent = Intent(spec.action).apply {
        type = spec.mimeType
        putExtra(Intent.EXTRA_SUBJECT, spec.subject)
        putExtra(Intent.EXTRA_TEXT, spec.text)
        if (streamUri != null && spec.mode == PosterShareMode.IMAGE_PNG) {
            putExtra(Intent.EXTRA_STREAM, streamUri)
            clipData = ClipData.newUri(context.contentResolver, spec.subject, streamUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
    return Intent.createChooser(sendIntent, spec.chooserTitle).apply {
        if (context !is Activity) {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (spec.grantReadUriPermission && streamUri != null) {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}

/**
 * 捕获年度足迹海报为高清 PNG 并拉起系统分享；若捕获或写入失败则降级为纯文本分享并弹出中文轻提示。
 */
internal suspend fun shareAnnualFootprintPoster(
    context: Context,
    report: AnnualFootprintReport,
    captureBitmap: suspend () -> Bitmap,
    ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    var exportedUri: Uri? = null
    val resolution = resolvePosterSharePlan(report = report) {
        val bitmap = captureBitmap()
        try {
            val uri = exportPosterToFileProviderUri(
                context = context,
                bitmap = bitmap,
                year = report.year,
                ioDispatcher = ioDispatcher,
            )
            exportedUri = uri
            uri.toString()
        } finally {
            if (!bitmap.isRecycled) bitmap.recycle()
        }
    }

    resolution.fallbackMessage?.let { showShortToast(context, it) }

    val chooser = buildAndroidShareChooserIntent(
        context = context,
        spec = resolution.intentSpec,
        streamUri = exportedUri.takeIf { resolution.intentSpec.mode == PosterShareMode.IMAGE_PNG },
    )
    val launched = runCatching { context.startActivity(chooser) }.isSuccess
    if (!launched && resolution.intentSpec.mode == PosterShareMode.IMAGE_PNG) {
        val fallbackChooser = buildAndroidShareChooserIntent(
            context = context,
            spec = buildTextFallbackShareIntentSpec(report),
            streamUri = null,
        )
        showShortToast(context, FALLBACK_TO_TEXT_NOTICE)
        runCatching { context.startActivity(fallbackChooser) }
    }
}

/**
 * 使用 `MediaStore.Images.Media` 将海报保存至相册 `Pictures/AdventureLog`。
 * 工程 `minSdk = 33`，通过 `MediaStore` 写入免申请额外存储权限。
 */
internal suspend fun savePosterToGallery(
    context: Context,
    bitmap: Bitmap,
    year: Int,
    ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
): Result<Uri> = withContext(ioDispatcher) {
    try {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, posterFileName(year))
            put(MediaStore.Images.Media.MIME_TYPE, MIME_TYPE_PNG)
            put(MediaStore.Images.Media.RELATIVE_PATH, GALLERY_RELATIVE_PATH)
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val itemUri = resolver.insert(collection, values)
            ?: throw IOException("无法创建相册图片条目")

        val softwareBitmap = bitmap.toSoftwareBitmapIfNeeded()
        try {
            val outputStream = resolver.openOutputStream(itemUri)
                ?: throw IOException("无法打开相册输出流")
            outputStream.use { stream ->
                if (!softwareBitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                    throw IOException("海报 PNG 编码失败")
                }
                stream.flush()
            }
            val publishValues = ContentValues().apply {
                put(MediaStore.Images.Media.IS_PENDING, 0)
            }
            resolver.update(itemUri, publishValues, null, null)
            Result.success(itemUri)
        } catch (t: Throwable) {
            runCatching { resolver.delete(itemUri, null, null) }
            if (t is CancellationException) throw t
            Result.failure(t)
        } finally {
            if (softwareBitmap !== bitmap) {
                softwareBitmap.recycle()
            }
        }
    } catch (ce: CancellationException) {
        throw ce
    } catch (t: Throwable) {
        Result.failure(t)
    }
}

internal suspend fun saveAnnualFootprintPosterToGallery(
    context: Context,
    year: Int,
    captureBitmap: suspend () -> Bitmap,
    ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    val result = try {
        val bitmap = captureBitmap()
        try {
            savePosterToGallery(
                context = context,
                bitmap = bitmap,
                year = year,
                ioDispatcher = ioDispatcher,
            )
        } finally {
            if (!bitmap.isRecycled) bitmap.recycle()
        }
    } catch (ce: CancellationException) {
        throw ce
    } catch (t: Throwable) {
        Result.failure(t)
    }

    if (result.isSuccess) {
        showShortToast(context, SAVE_POSTER_SUCCESS_NOTICE)
    } else {
        showShortToast(context, SAVE_POSTER_FAILED_NOTICE)
    }
}

private fun Bitmap.toSoftwareBitmapIfNeeded(): Bitmap =
    if (config == Bitmap.Config.HARDWARE) {
        copy(Bitmap.Config.ARGB_8888, false)
            ?: throw IllegalStateException("无法转换硬件位图用于 PNG 导出")
    } else {
        this
    }

private fun showShortToast(context: Context, message: String) {
    runCatching { Toast.makeText(context, message, Toast.LENGTH_SHORT).show() }
}
