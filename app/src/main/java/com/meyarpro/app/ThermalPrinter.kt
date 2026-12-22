package com.meyarpro.app

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.ContextCompat
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

internal data class ReceiptLinePrint(
    val name: String,
    val qty: String,
    val unit: String,
    val unitPrice: String,
    val total: String
)

internal data class ReceiptData(
    val invoiceRef: String,
    val dateMillis: Long,
    val currency: String,
    val partyName: String,
    val paymentLabel: String,
    val lines: List<ReceiptLinePrint>,
    val subtotal: BigDecimal,
    val discount: BigDecimal,
    val total: BigDecimal,
    val paid: BigDecimal,
    val remaining: BigDecimal,
    val shopName: String,
    val shopPhone: String,
    val shopAddress: String
)

internal enum class PaperWidth(val label: String, val pixels: Int) {
    MM_58("58 مم", 384),
    MM_80("80 مم", 576)
}

internal object ThermalPrinter {
    private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    fun hasBluetoothPermission(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

    @SuppressLint("MissingPermission")
    fun pairedDevices(context: Context): List<BluetoothDevice> {
        if (!hasBluetoothPermission(context)) return emptyList()
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager ?: return emptyList()
        val adapter = manager.adapter ?: return emptyList()
        return runCatching { adapter.bondedDevices?.toList().orEmpty() }.getOrDefault(emptyList())
    }

    /**
     * Pure encoder turning a monochrome grid into ESC/POS `GS v 0` raster bit-image bytes.
     * Kept pure so unit tests can verify protocol framing without Android Bluetooth hardware.
     */
    fun encodeRasterEscPos(width: Int, height: Int, isBlack: (x: Int, y: Int) -> Boolean): ByteArray {
        val widthBytes = (width + 7) / 8
        val out = ByteArrayOutputStream(height * widthBytes + 16)
        // Initialize printer
        out.write(byteArrayOf(0x1B, 0x40))
        // Center alignment
        out.write(byteArrayOf(0x1B, 0x61, 0x01))
        // GS v 0 m xL xH yL yH
        out.write(0x1D)
        out.write(0x76)
        out.write(0x30)
        out.write(0x00)
        out.write(widthBytes and 0xFF)
        out.write((widthBytes shr 8) and 0xFF)
        out.write(height and 0xFF)
        out.write((height shr 8) and 0xFF)
        for (y in 0 until height) {
            for (byteIdx in 0 until widthBytes) {
                var b = 0
                for (bit in 0 until 8) {
                    val x = byteIdx * 8 + bit
                    if (x < width && isBlack(x, y)) {
                        b = b or (1 shl (7 - bit))
                    }
                }
                out.write(b)
            }
        }
        // Feed 4 lines & partial cut
        out.write(byteArrayOf(0x1B, 0x64, 0x04, 0x1D, 0x56, 0x42, 0x00))
        return out.toByteArray()
    }

    fun generateQrBitmap(content: String, sizePx: Int = 200): Bitmap? = runCatching {
        val hints = mapOf(EncodeHintType.MARGIN to 1, EncodeHintType.CHARACTER_SET to "UTF-8")
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        for (y in 0 until sizePx) {
            for (x in 0 until sizePx) {
                bitmap.setPixel(x, y, if (matrix.get(x, y)) Color.BLACK else Color.WHITE)
            }
        }
        bitmap
    }.getOrNull()

    /**
     * Renders the Arabic receipt to a crisp high-contrast Bitmap so thermal printers
     * print properly shaped RTL Arabic text and QR codes without character corruption.
     */
    fun renderReceiptBitmap(receipt: ReceiptData, paperWidth: PaperWidth): Bitmap {
        val width = paperWidth.pixels
        val pad = 16
        val contentWidth = width - pad * 2
        val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(receipt.dateMillis))
        val text = buildString {
            appendLine(receipt.shopName.ifBlank { "معيار برو" })
            if (receipt.shopAddress.isNotBlank()) appendLine(receipt.shopAddress)
            if (receipt.shopPhone.isNotBlank()) appendLine("هاتف: ${receipt.shopPhone}")
            appendLine("────────────────────────")
            appendLine("فاتورة مبيعات #${receipt.invoiceRef.take(8)}")
            appendLine("التاريخ: $dateStr")
            appendLine("العميل: ${receipt.partyName.ifBlank { "عميل نقدي" }}")
            appendLine("الدفع: ${receipt.paymentLabel}")
            appendLine("────────────────────────")
            receipt.lines.forEach { line ->
                appendLine(line.name)
                appendLine("${line.qty} ${line.unit} × ${line.unitPrice} = ${line.total} ${receipt.currency}")
            }
            appendLine("────────────────────────")
            if (receipt.discount > BigDecimal.ZERO) {
                appendLine("الإجمالي قبل الخصم: ${formatDecimalEn(receipt.subtotal)} ${receipt.currency}")
                appendLine("الخصم: ${formatDecimalEn(receipt.discount)} ${receipt.currency}")
            }
            appendLine("الصافي: ${formatDecimalEn(receipt.total)} ${receipt.currency}")
            appendLine("المدفوع: ${formatDecimalEn(receipt.paid)} ${receipt.currency}")
            if (receipt.remaining > BigDecimal.ZERO) {
                appendLine("المتبقي آجل: ${formatDecimalEn(receipt.remaining)} ${receipt.currency}")
            }
            appendLine("────────────────────────")
            append("شكراً لتعاملكم معنا")
        }

        val fontSize = if (paperWidth == PaperWidth.MM_58) 21f else 25f
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = fontSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, contentWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(4f, 1.0f)
            .build()

        val qrSize = if (paperWidth == PaperWidth.MM_58) 150 else 190
        val qrContent = "MeyarPro|${receipt.invoiceRef.take(12)}|${formatDecimalEn(receipt.total)} ${receipt.currency}|$dateStr"
        val qrBitmap = generateQrBitmap(qrContent, qrSize)
        val totalHeight = pad + layout.height + (if (qrBitmap != null) qrSize + 20 else 0) + pad

        val bitmap = Bitmap.createBitmap(width, totalHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        canvas.save()
        canvas.translate(pad.toFloat(), pad.toFloat())
        layout.draw(canvas)
        canvas.restore()
        if (qrBitmap != null) {
            canvas.drawBitmap(
                qrBitmap,
                ((width - qrSize) / 2f),
                (pad + layout.height + 10).toFloat(),
                null
            )
            qrBitmap.recycle()
        }
        return bitmap
    }

    @SuppressLint("MissingPermission")
    suspend fun printReceipt(
        context: Context,
        device: BluetoothDevice,
        receipt: ReceiptData,
        paperWidth: PaperWidth
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            check(hasBluetoothPermission(context)) { "يلزم منح صلاحية البلوتوث أولاً" }
            val bitmap = renderReceiptBitmap(receipt, paperWidth)
            val data = try {
                encodeRasterEscPos(bitmap.width, bitmap.height) { x, y ->
                    val px = bitmap.getPixel(x, y)
                    val lum = (Color.red(px) * 299 + Color.green(px) * 587 + Color.blue(px) * 114) / 1000
                    lum < 170
                }
            } finally {
                bitmap.recycle()
            }
            val socket = device.createRfcommSocketToServiceRecord(SPP_UUID)
            socket.use {
                it.connect()
                it.outputStream.write(data)
                it.outputStream.flush()
            }
        }
    }

    fun formatReceiptWhatsAppText(receipt: ReceiptData): String = buildString {
        val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(receipt.dateMillis))
        appendLine("*${receipt.shopName.ifBlank { "معيار برو" }}*")
        appendLine("فاتورة مبيعات #${receipt.invoiceRef.take(8)}")
        appendLine("التاريخ: $dateStr")
        appendLine("العميل: ${receipt.partyName.ifBlank { "عميل نقدي" }}")
        appendLine("—")
        receipt.lines.forEach { line ->
            appendLine("• ${line.name}: ${line.qty} ${line.unit} × ${line.unitPrice} = ${line.total} ${receipt.currency}")
        }
        appendLine("—")
        if (receipt.discount > BigDecimal.ZERO) {
            appendLine("قبل الخصم: ${formatDecimalEn(receipt.subtotal)} ${receipt.currency}")
            appendLine("الخصم: ${formatDecimalEn(receipt.discount)} ${receipt.currency}")
        }
        appendLine("*الإجمالي الصافي: ${formatDecimalEn(receipt.total)} ${receipt.currency}*")
        appendLine("المدفوع: ${formatDecimalEn(receipt.paid)} ${receipt.currency}")
        if (receipt.remaining > BigDecimal.ZERO) {
            appendLine("المتبقي آجل: ${formatDecimalEn(receipt.remaining)} ${receipt.currency}")
        }
        append("شكراً لتعاملكم معنا.")
    }

    fun receiptToHtml(receipt: ReceiptData): String {
        val rows = mutableListOf(
            "رقم الفاتورة" to receipt.invoiceRef.take(8),
            "العميل" to receipt.partyName.ifBlank { "عميل نقدي" },
            "طريقة الدفع" to receipt.paymentLabel
        )
        receipt.lines.forEach { line ->
            rows += line.name to "${line.qty} ${line.unit} × ${line.unitPrice} = ${line.total} ${receipt.currency}"
        }
        if (receipt.discount > BigDecimal.ZERO) {
            rows += "الإجمالي قبل الخصم" to "${formatDecimalEn(receipt.subtotal)} ${receipt.currency}"
            rows += "الخصم" to "${formatDecimalEn(receipt.discount)} ${receipt.currency}"
        }
        rows += "الصافي" to "${formatDecimalEn(receipt.total)} ${receipt.currency}"
        rows += "المدفوع" to "${formatDecimalEn(receipt.paid)} ${receipt.currency}"
        if (receipt.remaining > BigDecimal.ZERO) {
            rows += "المتبقي آجل" to "${formatDecimalEn(receipt.remaining)} ${receipt.currency}"
        }
        return documentHtml("فاتورة مبيعات #${receipt.invoiceRef.take(8)}", rows)
    }
}
