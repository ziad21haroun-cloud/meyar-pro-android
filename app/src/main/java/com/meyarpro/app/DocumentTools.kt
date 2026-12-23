package com.meyarpro.app

import android.content.Context
import android.content.Intent
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.widget.Toast
import android.net.Uri
import android.provider.DocumentsContract
import android.database.sqlite.SQLiteDatabase
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.meyarpro.app.data.MeyarDatabase
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.work.CoroutineWorker
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

internal fun printHtmlDocument(context: Context, title: String, html: String) {
    val personal = context.getSharedPreferences("meyar_personal", Context.MODE_PRIVATE)
    val document = context.getSharedPreferences("meyar_document", Context.MODE_PRIVATE)
    val settings = context.getSharedPreferences("meyar_settings", Context.MODE_PRIVATE)
    val template = document.getString("template", "كلاسيكي") ?: "كلاسيكي"
    val headerVisible = settings.getBoolean("print_header", true)
    val shopNameArabic = personal.getString("shop_name_ar", null)?.trim().orEmpty().ifBlank { "اسم المحل" }
    val shopNameEnglish = personal.getString("shop_name_en", null)?.trim().orEmpty().ifBlank { "Shop Name" }
    val address = personal.getString("shop_address", null)?.trim().orEmpty()
    val country = personal.getString("country", "اليمن")?.trim().orEmpty()
    val phone = personal.getString("phone", null)?.trim().orEmpty()
    val headerFont = when (personal.getString("header_font", "Sans")) {
        "Serif" -> "serif"
        "Monospace" -> "monospace"
        else -> "sans-serif"
    }
    val contactLines = listOf(address, country, phone).filter(String::isNotBlank)
    val header = if (headerVisible) {
        """
        <header class="meyar-print-header" style="font-family:$headerFont">
            <div class="meyar-print-name meyar-print-ar" dir="rtl">${escapeHtml(shopNameArabic)}</div>
            <div class="meyar-print-name meyar-print-en" dir="ltr">${escapeHtml(shopNameEnglish)}</div>
            <div class="meyar-print-contact" dir="auto">${contactLines.joinToString(" • ") { escapeHtml(it) }}</div>
        </header>
        """.trimIndent()
    } else ""
    val templateCss = when (template) {
        "مخطط" -> "body{border:2px solid #176b57;padding:28px}.meyar-print-header{border-bottom:2px solid #176b57}h1{border-left:8px solid #176b57;padding-left:12px}"
        "حديث" -> "body{background:#eff8f5}.meyar-print-header{background:#176b57;color:white;padding:14px;border-radius:8px}h1{background:#176b57;color:white;padding:14px;border-radius:8px}"
        else -> "h1{border-bottom:2px solid #176b57}"
    }
    val headerCss = """
        .meyar-print-header{display:grid;grid-template-columns:1fr 1fr;gap:6px 16px;align-items:center;margin-bottom:18px;padding:8px 0 12px;border-bottom:1px solid #b8c8c2}
        .meyar-print-name{font-size:20px;font-weight:700}
        .meyar-print-ar{grid-column:2;text-align:right}
        .meyar-print-en{grid-column:1;text-align:left}
        .meyar-print-contact{grid-column:1/-1;text-align:center;font-size:12px;color:#52635d}
    """.trimIndent()
    val styledHtml = html.replace("</head>", "<style>$headerCss$templateCss</style></head>").replace("<body>", "<body>$header")
    val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
    val webView = WebView(context)
    webView.settings.javaScriptEnabled = false
    webView.webViewClient = object : android.webkit.WebViewClient() {
        override fun onPageFinished(view: WebView, url: String?) {
            printManager.print(
                title,
                view.createPrintDocumentAdapter(title),
                PrintAttributes.Builder()
                    .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                    .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
                    .build()
            )
        }
    }
    webView.loadDataWithBaseURL(null, styledHtml, "text/HTML", "UTF-8", null)
}

internal fun shareText(context: Context, title: String, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, title))
}

internal fun shareApplicationLink(context: Context) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, "https://play.google.com/store/apps/details?id=com.meyarpro.app")
    }
    context.startActivity(Intent.createChooser(intent, "مشاركة معيار برو"))
}

internal suspend fun createLocalBackup(context: Context, database: MeyarDatabase): File =
    withContext(Dispatchers.IO) {
        val sqlite = database.openHelper.writableDatabase
        sqlite.query("PRAGMA wal_checkpoint(TRUNCATE)").use { cursor ->
            if (cursor.moveToFirst() && cursor.getInt(0) != 0) {
                throw IOException("تعذر تثبيت تغييرات قاعدة البيانات قبل النسخ الاحتياطي")
            }
        }

        val databaseFile = context.getDatabasePath("meyar-pro.db")
        if (!databaseFile.isFile) throw IOException("ملف قاعدة البيانات غير موجود")

        val backupDirectory = context.getExternalFilesDir(android.os.Environment.DIRECTORY_DOCUMENTS)
            ?.resolve("MeyarPro/backups")
            ?: File(context.filesDir, "backups")
        if (!backupDirectory.exists() && !backupDirectory.mkdirs()) {
            throw IOException("تعذر إنشاء مجلد النسخ الاحتياطي")
        }

        val timestamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val backupFile = File(backupDirectory, "meyar-pro-$timestamp.zip")
        try {
            ZipOutputStream(FileOutputStream(backupFile)).use { zip ->
                zip.putNextEntry(ZipEntry(databaseFile.name))
                FileInputStream(databaseFile).use { input -> input.copyTo(zip) }
                zip.closeEntry()
            }
        } catch (error: Exception) {
            backupFile.delete()
            throw error
        }
        backupFile
    }

internal suspend fun restoreLocalBackup(context: Context, database: MeyarDatabase, uri: Uri) =
    withContext(Dispatchers.IO) {
        val tempFile = File(context.cacheDir, "meyar-restore-${System.currentTimeMillis()}.db")
        try {
            val input = context.contentResolver.openInputStream(uri)
                ?: throw IOException("تعذر فتح ملف النسخة")
            var foundDatabase = false
            input.use { stream ->
                java.util.zip.ZipInputStream(stream).use { zip ->
                    while (true) {
                        val entry = zip.nextEntry ?: break
                        if (entry.name == "meyar-pro.db") {
                            FileOutputStream(tempFile).use { output ->
                                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                                var total = 0L
                                while (true) {
                                    val count = zip.read(buffer)
                                    if (count < 0) break
                                    total += count
                                    if (total > 512L * 1024 * 1024) {
                                        throw IOException("حجم ملف قاعدة البيانات أكبر من الحد المسموح")
                                    }
                                    output.write(buffer, 0, count)
                                }
                            }
                            foundDatabase = true
                            break
                        }
                        zip.closeEntry()
                    }
                }
            }
            if (!foundDatabase) throw IOException("النسخة لا تحتوي قاعدة بيانات معيار برو")
            if (tempFile.length() < 16) throw IOException("ملف النسخة تالف")
            tempFile.inputStream().use { stream ->
                val header = ByteArray(16)
                if (stream.read(header) != 16 ||
                    String(header, Charsets.US_ASCII) != "SQLite format 3\u0000") {
                    throw IOException("النسخة غير سليمة")
                }
            }
            val check = SQLiteDatabase.openDatabase(
                tempFile.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY
            )
            try {
                check.rawQuery("PRAGMA integrity_check", null).use { cursor ->
                    if (!cursor.moveToFirst() || cursor.getString(0) != "ok") {
                        throw IOException("فشل التحقق من سلامة قاعدة البيانات داخل النسخة")
                    }
                }
            } finally {
                check.close()
            }

            database.close()
            val target = context.getDatabasePath("meyar-pro.db")
            listOf(File(target.absolutePath + "-wal"), File(target.absolutePath + "-shm")).forEach {
                if (it.exists() && !it.delete()) throw IOException("تعذر حذف ملفات قاعدة البيانات القديمة")
            }
            val staged = File(target.parentFile, "${target.name}.restore")
            tempFile.copyTo(staged, overwrite = true)
            try {
                java.nio.file.Files.move(
                    staged.toPath(),
                    target.toPath(),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING
                )
            } catch (error: Exception) {
                staged.delete()
                throw IOException("تعذر استبدال قاعدة البيانات الحالية", error)
            }
            target
        } finally {
            tempFile.delete()
        }
    }

internal class GoogleDriveBackupWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val preferences = applicationContext.getSharedPreferences("meyar_backup", Context.MODE_PRIVATE)
        val treeUri = preferences.getString("drive_tree_uri", null)?.let(Uri::parse)
            ?: return Result.failure()
        val database = MeyarDatabase.create(applicationContext)
        return try {
            val backup = createLocalBackup(applicationContext, database)
            val parentId = DocumentsContract.getTreeDocumentId(treeUri)
            val parent = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentId)
            val destination = DocumentsContract.createDocument(
                applicationContext.contentResolver,
                parent,
                "application/zip",
                backup.name
            ) ?: throw IOException("تعذر إنشاء ملف النسخة في المجلد المختار")
            applicationContext.contentResolver.openOutputStream(destination, "w")?.use { output ->
                backup.inputStream().use { input -> input.copyTo(output) }
            } ?: throw IOException("تعذر الكتابة إلى مجلد النسخ المختار")
            preferences.edit()
                .putString("last_drive_backup", backup.name)
                .putLong("last_drive_backup_at", System.currentTimeMillis())
                .putString("drive_backup_status", "تم حفظ النسخة تلقائياً")
                .apply()
            Result.success()
        } catch (error: Exception) {
            preferences.edit()
                .putString("drive_backup_status", error.message ?: "تعذر إنشاء النسخة إلى Drive")
                .apply()
            Result.retry()
        } finally {
            database.close()
        }
    }
}

internal object GoogleDriveBackupScheduler {
    private const val WORK_NAME = "meyar-google-drive-backup"

    fun schedule(context: Context) {
        val request = PeriodicWorkRequestBuilder<GoogleDriveBackupWorker>(6, TimeUnit.HOURS)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    fun runNow(context: Context) {
        val request = OneTimeWorkRequestBuilder<GoogleDriveBackupWorker>()
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .build()
        WorkManager.getInstance(context).enqueue(request)
    }
}

internal fun shareFile(context: Context, file: File, mimeType: String, title: String) {
    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file
    )
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, title))
}

internal fun showDocumentError(context: Context, error: Throwable) {
    Toast.makeText(
        context,
        error.message ?: "تعذر إكمال العملية",
        Toast.LENGTH_LONG
    ).show()
}

internal fun escapeHtml(value: String): String = value
    .replace("&", "&amp;")
    .replace("<", "&lt;")
    .replace(">", "&gt;")
    .replace("\"", "&quot;")
    .replace("'", "&#39;")

internal fun documentHtml(title: String, rows: List<Pair<String, String>>): String {
    val generatedAt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
    return """
    <!doctype html>
    <html lang="ar" dir="rtl">
    <head>
      <meta charset="utf-8">
      <meta name="viewport" content="width=device-width, initial-scale=1">
      <style>
        body { font-family: sans-serif; color: #101c19; padding: 28px; background: #ffffff; margin: 0; }
        .sheet-title-bar { display: flex; justify-content: space-between; align-items: center; border-bottom: 3px solid #0e624e; padding-bottom: 12px; margin-bottom: 18px; }
        .brand { color: #0e624e; font-weight: 800; font-size: 13px; letter-spacing: 0.4px; }
        h1 { color: #0e624e; font-size: 21px; margin: 4px 0 0 0; }
        .meta { color: #4b615b; font-size: 11px; text-align: left; }
        table { width: 100%; border-collapse: separate; border-spacing: 0; margin-top: 12px; border: 1px solid #d0ddd9; border-radius: 10px; overflow: hidden; }
        th { background: #0e624e; color: #ffffff; text-align: right; padding: 11px 14px; font-size: 13px; }
        td { border-bottom: 1px solid #e7efec; padding: 10px 14px; font-size: 13px; }
        tr:nth-child(even) td { background: #f5f9f8; }
        tr:last-child td { border-bottom: none; }
        td:first-child { color: #4b615b; width: 40%; font-weight: 600; }
        td:last-child { color: #101c19; font-weight: 700; }
        .footer { margin-top: 26px; padding-top: 10px; border-top: 1px solid #d0ddd9; display: flex; justify-content: space-between; font-size: 10.5px; color: #64716c; }
      </style>
    </head>
    <body>
      <div class="sheet-title-bar">
        <div>
          <div class="brand">تطبيق معيار برو المحاسبي</div>
          <h1>${escapeHtml(title)}</h1>
        </div>
        <div class="meta">تاريخ الإصدار<br>${escapeHtml(generatedAt)}</div>
      </div>
      <table>
        <thead><tr><th>البند</th><th>التفاصيل / القيمة</th></tr></thead>
        <tbody>${rows.joinToString("") { (label, value) ->
            "<tr><td>${escapeHtml(label)}</td><td>${escapeHtml(value)}</td></tr>"
        }}</tbody>
      </table>
      <div class="footer">
        <span>تم إنشاء هذا التقرير تلقائياً بواسطة معيار برو</span>
        <span>${rows.size} بند</span>
      </div>
    </body>
    </html>
    """.trimIndent()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BackupScreen(database: MeyarDatabase, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val backupPreferences = remember { context.getSharedPreferences("meyar_backup", Context.MODE_PRIVATE) }
    var isWorking by remember { mutableStateOf(false) }
    var backupPath by remember { mutableStateOf<String?>(null) }
    var driveFolder by remember { mutableStateOf(backupPreferences.getString("drive_tree_uri", null)) }
    var autoBackup by remember { mutableStateOf(backupPreferences.getBoolean("auto_drive_backup", false)) }
    var backupStatus by remember { mutableStateOf(backupPreferences.getString("drive_backup_status", "لم يتم إنشاء نسخة إلى Google Drive بعد") ?: "") }
    var restoreUri by remember { mutableStateOf<Uri?>(null) }
    var showEncryptPasswordDialog by remember { mutableStateOf(false) }
    var encryptPassword by remember { mutableStateOf("") }
    var pendingDecryptUri by remember { mutableStateOf<Uri?>(null) }
    var decryptPassword by remember { mutableStateOf("") }
    val driveFolderPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
                driveFolder = uri.toString()
                backupPreferences.edit().putString("drive_tree_uri", uri.toString()).apply()
                if (autoBackup) GoogleDriveBackupScheduler.schedule(context)
                backupStatus = "تم اختيار مجلد النسخ"
            } catch (error: Exception) {
                showDocumentError(context, error)
            }
        }
    }
    val restorePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) restoreUri = uri
    }
    val decryptPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            decryptPassword = ""
            pendingDecryptUri = uri
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("النسخ الاحتياطي") },
                navigationIcon = { TextButton(onClick = onBack) { Text("→") } }
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxWidth().padding(padding).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("احفظ نسخة من قاعدة البيانات على الهاتف أو شاركها مع تطبيق آخر.")
            Button(
                enabled = !isWorking,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    isWorking = true
                    scope.launch {
                        try {
                            val file = createLocalBackup(context, database)
                            backupPath = file.absolutePath
                            android.widget.Toast.makeText(
                                context,
                                "تم حفظ النسخة: ${file.parent}",
                                android.widget.Toast.LENGTH_LONG
                            ).show()
                        } catch (error: Exception) {
                            showDocumentError(context, error)
                        } finally {
                            isWorking = false
                        }
                    }
                }
            ) {
                Text(if (isWorking) "جارٍ إنشاء النسخة..." else "حفظ نسخة على الهاتف")
            }
            Button(
                enabled = !isWorking,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    isWorking = true
                    scope.launch {
                        try {
                            val file = createLocalBackup(context, database)
                            backupPath = file.absolutePath
                            shareFile(context, file, "application/zip", "مشاركة نسخة معيار برو")
                        } catch (error: Exception) {
                            showDocumentError(context, error)
                        } finally {
                            isWorking = false
                        }
                    }
                }
            ) {
                Text("مشاركة النسخة")
            }
            Button(
                enabled = !isWorking,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    encryptPassword = ""
                    showEncryptPasswordDialog = true
                }
            ) {
                Text("إنشاء نسخة مشفّرة بكلمة مرور (.meyar)")
            }
            androidx.compose.material3.OutlinedButton(
                enabled = !isWorking,
                modifier = Modifier.fillMaxWidth(),
                onClick = { decryptPicker.launch(arrayOf("*/*")) }
            ) {
                Text("استعادة نسخة مشفّرة (.meyar)")
            }
            backupPath?.let { Text("مسار النسخة:\n$it") }
            Text("يمكن اختيار تلجرام أو Google Drive من قائمة المشاركة إذا كان التطبيق مثبتاً.")
            Text("نسخ Google Drive التلقائي", fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
            Button(
                enabled = !isWorking,
                modifier = Modifier.fillMaxWidth(),
                onClick = { driveFolderPicker.launch(null) }
            ) { Text(if (driveFolder == null) "اختيار مجلد Google Drive" else "تغيير مجلد Google Drive") }
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Text("نسخ تلقائي كل 6 ساعات", Modifier.weight(1f))
                Switch(
                    checked = autoBackup,
                    enabled = driveFolder != null,
                    onCheckedChange = { enabled ->
                        autoBackup = enabled
                        backupPreferences.edit().putBoolean("auto_drive_backup", enabled).apply()
                        if (enabled) {
                            GoogleDriveBackupScheduler.schedule(context)
                            backupStatus = "تم جدولة النسخ كل 6 ساعات"
                        } else {
                            GoogleDriveBackupScheduler.cancel(context)
                            backupStatus = "تم إيقاف النسخ التلقائي"
                        }
                    }
                )
            }
            driveFolder?.let { Text("المجلد المختار: $it", color = Color.Gray) }
            Text(backupStatus, color = Color.Gray)
            Button(
                enabled = !isWorking && driveFolder != null,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    GoogleDriveBackupScheduler.runNow(context)
                    backupStatus = "تم طلب إنشاء نسخة إلى Google Drive"
                }
            ) { Text("نسخ إلى Google Drive الآن") }
            TextButton(
                onClick = {
                    backupStatus = backupPreferences.getString("drive_backup_status", backupStatus) ?: backupStatus
                }
            ) { Text("تحديث حالة النسخ") }
            Button(
                enabled = !isWorking,
                modifier = Modifier.fillMaxWidth(),
                onClick = { restorePicker.launch(arrayOf("application/zip", "application/octet-stream")) }
            ) { Text("استعادة نسخة") }
        }
    }

    if (showEncryptPasswordDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showEncryptPasswordDialog = false },
            title = { Text("تشفير النسخة الاحتياطية (AES-256)") },
            text = {
                androidx.compose.material3.OutlinedTextField(
                    value = encryptPassword,
                    onValueChange = { encryptPassword = it },
                    label = { Text("كلمة المرور (4 أحرف على الأقل)") },
                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    enabled = encryptPassword.length >= 4 && !isWorking,
                    onClick = {
                        val pwd = encryptPassword
                        showEncryptPasswordDialog = false
                        isWorking = true
                        scope.launch {
                            try {
                                val file = createEncryptedBackup(context, database, pwd)
                                backupPath = file.absolutePath
                                shareFile(context, file, "application/octet-stream", "مشاركة نسخة معيار برو المشفّرة")
                                Toast.makeText(context, "تم إنشاء النسخة المشفّرة بنجاح", Toast.LENGTH_LONG).show()
                            } catch (error: Exception) {
                                showDocumentError(context, error)
                            } finally {
                                isWorking = false
                            }
                        }
                    }
                ) { Text("تشفير ومشاركة") }
            },
            dismissButton = { TextButton(onClick = { showEncryptPasswordDialog = false }) { Text("إلغاء") } }
        )
    }

    pendingDecryptUri?.let { uri ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { pendingDecryptUri = null },
            title = { Text("فك تشفير واستعادة النسخة") },
            text = {
                androidx.compose.material3.OutlinedTextField(
                    value = decryptPassword,
                    onValueChange = { decryptPassword = it },
                    label = { Text("أدخل كلمة مرور النسخة المشفّرة") },
                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    enabled = decryptPassword.length >= 4 && !isWorking,
                    onClick = {
                        val pwd = decryptPassword
                        pendingDecryptUri = null
                        isWorking = true
                        scope.launch {
                            try {
                                restoreEncryptedBackup(context, database, uri, pwd)
                                Toast.makeText(context, "تمت استعادة النسخة المشفّرة. يعاد تشغيل التطبيق.", Toast.LENGTH_LONG).show()
                                val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
                                if (launchIntent != null) {
                                    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                                    context.startActivity(launchIntent)
                                }
                                (context as? android.app.Activity)?.finishAffinity()
                            } catch (error: Exception) {
                                showDocumentError(context, error)
                            } finally {
                                isWorking = false
                            }
                        }
                    }
                ) { Text("استعادة") }
            },
            dismissButton = { TextButton(onClick = { pendingDecryptUri = null }) { Text("إلغاء") } }
        )
    }

    restoreUri?.let { uri ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { restoreUri = null },
            title = { Text("استعادة النسخة") },
            text = { Text("سيتم استبدال قاعدة البيانات الحالية بالنسخة المختارة بعد التحقق من سلامتها.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        isWorking = true
                        scope.launch {
                            try {
                                restoreLocalBackup(context, database, uri)
                                Toast.makeText(context, "تمت استعادة النسخة. يعاد تشغيل التطبيق.", Toast.LENGTH_LONG).show()
                                val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
                                if (launchIntent != null) {
                                    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                                    context.startActivity(launchIntent)
                                }
                                (context as? android.app.Activity)?.finishAffinity()
                            } catch (error: Exception) {
                                showDocumentError(context, error)
                            } finally {
                                isWorking = false
                                restoreUri = null
                            }
                        }
                    }
                ) { Text("استعادة") }
            },
            dismissButton = { TextButton(onClick = { restoreUri = null }) { Text("إلغاء") } }
        )
    }
}
