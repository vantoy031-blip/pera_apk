package com.example.data.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.example.R
import com.example.data.local.AuditLogEntity
import com.example.data.local.PersonEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.TransactionEntity
import com.example.domain.CalculationEngine
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BackupPayload(
    val version: Int,
    val exportedAt: Long,
    val people: List<PersonEntity>,
    val transactions: List<TransactionEntity>,
    val reminders: List<ReminderEntity>,
    val auditLogs: List<AuditLogEntity>
)

object ExportBackupService {
    private const val BACKUP_FORMAT_VERSION = 1
    private val dateFmt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US)
    private val csvDateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)

    // --- JSON Backup Export ---
    fun buildBackupJson(
        people: List<PersonEntity>,
        transactions: List<TransactionEntity>,
        reminders: List<ReminderEntity>,
        auditLogs: List<AuditLogEntity>
    ): String {
        val root = JSONObject().apply {
            put("app", "PARA")
            put("developer", "Inaya's Home Software")
            put("version", BACKUP_FORMAT_VERSION)
            put("exportedAt", System.currentTimeMillis())

            put("people", JSONArray().apply {
                people.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("fullName", p.fullName)
                        put("phoneNumber", p.phoneNumber)
                        put("photoUri", p.photoUri)
                        put("notes", p.notes)
                        put("isDemo", p.isDemo)
                        put("createdAt", p.createdAt)
                    })
                }
            })

            put("transactions", JSONArray().apply {
                transactions.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("personId", t.personId)
                        put("type", t.type)
                        put("amountPoisha", t.amountPoisha)
                        put("timestamp", t.timestamp)
                        if (t.dueDate != null) put("dueDate", t.dueDate)
                        put("note", t.note)
                        put("attachmentUri", t.attachmentUri)
                        put("isReversed", t.isReversed)
                        if (t.reversedAt != null) put("reversedAt", t.reversedAt)
                        put("isDemo", t.isDemo)
                        put("idempotencyKey", t.idempotencyKey)
                        put("createdAt", t.createdAt)
                        put("updatedAt", t.updatedAt)
                    })
                }
            })

            put("reminders", JSONArray().apply {
                reminders.forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id)
                        put("personId", r.personId)
                        if (r.transactionId != null) put("transactionId", r.transactionId)
                        put("title", r.title)
                        put("message", r.message)
                        put("amountPoisha", r.amountPoisha)
                        put("dueDate", r.dueDate)
                        put("isCompleted", r.isCompleted)
                        if (r.completedAt != null) put("completedAt", r.completedAt)
                        put("createdAt", r.createdAt)
                    })
                }
            })

            put("auditLogs", JSONArray().apply {
                auditLogs.forEach { a ->
                    put(JSONObject().apply {
                        put("id", a.id)
                        put("action", a.action)
                        put("entityType", a.entityType)
                        put("entityId", a.entityId)
                        put("summary", a.summary)
                        if (a.beforeAmountPoisha != null) put("beforeAmountPoisha", a.beforeAmountPoisha)
                        if (a.afterAmountPoisha != null) put("afterAmountPoisha", a.afterAmountPoisha)
                        put("createdAt", a.createdAt)
                    })
                }
            })
        }
        return root.toString(2)
    }

    // --- JSON Backup Validation & Parsing ---
    fun parseAndValidateBackupJson(jsonText: String): Result<BackupPayload> = runCatching {
        val root = JSONObject(jsonText)
        val appName = root.optString("app")
        require(appName == "PARA") { "এটি বৈধ PARA ব্যাকআপ ফাইল নয়!" }
        val version = root.optInt("version", 0)
        require(version >= 1) { "ব্যাকআপ ফাইলের ভার্সন সঠিক নয়!" }

        val peopleArr = root.getJSONArray("people")
        val people = mutableListOf<PersonEntity>()
        val personIds = mutableSetOf<Long>()
        for (i in 0 until peopleArr.length()) {
            val o = peopleArr.getJSONObject(i)
            val id = o.getLong("id")
            val name = o.getString("fullName").trim()
            require(name.isNotEmpty()) { "ব্যক্তির নাম খালি পাওয়া গেছে!" }
            personIds.add(id)
            people.add(
                PersonEntity(
                    id = id,
                    fullName = name,
                    phoneNumber = o.optString("phoneNumber", ""),
                    photoUri = o.optString("photoUri", ""),
                    notes = o.optString("notes", ""),
                    isDemo = o.optBoolean("isDemo", false),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }

        val txArr = root.getJSONArray("transactions")
        val transactions = mutableListOf<TransactionEntity>()
        val keys = mutableSetOf<String>()
        for (i in 0 until txArr.length()) {
            val o = txArr.getJSONObject(i)
            val personId = o.getLong("personId")
            require(personIds.contains(personId)) { "লেনদেনে অজানা ব্যক্তি ID পাওয়া গেছে!" }
            val amount = o.getLong("amountPoisha")
            require(amount > 0L) { "লেনদেনে অবৈধ টাকার পরিমাণ পাওয়া গেছে!" }
            val key = o.getString("idempotencyKey")
            require(keys.add(key)) { "ব্যাকআপে ডুপ্লিকেট লেনদেন কী পাওয়া গেছে!" }
            transactions.add(
                TransactionEntity(
                    id = o.getLong("id"),
                    personId = personId,
                    type = o.getString("type"),
                    amountPoisha = amount,
                    timestamp = o.getLong("timestamp"),
                    dueDate = if (o.has("dueDate") && !o.isNull("dueDate")) o.getLong("dueDate") else null,
                    note = o.optString("note", ""),
                    attachmentUri = o.optString("attachmentUri", ""),
                    isReversed = o.optBoolean("isReversed", false),
                    reversedAt = if (o.has("reversedAt") && !o.isNull("reversedAt")) o.getLong("reversedAt") else null,
                    isDemo = o.optBoolean("isDemo", false),
                    idempotencyKey = key,
                    createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                )
            )
        }

        val reminders = mutableListOf<ReminderEntity>()
        val remArr = root.optJSONArray("reminders")
        if (remArr != null) {
            for (i in 0 until remArr.length()) {
                val o = remArr.getJSONObject(i)
                val pid = o.getLong("personId")
                if (!personIds.contains(pid)) continue
                reminders.add(
                    ReminderEntity(
                        id = o.getLong("id"),
                        personId = pid,
                        transactionId = if (o.has("transactionId") && !o.isNull("transactionId")) o.getLong("transactionId") else null,
                        title = o.optString("title", ""),
                        message = o.optString("message", ""),
                        amountPoisha = o.optLong("amountPoisha", 0L).coerceAtLeast(0L),
                        dueDate = o.optLong("dueDate", System.currentTimeMillis()),
                        isCompleted = o.optBoolean("isCompleted", false),
                        completedAt = if (o.has("completedAt") && !o.isNull("completedAt")) o.getLong("completedAt") else null,
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val logs = mutableListOf<AuditLogEntity>()
        val logArr = root.optJSONArray("auditLogs")
        if (logArr != null) {
            for (i in 0 until logArr.length()) {
                val o = logArr.getJSONObject(i)
                logs.add(
                    AuditLogEntity(
                        id = o.getLong("id"),
                        action = o.optString("action", "RESTORED"),
                        entityType = o.optString("entityType", "SYSTEM"),
                        entityId = o.optLong("entityId", 0L),
                        summary = o.optString("summary", ""),
                        beforeAmountPoisha = if (o.has("beforeAmountPoisha") && !o.isNull("beforeAmountPoisha")) o.getLong("beforeAmountPoisha") else null,
                        afterAmountPoisha = if (o.has("afterAmountPoisha") && !o.isNull("afterAmountPoisha")) o.getLong("afterAmountPoisha") else null,
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }

        BackupPayload(
            version = version,
            exportedAt = root.optLong("exportedAt", System.currentTimeMillis()),
            people = people,
            transactions = transactions,
            reminders = reminders,
            auditLogs = logs
        )
    }

    // --- CSV Export ---
    fun buildCsv(
        peopleMap: Map<Long, PersonEntity>,
        transactions: List<TransactionEntity>,
        reportTitle: String
    ): String {
        val sb = StringBuilder()
        sb.append("# PARA Report: ").append(escapeCsv(reportTitle)).append("\n")
        sb.append("# Generated by Inaya's Home Software\n")
        sb.append("ID,Date,Person,Type,Amount_BDT,Status,Note\n")
        transactions.sortedByDescending { it.timestamp }.forEach { tx ->
            val personName = peopleMap[tx.personId]?.fullName ?: "Unknown"
            val status = if (tx.isReversed) "REVERSED" else "ACTIVE"
            sb.append(tx.id).append(',')
                .append(escapeCsv(csvDateFmt.format(Date(tx.timestamp)))).append(',')
                .append(escapeCsv(personName)).append(',')
                .append(escapeCsv(tx.txType.labelEn)).append(',')
                .append(CalculationEngine.formatPlainPoisha(tx.amountPoisha)).append(',')
                .append(status).append(',')
                .append(escapeCsv(tx.note)).append('\n')
        }
        return sb.toString()
    }

    private fun escapeCsv(value: String): String {
        val clean = value.replace("\"", "\"\"")
        return "\"$clean\""
    }

    // --- Native Yellow Funny Bengali PDF Report (Includes original PARA Logo & PARA BUDDY Mascot) ---
    fun writePdfReport(
        context: Context,
        outputStream: OutputStream,
        reportTitle: String,
        dateRangeText: String,
        peopleMap: Map<Long, PersonEntity>,
        transactions: List<TransactionEntity>,
        currencySymbol: String
    ) {
        val pdf = PdfDocument()
        val pageWidth = 595 // A4 pt
        val pageHeight = 842
        val margin = 30f
        val contentWidth = pageWidth - margin * 2f
        val summary = CalculationEngine.calculateSummary(transactions)

        val bnTypeface = runCatching {
            androidx.core.content.res.ResourcesCompat.getFont(context, R.font.hind_siliguri)
        }.getOrNull() ?: android.graphics.Typeface.DEFAULT

        val bnBoldTypeface = android.graphics.Typeface.create(bnTypeface, android.graphics.Typeface.BOLD)

        fun makeTextPaint(colorHex: String, size: Float, bold: Boolean = false): android.text.TextPaint {
            return android.text.TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor(colorHex)
                textSize = size
                typeface = if (bold) bnBoldTypeface else bnTypeface
                if (bold && typeface == bnTypeface) isFakeBoldText = true
            }
        }

        fun drawBnText(
            canvas: Canvas,
            text: String,
            x: Float,
            y: Float,
            width: Float,
            paint: android.text.TextPaint,
            align: android.text.Layout.Alignment = android.text.Layout.Alignment.ALIGN_NORMAL,
            maxLines: Int = 3
        ): Float {
            val safeWidth = width.toInt().coerceAtLeast(20)
            val layout = android.text.StaticLayout.Builder
                .obtain(text, 0, text.length, paint, safeWidth)
                .setAlignment(align)
                .setIncludePad(false)
                .setMaxLines(maxLines)
                .setEllipsize(android.text.TextUtils.TruncateAt.END)
                .build()
            canvas.save()
            canvas.translate(x, y)
            layout.draw(canvas)
            canvas.restore()
            return layout.height.toFloat()
        }

        fun toBnDigits(input: String): String {
            val map = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
            val sb = StringBuilder(input.length)
            for (ch in input) {
                if (ch in '0'..'9') sb.append(map[ch - '0']) else sb.append(ch)
            }
            return sb.toString()
        }

        fun moneyBn(poisha: Long, showSign: Boolean = false): String {
            return toBnDigits(CalculationEngine.formatPoisha(poisha, currencySymbol, showSign = showSign))
        }

        // Sunny Yellow Funny Palette
        val bgYellowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFF8CC") }
        val borderGoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F59F00")
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        val headerYellowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFD43B") }
        val headerShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F08C00") }
        val cardCreamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFFDF2") }
        val cardGoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFEC99") }
        val bubbleWhitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFFFFF") }
        val rowAltYellowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFF0B3") }
        val lineAmberPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F59F00")
            strokeWidth = 1.2f
        }
        val doodleAquaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#3300D4FF") }
        val doodlePinkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#2EFF6B6B") }
        val doodleGoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#55FFB800") }
        val strokeWhitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }

        // Text Paints (Deep Navy Ink for super sharp readability on yellow!)
        val titlePaint = makeTextPaint("#0B1F3A", 20f, bold = true)
        val sloganPaint = makeTextPaint("#7F3B00", 11.5f, bold = true)
        val sectionPaint = makeTextPaint("#0B1F3A", 13f, bold = true)
        val funnyPaint = makeTextPaint("#5C2D00", 11f, bold = true)
        val bodyPaint = makeTextPaint("#182B49", 9.8f, bold = false)
        val boldBodyPaint = makeTextPaint("#0B1F3A", 10f, bold = true)
        val mutedPaint = makeTextPaint("#6E5420", 8.8f, bold = false)
        val greenPaint = makeTextPaint("#087F5B", 10.5f, bold = true)
        val redPaint = makeTextPaint("#C92A2A", 10.5f, bold = true)
        val bluePaint = makeTextPaint("#0B7285", 10.5f, bold = true)
        val purplePaint = makeTextPaint("#5F3DC4", 10.5f, bold = true)

        fun drawYellowPageBackground(canvas: Canvas) {
            canvas.drawRect(0f, 0f, pageWidth.toFloat(), pageHeight.toFloat(), bgYellowPaint)
            // Playful floating confetti / doodle circles
            canvas.drawCircle(540f, 60f, 44f, doodleGoldPaint)
            canvas.drawCircle(45f, 790f, 52f, doodleAquaPaint)
            canvas.drawCircle(550f, 780f, 38f, doodlePinkPaint)
            canvas.drawCircle(35f, 220f, 24f, doodleGoldPaint)
            canvas.drawCircle(560f, 390f, 20f, doodleAquaPaint)
            // Outer comic-style golden frame
            canvas.drawRoundRect(12f, 12f, pageWidth - 12f, pageHeight - 12f, 18f, 18f, borderGoldPaint)
        }

        val logoBitmap = runCatching {
            val raw = BitmapFactory.decodeResource(context.resources, R.drawable.para_logo)
            Bitmap.createScaledBitmap(raw, 140, 140, true)
        }.getOrNull()

        val buddyBitmap = runCatching {
            val raw = BitmapFactory.decodeResource(context.resources, R.drawable.para_buddy)
            Bitmap.createScaledBitmap(raw, 160, 160, true)
        }.getOrNull()

        val funnyLine = when {
            transactions.none { !it.isReversed } ->
                "প্যারা বন্ধু বলছে: ওয়াও! একদম ফাঁকা খাতা! এখনো কোনো প্যারা তৈরি হয়নি!"
            summary.netBalancePoisha > 0L ->
                "প্যারা বন্ধু বলছে: বাহ! তুমি তো বেশ এগিয়ে আছো! পাওনাগুলো সময়মতো আদায় করে ফেলো!"
            summary.netBalancePoisha < 0L ->
                "প্যারা বন্ধু বলছে: ভাই, একটু হিসাব করে চলো! দেনা কিন্তু পাওনার চেয়ে বেশি হয়ে যাচ্ছে!"
            else ->
                "প্যারা বন্ধু বলছে: দারুণ! সব হিসাব সমান-সমান! আজকে শান্তিতে ঘুমাও!"
        }

        var pageNumber = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas: Canvas = page.canvas
        drawYellowPageBackground(canvas)

        var y = 28f

        // Playful Sunny Yellow Header Banner with Original Logo + PARA BUDDY Mascot!
        val bannerHeight = 96f
        canvas.drawRoundRect(margin + 4f, y + 4f, pageWidth - margin + 4f, y + bannerHeight + 4f, 18f, 18f, headerShadowPaint)
        canvas.drawRoundRect(margin, y, pageWidth - margin, y + bannerHeight, 18f, 18f, headerYellowPaint)
        canvas.drawRoundRect(margin, y, pageWidth - margin, y + bannerHeight, 18f, 18f, strokeWhitePaint)

        if (logoBitmap != null) {
            canvas.drawBitmap(
                logoBitmap,
                null,
                Rect((margin + 12f).toInt(), (y + 11f).toInt(), (margin + 86f).toInt(), (y + 85f).toInt()),
                null
            )
        }
        if (buddyBitmap != null) {
            canvas.drawBitmap(
                buddyBitmap,
                null,
                Rect((pageWidth - margin - 88f).toInt(), (y + 6f).toInt(), (pageWidth - margin - 8f).toInt(), (y + 88f).toInt()),
                null
            )
        }

        val headerTextX = margin + 96f
        val headerTextW = contentWidth - 192f
        drawBnText(canvas, "প্যারা (PARA) হিসাব রিপোর্ট!", headerTextX, y + 14f, headerTextW, titlePaint, maxLines = 1)
        drawBnText(canvas, "হিসাবের প্যারা, এবার কন্ট্রোলে!  •  $reportTitle", headerTextX, y + 44f, headerTextW, sloganPaint, maxLines = 2)
        drawBnText(
            canvas,
            "সময়কাল: ${toBnDigits(dateRangeText)}  |  তৈরি: ${toBnDigits(dateFmt.format(Date()))}",
            headerTextX,
            y + 72f,
            headerTextW,
            mutedPaint,
            maxLines = 1
        )
        y += bannerHeight + 14f

        // Funny PARA BUDDY Speech Bubble Card
        canvas.drawRoundRect(margin, y, pageWidth - margin, y + 36f, 14f, 14f, bubbleWhitePaint)
        canvas.drawRoundRect(margin, y, pageWidth - margin, y + 36f, 14f, 14f, borderGoldPaint)
        drawBnText(canvas, funnyLine, margin + 14f, y + 9f, contentWidth - 28f, funnyPaint, maxLines = 2)
        y += 48f

        // Summary 2x2 Sunny Cards
        val gap = 12f
        val cardW = (contentWidth - gap) / 2f
        val cardH = 48f

        fun drawMiniSummaryCard(x: Float, cy: Float, label: String, amount: String, valuePaint: android.text.TextPaint, bg: Paint) {
            canvas.drawRoundRect(x, cy, x + cardW, cy + cardH, 12f, 12f, bg)
            canvas.drawRoundRect(x, cy, x + cardW, cy + cardH, 12f, 12f, strokeWhitePaint)
            drawBnText(canvas, label, x + 12f, cy + 7f, cardW - 24f, mutedPaint, maxLines = 1)
            drawBnText(canvas, amount, x + 12f, cy + 23f, cardW - 24f, valuePaint, maxLines = 1)
        }

        drawBnText(canvas, "মোট হিসাবের সারসংক্ষেপ (টাকায়)", margin, y, contentWidth, sectionPaint, maxLines = 1)
        y += 22f

        drawMiniSummaryCard(margin, y, "মোট ধার দিয়েছি", moneyBn(summary.totalLentPoisha), greenPaint, cardCreamPaint)
        drawMiniSummaryCard(margin + cardW + gap, y, "মোট ধার নিয়েছি", moneyBn(summary.totalBorrowedPoisha), redPaint, cardCreamPaint)
        y += cardH + 8f
        drawMiniSummaryCard(margin, y, "মোট ফেরত পেয়েছি", moneyBn(summary.totalReceivedPoisha), bluePaint, cardCreamPaint)
        drawMiniSummaryCard(margin + cardW + gap, y, "মোট ফেরত দিয়েছি", moneyBn(summary.totalRepaidPoisha), purplePaint, cardCreamPaint)
        y += cardH + 8f
        drawMiniSummaryCard(margin, y, "বাকি পাবো (পাওনা)", moneyBn(summary.totalReceivablePoisha), greenPaint, cardGoldPaint)
        drawMiniSummaryCard(margin + cardW + gap, y, "বাকি দেবো (দেনা)", moneyBn(summary.totalPayablePoisha), redPaint, cardGoldPaint)
        y += cardH + 10f

        // Net Balance Hero Sticker
        val netText = moneyBn(summary.netBalancePoisha, showSign = true)
        canvas.drawRoundRect(margin, y, pageWidth - margin, y + 40f, 14f, 14f, headerYellowPaint)
        canvas.drawRoundRect(margin, y, pageWidth - margin, y + 40f, 14f, 14f, borderGoldPaint)
        drawBnText(canvas, "নিট ব্যালেন্স (মোট পাবো − মোট দেবো):", margin + 14f, y + 11f, contentWidth * 0.62f, sectionPaint, maxLines = 1)
        drawBnText(
            canvas,
            netText,
            margin + contentWidth * 0.60f,
            y + 10f,
            contentWidth * 0.36f,
            makeTextPaint(if (summary.netBalancePoisha >= 0L) "#087F5B" else "#C92A2A", 14.5f, bold = true),
            align = android.text.Layout.Alignment.ALIGN_OPPOSITE,
            maxLines = 1
        )
        y += 54f

        // Repayment Percentage Line
        drawBnText(
            canvas,
            "আদায় হয়েছে: ${toBnDigits(CalculationEngine.formatPercent(summary.receivableRepaidPercent))}   •   পরিশোধ হয়েছে: ${toBnDigits(CalculationEngine.formatPercent(summary.payableRepaidPercent))}   •   মোট এন্ট্রি: ${toBnDigits(transactions.size.toString())}টি",
            margin,
            y,
            contentWidth,
            funnyPaint,
            maxLines = 1
        )
        y += 22f

        // Transaction Table Header
        val sorted = transactions.sortedByDescending { it.timestamp }
        drawBnText(canvas, "বিস্তারিত লেনদেনের তালিকা (${toBnDigits(sorted.size.toString())}টি)", margin, y, contentWidth, sectionPaint, maxLines = 1)
        y += 22f

        fun drawTableHeader(atY: Float): Float {
            canvas.drawRoundRect(margin, atY, pageWidth - margin, atY + 26f, 8f, 8f, headerYellowPaint)
            drawBnText(canvas, "তারিখ", margin + 8f, atY + 6f, 92f, boldBodyPaint, maxLines = 1)
            drawBnText(canvas, "ব্যক্তি", margin + 104f, atY + 6f, 128f, boldBodyPaint, maxLines = 1)
            drawBnText(canvas, "ধরন", margin + 236f, atY + 6f, 94f, boldBodyPaint, maxLines = 1)
            drawBnText(canvas, "পরিমাণ", margin + 334f, atY + 6f, 112f, boldBodyPaint, maxLines = 1)
            drawBnText(canvas, "অবস্থা", margin + 450f, atY + 6f, 75f, boldBodyPaint, maxLines = 1)
            return atY + 30f
        }

        y = drawTableHeader(y)

        if (sorted.isEmpty()) {
            canvas.drawRoundRect(margin, y, pageWidth - margin, y + 36f, 10f, 10f, cardCreamPaint)
            drawBnText(
                canvas,
                "এই সময়ে কোনো লেনদেন পাওয়া যায়নি! প্যারা বন্ধু এখন ঘুমাচ্ছে!",
                margin + 12f,
                y + 10f,
                contentWidth - 24f,
                bodyPaint,
                align = android.text.Layout.Alignment.ALIGN_CENTER,
                maxLines = 1
            )
            y += 42f
        } else {
            sorted.forEachIndexed { idx, tx ->
                if (y > pageHeight - 76f) {
                    drawPdfFooter(canvas, pageWidth, pageHeight, pageNumber, mutedPaint, lineAmberPaint, ::drawBnText, ::toBnDigits)
                    pdf.finishPage(page)
                    pageNumber++
                    page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                    canvas = page.canvas
                    drawYellowPageBackground(canvas)
                    y = 28f
                    canvas.drawRoundRect(margin, y, pageWidth - margin, y + 40f, 12f, 12f, headerYellowPaint)
                    if (buddyBitmap != null) {
                        canvas.drawBitmap(
                            buddyBitmap,
                            null,
                            Rect((pageWidth - margin - 38f).toInt(), (y + 2f).toInt(), (pageWidth - margin - 4f).toInt(), (y + 38f).toInt()),
                            null
                        )
                    }
                    drawBnText(canvas, "প্যারা (PARA) রিপোর্ট (চলমান) — $reportTitle", margin + 12f, y + 11f, contentWidth - 60f, sectionPaint, maxLines = 1)
                    y += 50f
                    y = drawTableHeader(y)
                }

                val rowBg = if (idx % 2 == 0) cardCreamPaint else rowAltYellowPaint
                canvas.drawRoundRect(margin, y, pageWidth - margin, y + 24f, 6f, 6f, rowBg)

                val personName = (peopleMap[tx.personId]?.fullName ?: "অজানা ব্যক্তি").take(22)
                val dateStr = toBnDigits(SimpleDateFormat("dd/MM/yy hh:mm a", Locale.US).format(Date(tx.timestamp)))
                val statusStr = if (tx.isReversed) "বাতিল" else "সক্রিয়"
                val typePaint = when (tx.txType) {
                    com.example.data.local.TransactionType.LENT -> greenPaint
                    com.example.data.local.TransactionType.BORROWED -> redPaint
                    com.example.data.local.TransactionType.RECEIVED -> bluePaint
                    com.example.data.local.TransactionType.REPAID -> purplePaint
                }

                drawBnText(canvas, dateStr, margin + 8f, y + 5f, 94f, bodyPaint, maxLines = 1)
                drawBnText(canvas, personName, margin + 104f, y + 5f, 128f, boldBodyPaint, maxLines = 1)
                drawBnText(canvas, tx.txType.shortBn, margin + 236f, y + 5f, 94f, typePaint, maxLines = 1)
                drawBnText(canvas, moneyBn(tx.amountPoisha), margin + 334f, y + 5f, 112f, boldBodyPaint, maxLines = 1)
                drawBnText(canvas, statusStr, margin + 450f, y + 5f, 75f, if (tx.isReversed) redPaint else greenPaint, maxLines = 1)
                y += 27f
            }
        }

        drawPdfFooter(canvas, pageWidth, pageHeight, pageNumber, mutedPaint, lineAmberPaint, ::drawBnText, ::toBnDigits)
        pdf.finishPage(page)
        pdf.writeTo(outputStream)
        pdf.close()
        logoBitmap?.recycle()
        buddyBitmap?.recycle()
    }

    private fun drawPdfFooter(
        canvas: Canvas,
        pageWidth: Int,
        pageHeight: Int,
        pageNumber: Int,
        paint: android.text.TextPaint,
        linePaint: Paint,
        drawBnText: (Canvas, String, Float, Float, Float, android.text.TextPaint, android.text.Layout.Alignment, Int) -> Float,
        toBnDigits: (String) -> String
    ) {
        canvas.drawLine(30f, pageHeight - 40f, pageWidth - 30f, pageHeight - 40f, linePaint)
        drawBnText(
            canvas,
            "তৈরি করেছে: Inaya's Home Software  •  প্যারা (PARA) হিসাবের মজার খাতা  •  পৃষ্ঠা ${toBnDigits(pageNumber.toString())}",
            30f,
            pageHeight - 33f,
            pageWidth - 60f,
            paint,
            android.text.Layout.Alignment.ALIGN_CENTER,
            1
        )
    }

    fun writeTextToUri(context: Context, uri: Uri, content: String): Result<Unit> = runCatching {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(content.toByteArray(Charsets.UTF_8))
            out.flush()
        } ?: error("ফাইল খুলতে ব্যর্থ হয়েছে")
    }

    fun readTextFromUri(context: Context, uri: Uri): Result<String> = runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            input.bufferedReader(Charsets.UTF_8).readText()
        } ?: error("ফাইল পড়তে ব্যর্থ হয়েছে")
    }
}
