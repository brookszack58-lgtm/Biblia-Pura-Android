package com.bibliapura.app.ui.share

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import com.bibliapura.app.model.AppPalette
import com.bibliapura.app.ui.theme.toSpec
import java.io.File
import java.io.FileOutputStream

/**
 * Renders a crisp 1080x1080 HD editorial Bible verse card as PNG and shares it
 * natively to WhatsApp, Instagram, Telegram, or any Android share target via FileProvider.
 */
object VerseCardRenderer {

    fun renderAndShare(
        context: Context,
        reference: String,
        verseText: String,
        palette: AppPalette,
        isDarkStyle: Boolean,
    ): Boolean {
        return runCatching {
            val bmp = renderBitmap(reference, verseText, palette, isDarkStyle)
            val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
            val outFile = File(dir, "biblia_pura_versiculo.png")
            FileOutputStream(outFile).use { fos ->
                bmp.compress(Bitmap.CompressFormat.PNG, 96, fos)
            }
            bmp.recycle()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile,
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "$reference\n«$verseText»\n— Biblia Pura")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Compartir tarjeta bíblica"))
            true
        }.getOrDefault(false)
    }

    fun renderBitmap(
        reference: String,
        verseText: String,
        palette: AppPalette,
        isDarkStyle: Boolean,
    ): Bitmap {
        val size = 1080
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val spec = palette.toSpec()
        val gradColors = (if (isDarkStyle) spec.heroGradientDark else spec.heroGradientLight)
            .map { it.toArgb() }
            .toIntArray()

        // 1. Vibrant diagonal gradient background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                size.toFloat(),
                size.toFloat(),
                gradColors,
                null,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), bgPaint)

        // 2. Soft decorative radial light glow circles
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(34, 255, 255, 255)
        }
        canvas.drawCircle(930f, 160f, 260f, glowPaint)
        canvas.drawCircle(130f, 940f, 220f, glowPaint)

        // 3. Subtle translucent inner editorial frame
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.argb(85, 255, 255, 255)
        }
        canvas.drawRoundRect(RectF(58f, 58f, size - 58f, size - 58f), 46f, 46f, framePaint)

        // 4. Decorative quotation mark
        val quotePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(115, 255, 255, 255)
            textSize = 156f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("“", size / 2f, 225f, quotePaint)

        // 5. Dynamic verse text sizing for magazine-grade balance
        val fontSizePx = when {
            verseText.length < 90 -> 62f
            verseText.length < 160 -> 52f
            verseText.length < 260 -> 44f
            else -> 36f
        }
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = fontSizePx
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            setShadowLayer(6f, 0f, 3f, Color.argb(70, 0, 0, 0))
        }
        val textWidth = size - 200
        val staticLayout = StaticLayout.Builder
            .obtain(verseText, 0, verseText.length, textPaint, textWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(14f, 1.15f)
            .setIncludePad(false)
            .build()

        val textTop = ((size - staticLayout.height) / 2f - 24f).coerceAtLeast(225f)
        canvas.save()
        canvas.translate(100f, textTop)
        staticLayout.draw(canvas)
        canvas.restore()

        // 6. Crisp citation pill
        val refPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 40f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val refWidth = refPaint.measureText(reference) + 74f
        val pillTop = (textTop + staticLayout.height + 54f).coerceAtMost(size - 210f)
        val pillRect = RectF(
            size / 2f - refWidth / 2f,
            pillTop,
            size / 2f + refWidth / 2f,
            pillTop + 76f,
        )
        val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(56, 0, 0, 0)
        }
        canvas.drawRoundRect(pillRect, 38f, 38f, pillBg)
        canvas.drawText(reference, size / 2f, pillTop + 52f, refPaint)

        // 7. Subtle watermark footer
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(195, 255, 255, 255)
            textSize = 26f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.08f
        }
        canvas.drawText("BIBLIA PURA · TEXTO CRÍTICO", size / 2f, size - 96f, footerPaint)

        return bmp
    }
}
