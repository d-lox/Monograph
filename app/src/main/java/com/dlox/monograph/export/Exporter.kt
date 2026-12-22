package com.dlox.monograph.export

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.ui.graphics.Color as CColor
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.dlox.monograph.R
import com.dlox.monograph.data.AppSettings
import com.dlox.monograph.data.Dates
import com.dlox.monograph.data.Entry
import com.dlox.monograph.ui.components.lerpColor
import com.dlox.monograph.ui.theme.PaperPalette
import com.dlox.monograph.ui.theme.paletteFor
import java.io.File
import java.io.FileOutputStream
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

enum class PageSize(val label: String, val width: Int, val height: Int) {
    A4("A4", 1240, 1754),
    LETTER("US Letter", 1275, 1650),
    A5("A5", 874, 1240);

    companion object {
        fun from(label: String?) = entries.firstOrNull { it.name.equals(label, true) || it.label == label } ?: A4
    }
}

/** Renders a journal sheet to print-ready pages and shares them via the system sheet. */
object Exporter {

    private fun exportsDir(context: Context): File =
        File(context.cacheDir, "exports").apply { mkdirs() }

    private fun safeName(entry: Entry): String {
        val raw = entry.title.lowercase().filter { it.isLetterOrDigit() }.take(22)
        return raw.ifEmpty { "page" }
    }

    // ------------------------------------------------------------ rendering

    fun renderPages(
        context: Context,
        entry: Entry,
        settings: AppSettings,
        pageSize: PageSize,
        night: Boolean = entry.night || settings.nightMode,
    ): List<Bitmap> {
        val pages = ArrayList<Bitmap>()
        forEachPage(context, entry, settings, pageSize, night, Int.MAX_VALUE) { pages.add(it) }
        return pages
    }

    /** Renders only the first sheet — cheap enough for live previews. */
    fun renderFirstPage(
        context: Context,
        entry: Entry,
        settings: AppSettings,
        pageSize: PageSize,
        night: Boolean = entry.night || settings.nightMode,
    ): Bitmap? {
        var first: Bitmap? = null
        forEachPage(context, entry, settings, pageSize, night, 1) { bmp ->
            if (first == null) first = bmp else bmp.recycle()
        }
        return first
    }

    /**
     * Streams pages one at a time through [onPage] so a journal of any length can be
     * exported without holding every sheet bitmap in memory at once.
     */
    private fun forEachPage(
        context: Context,
        entry: Entry,
        settings: AppSettings,
        pageSize: PageSize,
        night: Boolean,
        maxPages: Int,
        onPage: (Bitmap) -> Unit,
    ) {
        val palette = paletteFor(settings.paperTone, night)
        val bodyFont = ResourcesCompat.getFont(context, R.font.courier_prime)
        val boldFont = ResourcesCompat.getFont(context, R.font.courier_prime_bold)
        val displayFont = ResourcesCompat.getFont(context, R.font.special_elite)
        val pageW = pageSize.width
        val pageH = pageSize.height
        val margin = pageW * 0.10f
        val textW = (pageW - margin * 2).toInt()
        val bodySize = pageW * 0.0275f
        val lineFactor = 1.52f

        val text = entry.text.replace("\r\n", "\n").replace('\r', '\n')
        var cursor = 0
        var pageIndex = 0

        do {
            val bitmap = Bitmap.createBitmap(pageW, pageH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawPaper(canvas, pageW, pageH, palette, entry.id.hashCode(), settings.lampIntensity)

            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = bodyFont
                textSize = bodySize
                color = withAlpha(palette.ink, 0.95f)
                letterSpacing = 0.01f
            }

            var bodyTop: Float
            if (pageIndex == 0) {
                // Header block: title, date, hairline
                val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = boldFont
                    textSize = pageW * 0.052f
                    color = withAlpha(palette.ink, 0.96f)
                    letterSpacing = 0.01f
                }
                val title = entry.title
                val titleLayout = buildLayout(title, titlePaint, textW, Layout.Alignment.ALIGN_NORMAL, 1.15f)
                canvas.save()
                canvas.translate(margin, pageH * 0.085f)
                titleLayout.draw(canvas)
                canvas.restore()

                val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = bodyFont
                    textSize = pageW * 0.022f
                    color = withAlpha(palette.ink, 0.55f)
                    letterSpacing = 0.06f
                }
                val meta = "MONOGRAPH  ·  " + Dates.stamp(entry.createdAt).uppercase()
                canvas.drawText(meta, margin, pageH * 0.085f + titleLayout.height + pageW * 0.034f, metaPaint)
                val ruleY = pageH * 0.085f + titleLayout.height + pageW * 0.052f
                canvas.drawRect(margin, ruleY, pageW - margin, ruleY + 1.5f, Paint().apply { color = withAlpha(palette.ink, 0.22f) })
                bodyTop = ruleY + pageW * 0.055f
            } else {
                val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = bodyFont
                    textSize = pageW * 0.021f
                    color = withAlpha(palette.ink, 0.48f)
                    letterSpacing = 0.05f
                }
                canvas.drawText("${entry.title.uppercase()}  ·  CONTINUED", margin, pageH * 0.085f, metaPaint)
                bodyTop = pageH * 0.085f + pageW * 0.035f
            }

            val footerTop = pageH * 0.925f
            val available = (footerTop - bodyTop - pageW * 0.02f).toInt()
            val remaining = if (cursor < text.length) text.substring(cursor) else ""

            if (remaining.isEmpty()) {
                val emptyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = bodyFont
                    textSize = bodySize
                    color = withAlpha(palette.ink, 0.45f)
                }
                val emptyLayout = buildLayout(
                    if (pageIndex == 0) "This sheet is still blank." else "",
                    emptyPaint, textW, Layout.Alignment.ALIGN_NORMAL, lineFactor
                )
                canvas.save(); canvas.translate(margin, bodyTop); emptyLayout.draw(canvas); canvas.restore()
            } else {
                paint.textAlign = Paint.Align.LEFT
                val align = if (settings.alignment == "center") Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL
                val full = buildLayout(remaining, paint, textW, align, lineFactor)
                if (full.height <= available) {
                    canvas.save(); canvas.translate(margin, bodyTop); full.draw(canvas); canvas.restore()
                    cursor = text.length
                } else {
                    val lineH = full.getLineBottom(0) - full.getLineTop(0)
                    val linesFit = (available / lineH).coerceAtLeast(1).coerceAtMost(full.lineCount)
                    var take = full.getLineEnd(linesFit - 1)
                    // try to break at a natural boundary so words aren't torn in half
                    if (take < remaining.length) {
                        val windowStart = max(0, take - 80)
                        val slice = remaining.substring(windowStart, take)
                        val nl = slice.lastIndexOf('\n')
                        val sp = slice.lastIndexOf(' ')
                        val cut = if (nl >= 0) windowStart + nl + 1 else if (sp > 0) windowStart + sp + 1 else take
                        if (cut > 0) take = cut
                    }
                    val piece = remaining.substring(0, take)
                    val layout = buildLayout(piece, paint, textW, align, lineFactor)
                    canvas.save(); canvas.translate(margin, bodyTop); layout.draw(canvas); canvas.restore()
                    cursor += take
                    if (cursor < text.length && text[cursor] == ' ') cursor += 1
                }
            }

            // Footer + paper mark
            val footPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = bodyFont
                textSize = pageW * 0.02f
                color = withAlpha(palette.ink, 0.46f)
                letterSpacing = 0.08f
            }
            canvas.drawText("MONOGRAPH", margin, footerTop + pageW * 0.04f, footPaint)
            footPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText("${pageIndex + 1}", pageW - margin, footerTop + pageW * 0.04f, footPaint)
            // embossed paper mark
            val markPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = displayFont
                textSize = pageW * 0.085f
                color = withAlpha(palette.ink, 0.055f)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("monograph", pageW / 2f, pageH * 0.905f, markPaint)

            onPage(bitmap)
            pageIndex++
        } while (cursor < text.length && pageIndex < maxPages)
    }

    private fun buildLayout(
        text: CharSequence,
        paint: TextPaint,
        width: Int,
        alignment: Layout.Alignment,
        spacingMult: Float,
    ): StaticLayout {
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setAlignment(alignment)
            .setLineSpacing(0f, spacingMult)
            .setIncludePad(false)
            .build()
    }

    private fun drawPaper(canvas: Canvas, w: Int, h: Int, palette: PaperPalette, seed: Int, lamp: Float) {
        val base = palette.base.toArgb()
        val mid = lerpColor(palette.base, palette.baseShade, 0.45f).toArgb()
        val shade = palette.baseShade.toArgb()
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, h.toFloat(), intArrayOf(base, mid, shade), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
        })
        // warm lamp pool
        val lampColor = palette.lamp
        val la = (0.20f * lamp).coerceIn(0f, 0.35f)
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply {
            shader = RadialGradient(
                w * 0.5f, -h * 0.06f, h * 0.95f,
                intArrayOf(
                    lampColor.copy(alpha = la).toArgb(),
                    lampColor.copy(alpha = la * 0.35f).toArgb(),
                    lampColor.copy(alpha = 0f).toArgb()
                ),
                floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP
            )
        })

        // pulp marks
        val rnd = Random(seed)
        val fiber = palette.fiber
        val white = if (palette.dark) CColor(0xFFD8D0C0) else CColor.White
        val speckPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val count = (w * h / 1500f).toInt()
        for (i in 0 until count) {
            val x = rnd.nextFloat() * w
            val y = rnd.nextFloat() * h
            val r = 1f + rnd.nextFloat() * 2.6f
            val dark = rnd.nextFloat() < 0.58f
            val tone = if (dark) fiber else white
            val a = (0.05f + rnd.nextFloat() * 0.18f) * if (palette.dark) 1.3f else 1f
            speckPaint.color = withAlpha(tone, a.coerceAtMost(0.4f))
            canvas.drawCircle(x, y, r, speckPaint)
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeWidth = 1.1f
            strokeCap = Paint.Cap.ROUND
            color = withAlpha(fiber, 0.13f)
        }
        for (i in 0 until (count / 12)) {
            val x = rnd.nextFloat() * w
            val y = rnd.nextFloat() * h
            val len = 6f + rnd.nextFloat() * 22f
            val ang = rnd.nextFloat() * 6.283f
            canvas.drawLine(x, y, x + cos(ang) * len, y + sin(ang) * len, linePaint)
        }

        // soft cloudy pulp
        for (i in 0 until 4) {
            val cx = rnd.nextFloat() * w
            val cy = rnd.nextFloat() * h
            val rad = max(w, h) * (0.16f + rnd.nextFloat() * 0.2f)
            val tone = if (rnd.nextFloat() < 0.5f) fiber else white
            canvas.drawCircle(cx, cy, rad, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    cx, cy, rad,
                    intArrayOf(withAlpha(tone, 0.05f), withAlpha(tone, 0.012f), withAlpha(tone, 0f)),
                    floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP
                )
            })
        }

        // edge vignette
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply {
            shader = RadialGradient(
                w * 0.5f, h * 0.42f, max(w, h) * 0.8f,
                intArrayOf(withAlpha(palette.edge, 0f), withAlpha(palette.edge, 0f), withAlpha(palette.edge, 0.24f)),
                floatArrayOf(0f, 0.62f, 1f), Shader.TileMode.CLAMP
            )
        })
        // subtle curved sheet shading
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, h.toFloat(),
                intArrayOf(withAlpha(CColor.White, 0.06f), withAlpha(CColor.White, 0f), withAlpha(palette.edge, 0.06f)),
                floatArrayOf(0f, 0.12f, 1f), Shader.TileMode.CLAMP)
        })
    }

    private fun withAlpha(c: CColor, alpha: Float): Int =
        c.copy(alpha = alpha.coerceIn(0f, 1f)).toArgb()

    // ------------------------------------------------------------- builders

    fun entryPdf(context: Context, entry: Entry, settings: AppSettings, pageSize: PageSize, night: Boolean): File {
        val file = File(exportsDir(context), "Monograph-${safeName(entry)}-${Dates.fileStamp(entry.createdAt)}.pdf")
        val doc = PdfDocument()
        var pageNumber = 0
        forEachPage(context, entry, settings, pageSize, night, Int.MAX_VALUE) { bmp ->
            appendPage(doc, bmp, ++pageNumber)
            bmp.recycle()
        }
        writeDoc(doc, file)
        return file
    }

    fun entryImages(context: Context, entry: Entry, settings: AppSettings, pageSize: PageSize, night: Boolean): List<File> {
        val out = ArrayList<File>()
        val dir = exportsDir(context)
        val base = "Monograph-${safeName(entry)}-${Dates.fileStamp(entry.createdAt)}"
        forEachPage(context, entry, settings, pageSize, night, Int.MAX_VALUE) { bmp ->
            val file = File(dir, "$base-p${out.size + 1}.png")
            FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bmp.recycle()
            out.add(file)
        }
        if (out.size == 1) {
            val single = File(dir, "$base.png")
            if (out[0].renameTo(single)) out[0] = single
        }
        return out
    }

    fun archivePdf(context: Context, entries: List<Entry>, settings: AppSettings, pageSize: PageSize, night: Boolean): File {
        val file = File(exportsDir(context), "Monograph-Archive-${Dates.fileStamp(System.currentTimeMillis())}.pdf")
        val doc = PdfDocument()
        var pageNumber = 0
        val cover = renderCover(context, entries, settings, pageSize, night)
        appendPage(doc, cover, ++pageNumber)
        cover.recycle()
        entries.forEach { e ->
            forEachPage(context, e, settings, pageSize, night, Int.MAX_VALUE) { bmp ->
                appendPage(doc, bmp, ++pageNumber)
                bmp.recycle()
            }
        }
        writeDoc(doc, file)
        return file
    }

    private fun appendPage(doc: PdfDocument, bmp: Bitmap, pageNumber: Int) {
        val info = PdfDocument.PageInfo.Builder(bmp.width, bmp.height, pageNumber).create()
        val page = doc.startPage(info)
        page.canvas.drawBitmap(bmp, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG))
        doc.finishPage(page)
    }

    private fun writeDoc(doc: PdfDocument, file: File) {
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
    }

    private fun renderCover(context: Context, entries: List<Entry>, settings: AppSettings, pageSize: PageSize, night: Boolean): Bitmap {
        val palette = paletteFor(settings.paperTone, night)
        val w = pageSize.width; val h = pageSize.height
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawPaper(canvas, w, h, palette, 42, settings.lampIntensity)
        val display = ResourcesCompat.getFont(context, R.font.special_elite)
        val body = ResourcesCompat.getFont(context, R.font.courier_prime)
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = display; textSize = w * 0.14f; color = withAlpha(palette.ink, 0.9f); textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Monograph", w / 2f, h * 0.36f, titlePaint)
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = body; textSize = w * 0.028f; color = withAlpha(palette.ink, 0.6f); textAlign = Paint.Align.CENTER; letterSpacing = 0.14f
        }
        canvas.drawText("THE BOX  ·  A COLLECTION OF PAGES", w / 2f, h * 0.42f, subPaint)
        val rulePaint = Paint().apply { color = withAlpha(palette.ink, 0.25f) }
        canvas.drawRect(w * 0.38f, h * 0.455f, w * 0.62f, h * 0.455f + 2f, rulePaint)
        val infoPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = body; textSize = w * 0.026f; color = withAlpha(palette.ink, 0.62f); textAlign = Paint.Align.CENTER; letterSpacing = 0.04f
        }
        val words = entries.sumOf { it.wordCount }
        canvas.drawText("${entries.size} sheets  ·  $words words", w / 2f, h * 0.56f, infoPaint)
        if (entries.isNotEmpty()) {
            val oldest = entries.minOf { it.createdAt }
            val newest = entries.maxOf { it.createdAt }
            canvas.drawText(Dates.stamp(oldest), w / 2f, h * 0.60f, infoPaint)
            if (Dates.dayKey(oldest) != Dates.dayKey(newest)) {
                canvas.drawText(Dates.stamp(newest), w / 2f, h * 0.63f, infoPaint)
            }
        }
        val footPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = body; textSize = w * 0.022f; color = withAlpha(palette.ink, 0.42f); textAlign = Paint.Align.CENTER; letterSpacing = 0.1f
        }
        canvas.drawText("PRINTED WITH MONOGRAPH", w / 2f, h * 0.9f, footPaint)
        return bmp
    }

    // -------------------------------------------------------------- sharing

    private fun uriFor(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    fun sharePdf(context: Context, file: File) {
        val uri = uriFor(context, file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newUri(context.contentResolver, "Monograph PDF", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share journal"))
    }

    fun shareImages(context: Context, files: List<File>) {
        if (files.isEmpty()) return
        val uris = ArrayList(files.map { uriFor(context, it) })
        val intent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uris[0])
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "image/png"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            }
        }
        val clip = ClipData.newUri(context.contentResolver, "Monograph page", uris[0])
        for (i in 1 until uris.size) clip.addItem(ClipData.Item(uris[i]))
        intent.clipData = clip
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(Intent.createChooser(intent, "Share pages"))
    }

    fun shareText(context: Context, text: String, title: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Share text"))
    }
}
