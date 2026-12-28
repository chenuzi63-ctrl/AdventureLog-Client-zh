package com.adventurelog.china.ui.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import android.util.Log
import java.io.File
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val INK = 0xFF162F50.toInt()
private const val MUTED = 0xFF506783.toInt()
private const val BLUE = 0xFF175FC6.toInt()
private const val PALE_BLUE = 0xFFE8F2FF.toInt()
private const val PANEL = 0xFFF3F7FC.toInt()
private const val INSET = 90
private const val CONTENT = ShareCardLayout.WIDTH - INSET * 2
private const val COVER_HEIGHT = 506
private const val COVER_MAX_SIDE = 1600

/** 解码前限制长边，单独控制封面开销，避免极宽、极高照片占满成图预算。 */
internal fun coverTargetSize(width: Int, height: Int): Pair<Int, Int> {
    require(width > 0 && height > 0)
    val scale = minOf(1.0, COVER_MAX_SIDE.toDouble() / maxOf(width, height))
    return (width * scale).roundToInt().coerceAtLeast(1) to (height * scale).roundToInt().coerceAtLeast(1)
}

/** 只打开本地来源。解码器处理照片方向，返回的独占软件位图由导出器回收。 */
internal fun decodeLocalCover(context: Context, raw: String?): Bitmap? {
    if (raw.isNullOrBlank()) return null
    return try {
        val uri = Uri.parse(raw)
        val source = when (uri.scheme) {
            "content" -> ImageDecoder.createSource(context.contentResolver, uri)
            "file" -> ImageDecoder.createSource(File(uri.path ?: return null))
            null -> ImageDecoder.createSource(File(raw).takeIf { it.isAbsolute } ?: return null)
            else -> return null
        }
        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val (width, height) = coverTargetSize(info.size.width, info.size.height)
            decoder.setTargetSize(width, height)
        }
    } catch (failure: Exception) {
        Log.w(SHARE_LOG_TAG, "封面解码失败，继续生成无封面地点卡", failure)
        null
    } catch (failure: OutOfMemoryError) {
        Log.w(SHARE_LOG_TAG, "封面内存不足，继续生成无封面地点卡", failure)
        null
    }
}

private fun paint(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

private fun textPaint(size: Float, color: Int, bold: Boolean = false) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
    textSize = size
    this.color = color
    typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
}

private fun textLayout(text: String, paint: TextPaint, width: Int, lines: Int): StaticLayout =
    StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
        .setMaxLines(lines)
        .setEllipsize(TextUtils.TruncateAt.END)
        .setLineSpacing(4f, 1f)
        .build()

private fun Canvas.label(text: String, x: Float, centerY: Float, paint: TextPaint) {
    drawText(text, x, centerY - (paint.ascent() + paint.descent()) / 2, paint)
}

private fun Canvas.rounded(x: Float, y: Float, w: Float, h: Float, radius: Float, paint: Paint) {
    drawRoundRect(RectF(x, y, x + w, y + h), radius, radius, paint)
}

/**
 * 固定设计宽度，先用真实字形排版并累计高度，分配位图后再画一次。
 * 每个绘制块使用内容区左上角作为原点，块间不共享 Canvas 变换。
 */
class ShareCardLayout internal constructor(private val cover: Bitmap?) {
    internal companion object {
        const val WIDTH = 1080
    }

    private val blocks = mutableListOf<Canvas.() -> Unit>()
    private var cursor = 184
    private var header = ""
    internal val height: Int get() = cursor + 176

    private fun block(height: Int, gap: Int = 24, draw: Canvas.() -> Unit) {
        val top = cursor + gap
        blocks += {
            val saved = save()
            translate(INSET.toFloat(), top.toFloat())
            draw()
            restoreToCount(saved)
        }
        cursor = top + height
    }

    fun heading(label: String, title: String) {
        header = label
        if (cover != null) {
            block(COVER_HEIGHT) {
                val scale = maxOf(CONTENT.toFloat() / cover.width, COVER_HEIGHT.toFloat() / cover.height)
                val crop = Matrix().apply {
                    setScale(scale, scale)
                    postTranslate((CONTENT - cover.width * scale) / 2, (COVER_HEIGHT - cover.height * scale) / 2)
                }
                val image = paint(Color.WHITE).apply {
                    isFilterBitmap = true
                    shader = BitmapShader(cover, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                        setLocalMatrix(crop)
                    }
                }
                rounded(0f, 0f, CONTENT.toFloat(), COVER_HEIGHT.toFloat(), 34f, image)
            }
        }
        val titleLayout = textLayout(title, textPaint(60f, INK, bold = true), CONTENT, 3)
        block(titleLayout.height, gap = 30) { titleLayout.draw(this) }
    }

    fun paragraph(text: String, lines: Int = 5) {
        val body = textLayout(text, textPaint(35f, MUTED), CONTENT, lines)
        block(body.height, gap = 16) { body.draw(this) }
    }

    fun section(title: String) {
        block(58, gap = 42) {
            rounded(0f, 11f, 9f, 36f, 4.5f, paint(BLUE))
            label(title, 28f, 29f, textPaint(39f, INK, bold = true))
        }
    }

    fun badges(values: List<String>) {
        val style = textPaint(30f, BLUE, bold = true)
        var x = 0
        var y = 0
        val tags = values.map { value ->
            val label = TextUtils.ellipsize(value, style, CONTENT - 48f, TextUtils.TruncateAt.END).toString()
            val width = ceil(style.measureText(label)).toInt() + 48
            if (x > 0 && x + width > CONTENT) {
                x = 0
                y += 80
            }
            val rect = RectF(x.toFloat(), y.toFloat(), (x + width).toFloat(), y + 64f)
            x += width + 14
            rect to label
        }
        if (tags.isEmpty()) return
        block(y + 64) {
            val fill = paint(PALE_BLUE)
            tags.forEach { (rect, value) ->
                drawRoundRect(rect, 32f, 32f, fill)
                label(value, rect.left + 24f, rect.centerY(), style)
            }
        }
    }

    internal fun rating(stars: Float, value: String) {
        val star = Path().apply {
            repeat(10) { index ->
                val angle = (index * 36 - 90) * Math.PI / 180
                val radius = if (index % 2 == 0) 23f else 11f
                val x = 23f + cos(angle).toFloat() * radius
                val y = 23f + sin(angle).toFloat() * radius
                if (index == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        block(50) {
            val gold = paint(0xFFF5A524.toInt())
            val empty = paint(0xFFDEE6F0.toInt())
            repeat(5) { index ->
                val saved = save()
                translate(index * 55f, 2f)
                drawPath(star, empty)
                clipRect(0f, 0f, 46f * (stars - index).coerceIn(0f, 1f), 46f)
                drawPath(star, gold)
                restoreToCount(saved)
            }
            label(value, 294f, 25f, textPaint(34f, INK, bold = true))
        }
    }

    /** 每行最多三格，长金额优先缩小字号。 */
    fun metrics(values: List<Pair<String, String>>) {
        values.chunked(3).forEachIndexed { index, row ->
            val width = (CONTENT - 16f * (row.size - 1)) / row.size
            block(160, gap = if (index == 0) 32 else 16) {
                val caption = textPaint(29f, MUTED)
                row.forEachIndexed { col, (name, value) ->
                    val x = col * (width + 16)
                    rounded(x, 0f, width, 160f, 28f, paint(PANEL))
                    label(name, x + 24f, 43f, caption)
                    val number = textPaint(46f, BLUE, bold = true)
                    val available = width - 48f
                    if (number.measureText(value) > available) {
                        number.textSize = (number.textSize * available / number.measureText(value)).coerceAtLeast(24f)
                    }
                    val fitted = TextUtils.ellipsize(value, number, available, TextUtils.TruncateAt.END)
                    label(fitted.toString(), x + 24f, 106f, number)
                }
            }
        }
    }

    fun entry(index: Int, title: String, details: String?) {
        val name = textLayout(title, textPaint(36f, INK, bold = true), CONTENT - 84, 2)
        val meta = details?.takeIf { it.isNotBlank() }?.let {
            textLayout(it, textPaint(29f, MUTED), CONTENT - 84, 2)
        }
        block(maxOf(60, name.height + (meta?.height ?: 0)), gap = 28) {
            drawCircle(29f, 29f, 29f, paint(PALE_BLUE))
            label(index.toString(), 29f, 29f, textPaint(29f, BLUE, true).apply { textAlign = Paint.Align.CENTER })
            translate(84f, 0f)
            name.draw(this)
            translate(0f, name.height.toFloat())
            meta?.draw(this)
        }
    }

    fun panel(height: Int, drawContent: Canvas.(width: Float, height: Float) -> Unit) {
        block(height) {
            rounded(0f, 0f, CONTENT.toFloat(), height.toFloat(), 30f, paint(PANEL))
            drawContent(CONTENT.toFloat(), height.toFloat())
        }
    }

    internal fun draw(canvas: Canvas) = with(canvas) {
        drawColor(0xFFEAF1FA.toInt())
        val background = paint(Color.WHITE).apply {
            shader = LinearGradient(0f, 36f, 0f, 430f, 0xFFD4E9FF.toInt(), Color.WHITE, Shader.TileMode.CLAMP)
        }
        rounded(36f, 36f, WIDTH - 72f, this@ShareCardLayout.height - 72f, 52f, background)

        val pin = Path().apply {
            moveTo(119f, 158f)
            cubicTo(113f, 150f, 90f, 129f, 90f, 113f)
            cubicTo(90f, 74f, 148f, 74f, 148f, 113f)
            cubicTo(148f, 129f, 125f, 150f, 119f, 158f)
            close()
        }
        drawPath(pin, paint(BLUE))
        drawCircle(119f, 113f, 10f, paint(Color.WHITE))
        label("旅迹", 166f, 120f, textPaint(43f, BLUE, bold = true))
        label(header, WIDTH - INSET.toFloat(), 120f, textPaint(30f, MUTED).apply { textAlign = Paint.Align.RIGHT })
        blocks.forEach { it(this) }
        drawRect(INSET.toFloat(), cursor + 42f, WIDTH - INSET.toFloat(), cursor + 44f, paint(0xFFE3EBF5.toInt()))
        val footer = textPaint(29f, MUTED).apply { textAlign = Paint.Align.CENTER }
        label(SHARE_CARD_BRAND_FOOTER, WIDTH / 2f, cursor + 91f, footer)
    }
}
