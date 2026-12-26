package com.shena.mybookings.domain.invoice

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.shena.mybookings.data.model.Invoice
import com.shena.mybookings.util.formatDate
import com.shena.mybookings.util.formatMoney
import com.shena.mybookings.util.formatTime
import java.io.File
import java.io.FileOutputStream

/**
 * Draws a premium maroon/rose invoice onto a Canvas, producing both a Bitmap (preview / image
 * share) and a PDF from the same routine. The page height is measured from the content so the
 * bill is only as tall as it needs to be.
 */
object InvoiceRenderer {

    const val WIDTH = 1080

    private val maroon = Color.parseColor("#6B1233")
    private val maroonSoft = Color.parseColor("#7E1C40")
    private val pink = Color.parseColor("#F8DEE8")
    private val cream = Color.parseColor("#F7E7D7")
    private val gold = Color.parseColor("#C9A24C")
    private val dark = Color.parseColor("#2A2227")
    private val muted = Color.parseColor("#6B5A62")
    private val border = Color.parseColor("#ECE0E6")

    fun makeBitmap(inv: Invoice): Bitmap {
        val h = measureHeight(inv)
        val bmp = Bitmap.createBitmap(WIDTH, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)
        draw(canvas, inv)
        return bmp
    }

    /** Runs the same layout on a tiny throwaway canvas to find the exact content height. */
    private fun measureHeight(inv: Invoice): Int {
        val probe = Bitmap.createBitmap(1, 1, Bitmap.Config.ALPHA_8)
        val h = draw(Canvas(probe), inv)
        probe.recycle()
        return h.coerceIn(600, 4000)
    }

    fun writePdf(context: Context, inv: Invoice): File {
        val h = measureHeight(inv)
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(WIDTH, h, 1).create()
        val page = doc.startPage(pageInfo)
        page.canvas.drawColor(Color.WHITE)
        draw(page.canvas, inv)
        doc.finishPage(page)
        val dir = File(context.cacheDir, "invoices").apply { mkdirs() }
        val file = File(dir, "${safeName(inv.invoiceNumber)}.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    fun writePng(context: Context, inv: Invoice): File {
        val bmp = makeBitmap(inv)
        val dir = File(context.cacheDir, "invoices").apply { mkdirs() }
        val file = File(dir, "${safeName(inv.invoiceNumber)}.png")
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return file
    }

    private fun safeName(number: String) =
        number.ifBlank { "invoice" }.replace(Regex("[^A-Za-z0-9_-]"), "_")

    private val serifBold = Typeface.create(Typeface.SERIF, Typeface.BOLD)

    private fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
    private fun text(color: Int, size: Float, bold: Boolean = false, serif: Boolean = false, align: Paint.Align = Paint.Align.LEFT) =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color; textSize = size; textAlign = align
            typeface = when {
                serif -> serifBold
                bold -> Typeface.DEFAULT_BOLD
                else -> Typeface.DEFAULT
            }
        }
    private fun stroke(color: Int, w: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color; style = Paint.Style.STROKE; strokeWidth = w
        strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }

    /** Draws the invoice and returns the total content height in pixels. */
    private fun draw(c: Canvas, inv: Invoice): Int {
        val currency = inv.businessSnapshot.currency
        val m = 36f
        val r = WIDTH - m
        fun money(v: Double) = formatMoney(v, currency)

        // ---------- Header band ----------
        val hTop = m
        val hBottom = m + 250f
        c.drawRoundRect(RectF(m, hTop, r, hBottom), 34f, 34f, fill(maroon))
        val midY = (hTop + hBottom) / 2f

        val biz = inv.businessSnapshot.businessName.ifBlank { "MyBookings" }
        val logoCx = m + 134f
        val logoCy = midY
        val logoR = 88f
        c.drawCircle(logoCx, logoCy, logoR, stroke(gold, 6f))
        val logoBmp = inv.businessSnapshot.businessLogo
            .takeIf { it.isNotBlank() }
            ?.let { runCatching { BitmapFactory.decodeFile(it) }.getOrNull() }
        if (logoBmp != null) {
            val saved = c.save()
            c.clipPath(Path().apply { addCircle(logoCx, logoCy, logoR - 5f, Path.Direction.CW) })
            c.drawBitmap(logoBmp, null, RectF(logoCx - logoR, logoCy - logoR, logoCx + logoR, logoCy + logoR),
                Paint(Paint.ANTI_ALIAS_FLAG).apply { isFilterBitmap = true })
            c.restoreToCount(saved)
        } else {
            c.drawCircle(logoCx, logoCy, logoR - 5f, fill(maroonSoft))
            val initials = biz.trim().split(" ").filter { it.isNotBlank() }.take(2)
                .joinToString("") { it.first().uppercase() }.ifBlank { "A" }
            c.drawText(initials, logoCx, logoCy + 22f, text(gold, 56f, bold = true, align = Paint.Align.CENTER))
        }

        val divX = logoCx + logoR + 38f
        c.drawLine(divX, hTop + 54f, divX, hBottom - 54f, stroke(Color.parseColor("#66FFFFFF"), 2f))

        val nameX = divX + 34f
        // Business name only (no artist name): first word big, the rest on a smaller second line.
        val pillRight = r - 28f
        val pillLeft = pillRight - 300f
        val nameMaxW = pillLeft - 24f - nameX
        val words = biz.trim().split(Regex("\\s+"))
        val line1 = words.first()
        val line2 = words.drop(1).joinToString(" ")
        fun fitted(txt: String, size: Float, serif: Boolean = false): Paint {
            val p = text(Color.WHITE, size, bold = true, serif = serif)
            while (p.measureText(txt) > nameMaxW && p.textSize > 20f) p.textSize -= 1f
            return p
        }
        if (line2.isNotBlank()) {
            c.drawText(line1, nameX, midY - 6f, fitted(line1, 60f, serif = true))
            c.drawText(line2, nameX, midY + 48f, fitted(line2, 38f))
        } else {
            c.drawText(line1, nameX, midY + 22f, fitted(line1, 60f, serif = true))
        }

        // INVOICE pill + number
        val pillTop = hTop + 42f
        val pillBottom = pillTop + 76f
        c.drawRoundRect(RectF(pillLeft, pillTop, pillRight, pillBottom), 38f, 38f, fill(cream))
        c.drawText("INVOICE", (pillLeft + pillRight) / 2f, pillTop + 52f,
            text(maroon, 42f, bold = true, align = Paint.Align.CENTER))
        if (inv.invoiceNumber.isNotBlank()) {
            c.drawText(inv.invoiceNumber, pillRight, pillBottom + 50f,
                text(Color.parseColor("#F0D9C7"), 30f, align = Paint.Align.RIGHT))
        }

        // ---------- Details (two columns with icons) ----------
        val detTop = hBottom + 60f
        val rH = 66f
        val colDivX = 560f
        c.drawLine(colDivX, detTop + 6f, colDivX, detTop + rH * 3f - 10f, stroke(border, 2f))

        val nameText = text(dark, 42f, bold = true)
        val valText = text(dark, 36f)
        val icon = stroke(maroon, 3.5f)

        fun rowCy(i: Int) = detTop + i * rH + 24f
        fun rowBase(i: Int) = detTop + i * rH + 36f

        // Left column
        iconPerson(c, 72f, rowCy(0), 44f, icon)
        c.drawText(inv.customerSnapshot.name.ifBlank { "Customer" }, 120f, rowBase(0), nameText)
        if (inv.customerSnapshot.phone.isNotBlank()) {
            iconPhone(c, 72f, rowCy(1), 44f, icon)
            c.drawText(inv.customerSnapshot.phone, 120f, rowBase(1), valText)
        }
        if (inv.customerSnapshot.address.isNotBlank()) {
            iconPin(c, 72f, rowCy(2), 44f, icon)
            c.drawText(inv.customerSnapshot.address.take(26), 120f, rowBase(2), valText)
        }
        // Right column
        val rx = 606f
        val rtx = 656f
        iconCalendar(c, rx, rowCy(0), 44f, icon)
        c.drawText(formatDate(inv.bookingDate), rtx, rowBase(0), valText)
        iconClock(c, rx, rowCy(1), 44f, icon)
        c.drawText(formatTime(inv.bookingTimeMinutes), rtx, rowBase(1), valText)
        iconTag(c, rx, rowCy(2), 44f, icon)
        val firstSvc = inv.serviceList.firstOrNull()
        val svcShort = firstSvc?.let { it.subcategoryName.ifBlank { it.categoryName } }?.ifBlank { "Service" } ?: "Service"
        c.drawText(svcShort.take(22), rtx, rowBase(2), valText)

        var y = detTop + rH * 3f + 48f

        // ---------- Service table ----------
        c.drawRoundRect(RectF(m, y, r, y + 66f), 16f, 16f, fill(pink))
        c.drawText("Service", m + 32f, y + 44f, text(maroon, 34f, bold = true))
        c.drawText("Amount", r - 32f, y + 44f, text(maroon, 34f, bold = true, align = Paint.Align.RIGHT))
        y += 66f + 14f

        val services = inv.serviceList
        val svcRowH = 60f
        val svcCardH = services.size * svcRowH + 34f
        c.drawRoundRect(RectF(m, y, r, y + svcCardH), 18f, 18f, fill(Color.WHITE))
        c.drawRoundRect(RectF(m, y, r, y + svcCardH), 18f, 18f, stroke(border, 2f))
        var sy = y + 18f
        services.forEach { svc ->
            val base = when {
                svc.categoryName.isNotBlank() && svc.subcategoryName.isNotBlank() -> "${svc.categoryName} (${svc.subcategoryName})"
                svc.subcategoryName.isNotBlank() -> svc.subcategoryName
                svc.categoryName.isNotBlank() -> svc.categoryName
                svc.description.isNotBlank() -> svc.description
                else -> "Service"
            }
            val label = if (svc.qty > 1) "$base  × ${svc.qty}" else base
            c.drawText(label.take(30), m + 32f, sy + 42f, text(dark, 34f))
            c.drawText(money(svc.lineTotal), r - 32f, sy + 42f, text(dark, 34f, bold = true, align = Paint.Align.RIGHT))
            sy += svcRowH
        }
        y += svcCardH + 26f

        // ---------- Payment summary ----------
        val f = inv.financialSnapshot
        val plain = buildList {
            add("Total Price" to f.totalPrice)
            if (f.advancePaid > 0) add("Advance Payment" to f.advancePaid)
            if (f.additionalPaid > 0) add("Additional Payments" to f.additionalPaid)
            if (f.refunded > 0) add("Refund" to -f.refunded)
        }
        val payRowH = 58f
        val receivedH = 72f
        val payCardH = 22f + plain.size * payRowH + 10f + receivedH + 18f
        c.drawRoundRect(RectF(m, y, r, y + payCardH), 18f, 18f, fill(Color.WHITE))
        c.drawRoundRect(RectF(m, y, r, y + payCardH), 18f, 18f, stroke(border, 2f))
        var py = y + 22f
        plain.forEach { (k, v) ->
            c.drawText(k, m + 32f, py + 40f, text(dark, 34f))
            c.drawText(money(v), r - 32f, py + 40f, text(dark, 34f, align = Paint.Align.RIGHT))
            py += payRowH
        }
        py += 10f
        c.drawRoundRect(RectF(m + 12f, py, r - 12f, py + receivedH), 14f, 14f, fill(pink))
        c.drawText("Total Received", m + 34f, py + 48f, text(dark, 36f, bold = true))
        c.drawText(money(f.totalReceived), r - 34f, py + 48f, text(dark, 36f, bold = true, align = Paint.Align.RIGHT))
        y += payCardH + 28f

        // ---------- Balance Due ----------
        val balH = 98f
        c.drawRoundRect(RectF(m, y, r, y + balH), 22f, 22f, fill(maroon))
        c.drawText("Balance Due", m + 38f, y + balH / 2f + 16f, text(Color.WHITE, 46f, bold = true))
        val balColor = if (f.remainingBalance > 0) Color.WHITE else Color.parseColor("#C9F2DE")
        c.drawText(money(f.remainingBalance), r - 38f, y + balH / 2f + 18f,
            text(balColor, 50f, bold = true, align = Paint.Align.RIGHT))
        y += balH

        // ---------- Footer ----------
        val cx = WIDTH / 2f
        var fy = y + 86f
        val deco = stroke(Color.parseColor("#9A5E74"), 2.5f)
        c.drawLine(cx - 230f, fy - 14f, cx - 78f, fy - 14f, deco)
        c.drawLine(cx + 78f, fy - 14f, cx + 230f, fy - 14f, deco)
        drawLotus(c, cx, fy, 48f, stroke(maroon, 3f))
        fy += 70f
        c.drawText("Thank you for choosing", cx, fy, text(muted, 32f, align = Paint.Align.CENTER))
        fy += 58f
        val thanksPaint = text(maroon, 44f, serif = true, align = Paint.Align.CENTER)
        c.drawText("$biz!", cx, fy, thanksPaint)
        val halfW = thanksPaint.measureText("$biz!") / 2f
        drawSprig(c, cx - halfW - 36f, fy - 14f, -1f, stroke(Color.parseColor("#B07C8C"), 3f))
        drawSprig(c, cx + halfW + 36f, fy - 14f, 1f, stroke(Color.parseColor("#B07C8C"), 3f))

        return (fy + 56f).toInt()
    }

    // ---------- Simple line icons ----------
    private fun iconPerson(c: Canvas, cx: Float, cy: Float, s: Float, p: Paint) {
        c.drawCircle(cx, cy - s * 0.2f, s * 0.22f, p)
        c.drawArc(RectF(cx - s * 0.34f, cy + s * 0.02f, cx + s * 0.34f, cy + s * 0.62f), 180f, 180f, false, p)
    }

    private fun iconPhone(c: Canvas, cx: Float, cy: Float, s: Float, p: Paint) {
        c.drawRoundRect(RectF(cx - s * 0.2f, cy - s * 0.36f, cx + s * 0.2f, cy + s * 0.36f), s * 0.08f, s * 0.08f, p)
        c.drawLine(cx - s * 0.07f, cy + s * 0.26f, cx + s * 0.07f, cy + s * 0.26f, p)
    }

    private fun iconPin(c: Canvas, cx: Float, cy: Float, s: Float, p: Paint) {
        c.drawCircle(cx, cy - s * 0.1f, s * 0.26f, p)
        c.drawLine(cx - s * 0.2f, cy + s * 0.02f, cx, cy + s * 0.42f, p)
        c.drawLine(cx + s * 0.2f, cy + s * 0.02f, cx, cy + s * 0.42f, p)
        c.drawCircle(cx, cy - s * 0.1f, s * 0.08f, p)
    }

    private fun iconCalendar(c: Canvas, cx: Float, cy: Float, s: Float, p: Paint) {
        val rr = RectF(cx - s * 0.34f, cy - s * 0.26f, cx + s * 0.34f, cy + s * 0.34f)
        c.drawRoundRect(rr, s * 0.08f, s * 0.08f, p)
        c.drawLine(rr.left, cy - s * 0.06f, rr.right, cy - s * 0.06f, p)
        c.drawLine(cx - s * 0.16f, cy - s * 0.4f, cx - s * 0.16f, cy - s * 0.18f, p)
        c.drawLine(cx + s * 0.16f, cy - s * 0.4f, cx + s * 0.16f, cy - s * 0.18f, p)
    }

    private fun iconClock(c: Canvas, cx: Float, cy: Float, s: Float, p: Paint) {
        c.drawCircle(cx, cy, s * 0.38f, p)
        c.drawLine(cx, cy, cx, cy - s * 0.22f, p)
        c.drawLine(cx, cy, cx + s * 0.16f, cy + s * 0.06f, p)
    }

    private fun iconTag(c: Canvas, cx: Float, cy: Float, s: Float, p: Paint) {
        val path = Path().apply {
            moveTo(cx - s * 0.08f, cy - s * 0.34f)
            lineTo(cx + s * 0.38f, cy - s * 0.34f)
            lineTo(cx + s * 0.38f, cy + s * 0.34f)
            lineTo(cx - s * 0.08f, cy + s * 0.34f)
            lineTo(cx - s * 0.4f, cy)
            close()
        }
        c.drawPath(path, p)
        c.drawCircle(cx - s * 0.1f, cy, s * 0.07f, p)
    }

    // ---------- Decorative lotus + leaf sprigs ----------
    private fun petal(c: Canvas, cx: Float, baseY: Float, h: Float, w: Float, angle: Float, p: Paint) {
        val saved = c.save()
        c.rotate(angle, cx, baseY)
        val path = Path().apply {
            moveTo(cx, baseY)
            quadTo(cx - w, baseY - h * 0.55f, cx, baseY - h)
            quadTo(cx + w, baseY - h * 0.55f, cx, baseY)
            close()
        }
        c.drawPath(path, p)
        c.restoreToCount(saved)
    }

    private fun drawLotus(c: Canvas, cx: Float, baseY: Float, s: Float, p: Paint) {
        petal(c, cx, baseY, s * 1.1f, s * 0.5f, 0f, p)
        petal(c, cx, baseY, s, s * 0.45f, -28f, p)
        petal(c, cx, baseY, s, s * 0.45f, 28f, p)
        petal(c, cx, baseY, s * 0.78f, s * 0.4f, -54f, p)
        petal(c, cx, baseY, s * 0.78f, s * 0.4f, 54f, p)
    }

    private fun drawSprig(c: Canvas, x: Float, y: Float, dir: Float, p: Paint) {
        c.drawLine(x, y + 20f, x + dir * 66f, y - 26f, p)
        petal(c, x + dir * 14f, y + 8f, 30f, 11f, dir * 55f, p)
        petal(c, x + dir * 38f, y - 6f, 30f, 11f, dir * 55f, p)
        petal(c, x + dir * 60f, y - 22f, 26f, 10f, dir * 55f, p)
    }
}
