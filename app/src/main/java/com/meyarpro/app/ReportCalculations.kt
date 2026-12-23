package com.meyarpro.app

import com.meyarpro.app.data.AccountEntity
import com.meyarpro.app.data.CashBoxEntity
import com.meyarpro.app.data.InvoiceEntity
import com.meyarpro.app.data.InvoiceLineEntity
import com.meyarpro.app.data.ItemEntity
import com.meyarpro.app.data.LedgerEntryEntity
import com.meyarpro.app.data.Money
import com.meyarpro.app.data.StockMovementEntity
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

internal enum class DateRangeFilter(val label: String) {
    TODAY("اليوم"),
    WEEK("الأسبوع"),
    MONTH("الشهر"),
    YEAR("السنة"),
    ALL("الكل");

    fun startMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        if (this == ALL) return 0L
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        when (this) {
            TODAY -> Unit
            WEEK -> cal.add(Calendar.DAY_OF_YEAR, -6)
            MONTH -> cal.set(Calendar.DAY_OF_MONTH, 1)
            YEAR -> {
                cal.set(Calendar.MONTH, Calendar.JANUARY)
                cal.set(Calendar.DAY_OF_MONTH, 1)
            }
            ALL -> Unit
        }
        return cal.timeInMillis
    }
}

internal data class ProfitSummary(
    val currency: String,
    val revenue: BigDecimal,
    val returns: BigDecimal,
    val cogs: BigDecimal,
    val grossProfit: BigDecimal,
    val expenses: BigDecimal,
    val netProfit: BigDecimal,
    val invoiceCount: Int,
    val hasMissingCost: Boolean
)

internal fun computeProfitSummaries(
    invoices: List<InvoiceEntity>,
    invoiceLines: List<InvoiceLineEntity>,
    entries: List<LedgerEntryEntity>,
    fromMillis: Long,
    toMillis: Long = Long.MAX_VALUE
): List<ProfitSummary> {
    val linesByInvoice = invoiceLines.filter { !it.deleted }.groupBy { it.invoiceId }
    val filteredInvoices = invoices.filter { !it.deleted && it.dateMillis in fromMillis..toMillis }
    val sales = filteredInvoices.filter { it.type == "مبيعات" || (it.type.contains("مبيعات") && !it.type.contains("مرتجع")) }
    val salesReturns = filteredInvoices.filter { it.type.contains("مرتجع") && it.type.contains("مبيعات") }
    val expenseEntries = entries.filter {
        !it.deleted && it.dateMillis in fromMillis..toMillis &&
            (it.kind.contains("صرف") || it.kind.contains("مصروف"))
    }
    val currencies = (sales.map { it.currency } + salesReturns.map { it.currency } + expenseEntries.map { it.currency })
        .distinct()
        .sorted()

    return currencies.map { currency ->
        val cSales = sales.filter { it.currency == currency }
        val cReturns = salesReturns.filter { it.currency == currency }
        val revenue = Money.sumExact(cSales.map { it.subtotal.subtract(it.discountAmount) })
        val returnAmount = Money.sumExact(cReturns.map { it.subtotal.subtract(it.discountAmount) })
        val salesCost = Money.sumExact(cSales.flatMap { inv ->
            linesByInvoice[inv.id].orEmpty().map { it.costPrice.multiply(BigDecimal.valueOf(it.quantity)) }
        })
        val returnCost = Money.sumExact(cReturns.flatMap { inv ->
            linesByInvoice[inv.id].orEmpty().map { it.costPrice.multiply(BigDecimal.valueOf(it.quantity)) }
        })
        val cogs = salesCost.subtract(returnCost).coerceAtLeast(BigDecimal.ZERO)
        val grossProfit = revenue.subtract(returnAmount).subtract(cogs)
        val cExpenses = expenseEntries.filter { it.currency == currency }
        val debitExpenses = cExpenses.filter { it.debit.signum() > 0 }
        val expenses = if (debitExpenses.isNotEmpty()) {
            Money.sumExact(debitExpenses.map { it.debit })
        } else {
            Money.sumExact(cExpenses.map { it.amount })
        }
        val missingCost = cSales.any { inv ->
            linesByInvoice[inv.id].orEmpty().any { it.costPrice.signum() <= 0 }
        }
        ProfitSummary(
            currency = currency,
            revenue = revenue,
            returns = returnAmount,
            cogs = cogs,
            grossProfit = grossProfit,
            expenses = expenses,
            netProfit = grossProfit.subtract(expenses),
            invoiceCount = cSales.size,
            hasMissingCost = missingCost
        )
    }
}

internal data class BalanceSheetSummary(
    val currency: String,
    val cashBalance: BigDecimal,
    val inventoryValue: BigDecimal,
    val receivables: BigDecimal,
    val payables: BigDecimal
) {
    val totalAssets: BigDecimal get() = cashBalance.add(inventoryValue).add(receivables)
    val equity: BigDecimal get() = totalAssets.subtract(payables)
}

internal fun computeBalanceSheet(
    currency: String,
    baseCurrency: String,
    cashBoxes: List<CashBoxEntity>,
    accounts: List<AccountEntity>,
    entries: List<LedgerEntryEntity>,
    items: List<ItemEntity>,
    stockMovements: List<StockMovementEntity>
): BalanceSheetSummary {
    val activeEntries = entries.filter { !it.deleted && it.currency == currency }
    val cashBalance = Money.sumExact(
        cashBoxes.filter { !it.deleted && it.currency == currency }.map { box ->
            val boxRows = activeEntries.filter { it.cashBoxName == box.name }
            box.openingBalance.add(Money.netExact(boxRows.map { it.debit }, boxRows.map { it.credit }))
        }
    )

    val itemById = items.filter { !it.deleted && it.currency == currency }.associateBy { it.id }
    val inventoryValue = Money.sumExact(
        stockMovements.filter { !it.deleted && it.itemId in itemById.keys }
            .groupBy { it.itemId }
            .map { (itemId, rows) ->
                val qty = rows.sumOf { it.quantity }.coerceAtLeast(0.0)
                val purchases = rows.filter { it.quantity > 0 && it.unitCost.signum() > 0 }
                val avgCost = if (purchases.isNotEmpty()) {
                    val pQty = purchases.sumOf { it.quantity }
                    Money.sumExact(purchases.map { it.unitCost.multiply(BigDecimal.valueOf(it.quantity)) })
                        .divide(BigDecimal.valueOf(pQty), java.math.MathContext.DECIMAL128)
                } else {
                    itemById[itemId]?.purchasePrice ?: BigDecimal.ZERO
                }
                avgCost.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP)
            }
    )

    val activeAccounts = accounts.filter { !it.deleted }
    val uniqueNames = activeAccounts.groupingBy { it.name }.eachCount().filterValues { it == 1 }.keys
    var receivables = BigDecimal.ZERO
    var payables = BigDecimal.ZERO
    for (account in activeAccounts) {
        val accEntries = activeEntries.filter { entryMatchesAccount(it, account, uniqueNames) }
        val opening = if (currency == baseCurrency) account.openingBalance else BigDecimal.ZERO
        val bal = opening.add(Money.netExact(accEntries.map { it.debit }, accEntries.map { it.credit }))
        when (account.type) {
            "عميل", "ديون", "الديون" -> {
                if (bal.signum() > 0) receivables = receivables.add(bal)
                else if (bal.signum() < 0) payables = payables.add(bal.abs())
            }
            "مورد" -> {
                if (bal.signum() < 0) receivables = receivables.add(bal.abs())
                else if (bal.signum() > 0) payables = payables.add(bal)
            }
        }
    }

    return BalanceSheetSummary(
        currency = currency,
        cashBalance = cashBalance,
        inventoryValue = inventoryValue,
        receivables = receivables,
        payables = payables
    )
}

internal data class DebtAgingRow(
    val accountId: String,
    val name: String,
    val type: String,
    val phone: String,
    val totalDebt: BigDecimal,
    val daysOld: Int,
    val bucket: String
)

internal fun agingBucketLabel(days: Int): String = when {
    days <= 30 -> "0-30 يوم"
    days <= 60 -> "31-60 يوم"
    days <= 90 -> "61-90 يوم"
    else -> "+90 يوم"
}

internal fun computeDebtAging(
    currency: String,
    baseCurrency: String,
    accounts: List<AccountEntity>,
    entries: List<LedgerEntryEntity>,
    nowMillis: Long = System.currentTimeMillis()
): List<DebtAgingRow> {
    val activeAccounts = accounts.filter { !it.deleted && it.type in listOf("عميل", "ديون", "الديون", "مورد") }
    val uniqueNames = accounts.filter { !it.deleted }.groupingBy { it.name }.eachCount().filterValues { it == 1 }.keys
    val activeEntries = entries.filter { !it.deleted && it.currency == currency }
    val dayMs = 86_400_000L

    return activeAccounts.mapNotNull { account ->
        val accEntries = activeEntries.filter { entryMatchesAccount(it, account, uniqueNames) }
        val opening = if (currency == baseCurrency) account.openingBalance else BigDecimal.ZERO
        val bal = opening.add(Money.netExact(accEntries.map { it.debit }, accEntries.map { it.credit }))
        val owedByParty = when (account.type) {
            "مورد" -> if (bal.signum() < 0) bal.abs() else BigDecimal.ZERO
            else -> if (bal.signum() > 0) bal else BigDecimal.ZERO
        }
        if (owedByParty.signum() <= 0) return@mapNotNull null

        val oldestDebit = accEntries.filter { it.debit.signum() > 0 }.minOfOrNull { it.dateMillis }
            ?: accEntries.minOfOrNull { it.dateMillis }
            ?: nowMillis
        val days = ((nowMillis - oldestDebit) / dayMs).toInt().coerceAtLeast(0)
        DebtAgingRow(
            accountId = account.syncId,
            name = account.name,
            type = account.type,
            phone = account.phone,
            totalDebt = owedByParty,
            daysOld = days,
            bucket = agingBucketLabel(days)
        )
    }.sortedByDescending { it.daysOld }
}

internal data class MonthlySalesPoint(
    val label: String,
    val sales: BigDecimal,
    val expenses: BigDecimal
)

internal fun computeMonthlySalesSeries(
    currency: String,
    invoices: List<InvoiceEntity>,
    entries: List<LedgerEntryEntity>,
    months: Int = 6,
    nowMillis: Long = System.currentTimeMillis()
): List<MonthlySalesPoint> {
    val labelFmt = SimpleDateFormat("MM/yy", Locale.US)
    val result = mutableListOf<MonthlySalesPoint>()
    val cal = Calendar.getInstance().apply {
        timeInMillis = nowMillis
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        add(Calendar.MONTH, -(months - 1))
    }
    repeat(months) {
        val start = cal.timeInMillis
        val label = labelFmt.format(Date(start))
        cal.add(Calendar.MONTH, 1)
        val end = cal.timeInMillis

        val monthSales = Money.sumExact(
            invoices.filter {
                !it.deleted && it.currency == currency && it.type == "مبيعات" &&
                    it.dateMillis >= start && it.dateMillis < end
            }.map { it.total }
        )
        val expRows = entries.filter {
            !it.deleted && it.currency == currency &&
                (it.kind.contains("صرف") || it.kind.contains("مصروف")) &&
                it.dateMillis >= start && it.dateMillis < end
        }
        val debitExp = expRows.filter { it.debit.signum() > 0 }
        val monthExpenses = if (debitExp.isNotEmpty()) {
            Money.sumExact(debitExp.map { it.debit })
        } else {
            Money.sumExact(expRows.map { it.amount })
        }
        result.add(MonthlySalesPoint(label = label, sales = monthSales, expenses = monthExpenses))
    }
    return result
}

internal object CsvTools {
    private const val UTF8_BOM = "\uFEFF"

    fun escapeField(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        return if (needsQuotes) "\"${value.replace("\"", "\"\"")}\"" else value
    }

    fun toCsvWithBom(headers: List<String>, rows: List<List<String>>): String = buildString {
        append(UTF8_BOM)
        append(headers.joinToString(",") { escapeField(it) })
        append("\r\n")
        rows.forEach { row ->
            append(row.joinToString(",") { escapeField(it) })
            append("\r\n")
        }
    }

    fun parseCsv(content: String): List<List<String>> {
        val cleaned = content.removePrefix(UTF8_BOM)
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < cleaned.length) {
            val ch = cleaned[i]
            when {
                inQuotes && ch == '"' && i + 1 < cleaned.length && cleaned[i + 1] == '"' -> {
                    field.append('"')
                    i++
                }
                ch == '"' -> inQuotes = !inQuotes
                ch == ',' && !inQuotes -> {
                    currentRow.add(field.toString().trim())
                    field.clear()
                }
                (ch == '\n' || ch == '\r') && !inQuotes -> {
                    if (ch == '\r' && i + 1 < cleaned.length && cleaned[i + 1] == '\n') i++
                    currentRow.add(field.toString().trim())
                    field.clear()
                    if (currentRow.any { it.isNotBlank() }) rows.add(currentRow.toList())
                    currentRow.clear()
                }
                else -> field.append(ch)
            }
            i++
        }
        if (field.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(field.toString().trim())
            if (currentRow.any { it.isNotBlank() }) rows.add(currentRow.toList())
        }
        return rows
    }

    fun buildWhatsAppReminderText(
        shopName: String,
        customerName: String,
        amount: BigDecimal,
        currency: String,
        daysOld: Int? = null
    ): String = buildString {
        append("السلام عليكم ورحمة الله وبركاته\n")
        append("الأخ/ $customerName المحترم،\n")
        append("تذكير ودي من $shopName بوجود رصيد مستحق بقيمة: ")
        append("${formatDecimalEn(amount)} $currency")
        if (daysOld != null && daysOld > 0) {
            append(" (منذ $daysOld يوم)")
        }
        append(".\nشاكرين لكم حسن تعاونكم وتعاملكم معنا.")
    }
}
