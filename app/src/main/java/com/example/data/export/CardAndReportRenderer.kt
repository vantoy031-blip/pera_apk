package com.example.data.export

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.local.PersonEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.domain.CalculationEngine
import com.example.utils.DateUtils
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Offscreen Canvas & PDF graphic renderer for:
 * 1) Individual Member Report (1080×1350 PNG + Multi-page funny Bengali Yellow PDF)
 * 2) PARA Funny Debt Card (1080×1350 or 1080×1080 PNG + Poster PDF)
 * Never captures UI screenshots; renders clean vector-sharp social media graphics with Hind Siliguri Bengali shaping.
 */
object CardAndReportRenderer {

    private val dateTimeFmt = SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.US)

    fun sanitizeFileName(raw: String): String {
        val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9_-]+"), "_").trim('_')
        return cleaned.ifEmpty { "Member" }.take(28)
    }

    fun toBnDigits(input: String): String {
        val map = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') sb.append(map[ch - '0']) else sb.append(ch)
        }
        return sb.toString()
    }

    private fun moneyBn(poisha: Long, symbol: String, showSign: Boolean = false): String {
        return toBnDigits(CalculationEngine.formatPoisha(poisha, symbol, showSign = showSign))
    }

    private fun loadTypeface(context: Context): Pair<Typeface, Typeface> {
        val regular = runCatching {
            ResourcesCompat.getFont(context, R.font.hind_siliguri)
        }.getOrNull() ?: Typeface.DEFAULT
        val bold = Typeface.create(regular, Typeface.BOLD)
        return regular to bold
    }

    private fun makePaint(tf: Typeface, colorHex: String, size: Float, bold: Boolean = false): TextPaint {
        return TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(colorHex)
            textSize = size
            typeface = tf
            if (bold) isFakeBoldText = true
        }
    }

    private fun drawBnText(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        width: Float,
        paint: TextPaint,
        align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL,
        maxLines: Int = 3
    ): Float {
        if (text.isEmpty()) return 0f
        val safeW = width.toInt().coerceAtLeast(24)
        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, paint, safeW)
            .setAlignment(align)
            .setIncludePad(false)
            .setMaxLines(maxLines)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
        return layout.height.toFloat()
    }

    private fun drawProgressBar(
        canvas: Canvas,
        rect: RectF,
        progress: Float,
        startColor: Int,
        endColor: Int,
        trackColor: Int
    ) {
        val radius = rect.height() / 2f
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = trackColor }
        canvas.drawRoundRect(rect, radius, radius, trackPaint)
        val clamped = progress.coerceIn(0f, 1f)
        if (clamped > 0f) {
            val fillRight = (rect.left + rect.width() * clamped).coerceAtLeast(rect.left + rect.height())
            val fillRect = RectF(rect.left, rect.top, fillRight.coerceAtMost(rect.right), rect.bottom)
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(fillRect.left, fillRect.top, fillRect.right, fillRect.bottom, startColor, endColor, Shader.TileMode.CLAMP)
            }
            canvas.drawRoundRect(fillRect, radius, radius, fillPaint)
            // Gloss strip
            val glossPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(95, 255, 255, 255) }
            canvas.drawRoundRect(
                RectF(fillRect.left + 8f, fillRect.top + 4f, fillRect.right - 8f, fillRect.top + fillRect.height() * 0.35f),
                radius / 2f, radius / 2f, glossPaint
            )
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(180, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(rect, radius, radius, borderPaint)
    }

    private fun loadScaled(context: Context, resId: Int, targetPx: Int): Bitmap? {
        return runCatching {
            val raw = BitmapFactory.decodeResource(context.resources, resId)
            Bitmap.createScaledBitmap(raw, targetPx, targetPx, true)
        }.getOrNull()
    }

    // =========================================================================
    // MODULE 01: INDIVIDUAL MEMBER REPORT PNG (1080 × 1350)
    // =========================================================================
    fun renderIndividualReportBitmap(
        context: Context,
        person: PersonEntity,
        transactions: List<TransactionEntity>,
        options: IndividualReportOptions,
        currencySymbol: String
    ): Bitmap {
        val w = 1080
        val h = 1350
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val (tfReg, tfBold) = loadTypeface(context)
        val personTxs = transactions.filter { it.personId == person.id }
        val summary = CalculationEngine.calculateSummary(personTxs)

        // Luminous yellow-aqua gradient background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), Color.parseColor("#FFF8CC"), Color.parseColor("#D8F5FF"), Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        // Soft decorative orbs
        canvas.drawCircle(980f, 120f, 210f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(70, 255, 212, 59) })
        canvas.drawCircle(110f, 1220f, 240f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(65, 0, 212, 255) })
        canvas.drawCircle(950f, 1140f, 180f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(50, 124, 92, 255) })

        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F59F00")
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        canvas.drawRoundRect(RectF(26f, 26f, w - 26f, h - 26f), 40f, 40f, framePaint)

        val margin = 56f
        val contentW = w - margin * 2f

        val pTitle = makePaint(tfBold, "#0B1F3A", 42f, true)
        val pSub = makePaint(tfBold, "#7F3B00", 26f, true)
        val pLabel = makePaint(tfReg, "#4B6482", 22f)
        val pBody = makePaint(tfReg, "#0B1F3A", 23f)
        val pBodyBold = makePaint(tfBold, "#0B1F3A", 25f, true)
        val pMoneyBig = makePaint(tfBold, "#0B1F3A", 36f, true)
        val pGreen = makePaint(tfBold, "#087F5B", 34f, true)
        val pRed = makePaint(tfBold, "#C92A2A", 34f, true)
        val pBlue = makePaint(tfBold, "#0284C7", 30f, true)
        val pPurple = makePaint(tfBold, "#6741D9", 30f, true)
        val pFooter = makePaint(tfReg, "#5A4721", 21f)

        val cardGlass = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(232, 255, 255, 255) }
        val cardYellow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFD43B") }
        val cardRim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        val goldRim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F59F00")
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }

        val logo = loadScaled(context, R.drawable.para_logo, 150)
        val buddy = loadScaled(context, R.drawable.para_buddy, 165)

        var y = 52f
        // Top Header Banner
        val banner = RectF(margin, y, w - margin, y + 178f)
        canvas.drawRoundRect(banner, 32f, 32f, cardYellow)
        canvas.drawRoundRect(banner, 32f, 32f, cardRim)
        if (logo != null) canvas.drawBitmap(logo, null, Rect((margin + 20).toInt(), (y + 18).toInt(), (margin + 160).toInt(), (y + 158).toInt()), null)
        if (buddy != null) canvas.drawBitmap(buddy, null, Rect((w - margin - 172).toInt(), (y + 10).toInt(), (w - margin - 14).toInt(), (y + 168).toInt()), null)

        drawBnText(canvas, "ব্যক্তিগত হিসাব রিপোর্ট", margin + 178f, y + 28f, contentW - 360f, pTitle, Layout.Alignment.ALIGN_NORMAL, 1)
        drawBnText(canvas, "প্যারা (PARA) • ${options.periodLabelBn}", margin + 178f, y + 86f, contentW - 360f, pSub, Layout.Alignment.ALIGN_NORMAL, 1)
        drawBnText(canvas, "সময়কাল: ${toBnDigits(options.dateRangeText)}", margin + 178f, y + 122f, contentW - 360f, pLabel, Layout.Alignment.ALIGN_NORMAL, 1)
        y += 206f

        // Person Profile Glass Card
        val profileRect = RectF(margin, y, w - margin, y + 132f)
        canvas.drawRoundRect(profileRect, 28f, 28f, cardGlass)
        canvas.drawRoundRect(profileRect, 28f, 28f, goldRim)
        drawBnText(canvas, "ব্যক্তি: ${person.fullName}", margin + 28f, y + 22f, contentW - 56f, makePaint(tfBold, "#0B1F3A", 34f, true), maxLines = 1)
        val infoParts = mutableListOf<String>()
        if (options.showPhone && person.phoneNumber.isNotBlank()) infoParts.add("ফোন: ${person.phoneNumber}")
        if (options.showNotes && person.notes.isNotBlank()) infoParts.add("নোট: ${person.notes}")
        infoParts.add("তৈরি: ${toBnDigits(dateTimeFmt.format(Date()))}")
        drawBnText(canvas, infoParts.joinToString("  •  "), margin + 28f, y + 76f, contentW - 56f, pLabel, maxLines = 2)
        y += 158f

        // 2x2 Summary Grid
        val gap = 22f
        val halfW = (contentW - gap) / 2f
        val boxH = 128f
        fun drawBox(bx: Float, by: Float, title: String, value: String, vPaint: TextPaint, bgColor: Int) {
            val r = RectF(bx, by, bx + halfW, by + boxH)
            canvas.drawRoundRect(r, 26f, 26f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor })
            canvas.drawRoundRect(r, 26f, 26f, cardRim)
            drawBnText(canvas, title, bx + 22f, by + 20f, halfW - 44f, pLabel, maxLines = 1)
            drawBnText(canvas, value, bx + 22f, by + 58f, halfW - 44f, vPaint, maxLines = 1)
        }

        drawBox(margin, y, "মোট ধার দিয়েছি", moneyBn(summary.totalLentPoisha, currencySymbol), pGreen, Color.argb(235, 255, 255, 255))
        drawBox(margin + halfW + gap, y, "মোট ফেরত পেয়েছি", moneyBn(summary.totalReceivedPoisha, currencySymbol), pBlue, Color.argb(235, 255, 255, 255))
        y += boxH + 18f
        drawBox(margin, y, "মোট ধার নিয়েছি", moneyBn(summary.totalBorrowedPoisha, currencySymbol), pRed, Color.argb(235, 255, 255, 255))
        drawBox(margin + halfW + gap, y, "মোট ফেরত দিয়েছি", moneyBn(summary.totalRepaidPoisha, currencySymbol), pPurple, Color.argb(235, 255, 255, 255))
        y += boxH + 20f

        // Remaining Balance + Repayment Progress Hero
        val remRec = summary.totalReceivablePoisha.coerceAtLeast(0L)
        val remPay = summary.totalPayablePoisha.coerceAtLeast(0L)
        val heroRect = RectF(margin, y, w - margin, y + 190f)
        canvas.drawRoundRect(heroRect, 30f, 30f, cardYellow)
        canvas.drawRoundRect(heroRect, 30f, 30f, goldRim)

        drawBnText(canvas, "বাকি পাওনা: ${moneyBn(remRec, currencySymbol)}", margin + 28f, y + 20f, contentW * 0.48f, pGreen, maxLines = 1)
        drawBnText(canvas, "বাকি দেনা: ${moneyBn(remPay, currencySymbol)}", margin + contentW * 0.50f, y + 20f, contentW * 0.47f, pRed, Layout.Alignment.ALIGN_OPPOSITE, 1)

        val pctText = if (summary.totalLentPoisha > 0L) {
            "আদায়: ${toBnDigits(CalculationEngine.formatPercent(summary.receivableRepaidPercent))}  •  বাকি: ${toBnDigits(CalculationEngine.formatPercent(summary.receivableRemainingPercent))}"
        } else {
            "শোধ: ${toBnDigits(CalculationEngine.formatPercent(summary.payableRepaidPercent))}  •  বাকি: ${toBnDigits(CalculationEngine.formatPercent(summary.payableRemainingPercent))}"
        }
        val progVal = if (summary.totalLentPoisha > 0L) summary.receivableRepaidPercent else summary.payableRepaidPercent
        drawBnText(canvas, pctText, margin + 28f, y + 76f, contentW - 56f, pBodyBold, maxLines = 1)
        drawProgressBar(
            canvas,
            RectF(margin + 28f, y + 114f, w - margin - 28f, y + 146f),
            (progVal / 100.0).toFloat(),
            Color.parseColor("#16B856"),
            Color.parseColor("#00D4FF"),
            Color.argb(140, 255, 255, 255)
        )
        drawBnText(
            canvas,
            "নিট ব্যালেন্স: ${moneyBn(summary.netBalancePoisha, currencySymbol, showSign = true)}",
            margin + 28f,
            y + 150f,
            contentW - 56f,
            makePaint(tfBold, if (summary.netBalancePoisha >= 0L) "#087F5B" else "#C92A2A", 24f, true),
            Layout.Alignment.ALIGN_CENTER,
            1
        )
        y += 216f

        // Transaction Highlights Table (latest 6 active/all entries)
        val sorted = personTxs.sortedByDescending { it.timestamp }.take(6)
        drawBnText(canvas, "সাম্প্রতিক লেনদেন (মোট ${toBnDigits(personTxs.size.toString())}টি)", margin, y, contentW, makePaint(tfBold, "#0B1F3A", 28f, true), maxLines = 1)
        y += 42f

        if (sorted.isEmpty()) {
            val emptyR = RectF(margin, y, w - margin, y + 84f)
            canvas.drawRoundRect(emptyR, 20f, 20f, cardGlass)
            drawBnText(canvas, "এই সময়ে কোনো লেনদেন নেই!", margin + 24f, y + 26f, contentW - 48f, pBody, Layout.Alignment.ALIGN_CENTER, 1)
        } else {
            sorted.forEachIndexed { idx, tx ->
                val rowR = RectF(margin, y, w - margin, y + 54f)
                val rowBg = if (idx % 2 == 0) Color.argb(235, 255, 255, 255) else Color.argb(210, 255, 240, 179)
                canvas.drawRoundRect(rowR, 14f, 14f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = rowBg })
                val dateStr = toBnDigits(DateUtils.formatDate(tx.timestamp))
                val desc = if (options.showTxDescriptions && tx.note.isNotBlank()) " • ${tx.note.take(18)}" else ""
                drawBnText(canvas, "$dateStr — ${tx.txType.shortBn}$desc", margin + 18f, y + 13f, contentW * 0.65f, pBody, maxLines = 1)
                val amtCol = when (tx.txType) {
                    TransactionType.LENT -> "#087F5B"
                    TransactionType.BORROWED -> "#C92A2A"
                    TransactionType.RECEIVED -> "#0284C7"
                    TransactionType.REPAID -> "#6741D9"
                }
                val statusTag = if (tx.isReversed) " (বাতিল)" else ""
                drawBnText(
                    canvas,
                    "${moneyBn(tx.amountPoisha, currencySymbol)}$statusTag",
                    margin + contentW * 0.64f,
                    y + 12f,
                    contentW * 0.34f,
                    makePaint(tfBold, amtCol, 22f, true),
                    Layout.Alignment.ALIGN_OPPOSITE,
                    1
                )
                y += 62f
            }
        }

        // Footer
        drawBnText(
            canvas,
            "হিসাবের প্যারা, এবার কন্ট্রোলে!  •  Developed by Inaya's Home Software",
            margin,
            h - 68f,
            contentW,
            pFooter,
            Layout.Alignment.ALIGN_CENTER,
            1
        )

        logo?.recycle()
        buddy?.recycle()
        return bmp
    }

    // =========================================================================
    // MODULE 01: INDIVIDUAL MEMBER REPORT PDF (Yellow Funny Bengali Theme)
    // =========================================================================
    fun writeIndividualReportPdf(
        context: Context,
        outputStream: OutputStream,
        person: PersonEntity,
        transactions: List<TransactionEntity>,
        options: IndividualReportOptions,
        currencySymbol: String
    ) {
        val pdf = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 30f
        val contentW = pageWidth - margin * 2f
        val (tfReg, tfBold) = loadTypeface(context)
        val personTxs = transactions.filter { it.personId == person.id }
        val summary = CalculationEngine.calculateSummary(personTxs)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFF8CC") }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F59F00"); style = Paint.Style.STROKE; strokeWidth = 3f }
        val headerYellow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFD43B") }
        val cardCream = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFFDF2") }
        val rowAlt = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFF0B3") }
        val lineAmber = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F59F00"); strokeWidth = 1.2f }

        val pTitle = makePaint(tfBold, "#0B1F3A", 19f, true)
        val pSub = makePaint(tfBold, "#7F3B00", 11f, true)
        val pSec = makePaint(tfBold, "#0B1F3A", 12.5f, true)
        val pBody = makePaint(tfReg, "#182B49", 9.6f)
        val pBold = makePaint(tfBold, "#0B1F3A", 10f, true)
        val pMuted = makePaint(tfReg, "#6E5420", 8.8f)
        val pGreen = makePaint(tfBold, "#087F5B", 10.5f, true)
        val pRed = makePaint(tfBold, "#C92A2A", 10.5f, true)
        val pBlue = makePaint(tfBold, "#0B7285", 10.5f, true)
        val pPurple = makePaint(tfBold, "#5F3DC4", 10.5f, true)

        val logo = loadScaled(context, R.drawable.para_logo, 130)
        val buddy = loadScaled(context, R.drawable.para_buddy, 145)

        fun drawBg(c: Canvas) {
            c.drawRect(0f, 0f, pageWidth.toFloat(), pageHeight.toFloat(), bgPaint)
            c.drawCircle(545f, 55f, 40f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#44FFB800") })
            c.drawCircle(42f, 792f, 46f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#3000D4FF") })
            c.drawRoundRect(12f, 12f, pageWidth - 12f, pageHeight - 12f, 18f, 18f, borderPaint)
        }

        fun drawFooter(c: Canvas, pageNum: Int) {
            c.drawLine(margin, pageHeight - 40f, pageWidth - margin, pageHeight - 40f, lineAmber)
            drawBnText(
                c,
                "তৈরি করেছে: Inaya's Home Software  •  প্যারা (PARA) ব্যক্তিগত রিপোর্ট  •  পৃষ্ঠা ${toBnDigits(pageNum.toString())}",
                margin, pageHeight - 33f, contentW, pMuted, Layout.Alignment.ALIGN_CENTER, 1
            )
        }

        var pageNum = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas
        drawBg(canvas)
        var y = 26f

        // Header
        canvas.drawRoundRect(margin, y, pageWidth - margin, y + 92f, 16f, 16f, headerYellow)
        if (logo != null) canvas.drawBitmap(logo, null, Rect((margin + 10).toInt(), (y + 10).toInt(), (margin + 80).toInt(), (y + 80).toInt()), null)
        if (buddy != null) canvas.drawBitmap(buddy, null, Rect((pageWidth - margin - 82).toInt(), (y + 6).toInt(), (pageWidth - margin - 8).toInt(), (y + 82).toInt()), null)
        drawBnText(canvas, "ব্যক্তিগত হিসাব রিপোর্ট — ${person.fullName}", margin + 90f, y + 14f, contentW - 180f, pTitle, maxLines = 1)
        drawBnText(canvas, "হিসাবের প্যারা, এবার কন্ট্রোলে! • ${options.periodLabelBn}", margin + 90f, y + 44f, contentW - 180f, pSub, maxLines = 1)
        drawBnText(canvas, "সময়কাল: ${toBnDigits(options.dateRangeText)} | তৈরি: ${toBnDigits(dateTimeFmt.format(Date()))}", margin + 90f, y + 66f, contentW - 180f, pMuted, maxLines = 1)
        y += 106f

        // Profile info strip if selected
        val infoList = mutableListOf<String>()
        if (options.showPhone && person.phoneNumber.isNotBlank()) infoList.add("ফোন: ${person.phoneNumber}")
        if (options.showNotes && person.notes.isNotBlank()) infoList.add("নোট: ${person.notes}")
        if (infoList.isNotEmpty()) {
            canvas.drawRoundRect(margin, y, pageWidth - margin, y + 28f, 10f, 10f, cardCream)
            drawBnText(canvas, infoList.joinToString("   •   "), margin + 12f, y + 7f, contentW - 24f, pBody, maxLines = 1)
            y += 38f
        }

        // Summary boxes
        val gap = 10f
        val cw = (contentW - gap) / 2f
        val ch = 44f
        fun sumCard(x: Float, cy: Float, title: String, valStr: String, vp: TextPaint) {
            canvas.drawRoundRect(x, cy, x + cw, cy + ch, 10f, 10f, cardCream)
            drawBnText(canvas, title, x + 10f, cy + 6f, cw - 20f, pMuted, maxLines = 1)
            drawBnText(canvas, valStr, x + 10f, cy + 21f, cw - 20f, vp, maxLines = 1)
        }
        sumCard(margin, y, "মোট ধার দিয়েছি", moneyBn(summary.totalLentPoisha, currencySymbol), pGreen)
        sumCard(margin + cw + gap, y, "মোট ফেরত পেয়েছি", moneyBn(summary.totalReceivedPoisha, currencySymbol), pBlue)
        y += ch + 8f
        sumCard(margin, y, "মোট ধার নিয়েছি", moneyBn(summary.totalBorrowedPoisha, currencySymbol), pRed)
        sumCard(margin + cw + gap, y, "মোট ফেরত দিয়েছি", moneyBn(summary.totalRepaidPoisha, currencySymbol), pPurple)
        y += ch + 8f
        sumCard(margin, y, "বাকি পাবো (পাওনা)", moneyBn(summary.totalReceivablePoisha.coerceAtLeast(0L), currencySymbol), pGreen)
        sumCard(margin + cw + gap, y, "বাকি দেবো (দেনা)", moneyBn(summary.totalPayablePoisha.coerceAtLeast(0L), currencySymbol), pRed)
        y += ch + 10f

        // Repayment progress bar
        canvas.drawRoundRect(margin, y, pageWidth - margin, y + 48f, 12f, 12f, headerYellow)
        val pctLabel = "পাওনা আদায়: ${toBnDigits(CalculationEngine.formatPercent(summary.receivableRepaidPercent))}  •  বাকি: ${toBnDigits(CalculationEngine.formatPercent(summary.receivableRemainingPercent))}  •  দেনা শোধ: ${toBnDigits(CalculationEngine.formatPercent(summary.payableRepaidPercent))}"
        drawBnText(canvas, pctLabel, margin + 12f, y + 8f, contentW - 24f, pBold, maxLines = 1)
        val progVal = if (summary.totalLentPoisha > 0L) summary.receivableRepaidPercent else summary.payableRepaidPercent
        drawProgressBar(
            canvas,
            RectF(margin + 12f, y + 26f, pageWidth - margin - 12f, y + 40f),
            (progVal / 100.0).toFloat(),
            Color.parseColor("#16B856"),
            Color.parseColor("#00B8D9"),
            Color.argb(140, 255, 255, 255)
        )
        y += 62f

        // Transaction table
        val sorted = personTxs.sortedByDescending { it.timestamp }
        drawBnText(canvas, "সম্পূর্ণ লেনদেন ইতিহাস (${toBnDigits(sorted.size.toString())}টি)", margin, y, contentW, pSec, maxLines = 1)
        y += 22f

        fun drawHdr(atY: Float): Float {
            canvas.drawRoundRect(margin, atY, pageWidth - margin, atY + 24f, 6f, 6f, headerYellow)
            drawBnText(canvas, "তারিখ", margin + 8f, atY + 5f, 92f, pBold, maxLines = 1)
            drawBnText(canvas, "ধরন", margin + 104f, atY + 5f, 92f, pBold, maxLines = 1)
            drawBnText(canvas, "বিবরণ", margin + 200f, atY + 5f, 155f, pBold, maxLines = 1)
            drawBnText(canvas, "পরিমাণ", margin + 360f, atY + 5f, 102f, pBold, maxLines = 1)
            drawBnText(canvas, "অবস্থা", margin + 466f, atY + 5f, 65f, pBold, maxLines = 1)
            return atY + 28f
        }

        y = drawHdr(y)
        if (sorted.isEmpty()) {
            canvas.drawRoundRect(margin, y, pageWidth - margin, y + 34f, 8f, 8f, cardCream)
            drawBnText(canvas, "এই সময়ে কোনো লেনদেন রেকর্ড নেই!", margin + 12f, y + 9f, contentW - 24f, pBody, Layout.Alignment.ALIGN_CENTER, 1)
        } else {
            sorted.forEachIndexed { i, tx ->
                if (y > pageHeight - 72f) {
                    drawFooter(canvas, pageNum)
                    pdf.finishPage(page)
                    pageNum++
                    page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                    canvas = page.canvas
                    drawBg(canvas)
                    y = 28f
                    y = drawHdr(y)
                }
                canvas.drawRoundRect(margin, y, pageWidth - margin, y + 23f, 6f, 6f, if (i % 2 == 0) cardCream else rowAlt)
                val desc = if (options.showTxDescriptions) tx.note.ifBlank { "—" } else "গোপন"
                val dt = toBnDigits(SimpleDateFormat("dd/MM/yy hh:mm a", Locale.US).format(Date(tx.timestamp)))
                drawBnText(canvas, dt, margin + 8f, y + 5f, 92f, pBody, maxLines = 1)
                drawBnText(canvas, tx.txType.shortBn, margin + 104f, y + 5f, 92f, pBold, maxLines = 1)
                drawBnText(canvas, desc, margin + 200f, y + 5f, 155f, pBody, maxLines = 1)
                drawBnText(canvas, moneyBn(tx.amountPoisha, currencySymbol), margin + 360f, y + 5f, 102f, pBold, maxLines = 1)
                drawBnText(canvas, if (tx.isReversed) "বাতিল" else "সক্রিয়", margin + 466f, y + 5f, 65f, if (tx.isReversed) pRed else pGreen, maxLines = 1)
                y += 26f
            }
        }

        drawFooter(canvas, pageNum)
        pdf.finishPage(page)
        pdf.writeTo(outputStream)
        pdf.close()
        logo?.recycle()
        buddy?.recycle()
    }

    // =========================================================================
    // MODULE 02: PARA FUNNY DEBT CARD (1080×1350 or 1080×1080 PNG + PDF)
    // =========================================================================
    fun renderFunnyDebtCardBitmap(
        context: Context,
        person: PersonEntity,
        summary: CalculationEngine.PersonBalanceSummary,
        dueDate: Long?,
        config: DebtCardConfig,
        currencySymbol: String
    ): Bitmap {
        val w = config.aspectMode.widthPx
        val h = config.aspectMode.heightPx
        val isSquare = h == 1080
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val (tfReg, tfBold) = loadTypeface(context)

        val bg = config.bgTheme
        val topCol = Color.parseColor(bg.topHex)
        val botCol = Color.parseColor(bg.bottomHex)
        val accentCol = Color.parseColor(bg.accentHex)
        val inkHex = bg.inkHex
        val cardInkHex = if (bg.isLight) "#0B1F3A" else "#FFFFFF"
        val mutedInkHex = if (bg.isLight) "#3E5673" else "#E2D9FF"

        // Vibrant Gradient Backdrop
        canvas.drawRect(
            0f, 0f, w.toFloat(), h.toFloat(),
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), topCol, botCol, Shader.TileMode.CLAMP)
            }
        )

        // Playful comic / crystal shapes
        canvas.drawCircle(w * 0.14f, h * 0.14f, 190f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(65, 255, 255, 255) })
        canvas.drawCircle(w * 0.88f, h * 0.25f, 150f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(55, 255, 255, 255) })
        canvas.drawCircle(w * 0.82f, h * 0.86f, 220f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(45, 255, 255, 255) })

        val outerRim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = when (config.glassStyle) {
                CardGlassStyle.COMIC_POP -> Color.parseColor("#0B1F3A")
                CardGlassStyle.NEON_CRYSTAL -> Color.parseColor("#00F5FF")
                CardGlassStyle.FROSTED -> Color.argb(210, 255, 255, 255)
            }
            style = Paint.Style.STROKE
            strokeWidth = if (config.glassStyle == CardGlassStyle.COMIC_POP) 10f else 6f
        }

        val cardBgColor = when {
            config.glassStyle == CardGlassStyle.COMIC_POP -> Color.parseColor("#FFFFFF")
            config.glassStyle == CardGlassStyle.NEON_CRYSTAL -> Color.argb(215, 11, 31, 58)
            !bg.isLight -> Color.argb(65, 255, 255, 255)
            else -> Color.argb(228, 255, 255, 255)
        }
        val activeInk = if (config.glassStyle == CardGlassStyle.NEON_CRYSTAL) "#FFFFFF" else if (config.glassStyle == CardGlassStyle.COMIC_POP) "#0B1F3A" else cardInkHex
        val activeMuted = if (config.glassStyle == CardGlassStyle.NEON_CRYSTAL) "#B8ECFF" else if (config.glassStyle == CardGlassStyle.COMIC_POP) "#4B6482" else mutedInkHex

        val margin = 52f
        val cw = w - margin * 2f
        val mainCard = RectF(margin, margin, w - margin, h - margin)

        // Drop shadow for Comic Pop
        if (config.glassStyle == CardGlassStyle.COMIC_POP) {
            canvas.drawRoundRect(
                RectF(mainCard.left + 12f, mainCard.top + 12f, mainCard.right + 12f, mainCard.bottom + 12f),
                44f, 44f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(110, 11, 31, 58) }
            )
        }
        canvas.drawRoundRect(mainCard, 44f, 44f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardBgColor })
        canvas.drawRoundRect(mainCard, 44f, 44f, outerRim)

        val logo = loadScaled(context, R.drawable.para_logo, 145)
        val buddy = loadScaled(context, R.drawable.para_buddy, if (isSquare) 215 else 270)

        var y = margin + (if (isSquare) 28f else 42f)

        // Top row: Original Logo + Template Sticker Pill
        if (logo != null) {
            canvas.drawBitmap(logo, null, Rect((margin + 32).toInt(), y.toInt(), (margin + 150).toInt(), (y + 118).toInt()), null)
        }
        val badgeRect = RectF(w - margin - 270f, y + 26f, w - margin - 34f, y + 90f)
        canvas.drawRoundRect(badgeRect, 32f, 32f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentCol })
        drawBnText(
            canvas, config.template.badgeText,
            badgeRect.left + 12f, badgeRect.top + 16f, badgeRect.width() - 24f,
            makePaint(tfBold, "#FFFFFF", 25f, true), Layout.Alignment.ALIGN_CENTER, 1
        )
        y += if (isSquare) 122f else 142f

        // Headline
        drawBnText(
            canvas, config.headline.ifBlank { config.template.defaultHeadline },
            margin + 40f, y, cw - 80f,
            makePaint(tfBold, activeInk, if (isSquare) 40f else 46f, true),
            Layout.Alignment.ALIGN_CENTER, 2
        )
        y += if (isSquare) 114f else 138f

        // PARA BUDDY Mascot + Speech Bubble
        val buddySize = if (isSquare) 185 else 245
        val buddyLeft = (w - buddySize) / 2
        if (buddy != null) {
            canvas.drawCircle(
                w / 2f, y + buddySize / 2f, buddySize * 0.56f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(65, 255, 255, 255) }
            )
            canvas.drawBitmap(buddy, null, Rect(buddyLeft, y.toInt(), buddyLeft + buddySize, (y + buddySize).toInt()), null)
        }
        y += buddySize + (if (isSquare) 12f else 22f)

        // Comic Speech Bubble for Custom Message
        val bubbleRect = RectF(margin + 42f, y, w - margin - 42f, y + (if (isSquare) 92f else 112f))
        canvas.drawRoundRect(bubbleRect, 26f, 26f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (config.glassStyle == CardGlassStyle.NEON_CRYSTAL) Color.argb(55, 0, 245, 255) else Color.argb(230, 255, 249, 219) })
        canvas.drawRoundRect(bubbleRect, 26f, 26f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentCol; style = Paint.Style.STROKE; strokeWidth = 3f })
        drawBnText(
            canvas, "“${config.message.ifBlank { config.template.defaultMessage }}”",
            bubbleRect.left + 26f, bubbleRect.top + (if (isSquare) 18f else 24f),
            bubbleRect.width() - 52f,
            makePaint(tfBold, if (config.glassStyle == CardGlassStyle.NEON_CRYSTAL) "#FFFFFF" else "#0B1F3A", if (isSquare) 24f else 27f, true),
            Layout.Alignment.ALIGN_CENTER, 2
        )
        y += (if (isSquare) 108f else 136f)

        // Person + Privacy-Filtered Info
        val infoParts = mutableListOf(person.fullName)
        if (config.showPhone && person.phoneNumber.isNotBlank()) infoParts.add(person.phoneNumber)
        if (config.showNotes && person.notes.isNotBlank()) infoParts.add(person.notes.take(24))
        drawBnText(
            canvas, infoParts.joinToString(" • "),
            margin + 40f, y, cw - 80f,
            makePaint(tfBold, activeInk, if (isSquare) 30f else 34f, true),
            Layout.Alignment.ALIGN_CENTER, 1
        )
        y += if (isSquare) 48f else 58f

        // Real DB Financial Block (Always sourced from CalculationEngine!)
        val origPoisha = if (summary.totalLentPoisha > 0L) summary.totalLentPoisha else summary.totalBorrowedPoisha
        val repaidPoisha = if (summary.totalLentPoisha > 0L) summary.totalReceivedPoisha else summary.totalRepaidPoisha
        val remainingPoisha = if (summary.totalLentPoisha > 0L) summary.receivableRemainingPoisha.coerceAtLeast(0L) else summary.payableRemainingPoisha.coerceAtLeast(0L)
        val pct = CalculationEngine.safePercentage(repaidPoisha, origPoisha)

        val statRect = RectF(margin + 36f, y, w - margin - 36f, y + (if (isSquare) 195f else 245f))
        canvas.drawRoundRect(statRect, 30f, 30f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(if (config.glassStyle == CardGlassStyle.NEON_CRYSTAL) 60 else 210, 255, 255, 255) })
        canvas.drawRoundRect(statRect, 30f, 30f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentCol.let { Color.argb(95, Color.red(it), Color.green(it), Color.blue(it)) }; style = Paint.Style.STROKE; strokeWidth = 3f })

        val colW = (statRect.width() - 48f) / 3f
        val sy = statRect.top + (if (isSquare) 18f else 26f)
        fun colStat(i: Int, label: String, amount: String, valHex: String) {
            val cx = statRect.left + 24f + i * colW
            drawBnText(canvas, label, cx, sy, colW - 8f, makePaint(tfReg, activeMuted, if (isSquare) 19f else 22f), Layout.Alignment.ALIGN_CENTER, 1)
            drawBnText(canvas, amount, cx, sy + (if (isSquare) 30f else 36f), colW - 8f, makePaint(tfBold, valHex, if (isSquare) 26f else 31f, true), Layout.Alignment.ALIGN_CENTER, 1)
        }
        colStat(0, "মূল টাকা", moneyBn(origPoisha, currencySymbol), activeInk)
        colStat(1, "পরিশোধিত", moneyBn(repaidPoisha, currencySymbol), if (config.glassStyle == CardGlassStyle.NEON_CRYSTAL) "#5CE68B" else "#087F5B")
        colStat(2, "বাকি আছে", moneyBn(remainingPoisha, currencySymbol), if (config.glassStyle == CardGlassStyle.NEON_CRYSTAL) "#FF859A" else "#C92A2A")

        val barTop = sy + (if (isSquare) 82f else 102f)
        drawBnText(
            canvas,
            "পরিশোধের অগ্রগতি: ${toBnDigits(CalculationEngine.formatPercent(pct))}",
            statRect.left + 28f, barTop, statRect.width() - 56f,
            makePaint(tfBold, activeInk, if (isSquare) 21f else 24f, true),
            Layout.Alignment.ALIGN_CENTER, 1
        )
        drawProgressBar(
            canvas,
            RectF(statRect.left + 32f, barTop + (if (isSquare) 34f else 42f), statRect.right - 32f, barTop + (if (isSquare) 62f else 74f)),
            (pct / 100.0).toFloat(),
            Color.parseColor("#16B856"),
            Color.parseColor("#00D4FF"),
            Color.argb(120, 11, 31, 58)
        )
        if (config.showDueDate && dueDate != null && !isSquare) {
            drawBnText(
                canvas,
                "ফেরতের সম্ভাব্য তারিখ: ${toBnDigits(DateUtils.formatDate(dueDate))}",
                statRect.left + 24f, statRect.bottom - 44f, statRect.width() - 48f,
                makePaint(tfBold, activeMuted, 22f, true),
                Layout.Alignment.ALIGN_CENTER, 1
            )
        }

        // Bottom Brand Signature
        drawBnText(
            canvas,
            "PARA (প্যারা) • হিসাবের প্যারা, এবার কন্ট্রোলে! • Inaya's Home Software",
            margin + 24f,
            h - margin - 48f,
            cw - 48f,
            makePaint(tfReg, activeMuted, 20f),
            Layout.Alignment.ALIGN_CENTER, 1
        )

        logo?.recycle()
        buddy?.recycle()
        return bmp
    }

    fun writeBitmapAsPdf(bitmap: Bitmap, outputStream: OutputStream) {
        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(bitmap.width, bitmap.height, 1).create()
        val page = pdf.startPage(pageInfo)
        page.canvas.drawBitmap(bitmap, 0f, 0f, null)
        pdf.finishPage(page)
        pdf.writeTo(outputStream)
        pdf.close()
    }

    fun writeBitmapAsPng(bitmap: Bitmap, outputStream: OutputStream) {
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
        outputStream.flush()
    }

    fun saveTempAndShare(
        context: Context,
        fileName: String,
        mimeType: String,
        writer: (OutputStream) -> Unit
    ): Result<Unit> = runCatching {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, fileName)
        FileOutputStream(file).use(writer)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(shareIntent, "শেয়ার করুন").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
