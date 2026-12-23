package com.meyarpro.app

import com.meyarpro.app.data.AccountEntity
import com.meyarpro.app.data.CashBoxEntity
import com.meyarpro.app.data.InvoiceEntity
import com.meyarpro.app.data.InvoiceLineEntity
import com.meyarpro.app.data.ItemEntity
import com.meyarpro.app.data.LedgerEntryEntity
import com.meyarpro.app.data.StockMovementEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class ReportCalculationsTest {

    @Test
    fun computeProfitSummariesSubtractsReturnsAndExpenses() {
        val now = 1_000_000_000L
        val invoices = listOf(
            InvoiceEntity(id = 1, type = "مبيعات", currency = "YER", subtotal = BigDecimal("1000"), discountAmount = BigDecimal("100"), total = BigDecimal("900"), dateMillis = now),
            InvoiceEntity(id = 2, type = "مرتجع مبيعات", currency = "YER", subtotal = BigDecimal("200"), total = BigDecimal("200"), dateMillis = now)
        )
        val lines = listOf(
            InvoiceLineEntity(invoiceId = 1, itemId = 1, quantity = 5.0, unitPrice = BigDecimal("200"), costPrice = BigDecimal("100")),
            InvoiceLineEntity(invoiceId = 2, itemId = 1, quantity = 1.0, unitPrice = BigDecimal("200"), costPrice = BigDecimal("100"))
        )
        val entries = listOf(
            LedgerEntryEntity(kind = "سند صرف", currency = "YER", amount = BigDecimal("150"), debit = BigDecimal("150"), dateMillis = now)
        )

        val summaries = computeProfitSummaries(invoices, lines, entries, fromMillis = 0L)
        assertEquals(1, summaries.size)
        val s = summaries.first()
        assertEquals(0, BigDecimal("900").compareTo(s.revenue))
        assertEquals(0, BigDecimal("200").compareTo(s.returns))
        assertEquals(0, BigDecimal("400").compareTo(s.cogs))
        assertEquals(0, BigDecimal("300").compareTo(s.grossProfit))
        assertEquals(0, BigDecimal("150").compareTo(s.expenses))
        assertEquals(0, BigDecimal("150").compareTo(s.netProfit))
    }

    @Test
    fun computeBalanceSheetComputesAssetsLiabilitiesAndEquity() {
        val cashBoxes = listOf(CashBoxEntity(id = 1, name = "الرئيسي", currency = "YER", openingBalance = BigDecimal("500")))
        val accounts = listOf(
            AccountEntity(id = 1, name = "عميل", type = "عميل", openingBalance = BigDecimal("300"), syncId = "c1"),
            AccountEntity(id = 2, name = "مورد", type = "مورد", openingBalance = BigDecimal("200"), syncId = "s1")
        )
        val items = listOf(ItemEntity(id = 1, name = "سكر", currency = "YER", purchasePrice = BigDecimal("100")))
        val movements = listOf(
            StockMovementEntity(itemId = 1, warehouseId = 1, quantity = 4.0, unitCost = BigDecimal("100"), kind = "شراء")
        )

        val bs = computeBalanceSheet("YER", "YER", cashBoxes, accounts, emptyList(), items, movements)
        assertEquals(0, BigDecimal("500").compareTo(bs.cashBalance))
        assertEquals(0, BigDecimal("400").compareTo(bs.inventoryValue))
        assertEquals(0, BigDecimal("300").compareTo(bs.receivables))
        assertEquals(0, BigDecimal("200").compareTo(bs.payables))
        assertEquals(0, BigDecimal("1200").compareTo(bs.totalAssets))
        assertEquals(0, BigDecimal("1000").compareTo(bs.equity))
    }

    @Test
    fun computeDebtAgingClassifiesBucketsCorrectly() {
        val dayMs = 86_400_000L
        val now = 200 * dayMs
        val accounts = listOf(
            AccountEntity(id = 1, name = "عميل جديد", type = "عميل", syncId = "a1"),
            AccountEntity(id = 2, name = "عميل متأخر", type = "عميل", syncId = "a2")
        )
        val entries = listOf(
            LedgerEntryEntity(kind = "بيع آجل", accountId = "a1", accountName = "عميل جديد", currency = "YER", amount = BigDecimal("100"), debit = BigDecimal("100"), dateMillis = now - 15 * dayMs),
            LedgerEntryEntity(kind = "بيع آجل", accountId = "a2", accountName = "عميل متأخر", currency = "YER", amount = BigDecimal("500"), debit = BigDecimal("500"), dateMillis = now - 100 * dayMs)
        )

        val rows = computeDebtAging("YER", "YER", accounts, entries, now)
        assertEquals(2, rows.size)
        assertEquals("+90 يوم", rows[0].bucket)
        assertEquals("عميل متأخر", rows[0].name)
        assertEquals("0-30 يوم", rows[1].bucket)
    }

    @Test
    fun csvToolsRoundTripsArabicAndEscapesCommasAndQuotes() {
        val headers = listOf("الاسم", "ملاحظة")
        val rows = listOf(
            listOf("سكر أبيض", "عبوة \"كبيرة\", 10 كجم"),
            listOf("أرز بسمتي", "ممتاز")
        )
        val csv = CsvTools.toCsvWithBom(headers, rows)
        assertTrue(csv.startsWith("\uFEFF"))
        val parsed = CsvTools.parseCsv(csv)
        assertEquals(3, parsed.size)
        assertEquals("سكر أبيض", parsed[1][0])
        assertEquals("عبوة \"كبيرة\", 10 كجم", parsed[1][1])
    }

    @Test
    fun buildWhatsAppReminderIncludesShopCustomerAmountAndDays() {
        val msg = CsvTools.buildWhatsAppReminderText("معيار برو", "أحمد", BigDecimal("1250.5"), "YER", 45)
        assertTrue(msg.contains("معيار برو"))
        assertTrue(msg.contains("أحمد"))
        assertTrue(msg.contains("1,250.5"))
        assertTrue(msg.contains("45"))
    }
}
