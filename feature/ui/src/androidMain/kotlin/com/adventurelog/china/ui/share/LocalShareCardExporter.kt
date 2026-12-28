package com.adventurelog.china.ui.share

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.floor
import kotlin.math.sqrt

internal const val SHARE_LOG_TAG = "LocalShare"
const val SHARE_CARDS_CACHE_DIR: String = "share_cards"
internal const val SHARE_CARD_MIME_PNG: String = "image/png"
internal const val SHARE_CARD_MIME_TEXT: String = "text/plain"
internal const val SHARE_CARD_ACTION_SEND: String = "android.intent.action.SEND"
internal const val SHARE_CARD_FALLBACK_NOTICE: String = "图片分享未成功，已切换为纯文本分享"
internal const val SHARE_CARD_TEXT_FALLBACK_FAILED_NOTICE: String = "无法调起系统分享，请检查设备分享组件后重试"
internal const val SHARE_CARD_MAX_BITMAP_PIXELS: Long = 16_000_000L
internal const val SHARE_CARD_MAX_BITMAP_DIMENSION_PX: Int = 8_192
internal const val SHARE_CARD_CACHE_MAX_AGE_MS: Long = 24L * 60L * 60L * 1_000L
internal const val SHARE_CARD_CACHE_MAX_FILES: Int = 20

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
 * 绘制或写入失败时自动降级为纯文本分享并返回中文提示。
 */
suspend fun resolveLocalSharePlan(
    subject: String,
    text: String,
    chooserTitle: String,
    onExportFailure: (Throwable) -> Unit = {},
    exportImageUri: suspend () -> String?,
): LocalShareResolution {
    val contentUri = try {
        exportImageUri()
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
    } catch (ce: CancellationException) {
        throw ce
    } catch (failure: Throwable) {
        onExportFailure(failure)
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

internal data class ShareBitmapRenderPlan(
    val bitmapWidth: Int,
    val bitmapHeight: Int,
    val scale: Float,
)

/**
 * 分配 `ARGB_8888` 位图前计算内存与最大边长预算，超限时按比例缩放绘制以防低内存 OOM。
 */
internal fun computeShareBitmapRenderPlan(
    width: Int,
    height: Int,
    maxPixels: Long = SHARE_CARD_MAX_BITMAP_PIXELS,
    maxDimension: Int = SHARE_CARD_MAX_BITMAP_DIMENSION_PX,
): ShareBitmapRenderPlan {
    check(width > 0 && height > 0) { "分享卡布局尺寸无效：${width}x$height" }
    require(maxPixels > 0L && maxDimension > 0)
    val pixelBudget = minOf(maxPixels, Int.MAX_VALUE / 4L)
    // 极窄长图的短边至少占一个像素，长边也必须单独受像素数限制。
    val sideBudget = minOf(maxDimension.toLong(), pixelBudget)
    val scale = minOf(
        1.0,
        sideBudget.toDouble() / maxOf(width, height),
        sqrt(pixelBudget.toDouble() / (width.toDouble() * height)),
    )
    val targetWidth = floor(width * scale).toInt().coerceAtLeast(1)
    val targetHeight = floor(height * scale).toInt().coerceAtLeast(1)
    check(targetWidth.toLong() * targetHeight <= pixelBudget)
    val effectiveScale = minOf(targetWidth.toFloat() / width, targetHeight.toFloat() / height)
    return ShareBitmapRenderPlan(
        bitmapWidth = targetWidth,
        bitmapHeight = targetHeight,
        scale = effectiveScale,
    )
}

/**
 * 清理 `cacheDir/share_cards/` 中超过 [maxAgeMillis] 或超出 [maxFiles] 数量上限的旧缓存与孤立临时文件。
 */
internal fun pruneShareCardCache(
    cacheDir: File,
    nowMillis: Long = System.currentTimeMillis(),
    maxAgeMillis: Long = SHARE_CARD_CACHE_MAX_AGE_MS,
    maxFiles: Int = SHARE_CARD_CACHE_MAX_FILES,
): Int {
    val dir = File(cacheDir, SHARE_CARDS_CACHE_DIR)
    if (!dir.isDirectory) return 0
    val files = dir.listFiles()?.filter { it.isFile } ?: return 0
    var deleted = 0
    val retained = mutableListOf<File>()
    for (file in files) {
        val expired = maxAgeMillis >= 0L && (nowMillis - file.lastModified()) > maxAgeMillis
        val orphanTemp = file.name.endsWith(".tmp")
        if (expired || orphanTemp) {
            if (file.delete()) deleted += 1
        } else {
            retained += file
        }
    }
    val limit = maxFiles.coerceAtLeast(0)
    if (retained.size > limit) {
        retained.sortWith(compareBy<File> { it.lastModified() }.thenBy { it.name })
        val excess = retained.size - limit
        for (i in 0 until excess) {
            if (retained[i].delete()) deleted += 1
        }
    }
    return deleted
}

/**
 * 先写入同目录临时文件，成功后再原子重命名为 [targetFile]；写入失败时自动清理临时文件。
 */
internal fun writeFileAtomically(
    targetFile: File,
    writeContent: (FileOutputStream) -> Unit,
): File {
    val parent = requireNotNull(targetFile.parentFile)
    if (!parent.isDirectory && !parent.mkdirs()) throw IOException("无法创建分享缓存目录")
    val tempFile = File.createTempFile("share-", ".tmp", parent)
    try {
        FileOutputStream(tempFile).use { stream ->
            writeContent(stream)
            stream.flush()
            stream.fd.sync()
        }
        Files.move(
            tempFile.toPath(),
            targetFile.toPath(),
            StandardCopyOption.ATOMIC_MOVE,
            StandardCopyOption.REPLACE_EXISTING,
        )
        return targetFile
    } finally {
        if (tempFile.exists()) tempFile.delete()
    }
}

internal fun dispatchLocalShareResolution(
    resolution: LocalShareResolution,
    subject: String,
    shareText: String,
    chooserTitle: String,
    launchShare: (LocalShareIntentSpec) -> Boolean,
): LocalShareResolution {
    if (launchShare(resolution.intentSpec)) {
        return resolution
    }
    if (resolution.intentSpec.mode == LocalShareMode.IMAGE_PNG) {
        val fallbackSpec = buildLocalTextFallbackIntentSpec(
            subject = subject,
            text = shareText,
            chooserTitle = chooserTitle,
        )
        val fallbackLaunched = launchShare(fallbackSpec)
        return LocalShareResolution(
            intentSpec = fallbackSpec,
            fallbackMessage = if (fallbackLaunched) {
                SHARE_CARD_FALLBACK_NOTICE
            } else {
                SHARE_CARD_TEXT_FALLBACK_FAILED_NOTICE
            },
        )
    }
    return resolution.copy(fallbackMessage = SHARE_CARD_TEXT_FALLBACK_FAILED_NOTICE)
}

object LocalShareCardExporter {
    // 所有入口共用一把锁，限制大图并发分配，也避免清理掉另一张卡正在写入的临时文件。
    private val exportMutex = Mutex()

    suspend fun shareCanvasCard(
        context: Context,
        subject: String,
        shareText: String,
        chooserTitle: String,
        fileName: String,
        coverImageUri: String? = null,
        layout: ShareCardLayout.() -> Unit,
    ): LocalShareResolution {
        var stage = "准备缓存"
        val resolution = resolveLocalSharePlan(
            subject = subject,
            text = shareText,
            chooserTitle = chooserTitle,
            onExportFailure = { Log.w(SHARE_LOG_TAG, "$chooserTitle · $stage 失败", it) },
        ) {
            withContext(Dispatchers.IO) {
                exportMutex.withLock {
                    require(fileName == File(fileName).name && fileName.endsWith(".png"))
                    val cacheDir = context.cacheDir
                    pruneShareCardCache(cacheDir, maxFiles = SHARE_CARD_CACHE_MAX_FILES - 1)
                    val target = shareCardCacheFile(cacheDir, fileName)
                    stage = "排版"
                    val cover = decodeLocalCover(context, coverImageUri)
                    try {
                        val card = ShareCardLayout(cover).apply(layout)
                        writeCanvasPng(card, target) { stage = it }
                    } finally {
                        cover?.recycle()
                    }
                    stage = "FileProvider 授权"
                    FileProvider.getUriForFile(
                        context,
                        shareCardFileProviderAuthority(context.packageName),
                        target,
                    ).toString()
                }
            }
        }

        return withContext(Dispatchers.Main.immediate) {
            dispatchLocalShareResolution(resolution, subject, shareText, chooserTitle) { spec ->
                try {
                    val chooser = buildShareChooserIntent(context, spec, spec.streamUri?.let(Uri::parse))
                    context.startActivity(chooser)
                    true
                } catch (failure: Exception) {
                    Log.w(SHARE_LOG_TAG, "$chooserTitle · 调起系统分享（${spec.mode}）失败", failure)
                    false
                }
            }
        }
    }

    // 分配、绘制、编码与回收期间没有协程切换，取消时也不会丢失位图的所有权。
    private fun writeCanvasPng(card: ShareCardLayout, target: File, onStage: (String) -> Unit) {
        val plan = computeShareBitmapRenderPlan(ShareCardLayout.WIDTH, card.height)
        onStage("创建软件位图")
        val bitmap = Bitmap.createBitmap(plan.bitmapWidth, plan.bitmapHeight, Bitmap.Config.ARGB_8888)
        try {
            onStage("Canvas 绘制")
            val canvas = Canvas(bitmap)
            canvas.scale(plan.scale, plan.scale)
            card.draw(canvas)
            onStage("写入 PNG 缓存")
            writeFileAtomically(target) { stream ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                    throw IOException("分享卡 PNG 编码失败")
                }
            }
        } finally {
            bitmap.recycle()
        }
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
}
