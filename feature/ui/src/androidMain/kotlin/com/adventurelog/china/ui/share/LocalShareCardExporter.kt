// Phase 4-1B：地点与行程本地图文分享卡离屏渲染、PNG 缓存写入与系统分享导出器。
// 严格对齐 AnnualFootprintPosterShare 规范：
// - PNG 写入应用私有缓存 cacheDir/share_cards/
// - 严格 try/finally 回收 Bitmap 防止大图 OOM
// - 通过 ${applicationId}.provider 生成 content:// Uri，设置 clipData + FLAG_GRANT_READ_URI_PERMISSION
// - 仅导出图文分享卡图片

package com.adventurelog.china.ui.share

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ComposeView
import androidx.core.content.FileProvider
import androidx.core.view.doOnPreDraw
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

const val SHARE_CARDS_CACHE_DIR: String = "share_cards"
internal const val SHARE_CARD_MIME_PNG: String = "image/png"
internal const val SHARE_CARD_MIME_TEXT: String = "text/plain"
internal const val SHARE_CARD_ACTION_SEND: String = "android.intent.action.SEND"
internal const val SHARE_CARD_FALLBACK_NOTICE: String = "分享图生成失败，已切换为纯文本分享"

enum class ShareCardKind(val filePrefix: String, val chooserTitle: String) {
    LOCATION(filePrefix = "location", chooserTitle = "分享地点卡片"),
    TRIP(filePrefix = "trip", chooserTitle = "分享行程卡片"),
}

enum class LocalShareMode {
    IMAGE_PNG,
    TEXT_FALLBACK,
}

/** 纯 JVM 可测的系统分享 Intent 规格描述。 */
data class LocalShareIntentSpec(
    val action: String,
    val mimeType: String,
    val subject: String,
    val text: String,
    val streamUri: String?,
    val grantReadUriPermission: Boolean,
    val chooserTitle: String,
    val mode: LocalShareMode,
)

data class LocalShareResolution(
    val intentSpec: LocalShareIntentSpec,
    val fallbackMessage: String? = null,
)

/**
 * 构造安全的分享卡 PNG 文件名：`<kind>_<slug>_<timestamp>.png`。
 * 过滤非法路径字符，避免目录穿越或无效文件名。
 */
fun shareCardFileName(
    kind: ShareCardKind,
    rawSlug: String,
    timestampMillis: Long,
): String {
    val safeSlug = rawSlug
        .lowercase()
        .replace(Regex("[^a-z0-9_-]+"), "_")
        .trim('_')
        .take(24)
        .ifEmpty { "card" }
    val safeTs = timestampMillis.coerceAtLeast(0L)
    return "${kind.filePrefix}_${safeSlug}_$safeTs.png"
}

/** 返回应用私有缓存文件路径 `cacheDir/share_cards/<fileName>`。 */
fun shareCardCacheFile(cacheDir: File, fileName: String): File =
    File(File(cacheDir, SHARE_CARDS_CACHE_DIR), fileName)

/** 返回与 `AndroidManifest.xml` 一致的 `FileProvider` authority：`${applicationId}.provider`。 */
fun shareCardFileProviderAuthority(packageName: String): String =
    "${packageName.trim()}.provider"

fun buildLocalImageShareIntentSpec(
    subject: String,
    text: String,
    imageContentUri: String,
    chooserTitle: String,
): LocalShareIntentSpec = LocalShareIntentSpec(
    action = SHARE_CARD_ACTION_SEND,
    mimeType = SHARE_CARD_MIME_PNG,
    subject = subject,
    text = text,
    streamUri = imageContentUri,
    grantReadUriPermission = true,
    chooserTitle = chooserTitle,
    mode = LocalShareMode.IMAGE_PNG,
)

fun buildLocalTextFallbackIntentSpec(
    subject: String,
    text: String,
    chooserTitle: String,
): LocalShareIntentSpec = LocalShareIntentSpec(
    action = SHARE_CARD_ACTION_SEND,
    mimeType = SHARE_CARD_MIME_TEXT,
    subject = subject,
    text = text,
    streamUri = null,
    grantReadUriPermission = false,
    chooserTitle = chooserTitle,
    mode = LocalShareMode.TEXT_FALLBACK,
)

/**
 * 解析本地图文分享策略：导出 PNG 的 `content://` Uri 成功时走图片分享，
 * 捕获或写入失败时自动降级为纯文本分享并返回中文提示。
 */
suspend fun resolveLocalSharePlan(
    subject: String,
    text: String,
    chooserTitle: String,
    exportImageUri: suspend () -> String?,
): LocalShareResolution {
    val contentUri = try {
        exportImageUri()
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
    } catch (ce: CancellationException) {
        throw ce
    } catch (_: Throwable) {
        null
    }

    return if (contentUri != null) {
        LocalShareResolution(
            intentSpec = buildLocalImageShareIntentSpec(
                subject = subject,
                text = text,
                imageContentUri = contentUri,
                chooserTitle = chooserTitle,
            ),
            fallbackMessage = null,
        )
    } else {
        LocalShareResolution(
            intentSpec = buildLocalTextFallbackIntentSpec(
                subject = subject,
                text = text,
                chooserTitle = chooserTitle,
            ),
            fallbackMessage = SHARE_CARD_FALLBACK_NOTICE,
        )
    }
}

private tailrec fun Context.findShareActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findShareActivity()
    else -> null
}

internal fun checkShareCardSize(expectedWidth: Int, width: Int, height: Int) {
    check(width == expectedWidth && width > 0 && height > 0) { "分享卡布局尺寸无效：${width}x$height" }
    check(width.toLong() * height <= Int.MAX_VALUE / 4) { "分享卡超出 ARGB_8888 位图尺寸限制" }
}

// 等待窗口完成本次遍历，再在主线程绘制软件位图。窗口停止刷新时也要能退出并清理。
private suspend fun View.awaitShareFrame() {
    val frame = CompletableDeferred<Unit>()
    val listener = doOnPreDraw { post { frame.complete(Unit) } }
    try {
        check(withTimeoutOrNull(3_000L) { frame.await() } != null) { "分享卡首帧等待超时" }
    } finally {
        listener.removeListener()
    }
}

object LocalShareCardExporter {

    /**
     * 在主线程离屏渲染 Compose 分享卡为 `ARGB_8888` [Bitmap]。
     * 调用方必须在 `try/finally` 中回收返回的 [Bitmap]（或直接调用 [shareCapturedBitmap]）。
     */
    suspend fun renderOffscreenBitmap(
        context: Context,
        widthPx: Int,
        content: @Composable () -> Unit,
    ): Bitmap {
        require(widthPx > 0) { "widthPx must be positive" }
        var pending: Bitmap? = null
        try {
            return withContext(Dispatchers.Main.immediate) {
                val activity = checkNotNull(context.findShareActivity()) { "找不到分享窗口" }
                val root = activity.window.decorView as ViewGroup
                check(!activity.isFinishing && !activity.isDestroyed && root.isAttachedToWindow)
                val view = ComposeView(activity)
                // 容器只占一个像素。子视图按导出宽度和内容高度布局，不受屏幕高度限制。
                val container = object : FrameLayout(activity) {
                    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
                        view.measure(
                            MeasureSpec.makeMeasureSpec(widthPx, MeasureSpec.EXACTLY),
                            MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED),
                        )
                        setMeasuredDimension(1, 1)
                    }
                }.apply {
                    alpha = 0f
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                    addView(view)
                }
                try {
                    root.addView(container, 1, 1)
                    // 挂载后再启动组合，由 Activity 的视图树提供生命周期、状态及窗口重组器。
                    view.setContent(content)
                    view.awaitShareFrame()
                    check(view.isAttachedToWindow && view.isLaidOut)
                    checkShareCardSize(widthPx, view.width, view.height)
                    val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
                    pending = bitmap
                    view.draw(Canvas(bitmap))
                    bitmap
                } finally {
                    root.removeView(container)
                }
            }.also { pending = null }
        } finally {
            // 绘制异常或切回调用线程时取消，位图尚未移交给分享方。
            pending?.recycle()
        }
    }

    /**
     * 将 [bitmap] 无损编码为 PNG 写入 `cacheDir/share_cards/<fileName>`。
     * 若输入为硬件位图则自动拷贝为软件位图并在 `finally` 中安全回收临时副本。
     */
    suspend fun writePngToCache(
        bitmap: Bitmap,
        cacheDir: File,
        fileName: String,
        ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    ): File = withContext(ioDispatcher) {
        val softwareBitmap = bitmap.toSoftwareBitmapIfNeeded()
        val targetFile = shareCardCacheFile(cacheDir = cacheDir, fileName = fileName)
        try {
            targetFile.parentFile?.mkdirs()
            FileOutputStream(targetFile).use { stream ->
                if (!softwareBitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                    throw IOException("分享卡 PNG 编码失败")
                }
                stream.flush()
            }
            targetFile
        } finally {
            if (softwareBitmap !== bitmap && !softwareBitmap.isRecycled) {
                softwareBitmap.recycle()
            }
        }
    }

    /**
     * 导出 PNG 至 `cacheDir/share_cards/` 并通过 `${applicationId}.provider` 生成 `content://` Uri。
     */
    suspend fun exportToFileProviderUri(
        context: Context,
        bitmap: Bitmap,
        fileName: String,
        ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    ): Uri {
        val file = writePngToCache(
            bitmap = bitmap,
            cacheDir = context.cacheDir,
            fileName = fileName,
            ioDispatcher = ioDispatcher,
        )
        return FileProvider.getUriForFile(
            context,
            shareCardFileProviderAuthority(context.packageName),
            file,
        )
    }

    /** 构建带 `clipData` 与 `FLAG_GRANT_READ_URI_PERMISSION` 的系统分享选择器 Intent。 */
    fun buildShareChooserIntent(
        context: Context,
        spec: LocalShareIntentSpec,
        streamUri: Uri?,
    ): Intent {
        val sendIntent = Intent(spec.action).apply {
            type = spec.mimeType
            putExtra(Intent.EXTRA_SUBJECT, spec.subject)
            putExtra(Intent.EXTRA_TEXT, spec.text)
            if (streamUri != null && spec.mode == LocalShareMode.IMAGE_PNG) {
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
     * 捕获分享卡位图、写入缓存、通过 FileProvider 授权并拉起系统分享。
     * 严格使用 `try/finally` 回收 [Bitmap]，防止大图 OOM。
     */
    suspend fun shareCapturedBitmap(
        context: Context,
        kind: ShareCardKind,
        subject: String,
        shareText: String,
        slug: String = subject,
        timestampMillis: Long = System.currentTimeMillis(),
        captureBitmap: suspend () -> Bitmap,
        ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    ): LocalShareResolution {
        var exportedUri: Uri? = null
        val fileName = shareCardFileName(kind = kind, rawSlug = slug, timestampMillis = timestampMillis)
        val resolution = resolveLocalSharePlan(
            subject = subject,
            text = shareText,
            chooserTitle = kind.chooserTitle,
        ) {
            val bitmap = captureBitmap()
            try {
                val uri = exportToFileProviderUri(
                    context = context,
                    bitmap = bitmap,
                    fileName = fileName,
                    ioDispatcher = ioDispatcher,
                )
                exportedUri = uri
                uri.toString()
            } finally {
                if (!bitmap.isRecycled) {
                    bitmap.recycle()
                }
            }
        }

        resolution.fallbackMessage?.let { showShortToast(context, it) }

        val chooser = buildShareChooserIntent(
            context = context,
            spec = resolution.intentSpec,
            streamUri = exportedUri.takeIf { resolution.intentSpec.mode == LocalShareMode.IMAGE_PNG },
        )
        val launched = runCatching { context.startActivity(chooser) }.isSuccess
        if (!launched && resolution.intentSpec.mode == LocalShareMode.IMAGE_PNG) {
            val fallbackSpec = buildLocalTextFallbackIntentSpec(
                subject = subject,
                text = shareText,
                chooserTitle = kind.chooserTitle,
            )
            val fallbackChooser = buildShareChooserIntent(
                context = context,
                spec = fallbackSpec,
                streamUri = null,
            )
            showShortToast(context, SHARE_CARD_FALLBACK_NOTICE)
            runCatching { context.startActivity(fallbackChooser) }
            return LocalShareResolution(
                intentSpec = fallbackSpec,
                fallbackMessage = SHARE_CARD_FALLBACK_NOTICE,
            )
        }
        return resolution
    }

    /** 便捷入口：分享地点纯图文卡片。 */
    suspend fun shareLocationCard(
        context: Context,
        data: LocationShareCardData,
        captureBitmap: suspend () -> Bitmap,
        ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    ): LocalShareResolution {
        val formatted = formatLocationShareCard(data)
        return shareCapturedBitmap(
            context = context,
            kind = ShareCardKind.LOCATION,
            subject = formatted.displayTitle,
            shareText = buildLocationShareText(formatted),
            slug = formatted.displayTitle,
            captureBitmap = captureBitmap,
            ioDispatcher = ioDispatcher,
        )
    }

    /** 便捷入口：分享行程纯图文卡片。 */
    suspend fun shareTripCard(
        context: Context,
        data: TripShareCardData,
        captureBitmap: suspend () -> Bitmap,
        ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    ): LocalShareResolution {
        val formatted = formatTripShareCard(data)
        return shareCapturedBitmap(
            context = context,
            kind = ShareCardKind.TRIP,
            subject = formatted.displayTitle,
            shareText = buildTripShareText(formatted),
            slug = formatted.displayTitle,
            captureBitmap = captureBitmap,
            ioDispatcher = ioDispatcher,
        )
    }
}

private fun Bitmap.toSoftwareBitmapIfNeeded(): Bitmap =
    if (config == Bitmap.Config.HARDWARE) {
        copy(Bitmap.Config.ARGB_8888, false)
            ?: throw IllegalStateException("无法转换硬件位图用于分享卡 PNG 导出")
    } else {
        this
    }

private fun showShortToast(context: Context, message: String) {
    runCatching { Toast.makeText(context, message, Toast.LENGTH_SHORT).show() }
}
