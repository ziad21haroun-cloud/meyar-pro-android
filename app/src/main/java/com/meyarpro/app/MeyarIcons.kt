package com.meyarpro.app

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Lightweight, unified vector icon set (Material-Rounded geometry, 24dp viewport)
 * used across the app without pulling in the heavy material-icons-extended artifact.
 */
internal object MeyarIcons {

    private fun strokedIcon(name: String, draw: androidx.compose.ui.graphics.vector.ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(draw).build()

    private fun ImageVector.Builder.stroke(d: String) {
        addPath(
            pathData = androidx.compose.ui.graphics.vector.PathParser().parsePathString(d).toNodes(),
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.9f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        )
    }

    private fun ImageVector.Builder.fill(d: String) {
        addPath(
            pathData = androidx.compose.ui.graphics.vector.PathParser().parsePathString(d).toNodes(),
            fill = SolidColor(Color.Black),
            pathFillType = PathFillType.NonZero
        )
    }

    val Menu: ImageVector by lazy {
        strokedIcon("MeyarMenu") {
            stroke("M4,7h16 M4,12h16 M4,17h16")
        }
    }

    val Add: ImageVector by lazy {
        strokedIcon("MeyarAdd") {
            stroke("M12,5v14 M5,12h14")
        }
    }

    val Close: ImageVector by lazy {
        strokedIcon("MeyarClose") {
            stroke("M6,6l12,12 M18,6L6,18")
        }
    }

    val Check: ImageVector by lazy {
        strokedIcon("MeyarCheck") {
            stroke("M5,13l4.5,4.5L19,7")
        }
    }

    val ArrowBackRtl: ImageVector by lazy {
        strokedIcon("MeyarArrowBackRtl") {
            stroke("M5,12h14 M13,6l6,6 -6,6")
        }
    }

    val ChevronLeft: ImageVector by lazy {
        strokedIcon("MeyarChevronLeft") {
            stroke("M15,6l-6,6 6,6")
        }
    }

    val Search: ImageVector by lazy {
        strokedIcon("MeyarSearch") {
            stroke("M11,18a7,7 0,1 1,0 -14a7,7 0,0 1,0 14z M20,20l-4.2,-4.2")
        }
    }

    val Bell: ImageVector by lazy {
        strokedIcon("MeyarBell") {
            stroke("M6,16v-5a6,6 0,0 1,12 0v5l2,2H4z M10,20a2,2 0,0 0,4 0")
        }
    }

    val CloudSync: ImageVector by lazy {
        strokedIcon("MeyarCloudSync") {
            stroke("M6.5,17h11a3.5,3.5 0,0 0,0.4 -7A5,5 0,0 0,8.2 8.6 3.5,3.5 0,0 0,6.5 17z M12,10.5v4.5 M9.8,12.8L12,15l2.2,-2.2")
        }
    }

    val SwapHoriz: ImageVector by lazy {
        strokedIcon("MeyarSwapHoriz") {
            stroke("M4,8h14 M15,5l3,3 -3,3 M20,16H6 M9,13l-3,3 3,3")
        }
    }

    val Receipt: ImageVector by lazy {
        strokedIcon("MeyarReceipt") {
            stroke("M6,3h12v18l-2.5,-1.6L13,21l-1,-0.8L11,21l-2.5,-1.6L6,21z M9,8h6 M9,12h6 M9,16h3.5")
        }
    }

    val Journal: ImageVector by lazy {
        strokedIcon("MeyarJournal") {
            stroke("M5,4h14a1,1 0,0 1,1 1v14a1,1 0,0 1,-1 1H5a1,1 0,0 1,-1 -1V5a1,1 0,0 1,1 -1z M8,8h8 M8,12h8 M8,16h5")
        }
    }

    val History: ImageVector by lazy {
        strokedIcon("MeyarHistory") {
            stroke("M3,12a9,9 0,1 0,3 -6.7L3,8 M3,4v4h4 M12,7v5l3,2")
        }
    }

    val Wallet: ImageVector by lazy {
        strokedIcon("MeyarWallet") {
            stroke("M4,7a2,2 0,0 1,2 -2h12a2,2 0,0 1,2 2v10a2,2 0,0 1,-2 2H6a2,2 0,0 1,-2 -2z M15,12h5v3h-5a1.5,1.5 0,0 1,0 -3z")
        }
    }

    val Invoice: ImageVector by lazy {
        strokedIcon("MeyarInvoice") {
            stroke("M7,3h10a2,2 0,0 1,2 2v14a2,2 0,0 1,-2 2H7a2,2 0,0 1,-2 -2V5a2,2 0,0 1,2 -2z M9,8h6 M9,12h6 M9,16h4")
        }
    }

    val CurrencyExchange: ImageVector by lazy {
        strokedIcon("MeyarCurrencyExchange") {
            stroke("M12,3a9,9 0,1 0,8.5 6 M21,4v5h-5 M12,7v10 M14.5,9.5c0,-1 -1.1,-1.5 -2.5,-1.5s-2.5,0.6 -2.5,1.6c0,1.2 1.2,1.6 2.5,1.9s2.5,0.8 2.5,2c0,1 -1.1,1.6 -2.5,1.6s-2.5,-0.5 -2.5,-1.5")
        }
    }

    val People: ImageVector by lazy {
        strokedIcon("MeyarPeople") {
            stroke("M9,11a3,3 0,1 0,0 -6a3,3 0,0 0,0 6z M3.5,19a5.5,5.5 0,0 1,11 0 M16,10.5a2.5,2.5 0,1 0,0 -5 M16.5,13.5a4.5,4.5 0,0 1,4 4.5")
        }
    }

    val Store: ImageVector by lazy {
        strokedIcon("MeyarStore") {
            stroke("M4,9l1.5,-5h13L20,9 M4,9a2.5,2.5 0,0 0,5 0a2.5,2.5 0,0 0,5 0a2.5,2.5 0,0 0,5 0 M5,11.5V20h14v-8.5 M10,20v-4.5h4V20")
        }
    }

    val Badge: ImageVector by lazy {
        strokedIcon("MeyarBadge") {
            stroke("M5,6h14a2,2 0,0 1,2 2v10a2,2 0,0 1,-2 2H5a2,2 0,0 1,-2 -2V8a2,2 0,0 1,2 -2z M9,6V4h6v2 M8,12a2,2 0,1 0,4 0a2,2 0,0 0,-4 0 M14.5,11h3 M14.5,14h2")
        }
    }

    val Debt: ImageVector by lazy {
        strokedIcon("MeyarDebt") {
            stroke("M12,3l8,4.5v9L12,21l-8,-4.5v-9z M12,8v4.5l3,1.8")
        }
    }

    val Expense: ImageVector by lazy {
        strokedIcon("MeyarExpense") {
            stroke("M4,16l5,-5 4,4 7,-7 M14,8h6v6")
        }
    }

    val More: ImageVector by lazy {
        strokedIcon("MeyarMore") {
            fill("M6,10.5a1.5,1.5 0,1 0,0 3a1.5,1.5 0,0 0,0 -3z M12,10.5a1.5,1.5 0,1 0,0 3a1.5,1.5 0,0 0,0 -3z M18,10.5a1.5,1.5 0,1 0,0 3a1.5,1.5 0,0 0,0 -3z")
        }
    }

    val Dashboard: ImageVector by lazy {
        strokedIcon("MeyarDashboard") {
            stroke("M4,4h7v7H4z M13,4h7v4h-7z M13,10h7v10h-7z M4,13h7v7H4z")
        }
    }

    val Person: ImageVector by lazy {
        strokedIcon("MeyarPerson") {
            stroke("M12,11a4,4 0,1 0,0 -8a4,4 0,0 0,0 8z M4,20a8,8 0,0 1,16 0")
        }
    }

    val Print: ImageVector by lazy {
        strokedIcon("MeyarPrint") {
            stroke("M7,8V4h10v4 M6,17H4V10a2,2 0,0 1,2 -2h12a2,2 0,0 1,2 2v7h-2 M7,14h10v6H7z")
        }
    }

    val Business: ImageVector by lazy {
        strokedIcon("MeyarBusiness") {
            stroke("M4,21V5a2,2 0,0 1,2 -2h8a2,2 0,0 1,2 2v16 M16,9h2a2,2 0,0 1,2 2v10 M2,21h20 M8,7h4 M8,11h4 M8,15h4")
        }
    }

    val Settings: ImageVector by lazy {
        strokedIcon("MeyarSettings") {
            stroke("M12,15a3,3 0,1 0,0 -6a3,3 0,0 0,0 6z M19.4,15a1.7,1.7 0,0 0,0.3 1.8l0.1,0.1a2,2 0,1 1,-2.8 2.8l-0.1,-0.1a1.7,1.7 0,0 0,-1.8 -0.3a1.7,1.7 0,0 0,-1 1.5V21a2,2 0,1 1,-4 0v-0.1a1.7,1.7 0,0 0,-1 -1.5a1.7,1.7 0,0 0,-1.8 0.3l-0.1,0.1a2,2 0,1 1,-2.8 -2.8l0.1,-0.1a1.7,1.7 0,0 0,0.3 -1.8a1.7,1.7 0,0 0,-1.5 -1H3a2,2 0,1 1,0 -4h0.1a1.7,1.7 0,0 0,1.5 -1a1.7,1.7 0,0 0,-0.3 -1.8l-0.1,-0.1a2,2 0,1 1,2.8 -2.8l0.1,0.1a1.7,1.7 0,0 0,1.8 0.3h0.1a1.7,1.7 0,0 0,1 -1.5V3a2,2 0,1 1,4 0v0.1a1.7,1.7 0,0 0,1 1.5a1.7,1.7 0,0 0,1.8 -0.3l0.1,-0.1a2,2 0,1 1,2.8 2.8l-0.1,0.1a1.7,1.7 0,0 0,-0.3 1.8v0.1a1.7,1.7 0,0 0,1.5 1H21a2,2 0,1 1,0 4h-0.1a1.7,1.7 0,0 0,-1.5 1z")
        }
    }

    val Cart: ImageVector by lazy {
        strokedIcon("MeyarCart") {
            stroke("M3,4h2l2.2,10.5a2,2 0,0 0,2 1.5h8.2a2,2 0,0 0,2 -1.6L21,7H6 M10,20a1,1 0,1 0,0 -2a1,1 0,0 0,0 2z M17,20a1,1 0,1 0,0 -2a1,1 0,0 0,0 2z")
        }
    }

    val Warehouse: ImageVector by lazy {
        strokedIcon("MeyarWarehouse") {
            stroke("M3,10l9,-6 9,6v10H3z M7,20v-7h10v7 M7,16.5h10")
        }
    }

    val Chart: ImageVector by lazy {
        strokedIcon("MeyarChart") {
            stroke("M4,20h16 M6,16v-5 M12,16V6 M18,16v-8")
        }
    }

    val Inventory: ImageVector by lazy {
        strokedIcon("MeyarInventory") {
            stroke("M12,3l8,4.5v9L12,21l-8,-4.5v-9z M4,7.5l8,4.5 8,-4.5 M12,12v9")
        }
    }

    val Backup: ImageVector by lazy {
        strokedIcon("MeyarBackup") {
            stroke("M6.5,17h11a3.5,3.5 0,0 0,0.4 -7A5,5 0,0 0,8.2 8.6 3.5,3.5 0,0 0,6.5 17z M12,15v-5 M9.8,12.2L12,10l2.2,2.2")
        }
    }

    val Share: ImageVector by lazy {
        strokedIcon("MeyarShare") {
            stroke("M18,7a2.5,2.5 0,1 0,0 -5a2.5,2.5 0,0 0,0 5z M6,14.5a2.5,2.5 0,1 0,0 -5a2.5,2.5 0,0 0,0 5z M18,22a2.5,2.5 0,1 0,0 -5a2.5,2.5 0,0 0,0 5z M8.2,10.8l7.6,-4.4 M8.2,13.2l7.6,4.4")
        }
    }

    val Star: ImageVector by lazy {
        strokedIcon("MeyarStar") {
            stroke("M12,3l2.7,5.5 6.1,0.9 -4.4,4.3 1,6 -5.4,-2.8 -5.4,2.8 1,-6 -4.4,-4.3 6.1,-0.9z")
        }
    }

    val Shield: ImageVector by lazy {
        strokedIcon("MeyarShield") {
            stroke("M12,3l7,3v5c0,4.7 -3,8.5 -7,10 -4,-1.5 -7,-5.3 -7,-10V6z M9,12l2,2 4,-4")
        }
    }

    val Info: ImageVector by lazy {
        strokedIcon("MeyarInfo") {
            stroke("M12,21a9,9 0,1 0,0 -18a9,9 0,0 0,0 18z M12,11v5 M12,8h0.01")
        }
    }

    val Chat: ImageVector by lazy {
        strokedIcon("MeyarChat") {
            stroke("M4,5h16a1,1 0,0 1,1 1v10a1,1 0,0 1,-1 1H9l-5,4V6a1,1 0,0 1,1 -1z M8,10h8 M8,13h5")
        }
    }

    val Computer: ImageVector by lazy {
        strokedIcon("MeyarComputer") {
            stroke("M4,5h16a1,1 0,0 1,1 1v10a1,1 0,0 1,-1 1H4a1,1 0,0 1,-1 -1V6a1,1 0,0 1,1 -1z M8,21h8 M12,17v4")
        }
    }

    val Warning: ImageVector by lazy {
        strokedIcon("MeyarWarning") {
            stroke("M12,3L2.8,19.5a1,1 0,0 0,0.9 1.5h16.6a1,1 0,0 0,0.9 -1.5z M12,9v4.5 M12,17h0.01")
        }
    }

    val Barcode: ImageVector by lazy {
        strokedIcon("MeyarBarcode") {
            stroke("M4,7V5h2 M20,7V5h-2 M4,17v2h2 M20,17v2h-2 M7,8v8 M10,8v8 M13,8v8 M17,8v8")
        }
    }

    val Bluetooth: ImageVector by lazy {
        strokedIcon("MeyarBluetooth") {
            stroke("M6.5,7.5l11,9 -5.5,4.5V3l5.5,4.5 -11,9")
        }
    }

    val Delete: ImageVector by lazy {
        strokedIcon("MeyarDelete") {
            stroke("M4,7h16 M9,7V4h6v3 M6,7l1,13h10l1,-13 M10,11v5 M14,11v5")
        }
    }

    val Edit: ImageVector by lazy {
        strokedIcon("MeyarEdit") {
            stroke("M4,20h4L18.5,9.5a2.1,2.1 0,0 0,-3 -3L5,17z M13.5,8.5l3,3")
        }
    }

    val Phone: ImageVector by lazy {
        strokedIcon("MeyarPhone") {
            stroke("M7,3h10a2,2 0,0 1,2 2v14a2,2 0,0 1,-2 2H7a2,2 0,0 1,-2 -2V5a2,2 0,0 1,2 -2z M11,18h2")
        }
    }

    val Lock: ImageVector by lazy {
        strokedIcon("MeyarLock") {
            stroke("M6,11h12a2,2 0,0 1,2 2v7a2,2 0,0 1,-2 2H6a2,2 0,0 1,-2 -2v-7a2,2 0,0 1,2 -2z M8,11V7a4,4 0,0 1,8 0v4")
        }
    }

    val Repair: ImageVector by lazy {
        strokedIcon("MeyarRepair") {
            stroke("M14.7,6.3a4.5,4.5 0,0 0,-5.9 5.9L4,17l3,3 4.8,-4.8a4.5,4.5 0,0 0,5.9 -5.9l-2.6,2.6 -2.5,-0.5 -0.5,-2.5z")
        }
    }

    val Calendar: ImageVector by lazy {
        strokedIcon("MeyarCalendar") {
            stroke("M4,6h16a1,1 0,0 1,1 1v13a1,1 0,0 1,-1 1H4a1,1 0,0 1,-1 -1V7a1,1 0,0 1,1 -1z M8,3v4 M16,3v4 M3,10h18")
        }
    }

    val Download: ImageVector by lazy {
        strokedIcon("MeyarDownload") {
            stroke("M12,4v11 M7.5,10.5L12,15l4.5,-4.5 M5,19h14")
        }
    }

    val Upload: ImageVector by lazy {
        strokedIcon("MeyarUpload") {
            stroke("M12,15V4 M7.5,8.5L12,4l4.5,4.5 M5,19h14")
        }
    }

    fun forQuickAction(title: String): ImageVector = when (title) {
        "سند جديد" -> Receipt
        "حوالة جديدة" -> SwapHoriz
        "كشف حساب" -> Journal
        "قيود يومية" -> Journal
        "الحركة اليومية" -> History
        "صناديق النقدية" -> Wallet
        "فاتورة جديدة" -> Invoice
        "صرف عملات" -> CurrencyExchange
        "البحث السريع" -> Search
        else -> Add
    }

    fun forAccountCard(title: String): ImageVector = when (title) {
        "العملاء" -> People
        "الموردون" -> Store
        "الموظفون" -> Badge
        "الديون" -> Debt
        "الصرفيات" -> Expense
        else -> More
    }

    fun forDrawerItem(label: String): ImageVector = when (label) {
        "لوحة المعلومات" -> Dashboard
        "البيانات الشخصية" -> Person
        "تصميم المستندات والمعاينة" -> Print
        "الفروع والموظفون" -> Business
        "الإعدادات" -> Settings
        "الكاشير" -> Cart
        "المخازن" -> Warehouse
        "تقارير الربح" -> Chart
        "الأصناف" -> Inventory
        "دليل الحسابات" -> Journal
        "العملات" -> CurrencyExchange
        "حفظ نسخة على الهاتف", "حفظ نسخة على تلجرام", "مشاركة نسخة", "جوجل درايف" -> Backup
        "الحساب السحابي" -> CloudSync
        "خادم الويب المحلي (الكمبيوتر)" -> Computer
        "تفعيل التطبيق" -> Shield
        "مقترحات", "تواصل معنا" -> Chat
        "شروط الخدمة", "سياسة الخصوصية" -> Info
        "تحديث التطبيق" -> Download
        "مشاركة التطبيق" -> Share
        "قيّم التطبيق" -> Star
        "سجل التعديلات" -> History
        "المصروفات والرواتب" -> Calendar
        "الإشعارات" -> Bell
        "الميزانية العمومية" -> Chart
        "أعمار الديون" -> Debt
        "تصدير واستيراد Excel" -> Download
        "إقفال السنة المالية" -> Lock
        "محلات الهواتف والصيانة" -> Phone
        else -> ChevronLeft
    }
}
