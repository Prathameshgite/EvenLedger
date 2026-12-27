package com.evenledger.app.data.export

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.evenledger.app.domain.format.MoneyFormatter
import com.evenledger.app.domain.model.GroupLedgerSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.OutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter

object PdfReportExporter {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 40f
    private const val CONTENT_WIDTH = PAGE_WIDTH - 2 * MARGIN_X
    private val dateFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy")

    suspend fun writeGroupReport(
        summary: GroupLedgerSummary,
        outputStream: OutputStream
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val doc = PdfDocument()
            var pageNumber = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            var canvas = page.canvas
            var y = 44f

            val headerFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(15, 61, 51) }
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 20f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val subHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(183, 243, 216)
                textSize = 10.5f
            }
            val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(15, 61, 51)
                textSize = 13f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(34, 42, 39)
                textSize = 10.5f
            }
            val boldBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(20, 28, 25)
                textSize = 10.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(98, 114, 108)
                textSize = 9.5f
            }
            val positivePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(17, 120, 84)
                textSize = 10.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val negativePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(194, 71, 53)
                textSize = 10.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(218, 228, 223)
                strokeWidth = 1f
            }
            val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(243, 248, 245)
            }

            fun ensureSpace(neededHeight: Float) {
                if (y + neededHeight > PAGE_HEIGHT - 44f) {
                    drawFooter(canvas, pageNumber, mutedPaint)
                    doc.finishPage(page)
                    pageNumber += 1
                    page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                    canvas = page.canvas
                    y = 44f
                }
            }

            // Editorial Hero Header
            val headerRect = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 72f)
            canvas.drawRoundRect(headerRect, 12f, 12f, headerFill)
            canvas.drawText(summary.group.name, MARGIN_X + 18f, y + 32f, titlePaint)
            canvas.drawText(
                "EvenLedger Settlement Report  •  Base Currency: ${summary.group.baseCurrencyCode}  •  Generated ${LocalDate.now().format(dateFormatter)}",
                MARGIN_X + 18f,
                y + 54f,
                subHeaderPaint
            )
            y += 92f

            // Summary KPI Strip
            val baseCode = summary.group.baseCurrencyCode
            val kpiRect = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 48f)
            canvas.drawRoundRect(kpiRect, 10f, 10f, cardPaint)
            canvas.drawText("Total Group Spend", MARGIN_X + 16f, y + 19f, mutedPaint)
            canvas.drawText(
                MoneyFormatter.formatMinor(summary.totalGroupSpendBaseMinor, baseCode),
                MARGIN_X + 16f,
                y + 37f,
                boldBodyPaint
            )
            canvas.drawText("Expenses", MARGIN_X + 220f, y + 19f, mutedPaint)
            canvas.drawText("${summary.expenses.size}", MARGIN_X + 220f, y + 37f, boldBodyPaint)
            canvas.drawText("Settlements Logged", MARGIN_X + 340f, y + 19f, mutedPaint)
            canvas.drawText("${summary.settlements.size}", MARGIN_X + 340f, y + 37f, boldBodyPaint)
            y += 70f

            // Balances Section
            ensureSpace(40f + summary.balances.size * 22f)
            canvas.drawText("Member Balances", MARGIN_X, y, sectionPaint)
            y += 14f
            canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, dividerPaint)
            y += 18f

            summary.balances.forEach { bal ->
                ensureSpace(24f)
                canvas.drawText(bal.member.name, MARGIN_X, y, boldBodyPaint)
                canvas.drawText(
                    "Paid ${MoneyFormatter.formatMinor(bal.totalPaidBaseMinor, baseCode)}  •  Share ${MoneyFormatter.formatMinor(bal.totalOwedBaseMinor, baseCode)}",
                    MARGIN_X + 145f,
                    y,
                    mutedPaint
                )
                val netStr = MoneyFormatter.formatMinor(bal.netBalanceBaseMinor, baseCode, showPlusSign = true)
                val p = when {
                    bal.netBalanceBaseMinor > 0L -> positivePaint
                    bal.netBalanceBaseMinor < 0L -> negativePaint
                    else -> bodyPaint
                }
                val textWidth = p.measureText(netStr)
                canvas.drawText(netStr, PAGE_WIDTH - MARGIN_X - textWidth, y, p)
                y += 22f
            }
            y += 14f

            // Suggested Transfers Section
            val transfers = if (summary.group.simplifyDebts) summary.simplifiedTransfers else summary.directTransfers
            ensureSpace(50f)
            canvas.drawText(
                if (summary.group.simplifyDebts) "Suggested Simplified Transfers" else "Direct Pairwise Transfers",
                MARGIN_X,
                y,
                sectionPaint
            )
            y += 14f
            canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, dividerPaint)
            y += 18f

            if (transfers.isEmpty()) {
                canvas.drawText("All balances are settled. No transfers required.", MARGIN_X, y, bodyPaint)
                y += 24f
            } else {
                transfers.forEach { t ->
                    ensureSpace(22f)
                    canvas.drawText("${t.fromMember.name}  →  ${t.toMember.name}", MARGIN_X, y, bodyPaint)
                    val amt = MoneyFormatter.formatMinor(t.amountBaseMinor, baseCode)
                    canvas.drawText(amt, PAGE_WIDTH - MARGIN_X - boldBodyPaint.measureText(amt), y, boldBodyPaint)
                    y += 20f
                }
            }
            y += 18f

            // Expenses Section
            val memberById = summary.members.associateBy { it.id }
            ensureSpace(50f)
            canvas.drawText("Expense Ledger (${summary.expenses.size})", MARGIN_X, y, sectionPaint)
            y += 14f
            canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, dividerPaint)
            y += 18f

            summary.expenses.forEach { exp ->
                ensureSpace(36f)
                val dateStr = LocalDate.ofEpochDay(exp.expenseDateEpochDay).format(dateFormatter)
                val paidNames = exp.payers.joinToString(", ") { memberById[it.memberId]?.name ?: "?" }
                canvas.drawText(exp.title.take(44), MARGIN_X, y, boldBodyPaint)
                val amtStr = MoneyFormatter.formatMinor(exp.baseAmountMinor, baseCode)
                canvas.drawText(amtStr, PAGE_WIDTH - MARGIN_X - boldBodyPaint.measureText(amtStr), y, boldBodyPaint)
                y += 14f
                val sub = "$dateStr  •  ${exp.category.label}  •  Paid by $paidNames (${exp.splitMode.name.lowercase()})"
                canvas.drawText(sub.take(78), MARGIN_X, y, mutedPaint)
                y += 18f
            }

            drawFooter(canvas, pageNumber, mutedPaint)
            doc.finishPage(page)

            outputStream.use { out ->
                doc.writeTo(out)
            }
            doc.close()
        }
    }

    private fun drawFooter(canvas: Canvas, pageNumber: Int, paint: Paint) {
        canvas.drawText("EvenLedger Offline Report  •  Page $pageNumber", MARGIN_X, PAGE_HEIGHT - 22f, paint)
    }
}
