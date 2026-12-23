package com.meyarpro.app

import com.meyarpro.app.data.AccountEntity
import com.meyarpro.app.data.InvoiceEntity
import com.meyarpro.app.data.ItemEntity
import com.meyarpro.app.data.LedgerEntryEntity
import com.meyarpro.app.data.StockMovementEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class AccountingCalculationsTest {

    @Test
    fun parseLocalizedDecimalSupportsArabicDigitsAndSeparators() {
        assertEquals(0, BigDecimal("1250.5").compareTo(parseLocalizedDecimal("١٢٥٠٫٥")))
        assertEquals(0, BigDecimal("10000.75").compareTo(parseLocalizedDecimal("10,000.75")))
        assertEquals(0, BigDecimal("250.25").compareTo(parseLocalizedDecimal("250,25")))
        assertEquals(0, BigDecimal("-45.125").compareTo(parseLocalizedDecimal("-٤٥.١٢٥")))
        assertNull(parseLocalizedDecimal("   "))
        assertNull(parseLocalizedDecimal("abc"))
    }

    @Test
    fun formatDecimalEnPreservesFractionalPrecisionAndGrouping() {
        assertEquals("1,250", formatDecimalEn(BigDecimal("1250")))
        assertEquals("1,250.50", formatDecimalEn(BigDecimal("1250.50")))
        assertEquals("12.3456", formatDecimalEn(BigDecimal("12.3456")))
        assertEquals("0.005", formatDecimalEn(BigDecimal("0.005")))
    }

    @Test
    fun evaluateSimpleExpressionHandlesArithmeticWithArabicDigits() {
        assertEquals("150", evaluateSimpleExpression("١٠٠+٥٠"))
        assertEquals("25", evaluateSimpleExpression("100 / 4"))
        assertNull(evaluateSimpleExpression("10 / 0"))
    }

    @Test
    fun computeAccountBalanceSeparatesCurrenciesAndAppliesOpeningOnlyToBase() {
        val customer = AccountEntity(
            id = 1,
            name = "أحمد",
            type = "عميل",
            openingBalance = BigDecimal("500"),
            syncId = "acc-1"
        )
        val entries = listOf(
            LedgerEntryEntity(
                kind = "بيع آجل",
                accountId = "acc-1",
                accountName = "أحمد",
                amount = BigDecimal("200"),
                debit = BigDecimal("200"),
                currency = "YER"
            ),
            LedgerEntryEntity(
                kind = "قبض",
                accountId = "acc-1",
                accountName = "أحمد",
                amount = BigDecimal("100"),
                credit = BigDecimal("100"),
                currency = "YER"
            ),
            LedgerEntryEntity(
                kind = "بيع آجل",
                accountId = "acc-1",
                accountName = "أحمد",
                amount = BigDecimal("50"),
                debit = BigDecimal("50"),
                currency = "SAR"
            )
        )

        val yerBalance = computeAccountBalance(customer, listOf(customer), entries, "YER", "YER")
        val sarBalance = computeAccountBalance(customer, listOf(customer), entries, "SAR", "YER")

        assertEquals(0, BigDecimal("600").compareTo(yerBalance))
        assertEquals(0, BigDecimal("50").compareTo(sarBalance))
    }

    @Test
    fun computeCurrencyDashboardMetricsCalculatesGrowthDebtsAndLowStock() {
        val now = 1_000_000_000L
        val prevStart = now - 60_000_000L
        val monthStart = now - 30_000_000L

        val invoices = listOf(
            InvoiceEntity(
                type = "مبيعات",
                currency = "YER",
                subtotal = BigDecimal("1000"),
                total = BigDecimal("1000"),
                dateMillis = prevStart + 1000L
            ),
            InvoiceEntity(
                type = "مبيعات",
                currency = "YER",
                subtotal = BigDecimal("1500"),
                total = BigDecimal("1500"),
                dateMillis = monthStart + 1000L
            ),
            InvoiceEntity(
                type = "مبيعات",
                currency = "USD",
                subtotal = BigDecimal("900"),
                total = BigDecimal("900"),
                dateMillis = monthStart + 1000L
            )
        )
        val customer = AccountEntity(
            id = 1,
            name = "خالد",
            type = "عميل",
            openingBalance = BigDecimal("300"),
            syncId = "c-1"
        )
        val supplier = AccountEntity(
            id = 2,
            name = "المورد الأول",
            type = "مورد",
            openingBalance = BigDecimal("120"),
            syncId = "s-1"
        )
        val items = listOf(
            ItemEntity(id = 1, name = "سكر", minStock = 10.0),
            ItemEntity(id = 2, name = "رز", minStock = 5.0)
        )
        val movements = listOf(
            StockMovementEntity(itemId = 1, warehouseId = 1, quantity = 12.0, unitCost = BigDecimal("100"), kind = "شراء"),
            StockMovementEntity(itemId = 1, warehouseId = 1, quantity = -5.0, unitCost = BigDecimal("100"), kind = "بيع"),
            StockMovementEntity(itemId = 2, warehouseId = 1, quantity = 8.0, unitCost = BigDecimal("200"), kind = "شراء")
        )

        val metrics = computeCurrencyDashboardMetrics(
            currency = "YER",
            baseCurrency = "YER",
            monthStartMillis = monthStart,
            previousMonthStartMillis = prevStart,
            invoices = invoices,
            accounts = listOf(customer, supplier),
            entries = emptyList(),
            items = items,
            stockMovements = movements
        )

        assertEquals(0, BigDecimal("1500").compareTo(metrics.salesThisMonth))
        assertEquals(0, BigDecimal("1000").compareTo(metrics.salesPreviousMonth))
        assertEquals(0, BigDecimal("50.00").compareTo(metrics.salesGrowthPercent))
        assertEquals(0, BigDecimal("300").compareTo(metrics.receivables))
        assertEquals(0, BigDecimal("120").compareTo(metrics.payables))
        assertEquals(1, metrics.lowStockCount)
    }
}
