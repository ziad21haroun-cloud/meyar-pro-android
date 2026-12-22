package com.meyarpro.app

import com.meyarpro.app.data.AccountEntity
import com.meyarpro.app.data.InvoiceEntity
import com.meyarpro.app.data.ItemEntity
import com.meyarpro.app.data.LedgerEntryEntity
import com.meyarpro.app.data.Money
import com.meyarpro.app.data.StockMovementEntity
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

private val LatinArabicLocale: Locale = Locale.forLanguageTag("ar-YE-u-nu-latn")

internal fun normalizeNumericInput(value: String): String = buildString(value.length) {
    value.forEach { character ->
        when (character) {
            '\u066B' -> append('.')
            '\u066C' -> Unit
            else -> {
                val digit = character.digitToIntOrNull()
                if (digit != null) append(('0'.code + digit).toChar()) else append(character)
            }
        }
    }
}

internal fun parseLocalizedDecimal(value: String): BigDecimal? {
    val normalized = normalizeNumericInput(value).trim()
    if (normalized.isEmpty()) return null
    val cleaned = if (normalized.count { it == ',' } > 0 && !normalized.contains('.')) {
        val parts = normalized.split(',')
        if (parts.size == 2 && parts[1].length in 1..2 && parts[0].matches(Regex("-?\\d+"))) {
            normalized.replace(',', '.')
        } else {
            normalized.replace(",", "")
        }
    } else {
        normalized.replace(",", "")
    }
    return try {
        BigDecimal(cleaned)
    } catch (_: NumberFormatException) {
        null
    }
}

internal fun evaluateSimpleExpression(expression: String): String? {
    val value = normalizeNumericInput(expression).trim().replace(',', '.')
    parseLocalizedDecimal(value)?.let { return it.stripTrailingZeros().toPlainString() }
    val match = Regex("""^(-?\d+(?:\.\d+)?)\s*([+\-*/])\s*(-?\d+(?:\.\d+)?)$""")
        .matchEntire(value) ?: return null
    val first = parseLocalizedDecimal(match.groupValues[1]) ?: return null
    val second = parseLocalizedDecimal(match.groupValues[3]) ?: return null
    val result = when (match.groupValues[2]) {
        "+" -> first.add(second)
        "-" -> first.subtract(second)
        "*" -> first.multiply(second)
        "/" -> if (second.compareTo(BigDecimal.ZERO) != 0) {
            first.divide(second, MathContext.DECIMAL128)
        } else {
            return null
        }
        else -> return null
    }
    return result.stripTrailingZeros().toPlainString()
}

internal fun formatDecimalEn(value: BigDecimal, maxFractionDigits: Int = 6): String {
    val scale = value.scale().coerceIn(0, maxFractionDigits)
    val symbols = DecimalFormatSymbols(Locale.US).apply {
        groupingSeparator = ','
        decimalSeparator = '.'
    }
    val formatter = DecimalFormat("#,##0", symbols).apply {
        isGroupingUsed = true
        minimumFractionDigits = scale
        maximumFractionDigits = maxFractionDigits
        roundingMode = RoundingMode.HALF_UP
    }
    return formatter.format(value)
}

internal fun formatQuantityEn(value: Double): String {
    val decimal = BigDecimal.valueOf(value).stripTrailingZeros()
    val safe = if (decimal.scale() < 0) decimal.setScale(0) else decimal
    return formatDecimalEn(safe, maxFractionDigits = 4)
}

internal fun actualStockByItem(movements: Iterable<StockMovementEntity>): Map<Long, Double> =
    movements.filter { !it.deleted }
        .groupBy { it.itemId }
        .mapValues { (_, rows) -> rows.sumOf { it.quantity } }

internal fun computeLowStockItems(
    items: Iterable<ItemEntity>,
    movements: Iterable<StockMovementEntity>
): List<ItemEntity> {
    val stock = actualStockByItem(movements)
    return items.filter { item ->
        !item.deleted && item.minStock > 0.0 && (stock[item.id] ?: 0.0) <= item.minStock
    }
}

internal fun entryMatchesAccount(
    entry: LedgerEntryEntity,
    account: AccountEntity,
    uniqueAccountNames: Set<String>
): Boolean = entry.accountId == account.syncId ||
    (entry.accountId == null && entry.accountName == account.name && account.name in uniqueAccountNames)

internal fun computeAccountBalance(
    account: AccountEntity,
    allAccounts: List<AccountEntity>,
    entries: List<LedgerEntryEntity>,
    currency: String,
    baseCurrency: String
): BigDecimal {
    val uniqueNames = allAccounts.groupingBy { it.name }.eachCount()
        .filterValues { it == 1 }.keys
    val accountEntries = entries.filter {
        !it.deleted && it.currency == currency && entryMatchesAccount(it, account, uniqueNames)
    }
    val opening = if (currency == baseCurrency) account.openingBalance else BigDecimal.ZERO
    return opening.add(Money.netExact(accountEntries.map { it.debit }, accountEntries.map { it.credit }))
}

internal data class DashboardMetrics(
    val currency: String,
    val salesThisMonth: BigDecimal,
    val salesPreviousMonth: BigDecimal,
    val salesGrowthPercent: BigDecimal,
    val totalDebit: BigDecimal,
    val totalCredit: BigDecimal,
    val receivables: BigDecimal,
    val payables: BigDecimal,
    val expenses: BigDecimal,
    val lowStockCount: Int
)

internal fun computeCurrencyDashboardMetrics(
    currency: String,
    baseCurrency: String,
    monthStartMillis: Long,
    previousMonthStartMillis: Long,
    invoices: List<InvoiceEntity>,
    accounts: List<AccountEntity>,
    entries: List<LedgerEntryEntity>,
    items: List<ItemEntity>,
    stockMovements: List<StockMovementEntity>
): DashboardMetrics {
    val activeInvoices = invoices.filter { !it.deleted && it.type == "مبيعات" && it.currency == currency }
    val salesThisMonth = Money.sumExact(
        activeInvoices.filter { it.dateMillis >= monthStartMillis }.map { it.total }
    )
    val salesPreviousMonth = Money.sumExact(
        activeInvoices.filter {
            it.dateMillis >= previousMonthStartMillis && it.dateMillis < monthStartMillis
        }.map { it.total }
    )
    val salesGrowth = if (salesPreviousMonth.compareTo(BigDecimal.ZERO) > 0) {
        salesThisMonth.subtract(salesPreviousMonth)
            .divide(salesPreviousMonth, MathContext.DECIMAL128)
            .multiply(BigDecimal("100"))
            .setScale(2, RoundingMode.HALF_UP)
    } else {
        BigDecimal.ZERO
    }

    val activeEntries = entries.filter { !it.deleted && it.currency == currency }
    val totalDebit = Money.sumExact(activeEntries.map { it.debit })
    val totalCredit = Money.sumExact(activeEntries.map { it.credit })

    val activeAccounts = accounts.filter { !it.deleted }
    val uniqueNames = activeAccounts.groupingBy { it.name }.eachCount()
        .filterValues { it == 1 }.keys
    var receivables = BigDecimal.ZERO
    var payables = BigDecimal.ZERO
    for (account in activeAccounts) {
        val accountEntries = activeEntries.filter { entryMatchesAccount(it, account, uniqueNames) }
        val opening = if (currency == baseCurrency) account.openingBalance else BigDecimal.ZERO
        val balance = opening.add(
            Money.netExact(accountEntries.map { it.debit }, accountEntries.map { it.credit })
        )
        when (account.type) {
            "عميل" -> {
                if (balance.signum() > 0) receivables = receivables.add(balance)
                else if (balance.signum() < 0) payables = payables.add(balance.abs())
            }
            "مورد" -> {
                if (balance.signum() < 0) receivables = receivables.add(balance.abs())
                else if (balance.signum() > 0) payables = payables.add(balance)
            }
            "ديون", "الديون" -> {
                if (balance.signum() > 0) receivables = receivables.add(balance)
                else if (balance.signum() < 0) payables = payables.add(balance.abs())
            }
        }
    }

    val expenseRows = activeEntries.filter {
        it.kind.contains("صرف") || it.kind.contains("مصروف")
    }
    // Avoid double-counting two-sided voucher rows (cash box + account leg for the same expense)
    val debitExpenseRows = expenseRows.filter { it.debit.signum() > 0 }
    val uniqueExpenseAmount = if (debitExpenseRows.isNotEmpty()) {
        Money.sumExact(debitExpenseRows.map { it.debit })
    } else {
        Money.sumExact(expenseRows.map { it.amount })
    }

    return DashboardMetrics(
        currency = currency,
        salesThisMonth = salesThisMonth,
        salesPreviousMonth = salesPreviousMonth,
        salesGrowthPercent = salesGrowth,
        totalDebit = totalDebit,
        totalCredit = totalCredit,
        receivables = receivables,
        payables = payables,
        expenses = uniqueExpenseAmount,
        lowStockCount = computeLowStockItems(items, stockMovements).size
    )
}
