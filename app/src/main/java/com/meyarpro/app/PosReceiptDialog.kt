package com.meyarpro.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.math.BigDecimal

@SuppressLint("MissingPermission")
@Composable
internal fun PosReceiptDialog(
    receipt: ReceiptData,
    customerPhone: String = "",
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var paperWidth by remember { mutableStateOf(PaperWidth.MM_58) }
    var showPrinterPicker by remember { mutableStateOf(false) }
    var printStatus by remember { mutableStateOf("") }
    var printing by remember { mutableStateOf(false) }

    val qrBitmap = remember(receipt.invoiceRef, receipt.total) {
        ThermalPrinter.generateQrBitmap(
            "MeyarPro|${receipt.invoiceRef.take(12)}|${formatDecimalEn(receipt.total)} ${receipt.currency}",
            160
        )
    }

    val btPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            showPrinterPicker = true
        } else {
            printStatus = "يلزم منح صلاحية البلوتوث للاتصال بالطابعة الحرارية."
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(MeyarIcons.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("تم اعتماد البيع بنجاح")
            }
        },
        text = {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Card(
                    Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("فاتورة #${receipt.invoiceRef.take(8)}", fontWeight = FontWeight.Bold)
                        Text("العميل: ${receipt.partyName.ifBlank { "عميل نقدي" }} • ${receipt.paymentLabel}", fontSize = 12.sp)
                        HorizontalDivider(Modifier.padding(vertical = 4.dp))
                        receipt.lines.forEach { line ->
                            Text("${line.name}: ${line.qty} ${line.unit} × ${line.unitPrice} = ${line.total} ${receipt.currency}", fontSize = 12.sp)
                        }
                        HorizontalDivider(Modifier.padding(vertical = 4.dp))
                        if (receipt.discount > BigDecimal.ZERO) {
                            Text("قبل الخصم: ${formatDecimalEn(receipt.subtotal)} ${receipt.currency}", fontSize = 12.sp)
                            Text("الخصم: ${formatDecimalEn(receipt.discount)} ${receipt.currency}", fontSize = 12.sp, color = DebitColor)
                        }
                        Text(
                            "الإجمالي الصافي: ${formatDecimalEn(receipt.total)} ${receipt.currency}",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text("المدفوع: ${formatDecimalEn(receipt.paid)} ${receipt.currency}", fontSize = 12.sp)
                        if (receipt.remaining > BigDecimal.ZERO) {
                            Text("المتبقي آجل: ${formatDecimalEn(receipt.remaining)} ${receipt.currency}", fontSize = 12.sp, color = DebitColor)
                        }
                    }
                }
                if (qrBitmap != null) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = "رمز QR للفاتورة",
                            modifier = Modifier.size(110.dp)
                        )
                    }
                }
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("مقاس الورق:", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    PaperWidth.entries.forEach { width ->
                        FilterChip(
                            selected = paperWidth == width,
                            onClick = { paperWidth = width },
                            label = { Text(width.label) }
                        )
                    }
                }
                Button(
                    enabled = !printing,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !ThermalPrinter.hasBluetoothPermission(context)) {
                            btPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                        } else {
                            showPrinterPicker = true
                        }
                    }
                ) {
                    Icon(MeyarIcons.Bluetooth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(if (printing) "  جارٍ الطباعة..." else "  طباعة حرارية (${paperWidth.label})")
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            printHtmlDocument(
                                context,
                                "فاتورة_${receipt.invoiceRef.take(8)}",
                                ThermalPrinter.receiptToHtml(receipt)
                            )
                        }
                    ) {
                        Icon(MeyarIcons.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("  PDF")
                    }
                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            val text = ThermalPrinter.formatReceiptWhatsAppText(receipt)
                            val digits = customerPhone.filter { it.isDigit() }
                            val uri = if (digits.isNotBlank()) {
                                Uri.parse("https://wa.me/$digits?text=${Uri.encode(text)}")
                            } else {
                                Uri.parse("https://wa.me/?text=${Uri.encode(text)}")
                            }
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                            }.onFailure {
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, text)
                                }
                                context.startActivity(Intent.createChooser(share, "مشاركة الفاتورة"))
                            }
                        }
                    ) {
                        Icon(MeyarIcons.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("  واتساب")
                    }
                }
                if (printStatus.isNotBlank()) {
                    Text(printStatus, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("بيع جديد") }
        }
    )

    if (showPrinterPicker) {
        val devices = remember { ThermalPrinter.pairedDevices(context) }
        AlertDialog(
            onDismissRequest = { showPrinterPicker = false },
            title = { Text("اختر الطابعة الحرارية") },
            text = {
                if (devices.isEmpty()) {
                    Text("لا توجد أجهزة بلوتوث مقترنة. قم بإقران الطابعة الحرارية من إعدادات البلوتوث في الهاتف أولاً.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        devices.forEach { device ->
                            Card(
                                onClick = {
                                    showPrinterPicker = false
                                    printing = true
                                    printStatus = "جارٍ الإرسال إلى ${device.name ?: device.address}..."
                                    scope.launch {
                                        val res = ThermalPrinter.printReceipt(context, device, receipt, paperWidth)
                                        printing = false
                                        printStatus = res.fold(
                                            onSuccess = {
                                                Toast.makeText(context, "تمت الطباعة بنجاح", Toast.LENGTH_SHORT).show()
                                                "تمت الطباعة بنجاح على ${device.name ?: device.address}."
                                            },
                                            onFailure = { "تعذرت الطباعة: ${it.message ?: "تأكد من تشغيل الطابعة"}" }
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(device.name ?: "طابعة بلوتوث", fontWeight = FontWeight.Bold)
                                    Text(device.address, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrinterPicker = false }) { Text("إغلاق") }
            }
        )
    }
}
