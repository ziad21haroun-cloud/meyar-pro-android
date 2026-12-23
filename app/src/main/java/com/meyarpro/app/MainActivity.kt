package com.meyarpro.app

import androidx.compose.foundation.horizontalScroll
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import android.os.Bundle
import android.os.Build
import android.os.CancellationSignal
import android.content.Intent
import android.provider.ContactsContract
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.runtime.DisposableEffect
import com.meyarpro.app.data.AccountEntity
import com.meyarpro.app.data.AuditLogEntity
import com.meyarpro.app.data.BranchEntity
import com.meyarpro.app.data.CashBoxEntity
import com.meyarpro.app.data.StaffRoleEntity
import com.meyarpro.app.data.JournalHeaderEntity
import com.meyarpro.app.data.JournalLineEntity
import com.meyarpro.app.data.LedgerEntryEntity
import com.meyarpro.app.data.MeyarDatabase
import com.meyarpro.app.data.Money
import com.meyarpro.app.cloud.CloudAccountScreen
import com.meyarpro.app.cloud.ActivationScreen
import com.meyarpro.app.cloud.SupabaseApi
import com.meyarpro.app.cloud.SupabaseSessionStore
import com.meyarpro.app.cloud.SyncScheduler
import com.meyarpro.app.cloud.UpdateScreen
import com.meyarpro.app.cloud.LicenseVerifier
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flowOf
import java.text.NumberFormat
import java.math.BigDecimal
import java.util.Calendar
import java.util.Locale

private val MeyarGreen = Color(0xFF176B57)
private val PageBackground = Color(0xFFF5F7F6)
private val ArabicNumberLocale = Locale.forLanguageTag("ar-YE-u-nu-latn")
internal val CreditColor = Color(0xFF176B57)
internal val DebitColor = Color(0xFFB54735)

internal fun parseLocalizedDouble(value: String): Double? =
    try {
        java.lang.Double.parseDouble(normalizeNumericInput(value))
    } catch (_: NumberFormatException) {
        null
    }

internal fun parseLocalizedInt(value: String): Int? =
    try {
        normalizeNumericInput(value).toInt()
    } catch (_: NumberFormatException) {
        null
    }

private fun preciseLedgerNet(entries: Iterable<LedgerEntryEntity>): BigDecimal =
    Money.netExact(entries.map { it.debit }, entries.map { it.credit })

private fun preciseBalance(openingBalance: BigDecimal, entries: Iterable<LedgerEntryEntity>): BigDecimal =
    openingBalance.add(Money.netExact(entries.map { it.debit }, entries.map { it.credit }))

class MainActivity : ComponentActivity() {
    fun authenticateBiometric(onSuccess: () -> Unit, onError: (String) -> Unit) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            onError("البصمة غير مدعومة على هذا الإصدار؛ استخدم رمز القفل.")
            return
        }
        try {
            val prompt = android.hardware.biometrics.BiometricPrompt.Builder(this)
                .setTitle("معيار برو")
                .setSubtitle("تحقق من هويتك لفتح التطبيق")
                .setNegativeButton("استخدام رمز القفل", mainExecutor) { _, _ -> }
                .build()
            prompt.authenticate(
                CancellationSignal(),
                mainExecutor,
                object : android.hardware.biometrics.BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(
                        result: android.hardware.biometrics.BiometricPrompt.AuthenticationResult
                    ) {
                        AppLockSettings.resetFailedAttempts(this@MainActivity)
                        onSuccess()
                    }

                    override fun onAuthenticationFailed() {
                        onError("لم يتم التعرف على البصمة؛ حاول مرة أخرى أو أدخل الرمز.")
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        if (errorCode != 5 && errorCode != 10 && errorCode != 13) {
                            onError(errString.toString())
                        }
                    }
                }
            )
        } catch (error: Exception) {
            onError(error.message ?: "تعذر تشغيل التحقق بالبصمة.")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        CrashReporter.install(this)
        super.onCreate(savedInstanceState)
        runCatching { Locale.setDefault(Locale.forLanguageTag("ar-YE-u-nu-latn")) }
        val db = MeyarDatabase.create(this)
        if (SupabaseApi.configured) {
            runCatching { SyncScheduler.schedule(this) }
        }
        val backupSettings = getSharedPreferences("meyar_backup", MODE_PRIVATE)
        if (backupSettings.getBoolean("auto_drive_backup", false) &&
            backupSettings.getString("drive_tree_uri", null) != null
        ) {
            runCatching { GoogleDriveBackupScheduler.schedule(this) }
        }
        setContent {
            val themeSettings = getSharedPreferences("meyar_settings", MODE_PRIVATE)
            var themeMode by remember {
                mutableStateOf(themeSettings.getString("theme_mode", "أخضر") ?: "أخضر")
            }
            var pendingCrashReport by remember {
                mutableStateOf(CrashReporter.readLastCrash(this@MainActivity))
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MeyarTheme(themeMode = themeMode) {
                    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
                    val isDark = themeMode == "داكن" || (themeMode == "تلقائي" && systemDark)
                    androidx.compose.runtime.SideEffect {
                        val barColor = if (isDark) android.graphics.Color.parseColor("#0A110F")
                        else android.graphics.Color.parseColor("#F2F6F5")
                        @Suppress("DEPRECATION")
                        window.statusBarColor = barColor
                        @Suppress("DEPRECATION")
                        window.navigationBarColor = barColor
                        val insetsController = androidx.core.view.WindowCompat.getInsetsController(window, window.decorView)
                        insetsController.isAppearanceLightStatusBars = !isDark
                        insetsController.isAppearanceLightNavigationBars = !isDark
                    }
                    val crashText = pendingCrashReport
                    if (crashText != null) {
                        CrashRecoveryScreen(
                            report = crashText,
                            onContinue = { pendingCrashReport = null }
                        )
                    } else {
                        MeyarApp(db = db, onThemeChanged = { themeMode = it })
                    }
                }
            }
        }
    }
}

private data class HomeAction(val title: String, val symbol: String)
private data class AccountCard(val title: String, val symbol: String)
private data class DrawerSection(val title: String, val items: List<String>)

private val quickActions = listOf(
    HomeAction("سند جديد", "＋"), HomeAction("حوالة جديدة", "⇄"), HomeAction("كشف حساب", "▤"),
    HomeAction("قيود يومية", "≡"), HomeAction("الحركة اليومية", "◷"), HomeAction("صناديق النقدية", "▣"),
    HomeAction("فاتورة جديدة", "▧"), HomeAction("صرف عملات", "⇆"), HomeAction("البحث السريع", "⌕")
)
private val accountCards = listOf(
    AccountCard("العملاء", "♙"), AccountCard("الموردون", "♧"), AccountCard("الموظفون", "♙"),
    AccountCard("الديون", "◈"), AccountCard("الصرفيات", "↗"), AccountCard("أخرى", "⋯")
)
private val drawerSections = listOf(
    DrawerSection("عام", listOf("لوحة المعلومات", "الإشعارات", "البيانات الشخصية", "تصميم المستندات والمعاينة", "الفروع والموظفون", "سجل التعديلات", "الإعدادات")),
    DrawerSection("المخازن", listOf("الكاشير", "المخازن", "تقارير الربح", "الأصناف", "محلات الهواتف والصيانة")),
    DrawerSection("الحسابات والتقارير", listOf("دليل الحسابات", "المصروفات والرواتب", "الميزانية العمومية", "أعمار الديون", "تصدير واستيراد Excel", "العملات")),
    DrawerSection("النسخ الاحتياطي", listOf("حفظ نسخة على الهاتف", "حفظ نسخة على تلجرام", "مشاركة نسخة", "جوجل درايف")),
    DrawerSection("أخرى", listOf("الحساب السحابي", "خادم الويب المحلي (الكمبيوتر)", "تفعيل التطبيق", "مقترحات", "شروط الخدمة", "سياسة الخصوصية", "تواصل معنا", "تحديث التطبيق", "مشاركة التطبيق", "قيّم التطبيق"))
)

@OptIn(ExperimentalMaterial3Api::class)
private fun parentScreenFor(screen: String): String = when (screen) {
    "الفروع والموظفون", "سجل التعديلات" -> "الإعدادات"
    "الميزانية العمومية", "أعمار الديون", "تصدير واستيراد Excel" -> "لوحة المعلومات"
    else -> "الرئيسية"
}

@Composable
private fun MeyarApp(db: MeyarDatabase, onThemeChanged: (String) -> Unit = {}) {
    var screen by remember { mutableStateOf("الرئيسية") }
    val context = LocalContext.current
    var showSplash by remember { mutableStateOf(true) }
    var appLockEnabled by remember { mutableStateOf(AppLockSettings.isEnabled(context)) }
    var biometricEnabled by remember { mutableStateOf(AppLockSettings.isBiometricEnabled(context)) }
    var isLocked by remember { mutableStateOf(appLockEnabled) }
    var activeStaffRole by remember { mutableStateOf(ActiveBranchAndStaffPrefs.activeStaffRole(context)) }
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(Unit) {
        delay(1_200)
        showSplash = false
    }
    LaunchedEffect(Unit) {
        LicenseVerifier.accessDeniedEvents.collect {
            screen = "تفعيل التطبيق"
        }
    }
    DisposableEffect(lifecycleOwner, appLockEnabled) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && appLockEnabled) isLocked = true
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    var hasEntered by remember {
        mutableStateOf(context.getSharedPreferences("meyar_app", android.content.Context.MODE_PRIVATE).getBoolean("entered", false))
    }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    fun navigateIfAllowed(target: String) {
        activeStaffRole = ActiveBranchAndStaffPrefs.activeStaffRole(context)
        if (!RolePermissions.canAccess(activeStaffRole, target)) {
            android.widget.Toast.makeText(
                context,
                "غير مصرح لدور ($activeStaffRole) بفتح: $target",
                android.widget.Toast.LENGTH_SHORT
            ).show()
            return
        }
        screen = target
    }

    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }
    BackHandler(enabled = hasEntered && !isLocked && !showSplash && !drawerState.isOpen && screen != "الرئيسية") {
        screen = parentScreenFor(screen)
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = hasEntered && !isLocked && !showSplash,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.width(310.dp), drawerContainerColor = MaterialTheme.colorScheme.surface) {
                Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Image(painterResource(R.drawable.ic_meyar_logo), null, Modifier.size(52.dp))
                    Column {
                        Text("معيار برو", fontWeight = FontWeight.Bold, fontSize = 19.sp)
                        Text("${ActiveBranchAndStaffPrefs.activeStaffName(context)} • $activeStaffRole", color = MaterialTheme.colorScheme.primary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        Text(ActiveBranchAndStaffPrefs.activeBranchName(context), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                    }
                }
                LazyColumn {
                    drawerSections.forEach { section ->
                        item { Text(section.title, Modifier.padding(horizontal = 18.dp, vertical = 8.dp), color = MeyarGreen, fontWeight = FontWeight.Bold) }
                        section.items.forEach { label -> item {
                            NavigationDrawerItem(icon = { Icon(MeyarIcons.forDrawerItem(label), contentDescription = null, modifier = Modifier.size(20.dp)) }, label = { Text(label) }, selected = screen == label, onClick = {
                                if (label == "مشاركة التطبيق") {
                                    shareApplicationLink(context)
                                    scope.launch { drawerState.close() }
                                    return@NavigationDrawerItem
                                }
                                if (label == "قيّم التطبيق") {
                                    val appUri = android.net.Uri.parse(
                                        "https://play.google.com/store/apps/details?id=com.meyarpro.app"
                                    )
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, appUri))
                                    }.onFailure {
                                        android.widget.Toast.makeText(context, "تعذر فتح متجر التطبيقات", android.widget.Toast.LENGTH_SHORT).show()
                                    }
                                    scope.launch { drawerState.close() }
                                    return@NavigationDrawerItem
                                }
                                val target = when (label) {
                                    "الإعدادات" -> "الإعدادات"
                                    "دليل الحسابات" -> "دليل الحسابات"
                                    "العملاء" -> "العملاء"
                                    "الموردون" -> "الموردون"
                                    "الموظفون" -> "الموظفون"
                                    "العملات" -> "العملات"
                                    "خادم الويب المحلي (الكمبيوتر)" -> "خادم الويب المحلي"
                                    "الأصناف" -> "الأصناف"
                                    "المخازن" -> "المخازن"
                                    "الكاشير" -> "الفواتير والكاشير"
                                    "تقارير الربح" -> "تقارير الربح"
                                    "سلة المحذوفات" -> "الفواتير والكاشير"
                                    "الحساب السحابي" -> "الحساب السحابي"
                                    else -> label
                                }
                                navigateIfAllowed(target)
                                scope.launch { drawerState.close() }
                            }, modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp))
                        } }
                        item { HorizontalDivider(Modifier.padding(vertical = 6.dp)) }
                    }
                }
            }
        }
    ) {
        when {
            showSplash -> StartupSplashScreen()
            isLocked -> AppLockScreen(
                biometricEnabled = biometricEnabled,
                onUnlock = { isLocked = false },
                onBiometric = { onError ->
                    val activity = context as? MainActivity
                    if (activity == null) onError("تعذر بدء التحقق بالبصمة.")
                    else activity.authenticateBiometric({ isLocked = false }, onError)
                }
            )
            !hasEntered -> {
                OnboardingScreen(
                    db = db,
                    onFinish = {
                        context.getSharedPreferences("meyar_app", android.content.Context.MODE_PRIVATE)
                            .edit().putBoolean("entered", true).apply()
                        hasEntered = true
                    }
                )
            }
            else -> {
            AnimatedContent(
                targetState = screen,
                transitionSpec = {
                    val forward = targetState != "الرئيسية"
                    val offset = if (forward) { full: Int -> -full / 10 } else { full: Int -> full / 10 }
                    (fadeIn(tween(220)) + slideInHorizontally(tween(220), offset)) togetherWith
                        (fadeOut(tween(180)) + slideOutHorizontally(tween(180)) { full -> -offset(full) })
                },
                label = "meyar_screen_transition"
            ) { currentScreen ->
            when (currentScreen) {
            "الرئيسية" -> MeyarHome(onMenu = { scope.launch { drawerState.open() } }, onNavigate = { navigateIfAllowed(it) }, db = db)
            "لوحة المعلومات" -> ProfessionalDashboard(db, onBack = { screen = "الرئيسية" }, onNavigate = { navigateIfAllowed(it) })
            "الميزانية العمومية" -> BalanceSheetScreen(db, onBack = { screen = "لوحة المعلومات" })
            "أعمار الديون" -> DebtAgingScreen(db, onBack = { screen = "لوحة المعلومات" })
            "تصدير واستيراد Excel" -> CsvExchangeScreen(db, onBack = { screen = "لوحة المعلومات" })
            "سجل التعديلات" -> AuditLogScreen(db, onBack = { screen = "الإعدادات" })
            "المصروفات والرواتب" -> RecurringExpensesScreen(db, onBack = { screen = "الرئيسية" })
            "الإشعارات" -> NotificationsHistoryScreen(db, onBack = { screen = "الرئيسية" })
            "محلات الهواتف والصيانة" -> PhoneShopScreen(db, onBack = { screen = "الرئيسية" })
            "الفروع والموظفون" -> BranchesAndRolesScreen(db, onBack = {
                activeStaffRole = ActiveBranchAndStaffPrefs.activeStaffRole(context)
                screen = "الإعدادات"
            })
            "الحساب السحابي" -> CloudAccountScreen(onBack = { screen = "الرئيسية" })
            "تفعيل التطبيق" -> ActivationScreen(onBack = { screen = "الرئيسية" })
            "تحديث التطبيق" -> UpdateScreen(onBack = { screen = "الرئيسية" })
            "العملاء" -> AccountsScreen(db, onBack = { screen = "الرئيسية" }, onNavigate = { screen = it })
            "إضافة عميل" -> AccountsScreen(db, onBack = { screen = "الرئيسية" }, openAddAccount = true, onNavigate = { screen = it })
            "دليل الحسابات" -> AccountsScreen(db, onBack = { screen = "الرئيسية" }, showAllAccounts = true, onNavigate = { screen = it })
            "الموردون" -> AccountsScreen(db, onBack = { screen = "الرئيسية" }, accountType = "مورد", onNavigate = { screen = it })
            "الموظفون" -> AccountsScreen(db, onBack = { screen = "الرئيسية" }, accountType = "موظف", onNavigate = { screen = it })
            "الديون" -> AccountsScreen(db, onBack = { screen = "الرئيسية" }, accountType = "الديون", onNavigate = { screen = it })
            "سند جديد", "سند قبض", "سند صرف" -> VoucherScreen(db, if (currentScreen == "سند صرف") "سند صرف" else "سند قبض", onBack = { screen = "الرئيسية" })
            "حوالة جديدة", "صرف عملات" -> TransferScreen(db, currentScreen, onBack = { screen = "الرئيسية" })
            "قيود يومية" -> JournalScreen(db, onBack = { screen = "الرئيسية" })
            "الحركة اليومية" -> MovementScreen(db, onBack = { screen = "الرئيسية" })
            "كشف حساب" -> StatementScreen(db, onBack = { screen = "الرئيسية" })
            "صناديق النقدية" -> CashBoxesScreen(db, onBack = { screen = "الرئيسية" })
            "الأصناف" -> ItemsScreen(db, onBack = { screen = "الرئيسية" })
            "إضافة صنف" -> ItemsScreen(db, onBack = { screen = "الرئيسية" }, openAddItem = true)
            "صندوق نقدي" -> CashBoxesScreen(db, onBack = { screen = "الرئيسية" }, openAddCashBox = true)
            "فاتورة جديدة" -> InvoicesScreen(db, onBack = { screen = "الرئيسية" }, openNewInvoice = true)
            "الفواتير والكاشير", "عروض الأسعار", "الطلبيات" -> InvoicesScreen(db, onBack = { screen = "الرئيسية" })
            "المخازن" -> WarehousesScreen(db, onBack = { screen = "الرئيسية" })
            "تقارير الربح" -> ProfitReportsScreen(db, onBack = { screen = "الرئيسية" })
            "حفظ نسخة على الهاتف", "حفظ نسخة على تلجرام", "مشاركة نسخة", "جوجل درايف" ->
                BackupScreen(db, onBack = { screen = "الرئيسية" })
            "البحث السريع" -> QuickSearchScreen(db, onBack = { screen = "الرئيسية" })
            "الإعدادات" -> SettingsScreen(
                onBack = { screen = "الرئيسية" },
                onNavigate = { screen = it },
                onThemeChanged = onThemeChanged,
                onLockSettingsChanged = {
                    appLockEnabled = AppLockSettings.isEnabled(context)
                    biometricEnabled = AppLockSettings.isBiometricEnabled(context)
                }
            )
            "البيانات الشخصية" -> PersonalDataScreen(onBack = { screen = "الرئيسية" })
            "تصميم المستندات والمعاينة" -> DocumentDesignScreen(onBack = { screen = "الرئيسية" })
            "النسخ الاحتياطي" -> BackupScreen(db, onBack = { screen = "الرئيسية" })
            "خادم الويب المحلي" -> LocalWebServerScreen(onBack = { screen = "الرئيسية" })
            "العملات" -> CurrenciesScreen(onBack = { screen = "الرئيسية" })
            "تواصل معنا" -> ContactScreen(onBack = { screen = "الرئيسية" })
            "سياسة الخصوصية" -> PolicyScreen("سياسة الخصوصية", onBack = { screen = "الرئيسية" })
            "شروط الخدمة" -> PolicyScreen("شروط الخدمة", onBack = { screen = "الرئيسية" })
            "مقترحات" -> ContactScreen(onBack = { screen = "الرئيسية" }, suggestions = true)
                else -> SimpleScreen(currentScreen, db = db, onBack = { screen = "الرئيسية" })
            }
            }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MeyarHome(onMenu: () -> Unit, onNavigate: (String) -> Unit, db: MeyarDatabase) {
    val accounts by db.accountingDao().observeAccounts().collectAsState(initial = emptyList())
    val entries by db.accountingDao().observeEntries().collectAsState(initial = emptyList())
    val items by db.accountingDao().observeItems().collectAsState(initial = emptyList())
    val stockMovements by db.accountingDao().observeStockMovements().collectAsState(initial = emptyList())
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val licenseCanWrite = LicenseVerifier.canWrite(context)
    var showVoucher by remember { mutableStateOf(false) }
    var dialog by remember { mutableStateOf<String?>(null) }
    val lowStockItems = computeLowStockItems(items, stockMovements)
    val baseCurrency = getConfiguredCurrencies(context).first()
    val currencySuffix = currencyShortSuffix(baseCurrency)
    val uniqueNames = accounts.groupingBy { it.name }.eachCount().filterValues { it == 1 }.keys
    val baseEntries = entries.filter { !it.deleted && it.currency == baseCurrency }
    var totalReceivables = BigDecimal.ZERO
    var totalPayables = BigDecimal.ZERO
    accounts.filter { !it.deleted }.forEach { account ->
        val accEntries = baseEntries.filter { entryMatchesAccount(it, account, uniqueNames) }
        val bal = preciseBalance(account.openingBalance, accEntries)
        when (account.type) {
            "عميل", "ديون", "الديون" -> {
                if (bal.signum() > 0) totalReceivables = totalReceivables.add(bal)
                else if (bal.signum() < 0) totalPayables = totalPayables.add(bal.abs())
            }
            "مورد" -> {
                if (bal.signum() < 0) totalReceivables = totalReceivables.add(bal.abs())
                else if (bal.signum() > 0) totalPayables = totalPayables.add(bal)
            }
        }
    }
    val debtAccounts = accounts.filter { account ->
        !account.deleted && preciseBalance(
            account.openingBalance,
            baseEntries.filter { entryMatchesAccount(it, account, uniqueNames) }
        ).signum() > 0
    }
    val shopName = remember {
        context.getSharedPreferences("meyar_personal", android.content.Context.MODE_PRIVATE)
            .getString("shop_name_ar", "").orEmpty().ifBlank { "معيار برو" }
    }
    val heroStart = MaterialTheme.colorScheme.primary
    val heroEnd = Color(
        red = (heroStart.red * 0.62f).coerceIn(0f, 1f),
        green = (heroStart.green * 0.68f).coerceIn(0f, 1f),
        blue = (heroStart.blue * 0.72f).coerceIn(0f, 1f),
        alpha = 1f
    )
    val heroText = MaterialTheme.colorScheme.onPrimary

    val (warnBg, warnFg) = warningBannerColors()
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            shopName,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            if (licenseCanWrite) "النظام المحاسبي السحابي • متصل" else "وضع المعاينة • غير مفعّل",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onMenu) {
                        Icon(MeyarIcons.Menu, contentDescription = "القائمة")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                actions = {
                    IconButton(onClick = { onNavigate("الحساب السحابي") }) {
                        Icon(MeyarIcons.CloudSync, contentDescription = "الحساب السحابي", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { dialog = "الإشعارات" }) {
                        Box {
                            Icon(MeyarIcons.Bell, contentDescription = "الإشعارات")
                            if (lowStockItems.isNotEmpty() || debtAccounts.isNotEmpty()) {
                                Box(
                                    Modifier
                                        .size(8.dp)
                                        .align(Alignment.TopEnd)
                                        .background(MaterialTheme.colorScheme.error, CircleShape)
                                )
                            }
                        }
                    }
                    IconButton(onClick = { onNavigate("البحث السريع") }) {
                        Icon(MeyarIcons.Search, contentDescription = "البحث السريع")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { dialog = "إضافة سريعة" },
                shape = RoundedCornerShape(18.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(MeyarIcons.Add, contentDescription = "إضافة سريعة", modifier = Modifier.size(26.dp))
            }
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp)
        ) {
            if (!licenseCanWrite) {
                item {
                    Card(
                        onClick = { onNavigate("تفعيل التطبيق") },
                        colors = CardDefaults.cardColors(containerColor = warnBg),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, warnFg.copy(alpha = 0.25f))
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(MeyarIcons.Warning, contentDescription = null, tint = warnFg)
                            Column(Modifier.weight(1f)) {
                                Text("لم يتم التفعيل حتى الآن", color = warnFg, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                Text("اضغط هنا لتفعيل النسخة الكاملة والبدء بالحفظ", color = warnFg.copy(alpha = 0.85f), fontSize = 11.sp)
                            }
                            Icon(MeyarIcons.ChevronLeft, contentDescription = null, tint = warnFg, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // Bold Executive Hero Summary Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .background(Brush.linearGradient(listOf(heroStart, heroEnd)))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    "الملخص المالي المباشر",
                                    color = heroText.copy(alpha = 0.82f),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    "العملة الأساسية: $baseCurrency",
                                    color = heroText,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Surface(
                                onClick = { onNavigate("لوحة المعلومات") },
                                shape = RoundedCornerShape(20.dp),
                                color = heroText.copy(alpha = 0.16f)
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(MeyarIcons.Dashboard, contentDescription = null, tint = heroText, modifier = Modifier.size(14.dp))
                                    Text("لوحة المعلومات", color = heroText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                color = heroText.copy(alpha = 0.14f)
                            ) {
                                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("لك (مستحقات)", color = heroText.copy(alpha = 0.82f), fontSize = 11.sp)
                                    Text(
                                        "${formatNumber(totalReceivables)} $currencySuffix",
                                        color = heroText,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                color = heroText.copy(alpha = 0.14f)
                            ) {
                                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("عليك (التزامات)", color = heroText.copy(alpha = 0.82f), fontSize = 11.sp)
                                    Text(
                                        "${formatNumber(totalPayables)} $currencySuffix",
                                        color = heroText,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                onClick = { onNavigate("الفواتير والكاشير") },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                color = heroText
                            ) {
                                Row(
                                    Modifier.padding(vertical = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(MeyarIcons.Cart, contentDescription = null, tint = heroStart, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("كاشير سريع", color = heroStart, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                            Surface(
                                onClick = { showVoucher = true },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                color = heroText.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, heroText.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    Modifier.padding(vertical = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(MeyarIcons.Receipt, contentDescription = null, tint = heroText, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("سند جديد", color = heroText, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("الوصول السريع", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    if (lowStockItems.isNotEmpty()) {
                        Surface(
                            onClick = { onNavigate("الأصناف") },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Text(
                                "نقص مخزون: ${lowStockItems.size}",
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
            item {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.fillMaxWidth().height(264.dp),
                    userScrollEnabled = false,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    items(quickActions) { action ->
                        Card(
                            onClick = {
                                if (action.title == "سند جديد") showVoucher = true
                                else if (action.title == "حوالة جديدة") onNavigate("حوالة جديدة")
                                else if (action.title == "صرف عملات") onNavigate("صرف عملات")
                                else onNavigate(action.title)
                            },
                            modifier = Modifier.height(82.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(
                                Modifier.fillMaxSize().padding(horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            MeyarIcons.forQuickAction(action.title),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                                Text(
                                    action.title,
                                    textAlign = TextAlign.Center,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
            item {
                Text("الأرصدة والحسابات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
            }
            item {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxWidth().height(320.dp),
                    userScrollEnabled = false,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(accountCards) { card ->
                        AccountBalanceCard(card, accounts, entries) {
                            onNavigate(
                                if (card.title == "العملاء") "العملاء"
                                else if (card.title == "الموردون") "الموردون"
                                else if (card.title == "الموظفون") "الموظفون"
                                else card.title
                            )
                        }
                    }
                }
            }
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("الإصدار 1.0.0", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.5.sp)
                        Text("  •  ", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.5.sp)
                        Text(
                            "واتساب",
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable {
                                runCatching {
                                    context.startActivity(
                                        Intent(
                                            Intent.ACTION_VIEW,
                                            android.net.Uri.parse("https://wa.me/${DeveloperContact.PHONE}")
                                        )
                                    )
                                }
                            }
                        )
                        Text("  •  ", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.5.sp)
                        Text(
                            "تواصل معنا",
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable { onNavigate("تواصل معنا") }
                        )
                        Text("  •  ", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.5.sp)
                        Text(
                            "مقترحات",
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable { onNavigate("مقترحات") }
                        )
                    }
                }
            }
        }
    }
    if (showVoucher) {
        VoucherDialog(
            db = db,
            onDismiss = { showVoucher = false },
            onSave = { type, account, amount, side, cashBox, currency, description, dateMillis ->
                if (LicenseVerifier.requireWriteAccess(context)) {
                    val now = System.currentTimeMillis()
                    val operationId = java.util.UUID.randomUUID().toString()
                    val deviceId = com.meyarpro.app.cloud.DeviceIdentity.get(context)
                    scope.launch {
                        db.accountingDao().insertBalancedEntries(
                            voucherEntries(
                                type, account, amount, side, cashBox, currency,
                                description, dateMillis, now, deviceId, operationId
                            )
                        )
                        showVoucher = false
                    }
                }
            }
        )
    }
    dialog?.let { label ->
        if (label == "إضافة سريعة") {
            AlertDialog(
                onDismissRequest = { dialog = null },
                title = { Text("إضافة سريعة") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(
                            "سند جديد" to "سند جديد",
                            "فاتورة جديدة" to "فاتورة جديدة",
                            "إضافة عميل" to "إضافة عميل",
                            "إضافة صنف" to "إضافة صنف",
                            "صندوق نقدي" to "صندوق نقدي"
                        ).forEach { (title, destination) ->
                            TextButton(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    dialog = null
                                    if (destination == "سند جديد") showVoucher = true
                                    else onNavigate(destination)
                                }
                            ) { Text(title, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start) }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { dialog = null }) { Text("إغلاق") } }
            )
        } else {
            AlertDialog(
                onDismissRequest = { dialog = null },
                title = { Text("الإشعارات") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("أصناف عند الحد الأدنى للمخزون: ${lowStockItems.size}")
                        if (lowStockItems.isNotEmpty()) {
                            Text(lowStockItems.take(5).joinToString("، ") { it.name })
                        }
                        Text("حسابات عليها رصيد: ${debtAccounts.size}")
                    }
                },
                confirmButton = { TextButton(onClick = { dialog = null }) { Text("حسناً") } }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VoucherDialog(
    db: MeyarDatabase,
    onDismiss: () -> Unit,
    onSave: (String, AccountEntity, BigDecimal, String, String, String, String, Long) -> Unit,
    initialType: String = "سند قبض",
    initialAccount: AccountEntity? = null
) {
    val context = LocalContext.current
    val settings = context.getSharedPreferences("meyar_settings", android.content.Context.MODE_PRIVATE)
    val voucherDescriptionEnabled = settings.getBoolean("voucher_description", true)
    val voucherDateEnabled = settings.getBoolean("voucher_show_date", true)
    val voucherCurrencyEnabled = settings.getBoolean("voucher_show_currency", true)
    val voucherSidesEnabled = settings.getBoolean("voucher_show_sides", true)
    val accounts by db.accountingDao().observeAccounts().collectAsState(initial = emptyList())
    val cashBoxes by db.accountingDao().observeCashBoxes().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var search by remember { mutableStateOf("") }
    var selectedAccount by remember { mutableStateOf<AccountEntity?>(initialAccount) }
    var showAccountDialog by remember { mutableStateOf(false) }
    var showCashBoxDialog by remember { mutableStateOf(false) }
    var showCashBoxMenu by remember { mutableStateOf(false) }
    var type by remember { mutableStateOf(initialType) }
    var side by remember { mutableStateOf(settings.getString("voucher_default_side", "عليه") ?: "عليه") }
    var amount by remember { mutableStateOf("") }
    var calculatorExpression by remember { mutableStateOf("") }
    var showCalculator by remember { mutableStateOf(false) }
    var cashBox by remember { mutableStateOf(cashBoxes.firstOrNull()?.name.orEmpty()) }
    var currency by remember {
        mutableStateOf(
            cashBoxes.firstOrNull()?.currency
                ?: settings.getString("default_currency", "YER")
                    ?.takeIf { it in getConfiguredCurrencies(context) }
                ?: "YER"
        )
    }
    var dateMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var description by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val speechInput = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            amount = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.replace(',', '.')
                .orEmpty()
        }
    }
    LaunchedEffect(cashBoxes) {
        if (cashBox.isBlank() && cashBoxes.isNotEmpty()) cashBox = cashBoxes.first().name
    }
    val matches = accounts.filter { account ->
        account.name.contains(search.trim(), ignoreCase = true) ||
            account.phone.contains(search.trim(), ignoreCase = true)
    }.take(8)
    val selectedCashBox = cashBoxes.firstOrNull { it.name == cashBox }
    val cashBoxCurrencyMatches = selectedCashBox != null && selectedCashBox.currency == currency

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        tonalElevation = 8.dp,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("سند جديد", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) },
        text = {
            Column(
                Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (cashBoxes.isNotEmpty()) {
                        Box(Modifier.weight(1f)) {
                            OutlinedTextField(
                                value = cashBox,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("الصندوق", fontSize = 12.sp) },
                                trailingIcon = { Text("⌄", fontSize = 15.sp) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(13.dp),
                                colors = accountFieldColors()
                            )
                            Box(Modifier.matchParentSize()) {
                                TextButton(onClick = { showCashBoxMenu = true }, modifier = Modifier.fillMaxSize()) { }
                            }
                            DropdownMenu(
                                expanded = showCashBoxMenu,
                                onDismissRequest = { showCashBoxMenu = false }
                            ) {
                                cashBoxes.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text("${option.name} • ${option.currency}") },
                                        onClick = {
                                            cashBox = option.name
                                            currency = option.currency
                                            showCashBoxMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    } else {
                        TextButton(onClick = { showCashBoxDialog = true }) { Text("＋ صندوق") }
                    }
                    if (voucherDateEnabled) {
                        TextButton(
                            onClick = {
                                val calendar = Calendar.getInstance().apply { timeInMillis = dateMillis }
                                android.app.DatePickerDialog(
                                    context,
                                    { _, year, month, day ->
                                        dateMillis = Calendar.getInstance().apply {
                                            set(year, month, day, 12, 0, 0)
                                            set(Calendar.MILLISECOND, 0)
                                        }.timeInMillis
                                    },
                                    calendar.get(Calendar.YEAR),
                                    calendar.get(Calendar.MONTH),
                                    calendar.get(Calendar.DAY_OF_MONTH)
                                ).show()
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                java.text.DateFormat.getDateInstance(java.text.DateFormat.SHORT)
                                    .format(java.util.Date(dateMillis)),
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("سند قبض", "سند صرف").forEach { option ->
                        FilterChip(
                            selected = type == option,
                            onClick = {
                                type = option
                            },
                            label = { Text(option) }
                        )
                    }
                }
                if (selectedAccount == null) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            label = { Text("ابحث عن الاسم هنا", fontSize = 12.sp) },
                            trailingIcon = {
                                if (search.isNotBlank()) {
                                    TextButton(
                                        onClick = { search = "" },
                                        contentPadding = PaddingValues(0.dp),
                                        modifier = Modifier.size(32.dp)
                                    ) { Text("×", fontSize = 17.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                }
                            },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(13.dp),
                            colors = accountFieldColors()
                        )
                        TextButton(
                            onClick = { showAccountDialog = true },
                            contentPadding = PaddingValues(horizontal = 6.dp)
                        ) { Text("＋", fontSize = 17.sp) }
                    }
                    if (matches.isNotEmpty()) {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().heightIn(max = 100.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            items(matches, key = { it.id }) { account ->
                                TextButton(
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = {
                                        selectedAccount = account
                                        search = account.name
                                        if (cashBoxes.any { it.name == account.defaultCashBox }) {
                                            cashBox = account.defaultCashBox
                                            currency = cashBoxes.first { it.name == account.defaultCashBox }.currency
                                        }
                                        error = null
                                    }
                                ) {
                                    Column(Modifier.fillMaxWidth()) {
                                        Text(account.name, modifier = Modifier.fillMaxWidth())
                                        if (account.phone.isNotBlank()) {
                                            Text(account.phone, modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    } else if (search.isNotBlank()) {
                        Text("لا يوجد حساب مطابق", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(selectedAccount?.name.orEmpty(), modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                        TextButton(onClick = {
                            selectedAccount = null
                            search = ""
                        }) { Text("تغيير") }
                    }
                }
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = normalizeNumericInput(it); error = null },
                    label = { Text("المبلغ", fontSize = 12.sp) },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    calculatorExpression = amount
                                    showCalculator = true
                                },
                                modifier = Modifier.size(30.dp)
                            ) { Text("⌗", fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                            IconButton(
                                onClick = {
                                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                                        .putExtra(
                                            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                                        )
                                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar")
                                    runCatching { speechInput.launch(intent) }
                                        .onFailure { error = "الإدخال الصوتي غير متاح على هذا الجهاز" }
                                },
                                modifier = Modifier.size(30.dp)
                            ) { Text("◖", fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(13.dp),
                    colors = accountFieldColors()
                )
                if (voucherCurrencyEnabled) {
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        getConfiguredCurrencies(context).forEach { code ->
                            FilterChip(
                                selected = currency == code,
                                onClick = {
                                    currency = code
                                    if (selectedCashBox?.currency != code) {
                                        cashBox = cashBoxes.firstOrNull { it.currency == code }?.name.orEmpty()
                                    }
                                },
                                label = { Text(code, fontSize = 11.sp) }
                            )
                        }
                    }
                }
                if (voucherDescriptionEnabled) {
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("البيان", fontSize = 12.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 1,
                        maxLines = 2,
                        shape = RoundedCornerShape(13.dp),
                        colors = accountFieldColors()
                    )
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (voucherSidesEnabled || side == "عليه") {
                    Button(
                        enabled = selectedAccount != null && cashBoxCurrencyMatches && (parseLocalizedDecimal(amount) ?: BigDecimal.ZERO) > BigDecimal.ZERO,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = DebitColor),
                        onClick = {
                    val account = selectedAccount
                    val value = parseLocalizedDecimal(amount)
                    val box = selectedCashBox
                    if (account == null || value == null || value <= BigDecimal.ZERO) {
                        error = "اختر حساباً وأدخل مبلغاً صحيحاً"
                    } else if (!cashBoxCurrencyMatches || box == null) {
                        error = "اختر صندوقاً مسجلاً بالعملة نفسها"
                    } else {
                        side = "عليه"
                        onSave(type, account, value, "عليه", cashBox, box.currency, description, dateMillis)
                    }
                        }
                    ) { Text("عليه") }
                }
                if (voucherSidesEnabled || side == "له") {
                    Button(
                        enabled = selectedAccount != null && cashBoxCurrencyMatches && (parseLocalizedDecimal(amount) ?: BigDecimal.ZERO) > BigDecimal.ZERO,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = CreditColor),
                        onClick = {
                            val account = selectedAccount
                            val value = parseLocalizedDecimal(amount)
                            val box = selectedCashBox
                            if (account == null || value == null || value <= BigDecimal.ZERO) {
                                error = "اختر حساباً وأدخل مبلغاً صحيحاً"
                            } else if (!cashBoxCurrencyMatches || box == null) {
                                error = "اختر صندوقاً مسجلاً بالعملة نفسها"
                            } else {
                                side = "له"
                                onSave(type, account, value, "له", cashBox, box.currency, description, dateMillis)
                            }
                        }
                    ) { Text("له") }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) { Text("إلغاء", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    )

    if (showAccountDialog) {
        AccountDialog(
            onDismiss = { showAccountDialog = false },
            defaultType = "عميل",
            cashBoxes = cashBoxes
        ) { name, phone, accountType, limit, box, method, timing, opening, notes ->
            if (LicenseVerifier.requireWriteAccess(context)) {
                scope.launch {
                    db.accountingDao().insertAccount(
                        AccountEntity(
                            name = name,
                            phone = phone,
                            type = accountType,
                            creditLimit = limit,
                            defaultCashBox = box,
                            messageMethod = method,
                            sendTiming = timing,
                            openingBalance = opening,
                            notes = notes
                        )
                    )
                    showAccountDialog = false
                    search = name
                }

            }
        }
    }

    if (showCalculator) {
        AlertDialog(
            onDismissRequest = { showCalculator = false },
            shape = RoundedCornerShape(20.dp),
            title = { Text("آلة حاسبة", color = MaterialTheme.colorScheme.primary) },
            text = {
                AccountInput(
                    calculatorExpression,
                    { calculatorExpression = normalizeNumericInput(it) },
                    "عملية حسابية",
                    keyboardType = KeyboardType.Decimal
                )
            },
            confirmButton = {
                Button(
                    shape = RoundedCornerShape(12.dp),
                    onClick = {
                        val result = evaluateSimpleExpression(calculatorExpression)
                        if (result == null) {
                            error = "أدخل عملية بسيطة مثل 125+20"
                        } else {
                            amount = result
                            showCalculator = false
                            error = null
                        }
                    }
                ) { Text("استخدام الناتج") }
            },
            dismissButton = { TextButton(onClick = { showCalculator = false }) { Text("إلغاء") } }
        )
    }

    if (showCashBoxDialog) {
        var newBoxName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCashBoxDialog = false },
            title = { Text("إضافة صندوق نقدي") },
            text = {
                OutlinedTextField(
                    newBoxName,
                    { newBoxName = it },
                    label = { Text("اسم الصندوق") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    enabled = newBoxName.isNotBlank(),
                    onClick = {
                        if (LicenseVerifier.requireWriteAccess(context)) scope.launch {
                            val name = newBoxName.trim()
                            db.accountingDao().insertCashBox(CashBoxEntity(name = name, currency = currency))
                            cashBox = name
                            showCashBoxDialog = false
                        }
                    }
                ) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showCashBoxDialog = false }) { Text("إلغاء") } }
        )
    }
}

private fun debtAdjustmentEntries(
    account: AccountEntity,
    amount: BigDecimal,
    side: String,
    currency: String,
    description: String,
    dateMillis: Long,
    updatedAt: Long,
    deviceId: String,
    operationId: String
): List<LedgerEntryEntity> {
    val accountDebit = if (side == "عليه") amount else BigDecimal.ZERO
    val accountCredit = if (side == "له") amount else BigDecimal.ZERO
    return listOf(
        LedgerEntryEntity(
            kind = "مديونية",
            accountName = account.name,
            accountId = account.syncId,
            amount = amount,
            currency = currency,
            description = description,
            debit = accountDebit,
            credit = accountCredit,
            dateMillis = dateMillis,
            updatedAt = updatedAt,
            deviceId = deviceId,
            operationId = operationId
        ),
        LedgerEntryEntity(
            kind = "مقابل مديونية",
            accountName = "أرصدة أولية وتسويات",
            counterpartyName = account.name,
            amount = amount,
            currency = currency,
            description = description,
            debit = accountCredit,
            credit = accountDebit,
            dateMillis = dateMillis,
            updatedAt = updatedAt,
            deviceId = deviceId,
            operationId = operationId
        )
    )
}

@Composable
private fun AccountBalanceCard(card: AccountCard, accounts: List<AccountEntity>, entries: List<LedgerEntryEntity>, onClick: () -> Unit) {
    val context = LocalContext.current
    val baseCurrency = context.getSharedPreferences("meyar_currencies", android.content.Context.MODE_PRIVATE)
        .getString("base", "YER") ?: "YER"
    val currencySuffix = currencyShortSuffix(baseCurrency)
    val baseEntries = entries.filter { !it.deleted && it.currency == baseCurrency }
    val uniqueNames = accounts.groupingBy { it.name }.eachCount().filterValues { it == 1 }.keys
    fun balanceFor(type: String): BigDecimal {
        val matchingAccounts = accounts.filter { it.type == type }
        val accountIds = matchingAccounts.map { it.syncId }.toSet()
        val names = matchingAccounts.map { it.name }.filter { it in uniqueNames }.toSet()
        val matchingEntries = baseEntries.filter {
            it.accountId in accountIds || (it.accountId == null && it.accountName in names)
        }
        return Money.sumExact(matchingAccounts.map { it.openingBalance })
            .add(Money.netExact(matchingEntries.map { it.debit }, matchingEntries.map { it.credit }))
    }
    fun accountBalance(account: AccountEntity): BigDecimal {
        val accountEntries = baseEntries.filter { entryMatchesAccount(it, account, uniqueNames) }
        return preciseBalance(account.openingBalance, accountEntries)
    }

    val debtAccounts = accounts.filter { it.type == "ديون" || it.type == "الديون" ||
        (it.type == "عميل" && accountBalance(it) > BigDecimal.ZERO) ||
        (it.type == "مورد" && accountBalance(it) < BigDecimal.ZERO)
    }
    val expenseRows = baseEntries.filter { it.kind.contains("صرف") || it.kind.contains("مصروف") }
    val expenseDebitRows = expenseRows.filter { it.debit.signum() > 0 }
    val otherAccounts = accounts.filter {
        it.type !in listOf("عميل", "مورد", "موظف", "ديون", "الديون")
    }
    val total = when (card.title) {
        "العملاء" -> balanceFor("عميل")
        "الموردون" -> balanceFor("مورد")
        "الموظفون" -> balanceFor("موظف")
        "الديون" -> accounts.sumOf { account ->
            when (account.type) {
                "عميل" -> accountBalance(account).coerceAtLeast(BigDecimal.ZERO)
                "مورد" -> accountBalance(account).negate().coerceAtLeast(BigDecimal.ZERO)
                "ديون", "الديون" -> accountBalance(account).coerceAtLeast(BigDecimal.ZERO)
                else -> BigDecimal.ZERO
            }
        }
        "الصرفيات" -> if (expenseDebitRows.isNotEmpty()) {
            Money.sumExact(expenseDebitRows.map { it.debit })
        } else {
            Money.sumExact(expenseRows.map { it.amount })
        }
        else -> Money.sumExact(otherAccounts.map { accountBalance(it) })
            .takeIf { otherAccounts.isNotEmpty() }
            ?: Money.sumExact(baseEntries.filter { it.debit.signum() > 0 }.map { it.debit })
    }
    val count = when (card.title) {
        "العملاء" -> accounts.count { it.type == "عميل" }
        "الموردون" -> accounts.count { it.type == "مورد" }
        "الموظفون" -> accounts.count { it.type == "موظف" }
        "الديون" -> debtAccounts.size
        "الصرفيات" -> expenseDebitRows.ifEmpty { expenseRows }.size
        else -> otherAccounts.size.takeIf { it > 0 } ?: baseEntries.size
    }
    val formattedValue = "${formatNumber(total)} $currencySuffix"
    val valueFontSize = when {
        formattedValue.length > 14 -> 12.sp
        formattedValue.length > 11 -> 13.sp
        else -> 15.sp
    }
    val isDarkSurface = MaterialTheme.colorScheme.background.red < 0.25f
    val accentColor = when (card.title) {
        "العملاء" -> if (isDarkSurface) Color(0xFF4CE0B3) else Color(0xFF0E624E)
        "الموردون" -> if (isDarkSurface) Color(0xFFF5B546) else Color(0xFFB7791F)
        "الموظفون" -> if (isDarkSurface) Color(0xFF63B8DA) else Color(0xFF1E6B8A)
        "الديون" -> if (isDarkSurface) Color(0xFFFF7A70) else Color(0xFFC0392B)
        "الصرفيات" -> if (isDarkSurface) Color(0xFFFF9A62) else Color(0xFFC05621)
        else -> MaterialTheme.colorScheme.primary
    }
    Card(
        onClick = onClick,
        modifier = Modifier.height(100.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            Modifier.fillMaxSize().padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = accentColor.copy(alpha = 0.13f),
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                MeyarIcons.forAccountCard(card.title),
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(card.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                }
            }
            Text(
                formattedValue,
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.ExtraBold,
                fontSize = valueFontSize,
                maxLines = 1,
                softWrap = false,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = accentColor.copy(alpha = 0.10f)
                ) {
                    Text(
                        "$count سجل",
                        color = accentColor,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Icon(
                    MeyarIcons.ChevronLeft,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun AccountsScreen(
    db: MeyarDatabase,
    onBack: () -> Unit,
    accountType: String? = null,
    showAllAccounts: Boolean = false,
    openAddAccount: Boolean = false,
    onNavigate: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val dao = db.accountingDao()
    val allAccounts by dao.observeAccounts().collectAsState(initial = emptyList())
    val allEntries by dao.observeEntries().collectAsState(initial = emptyList())
    val cashBoxes by dao.observeCashBoxes().collectAsState(initial = emptyList())
    val baseCurrency = remember {
        context.getSharedPreferences("meyar_currencies", android.content.Context.MODE_PRIVATE)
            .getString("base", "YER") ?: "YER"
    }
    val accounts = allAccounts.filter { account ->
        when {
            showAllAccounts -> true
            accountType == "الديون" -> {
                val balance = preciseBalance(account.openingBalance, allEntries.filter {
                    it.accountId == account.syncId ||
                        (it.accountId == null && it.accountName == account.name &&
                            allAccounts.count { row -> row.name == account.name } == 1)
                })
                account.type == "ديون" || account.type == "الديون" ||
                    (account.type == "عميل" && balance.signum() > 0) ||
                    (account.type == "مورد" && balance.signum() < 0)
            }
            accountType == null -> account.type == "عميل"
            else -> account.type == accountType
        }
    }
    var showAdd by remember { mutableStateOf(openAddAccount) }
    var selectedAccountId by remember { mutableStateOf<Long?>(null) }
    var editingAccount by remember { mutableStateOf<AccountEntity?>(null) }
    var search by remember { mutableStateOf("") }
    var deleting by remember { mutableStateOf<AccountEntity?>(null) }
    var showFilters by remember { mutableStateOf(true) }
    var showSearch by remember { mutableStateOf(false) }
    var period by remember { mutableStateOf("الكل") }
    var sortBy by remember { mutableStateOf("التاريخ") }
    var descending by remember { mutableStateOf(true) }
    var selectedCurrency by remember { mutableStateOf(baseCurrency) }
    var filterByCurrency by remember { mutableStateOf(false) }
    var offset by remember { mutableStateOf(0) }
    var customFrom by remember { mutableStateOf<Long?>(null) }
    var customTo by remember { mutableStateOf<Long?>(null) }
    var voucherFor by remember { mutableStateOf<AccountEntity?>(null) }
    var pendingMessage by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    var selectedAccountIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var showBulkDeleteConfirm by remember { mutableStateOf(false) }
    var showFabQuickActions by remember { mutableStateOf(false) }
    var quickMenuForAccountId by remember { mutableStateOf<Long?>(null) }
    var showPaymentReminderInfo by remember { mutableStateOf(false) }
    var lockedSyncIds by remember { mutableStateOf(AccountLockPrefs.getLockedIds(context)) }
    val scope = rememberCoroutineScope()
    val selectedAccount = accounts.firstOrNull { it.id == selectedAccountId }

    if (selectedAccount != null) {
        AccountDetailsScreen(db, selectedAccount, onBack = { selectedAccountId = null }, onNavigate = onNavigate)
        return
    }
    voucherFor?.let { target ->
        VoucherScreen(db, "سند قبض", onBack = { voucherFor = null }, initialAccount = target)
        return
    }
    fun entriesOf(account: AccountEntity) = allEntries.filter {
        it.accountId == account.syncId ||
            (it.accountId == null && it.accountName == account.name &&
                allAccounts.count { row -> row.name == account.name } == 1)
    }
    val displayRange = computeDisplayDateRange(period, offset, customFrom, customTo)
    val filterByDateRange = period != "الكل" || customFrom != null || customTo != null
    fun filteredEntriesOf(account: AccountEntity) = entriesOf(account).filter { entry ->
        val matchesDate = !filterByDateRange || entry.dateMillis in displayRange.first..displayRange.second
        val matchesCurrency = !filterByCurrency || entry.currency == selectedCurrency
        matchesDate && matchesCurrency
    }
    fun balanceText(account: AccountEntity): String {
        val relevant = entriesOf(account).filter { !filterByCurrency || it.currency == selectedCurrency }
        val m = relevant.groupBy { it.currency }
            .mapValues { (_, r) -> r.fold(BigDecimal.ZERO) { sum, e -> sum + e.debit - e.credit } }.toMutableMap()
        if (account.openingBalance.signum() != 0 && (!filterByCurrency || selectedCurrency == baseCurrency)) {
            m[baseCurrency] = (m[baseCurrency] ?: BigDecimal.ZERO) + account.openingBalance
        }
        return m.filterValues { it.signum() != 0 }.entries
            .joinToString(" | ") { "${formatAmountEn(it.value.abs())} ${currencyShortSuffix(it.key)} ${if (it.value.signum() > 0) "عليه" else "له"}" }
            .ifBlank { "0" }
    }
    fun netForSummary(account: AccountEntity): BigDecimal {
        val targetCurrency = selectedCurrency
        val opening = if (targetCurrency == baseCurrency) account.openingBalance else BigDecimal.ZERO
        return preciseBalance(
            opening,
            entriesOf(account).filter {
                it.currency == targetCurrency &&
                    (!filterByDateRange || it.dateMillis in displayRange.first..displayRange.second)
            }
        )
    }
    val visibleAccounts = accounts.filter {
        search.isBlank() || it.name.contains(search.trim(), ignoreCase = true) ||
            it.phone.contains(search.trim(), ignoreCase = true)
    }.let { list ->
        val sorted = when (sortBy) {
            "الرصيد" -> list.sortedBy { netForSummary(it) }
            "عدد العمليات" -> list.sortedBy { filteredEntriesOf(it).size }
            "التاريخ" -> list.sortedBy { account -> entriesOf(account).maxOfOrNull { it.dateMillis } ?: account.updatedAt }
            else -> list.sortedBy { it.name }
        }
        if (descending) sorted.reversed() else sorted
    }

    val title = when (accountType) {
        "مورد" -> "الموردين"
        "موظف" -> "الموظفين"
        "الديون" -> "الديون"
        else -> if (showAllAccounts) "دليل الحسابات" else "العملاء"
    }
    val addLabel = when (accountType) {
        "مورد" -> "مورد جديد"
        "موظف" -> "موظف جديد"
        "الديون" -> "حساب مديونية جديد"
        else -> "عميل جديد"
    }
    val availableCurrencies = (getConfiguredCurrencies(context) + allEntries.map { it.currency }).distinct().sorted()
    val allVisibleSelected = visibleAccounts.isNotEmpty() && visibleAccounts.all { it.id in selectedAccountIds }
    val nets = visibleAccounts.map { netForSummary(it) }
    val totalOwed = nets.filter { it.signum() > 0 }.fold(BigDecimal.ZERO) { a, b -> a + b }
    val totalDue = nets.filter { it.signum() < 0 }.fold(BigDecimal.ZERO) { a, b -> a + b.abs() }

    fun handleQuickAction(action: String, target: AccountEntity? = null) {
        when (action) {
            "سند جديد" -> if (target != null) voucherFor = target else onNavigate("سند جديد")
            "فاتورة جديدة" -> onNavigate("فاتورة جديدة")
            "مردود جديد" -> onNavigate("الفواتير والكاشير")
            "حوالة جديدة" -> onNavigate("حوالة جديدة")
            "صرف عملات" -> onNavigate("صرف عملات")
            "عرض سعر" -> onNavigate("عروض الأسعار")
            "طلبية جديدة" -> onNavigate("الطلبيات")
            "اضافة تنبيه سداد" -> showPaymentReminderInfo = true
        }
    }

    @Composable
    fun AccountsSelectionBar() {
        SelectionActionBar(
            selectedCount = selectedAccountIds.size,
            allSelected = allVisibleSelected,
            onToggleSelectAll = {
                selectedAccountIds = if (allVisibleSelected) {
                    selectedAccountIds - visibleAccounts.map { it.id }.toSet()
                } else {
                    selectedAccountIds + visibleAccounts.map { it.id }.toSet()
                }
            },
            onDelete = { showBulkDeleteConfirm = true },
            onMessageOrShare = {
                val chosen = visibleAccounts.filter { it.id in selectedAccountIds }
                if (chosen.size == 1 && chosen.first().phone.isNotBlank()) {
                    val acc = chosen.first()
                    openAccountMessageComposer(context, acc.phone, acc.name, acc.messageMethod)
                } else {
                    val summary = chosen.joinToString("\n") { "${it.name} — ${it.phone} — ${balanceText(it)}" }
                    shareText(context, "الحسابات المحددة", summary)
                }
            },
            onLock = {
                val chosenSyncIds = visibleAccounts.filter { it.id in selectedAccountIds }.map { it.syncId }
                lockedSyncIds = AccountLockPrefs.toggleLocks(context, chosenSyncIds)
                val nowLocked = chosenSyncIds.any { it in lockedSyncIds }
                android.widget.Toast.makeText(
                    context,
                    if (nowLocked) "تم قفل الحسابات المحددة" else "تم فتح قفل الحسابات المحددة",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            },
            onTransfer = { onNavigate("حوالة جديدة") },
            onPrint = {
                val rows = visibleAccounts.filter { it.id in selectedAccountIds }.map { it.name to balanceText(it) }
                printHtmlDocument(context, "الحسابات المحددة", documentHtml("الحسابات المحددة", rows))
            },
            onClose = { selectedAccountIds = emptySet() }
        )
    }

    Scaffold(
        topBar = {
            MeyarScreenTopBar(
                title = title,
                onBack = onBack,
                onSearchClick = { showSearch = !showSearch },
                onPrintClick = {
                    val rows = visibleAccounts.map { it.name to balanceText(it) }
                    printHtmlDocument(context, title, documentHtml(title, rows))
                },
                onFilterClick = { showFilters = !showFilters }
            )
        },
        bottomBar = {
            BottomSummaryBar(
                owed = totalOwed,
                due = totalDue,
                currencySuffix = currencyShortSuffix(selectedCurrency),
                trailingActionIcon = AppIcons.Add,
                trailingActionDescription = addLabel,
                trailingActionInCircle = true,
                onTrailingActionClick = {
                    editingAccount = null
                    showAdd = true
                },
                menuContent = { expanded, onDismiss ->
                    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
                        DropdownMenuItem(text = { Text(addLabel) }, onClick = { onDismiss(); editingAccount = null; showAdd = true })
                        DropdownMenuItem(text = { Text("تحديد الكل") }, onClick = {
                            onDismiss()
                            selectedAccountIds = visibleAccounts.map { it.id }.toSet()
                        })
                        DropdownMenuItem(text = { Text("طباعة القائمة") }, onClick = {
                            onDismiss()
                            val rows = visibleAccounts.map { it.name to balanceText(it) }
                            printHtmlDocument(context, title, documentHtml(title, rows))
                        })
                        DropdownMenuItem(text = { Text("مشاركة القائمة") }, onClick = {
                            onDismiss()
                            val summary = visibleAccounts.joinToString("\n") { "${it.name} — ${balanceText(it)}" }
                            shareText(context, title, summary.ifBlank { "لا توجد حسابات" })
                        })
                        DropdownMenuItem(text = { Text(if (showFilters) "إخفاء الفلاتر" else "إظهار الفلاتر") }, onClick = {
                            onDismiss()
                            showFilters = !showFilters
                        })
                    }
                }
            )
        },
        floatingActionButton = {
            Box {
                FloatingActionButton(
                    onClick = { showFabQuickActions = true },
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(
                        imageVector = AppIcons.Add,
                        contentDescription = "إضافة سريعة",
                        modifier = Modifier.size(28.dp)
                    )
                }
                DropdownMenu(
                    expanded = showFabQuickActions,
                    onDismissRequest = { showFabQuickActions = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(addLabel, fontWeight = FontWeight.Bold) },
                        onClick = {
                            showFabQuickActions = false
                            editingAccount = null
                            showAdd = true
                        }
                    )
                    HorizontalDivider()
                    listOf(
                        "سند جديد",
                        "فاتورة جديدة",
                        "مردود جديد",
                        "حوالة جديدة",
                        "صرف عملات",
                        "عرض سعر",
                        "طلبية جديدة",
                        "اضافة تنبيه سداد"
                    ).forEach { label ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = {
                                showFabQuickActions = false
                                handleQuickAction(label)
                            }
                        )
                    }
                }
            }
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            if (showSearch) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("ابحث بالاسم أو رقم الهاتف") },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                    singleLine = true
                )
            }

            if (showFilters) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(top = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PeriodRadioRow(
                            selectedPeriod = period,
                            onSelect = {
                                period = it
                                offset = 0
                                customFrom = null
                                customTo = null
                            }
                        )
                        SortOrderRow(
                            sortBy = sortBy,
                            sortOptions = listOf("التاريخ", "الاسم", "الرصيد", "عدد العمليات"),
                            onSortByChange = { sortBy = it },
                            descending = descending,
                            onDescendingChange = { descending = it }
                        )
                        CurrencyFilterRow(
                            currencies = availableCurrencies,
                            selectedCurrency = selectedCurrency,
                            onCurrencySelect = { selectedCurrency = it },
                            filterByCurrency = filterByCurrency,
                            onFilterByCurrencyChange = { filterByCurrency = it }
                        )
                        if (selectedAccountIds.isNotEmpty()) {
                            AccountsSelectionBar()
                        }
                        Spacer(Modifier.height(2.dp))
                        DateRangeBar(
                            fromMillis = displayRange.first,
                            toMillis = displayRange.second,
                            onPickFrom = {
                                showDatePicker(context, displayRange.first, isEndOfDay = false) { picked ->
                                    customFrom = picked
                                }
                            },
                            onPickTo = {
                                showDatePicker(context, displayRange.second, isEndOfDay = true) { picked ->
                                    customTo = picked
                                }
                            },
                            onPrevPeriod = {
                                if (period == "الكل") period = "شهري"
                                customFrom = null; customTo = null
                                offset -= 1
                            },
                            onNextPeriod = {
                                if (period == "الكل") period = "شهري"
                                customFrom = null; customTo = null
                                offset += 1
                            }
                        )
                    }
                }
            } else if (selectedAccountIds.isNotEmpty()) {
                AccountsSelectionBar()
            }

            if (visibleAccounts.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        if (search.isBlank()) "لا توجد حسابات بعد" else "لا توجد حسابات مطابقة",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    Modifier.weight(1f).fillMaxWidth().padding(horizontal = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 84.dp)
                ) {
                    items(visibleAccounts, key = { it.id }) { account ->
                        val mine = filteredEntriesOf(account)
                        val displayBalance = netForSummary(account)
                        val isSelected = account.id in selectedAccountIds
                        val isLocked = account.syncId in lockedSyncIds
                        val cardBg = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
                        val textPrimary = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        val textSecondary = if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                        val iconTint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                        val balanceColor = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else if (displayBalance.signum() < 0) {
                            CreditColor
                        } else {
                            DebitColor
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    onClick = {
                                        if (selectedAccountIds.isNotEmpty()) {
                                            selectedAccountIds = if (isSelected) selectedAccountIds - account.id else selectedAccountIds + account.id
                                        } else {
                                            selectedAccountId = account.id
                                        }
                                    },
                                    onLongClick = {
                                        selectedAccountIds = if (isSelected) selectedAccountIds - account.id else selectedAccountIds + account.id
                                    }
                                ),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = cardBg),
                            border = if (isSelected) null else BorderStroke(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)),
                            elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 3.dp else 1.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Large circular phone call button on the right (first item in RTL)
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSelected) {
                                                MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.22f)
                                            } else if (account.phone.isNotBlank()) {
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                            } else {
                                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                            }
                                        )
                                        .border(
                                            1.5.dp,
                                            if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.6f)
                                            else if (account.phone.isNotBlank()) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                                            else Color.Transparent,
                                            CircleShape
                                        )
                                        .clickable(enabled = account.phone.isNotBlank()) {
                                            context.startActivity(Intent(Intent.ACTION_DIAL, android.net.Uri.parse("tel:${account.phone}")))
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Phone,
                                        contentDescription = "اتصال",
                                        tint = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else if (account.phone.isNotBlank()) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                        },
                                        modifier = Modifier.size(26.dp)
                                    )
                                }

                                // 3-row info & action block matching screenshots 1, 4, 5
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    // Top row: Name (right) + Balance (left)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                account.name,
                                                color = textPrimary,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (isLocked) {
                                                Icon(
                                                    imageVector = AppIcons.LockSmall,
                                                    contentDescription = "حساب مقفل",
                                                    tint = iconTint,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            formatAmountEn(displayBalance.abs()),
                                            color = balanceColor,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            maxLines = 1
                                        )
                                    }

                                    // Middle row: Credit limit
                                    Text(
                                        "سقف المديونية: ${formatAmountEn(account.creditLimit)}",
                                        color = textSecondary,
                                        fontSize = 11.sp,
                                        maxLines = 1
                                    )

                                    // Bottom row: Phone (right) | Op count pill + Red ID (center) | +, Chat, Edit (left)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Text(
                                                account.phone.ifBlank { "—" },
                                                color = textPrimary,
                                                fontSize = 12.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            modifier = Modifier.padding(horizontal = 4.dp)
                                        ) {
                                            Text(
                                                account.id.toString(),
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else DebitColor,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(
                                                        if (isSelected) MaterialTheme.colorScheme.onPrimary
                                                        else MaterialTheme.colorScheme.primary
                                                    )
                                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    mine.size.toString(),
                                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimary,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp
                                                )
                                            }
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box {
                                                Box(
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.25f)
                                                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                                        )
                                                        .clickable { quickMenuForAccountId = account.id },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = AppIcons.Add,
                                                        contentDescription = "إجراء جديد",
                                                        tint = iconTint,
                                                        modifier = Modifier.size(19.dp)
                                                    )
                                                }
                                                AccountQuickActionsPopup(
                                                    expanded = quickMenuForAccountId == account.id,
                                                    onDismiss = { quickMenuForAccountId = null },
                                                    onSelect = { action -> handleQuickAction(action, account) }
                                                )
                                            }

                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .clickable {
                                                        openAccountMessageComposer(context, account.phone, account.name, account.messageMethod)
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = AppIcons.Chat,
                                                    contentDescription = "مراسلة",
                                                    tint = iconTint,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }

                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .clickable {
                                                        editingAccount = account
                                                        showAdd = true
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = AppIcons.Edit,
                                                    contentDescription = "تعديل",
                                                    tint = iconTint,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (showBulkDeleteConfirm) {
        val chosen = accounts.filter { it.id in selectedAccountIds }
        val blocked = chosen.count { account -> allEntries.any { it.accountId == account.syncId || (it.accountId == null && it.accountName == account.name) } }
        AlertDialog(
            onDismissRequest = { showBulkDeleteConfirm = false },
            title = { Text("حذف الحسابات المحددة؟") },
            text = { Text(if (blocked == 0) "سيتم حذف ${chosen.size} حساباً من القائمة." else "يوجد $blocked حساباً مرتبطاً بعمليات؛ لن تُحذف الحسابات التي لها عمليات.") },
            confirmButton = {
                TextButton(onClick = {
                    showBulkDeleteConfirm = false
                    if (LicenseVerifier.requireWriteAccess(context)) scope.launch {
                        chosen.filterNot { account -> allEntries.any { it.accountId == account.syncId || (it.accountId == null && it.accountName == account.name) } }
                            .forEach { account -> dao.upsertAccount(account.copy(deleted = true, updatedAt = System.currentTimeMillis(), deviceId = com.meyarpro.app.cloud.DeviceIdentity.get(context))) }
                        selectedAccountIds = emptySet()
                    }
                }) { Text("حذف", color = DebitColor) }
            },
            dismissButton = { TextButton(onClick = { showBulkDeleteConfirm = false }) { Text("إلغاء") } }
        )
    }
    if (showPaymentReminderInfo) {
        AlertDialog(
            onDismissRequest = { showPaymentReminderInfo = false },
            title = { Text("تنبيه سداد") },
            text = { Text("يمكنك تسجيل تذكير السداد من تفاصيل الحساب. لم تتضمن ملفات المشروع المرفوعة شاشة مستقلة لإدارة التنبيهات.") },
            confirmButton = { TextButton(onClick = { showPaymentReminderInfo = false }) { Text("حسناً") } }
        )
    }
    deleting?.let { account ->
        val count = allEntries.count { it.accountId == account.syncId || (it.accountId == null && it.accountName == account.name) }
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("حذف ${account.name}؟") },
            text = { Text(if (count > 0) "لا يمكن حذف حساب عليه $count عملية. احذف عملياته أولاً." else "سيتم حذف الحساب نهائياً من القائمة.") },
            confirmButton = {
                if (count == 0) TextButton(onClick = {
                    deleting = null
                    if (LicenseVerifier.requireWriteAccess(context)) scope.launch {
                        db.accountingDao().upsertAccount(
                            account.copy(
                                deleted = true,
                                updatedAt = System.currentTimeMillis(),
                                deviceId = com.meyarpro.app.cloud.DeviceIdentity.get(context)
                            )
                        )
                    }
                }) { Text("حذف", color = Color.Red) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(if (count > 0) "حسناً" else "إلغاء") } }
        )
    }
    if (showAdd) AccountDialog(
        onDismiss = { showAdd = false; editingAccount = null },
        defaultType = editingAccount?.type ?: accountType ?: "عميل",
        cashBoxes = cashBoxes,
        existingAccount = editingAccount
    ) { name, phone, type, limit, box, method, timing, opening, notes ->
        if (LicenseVerifier.requireWriteAccess(context)) scope.launch {
            val now = System.currentTimeMillis()
            val deviceId = com.meyarpro.app.cloud.DeviceIdentity.get(context)
            val oldAccount = editingAccount
            val account = if (oldAccount == null) {
                AccountEntity(
                    name = name,
                    phone = phone,
                    type = type,
                    creditLimit = limit,
                    defaultCashBox = box,
                    messageMethod = method,
                    sendTiming = timing,
                    openingBalance = opening,
                    notes = notes,
                    updatedAt = now,
                    deviceId = deviceId
                )
            } else {
                oldAccount.copy(
                    name = name,
                    phone = phone,
                    type = type,
                    creditLimit = limit,
                    defaultCashBox = box,
                    messageMethod = method,
                    sendTiming = timing,
                    openingBalance = opening,
                    notes = notes,
                    updatedAt = now,
                    deviceId = deviceId,
                    operationId = java.util.UUID.randomUUID().toString()
                )
            }
            if (oldAccount == null) dao.insertAccount(account)
            else dao.updateAccountAndReferences(oldAccount.name, account)
            showAdd = false
            editingAccount = null
            if (phone.isNotBlank()) {
                when (timing) {
                    "تلقائي" -> openAccountMessageComposer(context, phone, name, method)
                    "بعد التأكيد" -> pendingMessage = Triple(phone, name, method)
                }
            }
        }
    }
    pendingMessage?.let { (phone, name, method) ->
        AlertDialog(
            onDismissRequest = { pendingMessage = null },
            title = { Text("إرسال رسالة") },
            text = { Text("تم حفظ الحساب. هل تريد فتح تطبيق $method لإرسال رسالة إلى $name؟") },
            confirmButton = {
                TextButton(onClick = {
                    pendingMessage = null
                    openAccountMessageComposer(context, phone, name, method)
                }) { Text("متابعة") }
            },
            dismissButton = { TextButton(onClick = { pendingMessage = null }) { Text("إلغاء") } }
        )
    }
}

private fun openAccountMessageComposer(
    context: android.content.Context,
    phone: String,
    accountName: String,
    method: String
) {
    val message = "مرحباً $accountName، تم تسجيل حسابك في معيار برو."
    val intent = when (method) {
        "SMS" -> Intent(Intent.ACTION_SENDTO, android.net.Uri.parse("smsto:$phone"))
            .putExtra("sms_body", message)
        "واتساب" -> {
            val digits = phone.filter(Char::isDigit)
            if (digits.isBlank()) {
                android.widget.Toast.makeText(context, "أدخل رقم هاتف دولياً لفتح واتساب.", android.widget.Toast.LENGTH_LONG).show()
                return
            }
            Intent(
                Intent.ACTION_VIEW,
                android.net.Uri.parse("https://wa.me/$digits?text=${android.net.Uri.encode(message)}")
            )
        }
        else -> {
            android.widget.Toast.makeText(
                context,
                "خدمة فوري غير مهيأة على هذا الجهاز؛ لم يتم إرسال أي رسالة.",
                android.widget.Toast.LENGTH_LONG
            ).show()
            return
        }
    }
    try {
        context.startActivity(intent)
    } catch (error: android.content.ActivityNotFoundException) {
        android.widget.Toast.makeText(
            context,
            "لا يوجد تطبيق مناسب لإرسال الرسالة: ${error.message.orEmpty()}",
            android.widget.Toast.LENGTH_LONG
        ).show()
    }
}

@Composable
private fun AccountDialog(
    onDismiss: () -> Unit,
    defaultType: String = "عميل",
    cashBoxes: List<CashBoxEntity> = emptyList(),
    existingAccount: AccountEntity? = null,
    onSave: (String, String, String, BigDecimal, String, String, String, BigDecimal, String) -> Unit
) {
    val context = LocalContext.current
    var name by remember(existingAccount) { mutableStateOf(existingAccount?.name ?: "") }
    var phone by remember(existingAccount) { mutableStateOf(existingAccount?.phone ?: "") }
    val type = existingAccount?.type ?: defaultType
    var limit by remember(existingAccount) { mutableStateOf(existingAccount?.creditLimit?.toString().orEmpty()) }
    var box by remember(existingAccount) { mutableStateOf(existingAccount?.defaultCashBox ?: "") }
    var method by remember(existingAccount) { mutableStateOf(existingAccount?.messageMethod ?: "واتساب") }
    var timing by remember(existingAccount) { mutableStateOf(existingAccount?.sendTiming ?: "بعد التأكيد") }
    var opening by remember(existingAccount) { mutableStateOf(existingAccount?.openingBalance?.toString().orEmpty()) }
    var notes by remember(existingAccount) { mutableStateOf(existingAccount?.notes ?: "") }
    var creditLimitEnabled by remember(existingAccount) {
        mutableStateOf(existingAccount != null && existingAccount.creditLimit > BigDecimal.ZERO)
    }
    var openingEnabled by remember(existingAccount) {
        mutableStateOf(existingAccount != null && existingAccount.openingBalance.compareTo(BigDecimal.ZERO) != 0)
    }
    var showCashBoxes by remember { mutableStateOf(false) }
    var showExplanation by remember { mutableStateOf(false) }
    val contactPicker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val uri = result.data?.data ?: return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER
                ),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    name = cursor.getString(
                        cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                    ).orEmpty()
                    phone = cursor.getString(
                        cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
                    ).orEmpty()
                }
            }
        }.onFailure {
            android.widget.Toast.makeText(context, "تعذر قراءة جهة الاتصال: ${it.message.orEmpty()}", android.widget.Toast.LENGTH_LONG).show()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.92f).widthIn(max = 440.dp).heightIn(max = 660.dp),
            shape = RoundedCornerShape(24.dp),
            tonalElevation = 8.dp,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                Text(
                    if (existingAccount == null) "إضافة حساب جديد" else "تعديل الحساب",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false).padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AccountInput(
                                value = name,
                                onValueChange = { name = it },
                                label = "الاسم",
                                enabled = existingAccount == null,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                enabled = existingAccount == null,
                                onClick = {
                                    if (context.checkSelfPermission(android.Manifest.permission.READ_CONTACTS) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                                        contactPicker.launch(null)
                                    } else {
                                        contactsPermission.launch(android.Manifest.permission.READ_CONTACTS)
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) { Text("♙", fontSize = 18.sp, color = MaterialTheme.colorScheme.primary) }
                        }
                        if (existingAccount != null) {
                            Text("اسم الحساب مرتبط بالحركات السابقة ولا يمكن تغييره هنا.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                        }
                    }
                    item { AccountInput(phone, { phone = normalizeNumericInput(it) }, "رقم التلفون", keyboardType = KeyboardType.Phone) }
                    item {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("إضافة سقف مديونية", fontSize = 13.sp)
                                Text("تحديد الحد الائتماني للحساب", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                            }
                            Switch(checked = creditLimitEnabled, onCheckedChange = { creditLimitEnabled = it })
                        }
                    }
                    if (creditLimitEnabled) {
                        item {
                            AccountInput(
                                limit,
                                { limit = normalizeNumericInput(it) },
                                "سقف المديونية",
                                keyboardType = KeyboardType.Decimal
                            )
                        }
                    }
                    item {
                        Box {
                            OutlinedTextField(
                                value = box,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("الصندوق النقدي الافتراضي") },
                                trailingIcon = { Text("⌄", color = MaterialTheme.colorScheme.primary) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = accountFieldColors()
                            )
                            Box(Modifier.matchParentSize()) {
                                TextButton(
                                    onClick = { showCashBoxes = true },
                                    modifier = Modifier.fillMaxSize()
                                ) { }
                            }
                            DropdownMenu(
                                expanded = showCashBoxes,
                                onDismissRequest = { showCashBoxes = false }
                            ) {
                                cashBoxes.forEach { cashBox ->
                                    DropdownMenuItem(
                                        text = { Text("${cashBox.name} • ${cashBox.currency}") },
                                        onClick = {
                                            box = cashBox.name
                                            showCashBoxes = false
                                        }
                                    )
                                }
                                DropdownMenuItem(text = { Text("بدون صندوق افتراضي") }, onClick = {
                                    box = ""
                                    showCashBoxes = false
                                })
                            }
                        }
                    }
                    item { Text("طريقة إرسال الرسائل", fontWeight = FontWeight.SemiBold, fontSize = 13.sp) }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            listOf("SMS", "واتساب", "فوري").forEach { channel ->
                                FilterChip(
                                    selected = method == channel,
                                    onClick = { method = channel },
                                    label = { Text(channel, fontSize = 12.sp) }
                                )
                            }
                        }
                    }
                    item { Text("إرسال الرسائل بعد الحفظ", fontWeight = FontWeight.SemiBold, fontSize = 13.sp) }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            listOf("تلقائي", "بعد التأكيد", "لا ترسل").forEach { option ->
                                FilterChip(
                                    selected = timing == option,
                                    onClick = { timing = option },
                                    label = { Text(option, fontSize = 11.sp) }
                                )
                            }
                        }
                    }
                    item {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("إضافة رصيد افتتاحي", Modifier.weight(1f), fontSize = 13.sp)
                            Switch(checked = openingEnabled, onCheckedChange = { openingEnabled = it })
                        }
                    }
                    if (openingEnabled) {
                        item {
                            AccountInput(
                                opening,
                                { opening = normalizeNumericInput(it) },
                                "الرصيد الافتتاحي",
                                keyboardType = KeyboardType.Decimal
                            )
                        }
                    }
                    item {
                        AccountInput(
                            notes,
                            { notes = it },
                            "ملاحظة",
                            minLines = 2
                        )
                    }
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { showExplanation = true }) { Text("شرح") }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text("إلغاء", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    Button(
                        enabled = name.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        onClick = {
                            onSave(
                                name.trim(),
                                phone.trim(),
                                type,
                                if (creditLimitEnabled) parseLocalizedDecimal(limit) ?: BigDecimal.ZERO else BigDecimal.ZERO,
                                box.trim(),
                                method.trim(),
                                timing.trim(),
                                if (openingEnabled) parseLocalizedDecimal(opening) ?: BigDecimal.ZERO else BigDecimal.ZERO,
                                notes.trim()
                            )
                        }
                    ) { Text("حفظ") }
                }
            }
        }
    }

    if (showExplanation) {
        AlertDialog(
            onDismissRequest = { showExplanation = false },
            title = { Text("شرح إضافة الحساب") },
            text = { Text("يسجل الحساب بالرصيد الافتتاحي ويصبح متاحاً في سندات الحركات والفواتير.") },
            confirmButton = { TextButton(onClick = { showExplanation = false }) { Text("حسناً") } }
        )
    }
}

@Composable
private fun AccountInput(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    enabled: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    minLines: Int = 1
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 13.sp) },
        modifier = modifier,
        enabled = enabled,
        minLines = minLines,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(14.dp),
        colors = accountFieldColors()
    )
}

@Composable
private fun accountFieldColors() = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
    focusedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.04f),
    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun AccountDetailsScreen(db: MeyarDatabase, account: AccountEntity, onBack: () -> Unit, onNavigate: (String) -> Unit = {}) {
    val context = LocalContext.current
    val dao = db.accountingDao()
    val entries by dao.observeEntriesForAccountId(account.syncId, account.name).collectAsState(initial = emptyList())
    val prefs = remember { context.getSharedPreferences("meyar_settings", android.content.Context.MODE_PRIVATE) }
    val showAccountStatement = prefs.getBoolean("account_statement", true)
    val showDate = prefs.getBoolean("voucher_show_date", true)
    val showCurrency = prefs.getBoolean("voucher_show_currency", true)
    val showOpeningBalance = prefs.getBoolean("opening_balance", true)
    val currencies = getConfiguredCurrencies(context)
    val baseCurrency = context.getSharedPreferences("meyar_currencies", android.content.Context.MODE_PRIVATE)
        .getString("base", "YER") ?: "YER"
    var currencyFilter by remember { mutableStateOf(currencies.firstOrNull() ?: "YER") }
    var period by remember { mutableStateOf("الكل") }
    var offset by remember { mutableStateOf(0) }
    var fromDate by remember { mutableStateOf<Long?>(null) }
    var toDate by remember { mutableStateOf<Long?>(null) }
    var showPreviousBalance by remember { mutableStateOf(false) }
    var showFilters by remember { mutableStateOf(true) }
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedEntryIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var showAddMovement by remember { mutableStateOf(false) }
    var showDetailActions by remember { mutableStateOf(false) }
    var showEditUnavailable by remember { mutableStateOf(false) }
    var voucherForAccount by remember { mutableStateOf(false) }

    if (voucherForAccount) {
        VoucherScreen(db, "سند قبض", onBack = { voucherForAccount = false }, initialAccount = account)
        return
    }

    val displayRange = computeDisplayDateRange(period, offset, fromDate, toDate)
    val filterByDate = period != "الكل" || fromDate != null || toDate != null

    val currencyEntries = entries.filter { it.currency == currencyFilter }
    val filteredEntries = currencyEntries.filter { entry ->
        val matchesDate = !filterByDate || entry.dateMillis in displayRange.first..displayRange.second
        val term = searchQuery.trim()
        val matchesSearch = term.isBlank() ||
            entry.kind.contains(term, true) ||
            entry.description.contains(term, true) ||
            entry.amount.toPlainString().contains(term, true)
        matchesDate && matchesSearch
    }.sortedByDescending { it.dateMillis }

    val opening = if (showOpeningBalance && currencyFilter == baseCurrency) account.openingBalance else BigDecimal.ZERO
    val currentBalance = preciseBalance(opening, currencyEntries)
    val priorCutoff = if (filterByDate) displayRange.first else null
    val previousBalance = if (priorCutoff == null) opening else preciseBalance(
        opening,
        currencyEntries.filter { it.dateMillis < priorCutoff }
    )
    val totalDebit = filteredEntries.fold(BigDecimal.ZERO) { total, row -> total.add(row.debit) }
    val totalCredit = filteredEntries.fold(BigDecimal.ZERO) { total, row -> total.add(row.credit) }
    fun balanceAfter(entry: LedgerEntryEntity): BigDecimal {
        val matching = entries.filter {
            it.currency == entry.currency &&
                (it.dateMillis < entry.dateMillis || (it.dateMillis == entry.dateMillis && it.id <= entry.id))
        }
        val initial = if (showOpeningBalance && entry.currency == baseCurrency) account.openingBalance else BigDecimal.ZERO
        return preciseBalance(initial, matching)
    }

    val allSelected = filteredEntries.isNotEmpty() && filteredEntries.all { it.id in selectedEntryIds }

    @Composable
    fun DetailsSelectionBar() {
        SelectionActionBar(
            selectedCount = selectedEntryIds.size,
            allSelected = allSelected,
            onToggleSelectAll = {
                selectedEntryIds = if (allSelected) {
                    selectedEntryIds - filteredEntries.map { it.id }.toSet()
                } else {
                    selectedEntryIds + filteredEntries.map { it.id }.toSet()
                }
            },
            onMessageOrShare = {
                val chosen = filteredEntries.filter { it.id in selectedEntryIds }
                val text = buildString {
                    append("عمليات محددة — ${account.name}\n")
                    chosen.forEach {
                        append("${it.kind} • ${formatAmountEn(it.amount)} ${it.currency} — ${it.description}\n")
                    }
                }
                shareText(context, "عمليات ${account.name}", text)
            },
            onPrint = {
                val rows = filteredEntries.filter { it.id in selectedEntryIds }.map { row ->
                    "${row.kind} • ${formatAmountEn(row.amount)} ${row.currency}" to row.description
                }
                printHtmlDocument(context, "عمليات ${account.name}", documentHtml("عمليات ${account.name}", rows))
            },
            onClose = { selectedEntryIds = emptySet() }
        )
    }

    Scaffold(
        topBar = {
            MeyarScreenTopBar(
                title = account.name,
                onBack = onBack,
                onSearchClick = { showSearch = !showSearch },
                onPrintClick = {
                    val rows = filteredEntries.map { row ->
                        "${row.kind} • ${formatAmountEn(row.amount)} ${row.currency}" to row.description
                    }
                    printHtmlDocument(
                        context,
                        "كشف حساب ${account.name}",
                        documentHtml("كشف حساب ${account.name}", listOf("الرصيد الحالي" to formatAmountEn(currentBalance)) + rows)
                    )
                },
                onFilterClick = { showFilters = !showFilters }
            )
        },
        bottomBar = {
            BottomSummaryBar(
                owed = totalDebit,
                due = totalCredit,
                trailingActionIcon = AppIcons.SwapHoriz,
                trailingActionDescription = "حوالة جديدة",
                trailingActionInCircle = false,
                onTrailingActionClick = { onNavigate("حوالة جديدة") },
                menuContent = { expanded, onDismiss ->
                    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
                        DropdownMenuItem(text = { Text("إضافة مديونية") }, onClick = { onDismiss(); showAddMovement = true })
                        DropdownMenuItem(text = { Text("سند جديد") }, onClick = { onDismiss(); voucherForAccount = true })
                        DropdownMenuItem(text = { Text("تحديد الكل") }, onClick = {
                            onDismiss()
                            selectedEntryIds = filteredEntries.map { it.id }.toSet()
                        })
                        DropdownMenuItem(text = { Text("طباعة الكشف") }, onClick = {
                            onDismiss()
                            val rows = filteredEntries.map { row ->
                                "${row.kind} • ${formatAmountEn(row.amount)} ${row.currency}" to row.description
                            }
                            printHtmlDocument(
                                context,
                                "كشف حساب ${account.name}",
                                documentHtml("كشف حساب ${account.name}", listOf("الرصيد الحالي" to formatAmountEn(currentBalance)) + rows)
                            )
                        })
                        DropdownMenuItem(text = { Text("مشاركة الكشف") }, onClick = {
                            onDismiss()
                            val text = buildString {
                                append("كشف حساب ${account.name}\n")
                                append("الرصيد الحالي: ${formatAmountEn(currentBalance)} $currencyFilter\n")
                                filteredEntries.forEach {
                                    append("${it.kind}: ${formatAmountEn(it.amount)} ${it.currency} — ${it.description}\n")
                                }
                            }
                            shareText(context, "كشف حساب ${account.name}", text)
                        })
                    }
                }
            )
        },
        floatingActionButton = {
            Box {
                FloatingActionButton(
                    onClick = { showDetailActions = true },
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(
                        imageVector = AppIcons.Add,
                        contentDescription = "إضافة عملية",
                        modifier = Modifier.size(28.dp)
                    )
                }
                DropdownMenu(expanded = showDetailActions, onDismissRequest = { showDetailActions = false }) {
                    DropdownMenuItem(text = { Text("إضافة مديونية") }, onClick = { showDetailActions = false; showAddMovement = true })
                    DropdownMenuItem(text = { Text("سند جديد") }, onClick = { showDetailActions = false; voucherForAccount = true })
                    DropdownMenuItem(text = { Text("حوالة جديدة") }, onClick = { showDetailActions = false; onNavigate("حوالة جديدة") })
                    DropdownMenuItem(text = { Text("صرف عملات") }, onClick = { showDetailActions = false; onNavigate("صرف عملات") })
                }
            }
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            if (showSearch) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("ابحث في النوع أو التفاصيل أو المبلغ") },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                    singleLine = true
                )
            }

            if (showAccountStatement) {
                if (showFilters) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(top = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (showCurrency) {
                                CurrencyFilterRow(
                                    currencies = currencies,
                                    selectedCurrency = currencyFilter,
                                    onCurrencySelect = { currencyFilter = it }
                                )
                            }
                            PeriodRadioRow(
                                selectedPeriod = period,
                                options = listOf("شهري", "الكل", "سنوي"),
                                onSelect = {
                                    period = it
                                    offset = 0
                                    fromDate = null
                                    toDate = null
                                },
                                trailingCheckboxLabel = "رصيد سابق",
                                trailingChecked = showPreviousBalance,
                                onTrailingCheckedChange = { showPreviousBalance = it }
                            )
                            if (selectedEntryIds.isNotEmpty()) {
                                DetailsSelectionBar()
                            }
                            DateRangeBar(
                                fromMillis = displayRange.first,
                                toMillis = displayRange.second,
                                onPickFrom = {
                                    showDatePicker(context, displayRange.first, isEndOfDay = false) { picked ->
                                        fromDate = picked
                                    }
                                },
                                onPickTo = {
                                    showDatePicker(context, displayRange.second, isEndOfDay = true) { picked ->
                                        toDate = picked
                                    }
                                },
                                onPrevPeriod = {
                                    if (period == "الكل") period = "شهري"
                                    fromDate = null; toDate = null
                                    offset -= 1
                                },
                                onNextPeriod = {
                                    if (period == "الكل") period = "شهري"
                                    fromDate = null; toDate = null
                                    offset += 1
                                }
                            )
                        }
                    }
                } else if (selectedEntryIds.isNotEmpty()) {
                    DetailsSelectionBar()
                }

                if (showPreviousBalance) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("الرصيد السابق", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                            Text(
                                "${formatAmountEn(previousBalance)} ${currencyShortSuffix(currencyFilter)}",
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                LedgerTableHeader()

                if (filteredEntries.isEmpty()) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(
                            "لا توجد عمليات في الفترة المحددة",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(bottom = 84.dp)
                    ) {
                        items(filteredEntries, key = { it.id }) { entry ->
                            val isDebit = entry.debit > 0.0
                            val running = balanceAfter(entry)
                            val isSelected = entry.id in selectedEntryIds
                            LedgerTransactionRow(
                                entryId = entry.id,
                                kind = entry.kind,
                                amount = entry.amount,
                                isDebit = isDebit,
                                details = entry.description,
                                runningBalance = running,
                                dateMillis = entry.dateMillis,
                                showDate = showDate,
                                isSelected = isSelected,
                                onClick = {
                                    if (selectedEntryIds.isNotEmpty()) {
                                        selectedEntryIds = if (isSelected) selectedEntryIds - entry.id else selectedEntryIds + entry.id
                                    }
                                },
                                onLongClick = {
                                    selectedEntryIds = if (isSelected) selectedEntryIds - entry.id else selectedEntryIds + entry.id
                                },
                                onEdit = { showEditUnavailable = true },
                                onPdf = {
                                    val rows = listOf(
                                        "الحساب" to account.name,
                                        "النوع" to entry.kind,
                                        "المبلغ" to "${formatAmountEn(entry.amount)} ${entry.currency}",
                                        "التفاصيل" to entry.description,
                                        "الرصيد" to formatAmountEn(running),
                                        "التاريخ" to formatDateTimeEn(entry.dateMillis)
                                    )
                                    printHtmlDocument(context, "عملية ${entry.kind}", documentHtml("تفاصيل العملية", rows))
                                },
                                onShare = {
                                    val text = "${entry.kind} — ${account.name}\n${formatAmountEn(entry.amount)} ${entry.currency}\n${entry.description}\n${formatDateTimeEn(entry.dateMillis)}"
                                    shareText(context, "مشاركة العملية", text)
                                }
                            )
                        }
                    }
                }
            } else {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("عرض الحركات مخفي من إعدادات الحسابات.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    if (showEditUnavailable) {
        AlertDialog(
            onDismissRequest = { showEditUnavailable = false },
            title = { Text("تعديل العملية") },
            text = { Text("ملفات المشروع المرفوعة لا تتضمن واجهة تحديث/حذف قيود دفتر الأستاذ؛ لذلك لم أفعّل تعديلًا قد يؤثر على توازن القيد المحاسبي.") },
            confirmButton = { TextButton(onClick = { showEditUnavailable = false }) { Text("حسناً") } }
        )
    }
    if (showAddMovement) {
        var amount by remember { mutableStateOf("") }
        var description by remember { mutableStateOf("") }
        var currency by remember { mutableStateOf(getConfiguredCurrencies(context).first()) }
        var dateMillis by remember { mutableStateOf(System.currentTimeMillis()) }
        var error by remember { mutableStateOf<String?>(null) }
        val scope = rememberCoroutineScope()
        val showDateField = prefs.getBoolean("voucher_show_date", true)
        val showCurrencyField = prefs.getBoolean("voucher_show_currency", true)
        val showSideButtons = prefs.getBoolean("voucher_show_sides", true)

        AlertDialog(
            onDismissRequest = { showAddMovement = false },
            title = { Text("إضافة مديونية") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(amount, { amount = normalizeNumericInput(it); error = null }, label = { Text("المبلغ") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                    if (showCurrencyField) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            getConfiguredCurrencies(context).forEach { code ->
                                FilterChip(selected = currency == code, onClick = { currency = code }, label = { Text(code) })
                            }
                        }
                    }
                    if (showDateField) {
                        TextButton(onClick = {
                            val calendar = Calendar.getInstance().apply { timeInMillis = dateMillis }
                            android.app.DatePickerDialog(
                                context,
                                { _, year, month, day ->
                                    dateMillis = Calendar.getInstance().apply {
                                        set(year, month, day, 12, 0, 0)
                                        set(Calendar.MILLISECOND, 0)
                                    }.timeInMillis
                                },
                                calendar.get(Calendar.YEAR),
                                calendar.get(Calendar.MONTH),
                                calendar.get(Calendar.DAY_OF_MONTH)
                            ).show()
                        }) {
                            Text("التاريخ: ${java.text.DateFormat.getDateInstance().format(java.util.Date(dateMillis))}")
                        }
                    }
                    OutlinedTextField(description, { description = it }, label = { Text("البيان") }, modifier = Modifier.fillMaxWidth())
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (showSideButtons || prefs.getString("voucher_default_side", "عليه") == "عليه") {
                        Button(
                            enabled = (parseLocalizedDecimal(amount) ?: BigDecimal.ZERO) > BigDecimal.ZERO,
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = DebitColor),
                            onClick = {
                                val value = parseLocalizedDecimal(amount)
                                if (value == null || value <= BigDecimal.ZERO) {
                                    error = "أدخل مبلغاً صحيحاً"
                                } else if (LicenseVerifier.requireWriteAccess(context)) {
                                    scope.launch {
                                        val now = System.currentTimeMillis()
                                        dao.insertBalancedEntries(
                                            debtAdjustmentEntries(
                                                account = account,
                                                amount = value,
                                                side = "عليه",
                                                currency = if (showCurrencyField) currency else getConfiguredCurrencies(context).first(),
                                                description = description.trim(),
                                                dateMillis = dateMillis,
                                                updatedAt = now,
                                                deviceId = com.meyarpro.app.cloud.DeviceIdentity.get(context),
                                                operationId = java.util.UUID.randomUUID().toString()
                                            )
                                        )
                                        showAddMovement = false
                                    }
                                }
                            }
                        ) { Text("عليه") }
                    }
                    if (showSideButtons || prefs.getString("voucher_default_side", "عليه") == "له") {
                        Button(
                            enabled = (parseLocalizedDecimal(amount) ?: BigDecimal.ZERO) > BigDecimal.ZERO,
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = CreditColor),
                            onClick = {
                                val value = parseLocalizedDecimal(amount)
                                if (value == null || value <= BigDecimal.ZERO) {
                                    error = "أدخل مبلغاً صحيحاً"
                                } else if (LicenseVerifier.requireWriteAccess(context)) {
                                    scope.launch {
                                        val now = System.currentTimeMillis()
                                        dao.insertBalancedEntries(
                                            debtAdjustmentEntries(
                                                account = account,
                                                amount = value,
                                                side = "له",
                                                currency = if (showCurrencyField) currency else getConfiguredCurrencies(context).first(),
                                                description = description.trim(),
                                                dateMillis = dateMillis,
                                                updatedAt = now,
                                                deviceId = com.meyarpro.app.cloud.DeviceIdentity.get(context),
                                                operationId = java.util.UUID.randomUUID().toString()
                                            )
                                        )
                                        showAddMovement = false
                                    }
                                }
                            }
                        ) { Text("له") }
                    }
                }
            },
            dismissButton = { TextButton(onClick = { showAddMovement = false }) { Text("إلغاء") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VoucherScreen(db: MeyarDatabase, type: String, onBack: () -> Unit, initialAccount: AccountEntity? = null) {
    val context = LocalContext.current
    val dao = db.accountingDao()
    val scope = rememberCoroutineScope()
    VoucherDialog(
        db = db,
        onDismiss = onBack,
        initialType = type,
        initialAccount = initialAccount,
        onSave = { voucherType, account, amount, side, cashBox, currency, description, dateMillis ->
            if (LicenseVerifier.requireWriteAccess(context)) {
                scope.launch {
                    val now = System.currentTimeMillis()
                    val operationId = java.util.UUID.randomUUID().toString()
                    dao.insertBalancedEntries(
                        voucherEntries(
                            voucherType,
                            account,
                            amount,
                            side,
                            cashBox.ifBlank { account.defaultCashBox },
                            currency.ifBlank { getConfiguredCurrencies(context).first() },
                            description,
                            dateMillis,
                            now,
                            com.meyarpro.app.cloud.DeviceIdentity.get(context),
                            operationId
                        )
                    )
                    onBack()
                }
            }
        }
    )
}

private fun voucherEntries(
    type: String,
    account: AccountEntity,
    amount: BigDecimal,
    side: String,
    cashBox: String,
    currency: String,
    description: String,
    dateMillis: Long,
    updatedAt: Long,
    deviceId: String,
    operationId: String
): List<LedgerEntryEntity> {
    val accountDebit = if (side == "عليه") amount else BigDecimal.ZERO
    val accountCredit = if (side == "له") amount else BigDecimal.ZERO
    return listOf(
        LedgerEntryEntity(
            kind = type,
            accountName = account.name,
            accountId = account.syncId,
            counterpartyName = cashBox,
            amount = amount,
            currency = currency,
            description = description,
            debit = accountDebit,
            credit = accountCredit,
            dateMillis = dateMillis,
            updatedAt = updatedAt,
            deviceId = deviceId,
            operationId = operationId
        ),
        LedgerEntryEntity(
            kind = type,
            counterpartyName = account.name,
            cashBoxName = cashBox,
            amount = amount,
            currency = currency,
            description = description,
            debit = accountCredit,
            credit = accountDebit,
            dateMillis = dateMillis,
            updatedAt = updatedAt,
            deviceId = deviceId,
            operationId = operationId
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransferScreen(db: MeyarDatabase, type: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dao = db.accountingDao()
    var source by remember { mutableStateOf("") }
    var destination by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf(getConfiguredCurrencies(context).first()) }
    val currencies = getConfiguredCurrencies(context)
    var destinationCurrency by remember {
        mutableStateOf(currencies.firstOrNull { it != currency } ?: currency)
    }
    var rate by remember { mutableStateOf("1") }
    var description by remember { mutableStateOf("") }
    val isExchange = type == "صرف عملات"
    val sourceAmount = parseLocalizedDecimal(amount)
    val exchangeRate = parseLocalizedDecimal(rate)
    val destinationAmount = if (isExchange && sourceAmount != null && exchangeRate != null) {
        sourceAmount.multiply(exchangeRate)
    } else {
        sourceAmount
    }
    Scaffold(topBar = { TopAppBar(title = { Text(if (isExchange) "صرف عملات" else "حوالة جديدة") }, navigationIcon = { IconButton(onClick = onBack) { Icon(MeyarIcons.ArrowBackRtl, contentDescription = "رجوع") } }) }) { padding -> LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { OutlinedTextField(source, { source = it }, label = { Text("من حساب أو صندوق") }, modifier = Modifier.fillMaxWidth()) }
        item { OutlinedTextField(destination, { destination = it }, label = { Text("إلى حساب أو صندوق") }, modifier = Modifier.fillMaxWidth()) }
        item { OutlinedTextField(amount, { amount = normalizeNumericInput(it) }, label = { Text("المبلغ ($currency)") }, modifier = Modifier.fillMaxWidth()) }
        item { Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            currencies.forEach { code ->
                FilterChip(selected = currency == code, onClick = {
                    currency = code
                    if (isExchange && destinationCurrency == code) {
                        destinationCurrency = currencies.firstOrNull { it != code } ?: code
                    }
                }, label = { Text(code) })
            }
        } }
        if (isExchange) {
            item {
                Text("عملة الاستلام")
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    currencies.forEach { code ->
                        FilterChip(
                            selected = destinationCurrency == code,
                            enabled = code != currency,
                            onClick = { destinationCurrency = code },
                            label = { Text(code) }
                        )
                    }
                }
            }
            item {
                OutlinedTextField(
                    rate,
                    { rate = normalizeNumericInput(it) },
                    label = { Text("سعر الصرف: $destinationCurrency لكل 1 $currency") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                Text(
                    "المبلغ المستلم: ${
                        destinationAmount?.let(::formatNumber) ?: "0"
                    } $destinationCurrency"
                )
            }
        }
        item { OutlinedTextField(description, { description = it }, label = { Text("البيان") }, modifier = Modifier.fillMaxWidth()) }
        item {
            TextButton(
                enabled = source.isNotBlank() && destination.isNotBlank() &&
                    source.trim() != destination.trim() &&
                    sourceAmount?.let { it > BigDecimal.ZERO } == true &&
                    destinationAmount?.let { it > BigDecimal.ZERO } == true &&
                    (!isExchange || (currency != destinationCurrency &&
                        exchangeRate?.let { it > BigDecimal.ZERO } == true)),
                onClick = {
                    val outgoingAmount = sourceAmount ?: return@TextButton
                    val incomingAmount = destinationAmount ?: return@TextButton
                    if (LicenseVerifier.requireWriteAccess(context)) {
                        scope.launch {
                            val now = System.currentTimeMillis()
                            val deviceId = com.meyarpro.app.cloud.DeviceIdentity.get(context)
                            val operationId = java.util.UUID.randomUUID().toString()
                            val kind = if (isExchange) "صرف عملات" else "حوالة"
                            val appliedRate = if (isExchange) exchangeRate ?: BigDecimal.ONE else BigDecimal.ONE
                            val sourceEntry = LedgerEntryEntity(
                                kind = kind,
                                accountName = source.trim(),
                                counterpartyName = destination.trim(),
                                cashBoxName = source.trim(),
                                amount = outgoingAmount,
                                currency = currency,
                                exchangeRate = appliedRate,
                                description = description.trim(),
                                credit = outgoingAmount,
                                dateMillis = now,
                                updatedAt = now,
                                deviceId = deviceId,
                                operationId = operationId
                            )
                            val destinationEntry = LedgerEntryEntity(
                                kind = kind,
                                accountName = destination.trim(),
                                counterpartyName = source.trim(),
                                cashBoxName = destination.trim(),
                                amount = incomingAmount,
                                currency = if (isExchange) destinationCurrency else currency,
                                exchangeRate = appliedRate,
                                description = description.trim(),
                                debit = incomingAmount,
                                dateMillis = now,
                                updatedAt = now,
                                deviceId = deviceId,
                                operationId = operationId
                            )
                            dao.insertTransferEntries(sourceEntry, destinationEntry)
                            amount = ""
                            description = ""
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (isExchange) "حفظ عملية الصرف" else "حفظ الحوالة") }
        }
    } }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun JournalScreen(db: MeyarDatabase, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dao = db.accountingDao()
    var debitAccount by remember { mutableStateOf("") }
    var creditAccount by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf(getConfiguredCurrencies(context).first()) }
    var description by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    val accounts by dao.observeAccounts().collectAsState(initial = emptyList())
    val value = parseLocalizedDecimal(amount)
    val debitAccountRecord = accounts.singleOrNull { it.name == debitAccount.trim() }
    val creditAccountRecord = accounts.singleOrNull { it.name == creditAccount.trim() }
    Scaffold(topBar = { TopAppBar(title = { Text("القيود اليومية") }, navigationIcon = { IconButton(onClick = onBack) { Icon(MeyarIcons.ArrowBackRtl, contentDescription = "رجوع") } }) }) { padding -> LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("قيد مزدوج: مدين = دائن", color = MeyarGreen, fontWeight = FontWeight.Bold) }
        item { OutlinedTextField(debitAccount, { debitAccount = it; error = "" }, label = { Text("الحساب المدين") }, modifier = Modifier.fillMaxWidth()) }
        item { OutlinedTextField(creditAccount, { creditAccount = it; error = "" }, label = { Text("الحساب الدائن") }, modifier = Modifier.fillMaxWidth()) }
        if (debitAccount.isNotBlank() && debitAccountRecord == null) {
            item { Text("اكتب اسم حساب مسجّل وفريد في دليل الحسابات.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        if (creditAccount.isNotBlank() && creditAccountRecord == null) {
            item { Text("اكتب اسم حساب مسجّل وفريد في دليل الحسابات.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        item { OutlinedTextField(amount, { amount = normalizeNumericInput(it); error = "" }, label = { Text("المبلغ") }, modifier = Modifier.fillMaxWidth()) }
        item { Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            getConfiguredCurrencies(context).forEach { code ->
                FilterChip(selected = currency == code, onClick = { currency = code }, label = { Text(code) })
            }
        } }
        item { OutlinedTextField(description, { description = it }, label = { Text("البيان") }, modifier = Modifier.fillMaxWidth()) }
        if (error.isNotBlank()) item { Text(error, color = MaterialTheme.colorScheme.error) }
        item {
            TextButton(
                enabled = debitAccountRecord != null &&
                    creditAccountRecord != null &&
                    debitAccountRecord.syncId != creditAccountRecord.syncId &&
                    value?.let { it > BigDecimal.ZERO } == true,
                onClick = {
                    val journalAmount = value ?: return@TextButton
                    val selectedDebitAccount = debitAccountRecord ?: return@TextButton
                    val selectedCreditAccount = creditAccountRecord ?: return@TextButton
                    if (LicenseVerifier.requireWriteAccess(context)) {
                        scope.launch {
                            try {
                                val header = JournalHeaderEntity(description = description.trim())
                                val lines = listOf(
                                    JournalLineEntity(
                                        journalId = 0,
                                        accountName = selectedDebitAccount.name,
                                        side = "مدين",
                                        amount = journalAmount,
                                        currency = currency.trim(),
                                        accountId = selectedDebitAccount.syncId
                                    ),
                                    JournalLineEntity(
                                        journalId = 0,
                                        accountName = selectedCreditAccount.name,
                                        side = "دائن",
                                        amount = journalAmount,
                                        currency = currency.trim(),
                                        accountId = selectedCreditAccount.syncId
                                    )
                                )
                                dao.insertJournal(header, lines)
                                debitAccount = ""
                                creditAccount = ""
                                amount = ""
                                description = ""
                                error = ""
                            } catch (failure: IllegalArgumentException) {
                                error = failure.message ?: "تعذر حفظ القيد غير المتوازن"
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("حفظ القيد") }
        }
    } }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun MovementScreen(db: MeyarDatabase, onBack: () -> Unit) {
    val context = LocalContext.current
    val entries by db.accountingDao().observeEntries().collectAsState(initial = emptyList())
    val currencies = getConfiguredCurrencies(context)
    val baseCurrency = remember {
        context.getSharedPreferences("meyar_currencies", android.content.Context.MODE_PRIVATE)
            .getString("base", "YER") ?: "YER"
    }
    var period by remember { mutableStateOf("الكل") }
    var offset by remember { mutableStateOf(0) }
    var customFrom by remember { mutableStateOf<Long?>(null) }
    var customTo by remember { mutableStateOf<Long?>(null) }
    var selectedCurrency by remember { mutableStateOf(baseCurrency) }
    var filterByCurrency by remember { mutableStateOf(false) }
    var showFilters by remember { mutableStateOf(true) }
    var showSearch by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var showEditUnavailable by remember { mutableStateOf(false) }

    val displayRange = computeDisplayDateRange(period, offset, customFrom, customTo)
    val filterByDate = period != "الكل" || customFrom != null || customTo != null
    val filteredEntries = entries.filter { entry ->
        val matchesDate = !filterByDate || entry.dateMillis in displayRange.first..displayRange.second
        val matchesCurrency = !filterByCurrency || entry.currency == selectedCurrency
        val term = search.trim()
        val matchesSearch = term.isBlank() ||
            entry.kind.contains(term, true) ||
            entry.accountName.contains(term, true) ||
            entry.description.contains(term, true) ||
            entry.amount.toPlainString().contains(term, true)
        matchesDate && matchesCurrency && matchesSearch
    }.sortedByDescending { it.dateMillis }

    val availableCurrencies = (currencies + entries.map { it.currency }).distinct().sorted()
    val totalDebit = filteredEntries.fold(BigDecimal.ZERO) { sum, e -> sum + e.debit }
    val totalCredit = filteredEntries.fold(BigDecimal.ZERO) { sum, e -> sum + e.credit }
    val allSelected = filteredEntries.isNotEmpty() && filteredEntries.all { it.id in selectedIds }

    @Composable
    fun MovementSelectionBar() {
        SelectionActionBar(
            selectedCount = selectedIds.size,
            allSelected = allSelected,
            onToggleSelectAll = {
                selectedIds = if (allSelected) {
                    selectedIds - filteredEntries.map { it.id }.toSet()
                } else {
                    selectedIds + filteredEntries.map { it.id }.toSet()
                }
            },
            onMessageOrShare = {
                val chosen = filteredEntries.filter { it.id in selectedIds }
                val text = chosen.joinToString("\n") {
                    "${it.kind} — ${it.accountName.ifBlank { it.counterpartyName }}: ${formatAmountEn(it.amount)} ${it.currency}"
                }
                shareText(context, "الحركات المحددة", text)
            },
            onPrint = {
                val rows = filteredEntries.filter { it.id in selectedIds }.map {
                    "${it.kind} • ${it.accountName.ifBlank { it.counterpartyName }}" to "${formatAmountEn(it.amount)} ${it.currency} — ${it.description}"
                }
                printHtmlDocument(context, "الحركات المحددة", documentHtml("الحركات المحددة", rows))
            },
            onClose = { selectedIds = emptySet() }
        )
    }

    Scaffold(
        topBar = {
            MeyarScreenTopBar(
                title = "الحركة اليومية",
                onBack = onBack,
                onSearchClick = { showSearch = !showSearch },
                onPrintClick = {
                    val rows = filteredEntries.map {
                        "${it.kind} • ${it.accountName.ifBlank { it.counterpartyName }}" to "${formatAmountEn(it.amount)} ${it.currency} — ${it.description}"
                    }
                    printHtmlDocument(context, "الحركة اليومية", documentHtml("الحركة اليومية", rows))
                },
                onFilterClick = { showFilters = !showFilters }
            )
        },
        bottomBar = {
            BottomSummaryBar(
                owed = totalDebit,
                due = totalCredit,
                currencySuffix = if (filterByCurrency) currencyShortSuffix(selectedCurrency) else "",
                menuContent = { expanded, onDismiss ->
                    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
                        DropdownMenuItem(text = { Text("تحديد الكل") }, onClick = {
                            onDismiss()
                            selectedIds = filteredEntries.map { it.id }.toSet()
                        })
                        DropdownMenuItem(text = { Text("طباعة") }, onClick = {
                            onDismiss()
                            val rows = filteredEntries.map {
                                "${it.kind} • ${it.accountName.ifBlank { it.counterpartyName }}" to "${formatAmountEn(it.amount)} ${it.currency} — ${it.description}"
                            }
                            printHtmlDocument(context, "الحركة اليومية", documentHtml("الحركة اليومية", rows))
                        })
                        DropdownMenuItem(text = { Text("مشاركة") }, onClick = {
                            onDismiss()
                            val text = filteredEntries.joinToString("\n") {
                                "${it.kind} — ${it.accountName}: ${formatAmountEn(it.amount)} ${it.currency}"
                            }
                            shareText(context, "الحركة اليومية", text.ifBlank { "لا توجد حركة مسجلة" })
                        })
                    }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).background(MaterialTheme.colorScheme.background)
        ) {
            if (showSearch) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("ابحث بالنوع أو الحساب أو البيان") },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                    singleLine = true
                )
            }
            if (showFilters) {
                Surface(modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                    Column(Modifier.fillMaxWidth().padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        PeriodRadioRow(
                            selectedPeriod = period,
                            onSelect = { period = it; offset = 0; customFrom = null; customTo = null }
                        )
                        CurrencyFilterRow(
                            currencies = availableCurrencies,
                            selectedCurrency = selectedCurrency,
                            onCurrencySelect = { selectedCurrency = it },
                            filterByCurrency = filterByCurrency,
                            onFilterByCurrencyChange = { filterByCurrency = it }
                        )
                        if (selectedIds.isNotEmpty()) MovementSelectionBar()
                        DateRangeBar(
                            fromMillis = displayRange.first,
                            toMillis = displayRange.second,
                            onPickFrom = { showDatePicker(context, displayRange.first, false) { customFrom = it } },
                            onPickTo = { showDatePicker(context, displayRange.second, true) { customTo = it } },
                            onPrevPeriod = { if (period == "الكل") period = "شهري"; customFrom = null; customTo = null; offset -= 1 },
                            onNextPeriod = { if (period == "الكل") period = "شهري"; customFrom = null; customTo = null; offset += 1 }
                        )
                    }
                }
            } else if (selectedIds.isNotEmpty()) {
                MovementSelectionBar()
            }

            LedgerTableHeader(col1 = "النوع", col2 = "المبلغ", col3 = "الحساب / التفاصيل", col4 = "الأثر")
            if (filteredEntries.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("لا توجد حركة مسجلة في هذه الفترة", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(bottom = 16.dp)) {
                    items(filteredEntries, key = { it.id }) { entry ->
                        val isSelected = entry.id in selectedIds
                        val isDebit = entry.debit > 0.0
                        val detail = listOfNotNull(
                            entry.accountName.ifBlank { entry.counterpartyName }.takeIf { it.isNotBlank() },
                            entry.description.takeIf { it.isNotBlank() }
                        ).joinToString(" — ")
                        LedgerTransactionRow(
                            entryId = entry.id,
                            kind = entry.kind,
                            amount = entry.amount,
                            isDebit = isDebit,
                            details = detail,
                            runningBalance = if (isDebit) entry.debit else entry.credit,
                            dateMillis = entry.dateMillis,
                            showDate = true,
                            isSelected = isSelected,
                            onClick = {
                                if (selectedIds.isNotEmpty()) {
                                    selectedIds = if (isSelected) selectedIds - entry.id else selectedIds + entry.id
                                }
                            },
                            onLongClick = {
                                selectedIds = if (isSelected) selectedIds - entry.id else selectedIds + entry.id
                            },
                            onEdit = { showEditUnavailable = true },
                            onPdf = {
                                val rows = listOf(
                                    "النوع" to entry.kind,
                                    "الحساب" to entry.accountName.ifBlank { entry.counterpartyName },
                                    "المبلغ" to "${formatAmountEn(entry.amount)} ${entry.currency}",
                                    "التفاصيل" to entry.description,
                                    "التاريخ" to formatDateTimeEn(entry.dateMillis)
                                )
                                printHtmlDocument(context, "عملية ${entry.kind}", documentHtml("تفاصيل العملية", rows))
                            },
                            onShare = {
                                shareText(
                                    context,
                                    "مشاركة العملية",
                                    "${entry.kind} — ${entry.accountName.ifBlank { entry.counterpartyName }}\n${formatAmountEn(entry.amount)} ${entry.currency}\n${entry.description}\n${formatDateTimeEn(entry.dateMillis)}"
                                )
                            }
                        )
                    }
                }
            }
        }
    }
    if (showEditUnavailable) {
        AlertDialog(
            onDismissRequest = { showEditUnavailable = false },
            title = { Text("تعديل العملية") },
            text = { Text("تعديل/حذف قيود دفتر الأستاذ المباشر غير متاح حفاظاً على توازن القيد المحاسبي.") },
            confirmButton = { TextButton(onClick = { showEditUnavailable = false }) { Text("حسناً") } }
        )
    }
}

private data class QuickSearchHit(val category: String, val title: String, val detail: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickSearchScreen(db: MeyarDatabase, onBack: () -> Unit) {
    val dao = db.accountingDao()
    val accounts by dao.observeAccounts().collectAsState(initial = emptyList())
    val entries by dao.observeEntries().collectAsState(initial = emptyList())
    val items by dao.observeItems().collectAsState(initial = emptyList())
    val invoices by dao.observeInvoices().collectAsState(initial = emptyList())
    val cashBoxes by dao.observeCashBoxes().collectAsState(initial = emptyList())
    var query by remember { mutableStateOf("") }
    val term = query.trim()
    val hits = if (term.isBlank()) emptyList() else buildList {
        accounts.filter { it.name.contains(term, true) || it.phone.contains(term, true) }
            .forEach { add(QuickSearchHit("حساب", it.name, "${it.type} • ${it.phone}")) }
        entries.filter {
            it.accountName.contains(term, true) || it.counterpartyName.contains(term, true) ||
                it.cashBoxName.contains(term, true) || it.description.contains(term, true) ||
                it.kind.contains(term, true)
        }.forEach {
            add(QuickSearchHit("حركة", it.accountName.ifBlank { it.kind }, "${formatNumber(it.amount)} ${it.currency} • ${it.description}"))
        }
        items.filter { it.name.contains(term, true) || it.barcode.contains(term, true) }
            .forEach { add(QuickSearchHit("صنف", it.name, "باركود: ${it.barcode.ifBlank { "غير محدد" }} • مفرق ${formatNumber(it.retailPrice)}")) }
        invoices.filter { it.partyName.contains(term, true) || it.type.contains(term, true) }
            .forEach { add(QuickSearchHit("فاتورة", it.partyName.ifBlank { it.type }, "${it.type} • الإجمالي ${formatNumber(it.total)}")) }
        cashBoxes.filter { it.name.contains(term, true) || it.currency.contains(term, true) }
            .forEach { add(QuickSearchHit("صندوق", it.name, "${it.currency} • رصيد افتتاحي ${formatNumber(it.openingBalance)}")) }
    }.take(50)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("البحث السريع") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(MeyarIcons.ArrowBackRtl, contentDescription = "رجوع") } }
            )
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("ابحث عن حساب أو حركة أو صنف أو فاتورة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (term.isBlank()) {
                item { Text("ابدأ بكتابة اسم أو رقم للبحث في بياناتك.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else if (hits.isEmpty()) {
                item { Text("لا توجد نتائج مطابقة.", Modifier.fillMaxWidth().padding(20.dp), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else {
                item { Text("النتائج: ${hits.size}", fontWeight = FontWeight.Bold, color = MeyarGreen) }
                items(hits) { hit ->
                    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.padding(12.dp)) {
                            Text(hit.category, color = MeyarGreen, fontSize = 12.sp)
                            Text(hit.title, fontWeight = FontWeight.Bold)
                            if (hit.detail.isNotBlank()) Text(hit.detail, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun StatementScreen(db: MeyarDatabase, onBack: () -> Unit) {
    val context = LocalContext.current
    val dao = db.accountingDao()
    val currencies = getConfiguredCurrencies(context)
    var accountName by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf(currencies.firstOrNull() ?: "YER") }
    var period by remember { mutableStateOf("الكل") }
    var offset by remember { mutableStateOf(0) }
    var customFrom by remember { mutableStateOf<Long?>(null) }
    var customTo by remember { mutableStateOf<Long?>(null) }
    var showPreviousBalance by remember { mutableStateOf(false) }
    var showFilters by remember { mutableStateOf(true) }
    var showSearch by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var showEditUnavailable by remember { mutableStateOf(false) }
    val accounts by dao.observeAccounts().collectAsState(initial = emptyList())
    val selectedAccount = accounts.singleOrNull { it.name == accountName.trim() }
    val entriesFlow = remember(accountName, selectedAccount?.syncId) {
        when {
            accountName.isBlank() -> dao.observeEntries()
            selectedAccount != null -> dao.observeEntriesForAccountId(selectedAccount.syncId, selectedAccount.name)
            else -> flowOf(emptyList())
        }
    }
    val allEntries by entriesFlow.collectAsState(initial = emptyList())
    val displayRange = computeDisplayDateRange(period, offset, customFrom, customTo)
    val filterByDate = period != "الكل" || customFrom != null || customTo != null
    val currencyEntries = allEntries.filter { it.currency == currency }
    val filteredEntries = currencyEntries.filter {
        !filterByDate || it.dateMillis in displayRange.first..displayRange.second
    }.sortedByDescending { it.dateMillis }
    val priorCutoff = if (filterByDate) displayRange.first else null
    val previousBalance = if (priorCutoff == null) BigDecimal.ZERO else preciseLedgerNet(
        currencyEntries.filter { it.dateMillis < priorCutoff }
    )
    val totalDebit = filteredEntries.fold(BigDecimal.ZERO) { sum, e -> sum + e.debit }
    val totalCredit = filteredEntries.fold(BigDecimal.ZERO) { sum, e -> sum + e.credit }
    val allSelected = filteredEntries.isNotEmpty() && filteredEntries.all { it.id in selectedIds }

    fun runningAfter(entry: LedgerEntryEntity): BigDecimal {
        val matching = currencyEntries.filter {
            it.dateMillis < entry.dateMillis || (it.dateMillis == entry.dateMillis && it.id <= entry.id)
        }
        return preciseLedgerNet(matching)
    }

    @Composable
    fun StatementSelectionBar() {
        SelectionActionBar(
            selectedCount = selectedIds.size,
            allSelected = allSelected,
            onToggleSelectAll = {
                selectedIds = if (allSelected) {
                    selectedIds - filteredEntries.map { it.id }.toSet()
                } else {
                    selectedIds + filteredEntries.map { it.id }.toSet()
                }
            },
            onMessageOrShare = {
                val chosen = filteredEntries.filter { it.id in selectedIds }
                val lines = chosen.joinToString("\n") {
                    "${it.kind} - ${it.accountName}: ${formatAmountEn(it.amount)} ${it.currency}"
                }
                shareText(context, "كشف حساب ${accountName.ifBlank { "عام" }}", lines)
            },
            onPrint = {
                val rows = filteredEntries.filter { it.id in selectedIds }.map { entry ->
                    "${entry.kind} - ${entry.accountName}" to "${formatAmountEn(entry.amount)} ${entry.currency} — ${entry.description}"
                }
                printHtmlDocument(context, "كشف حساب", documentHtml("كشف الحساب", rows))
            },
            onClose = { selectedIds = emptySet() }
        )
    }

    Scaffold(
        topBar = {
            MeyarScreenTopBar(
                title = if (accountName.isBlank()) "كشف الحساب" else accountName.trim(),
                onBack = onBack,
                onSearchClick = { showSearch = !showSearch },
                onPrintClick = {
                    printHtmlDocument(
                        context,
                        "كشف حساب ${accountName.ifBlank { "عام" }}",
                        documentHtml(
                            "كشف الحساب",
                            listOf("الحساب" to accountName.ifBlank { "جميع الحسابات" }, "العملة" to currency) +
                                filteredEntries.map { entry ->
                                    "${entry.kind} - ${entry.accountName}" to "${formatAmountEn(entry.amount)} ${entry.currency} — ${entry.description}"
                                } +
                                listOf("الرصيد" to formatAmountEn(preciseLedgerNet(filteredEntries)))
                        )
                    )
                },
                onFilterClick = { showFilters = !showFilters }
            )
        },
        bottomBar = {
            BottomSummaryBar(
                owed = totalDebit,
                due = totalCredit,
                currencySuffix = currencyShortSuffix(currency),
                menuContent = { expanded, onDismiss ->
                    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
                        DropdownMenuItem(text = { Text("تحديد الكل") }, onClick = {
                            onDismiss()
                            selectedIds = filteredEntries.map { it.id }.toSet()
                        })
                        DropdownMenuItem(text = { Text("مشاركة") }, onClick = {
                            onDismiss()
                            val lines = filteredEntries.joinToString("\n") {
                                "${it.kind} - ${it.accountName}: ${formatAmountEn(it.amount)} ${it.currency}"
                            }
                            shareText(
                                context,
                                "كشف حساب",
                                "كشف حساب ${accountName.ifBlank { "عام" }}\n$lines\nالرصيد: ${formatAmountEn(preciseLedgerNet(filteredEntries))}"
                            )
                        })
                    }
                }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).background(MaterialTheme.colorScheme.background)) {
            if (showSearch) {
                OutlinedTextField(
                    accountName,
                    { accountName = it },
                    placeholder = { Text("اكتب اسم الحساب أو اتركه فارغاً للكل") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
            if (showFilters) {
                Surface(modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                    Column(Modifier.fillMaxWidth().padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        CurrencyFilterRow(
                            currencies = currencies,
                            selectedCurrency = currency,
                            onCurrencySelect = { currency = it }
                        )
                        PeriodRadioRow(
                            selectedPeriod = period,
                            options = listOf("شهري", "الكل", "سنوي"),
                            onSelect = { period = it; offset = 0; customFrom = null; customTo = null },
                            trailingCheckboxLabel = "رصيد سابق",
                            trailingChecked = showPreviousBalance,
                            onTrailingCheckedChange = { showPreviousBalance = it }
                        )
                        if (selectedIds.isNotEmpty()) StatementSelectionBar()
                        DateRangeBar(
                            fromMillis = displayRange.first,
                            toMillis = displayRange.second,
                            onPickFrom = { showDatePicker(context, displayRange.first, false) { customFrom = it } },
                            onPickTo = { showDatePicker(context, displayRange.second, true) { customTo = it } },
                            onPrevPeriod = { if (period == "الكل") period = "شهري"; customFrom = null; customTo = null; offset -= 1 },
                            onNextPeriod = { if (period == "الكل") period = "شهري"; customFrom = null; customTo = null; offset += 1 }
                        )
                    }
                }
            } else if (selectedIds.isNotEmpty()) {
                StatementSelectionBar()
            }
            if (showPreviousBalance) {
                Surface(modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("الرصيد السابق", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                        Text("${formatAmountEn(previousBalance)} ${currencyShortSuffix(currency)}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
            LedgerTableHeader()
            if (filteredEntries.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("لا توجد عمليات في الفترة المحددة", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(bottom = 16.dp)) {
                    items(filteredEntries, key = { it.id }) { entry ->
                        val isSelected = entry.id in selectedIds
                        val isDebit = entry.debit > 0.0
                        val running = runningAfter(entry)
                        LedgerTransactionRow(
                            entryId = entry.id,
                            kind = entry.kind,
                            amount = entry.amount,
                            isDebit = isDebit,
                            details = listOfNotNull(entry.accountName.takeIf { it.isNotBlank() && accountName.isBlank() }, entry.description.takeIf { it.isNotBlank() }).joinToString(" — "),
                            runningBalance = running,
                            dateMillis = entry.dateMillis,
                            showDate = true,
                            isSelected = isSelected,
                            onClick = {
                                if (selectedIds.isNotEmpty()) selectedIds = if (isSelected) selectedIds - entry.id else selectedIds + entry.id
                            },
                            onLongClick = {
                                selectedIds = if (isSelected) selectedIds - entry.id else selectedIds + entry.id
                            },
                            onEdit = { showEditUnavailable = true },
                            onPdf = {
                                val rows = listOf(
                                    "الحساب" to entry.accountName,
                                    "النوع" to entry.kind,
                                    "المبلغ" to "${formatAmountEn(entry.amount)} ${entry.currency}",
                                    "التفاصيل" to entry.description,
                                    "الرصيد" to formatAmountEn(running),
                                    "التاريخ" to formatDateTimeEn(entry.dateMillis)
                                )
                                printHtmlDocument(context, "عملية ${entry.kind}", documentHtml("تفاصيل العملية", rows))
                            },
                            onShare = {
                                shareText(context, "مشاركة العملية", "${entry.kind} — ${entry.accountName}\n${formatAmountEn(entry.amount)} ${entry.currency}\n${entry.description}")
                            }
                        )
                    }
                }
            }
        }
    }
    if (showEditUnavailable) {
        AlertDialog(
            onDismissRequest = { showEditUnavailable = false },
            title = { Text("تعديل العملية") },
            text = { Text("تعديل/حذف قيود دفتر الأستاذ المباشر غير متاح حفاظاً على توازن القيد المحاسبي.") },
            confirmButton = { TextButton(onClick = { showEditUnavailable = false }) { Text("حسناً") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun CashBoxesScreen(db: MeyarDatabase, onBack: () -> Unit, openAddCashBox: Boolean = false) {
    val context = LocalContext.current
    val dao = db.accountingDao()
    val boxes by dao.observeCashBoxes().collectAsState(initial = emptyList())
    val entries by dao.observeEntries().collectAsState(initial = emptyList())
    var showAdd by remember { mutableStateOf(openAddCashBox) }
    var name by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf(getConfiguredCurrencies(context).first()) }
    var opening by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    val scope = rememberCoroutineScope()

    val visibleBoxes = boxes.filter {
        search.isBlank() || it.name.contains(search.trim(), true) || it.currency.contains(search.trim(), true)
    }
    val allSelected = visibleBoxes.isNotEmpty() && visibleBoxes.all { it.id in selectedIds }

    fun boxBalance(box: CashBoxEntity): BigDecimal {
        val boxEntries = entries.filter { it.cashBoxName == box.name && it.currency == box.currency }
        return preciseBalance(box.openingBalance, boxEntries)
    }

    val totalPositive = visibleBoxes.map(::boxBalance).filter { it.signum() > 0 }.fold(BigDecimal.ZERO) { a, b -> a + b }
    val totalNegative = visibleBoxes.map(::boxBalance).filter { it.signum() < 0 }.fold(BigDecimal.ZERO) { a, b -> a + b.abs() }

    Scaffold(
        topBar = {
            MeyarScreenTopBar(
                title = "صناديق النقدية",
                onBack = onBack,
                onSearchClick = { showSearch = !showSearch },
                onPrintClick = {
                    val rows = visibleBoxes.map { it.name to "${formatAmountEn(boxBalance(it))} ${it.currency}" }
                    printHtmlDocument(context, "صناديق النقدية", documentHtml("صناديق النقدية", rows))
                }
            )
        },
        bottomBar = {
            BottomSummaryBar(
                owed = totalPositive,
                due = totalNegative,
                customSummaryText = "الصناديق : ${visibleBoxes.size}   •   المتاح : ${formatAmountEn(totalPositive - totalNegative)}",
                trailingActionIcon = AppIcons.Add,
                trailingActionDescription = "إضافة صندوق",
                onTrailingActionClick = { showAdd = true },
                menuContent = { expanded, onDismiss ->
                    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
                        DropdownMenuItem(text = { Text("إضافة صندوق") }, onClick = { onDismiss(); showAdd = true })
                        DropdownMenuItem(text = { Text("تحديد الكل") }, onClick = {
                            onDismiss()
                            selectedIds = visibleBoxes.map { it.id }.toSet()
                        })
                        DropdownMenuItem(text = { Text("طباعة القائمة") }, onClick = {
                            onDismiss()
                            val rows = visibleBoxes.map { it.name to "${formatAmountEn(boxBalance(it))} ${it.currency}" }
                            printHtmlDocument(context, "صناديق النقدية", documentHtml("صناديق النقدية", rows))
                        })
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAdd = true },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(imageVector = AppIcons.Add, contentDescription = "إضافة صندوق", modifier = Modifier.size(28.dp))
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).background(MaterialTheme.colorScheme.background)) {
            if (showSearch) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("ابحث باسم الصندوق أو العملة") },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                    singleLine = true
                )
            }
            if (selectedIds.isNotEmpty()) {
                SelectionActionBar(
                    selectedCount = selectedIds.size,
                    allSelected = allSelected,
                    onToggleSelectAll = {
                        selectedIds = if (allSelected) {
                            selectedIds - visibleBoxes.map { it.id }.toSet()
                        } else {
                            selectedIds + visibleBoxes.map { it.id }.toSet()
                        }
                    },
                    onMessageOrShare = {
                        val chosen = visibleBoxes.filter { it.id in selectedIds }
                        shareText(context, "الصناديق المحددة", chosen.joinToString("\n") { "${it.name}: ${formatAmountEn(boxBalance(it))} ${it.currency}" })
                    },
                    onPrint = {
                        val rows = visibleBoxes.filter { it.id in selectedIds }.map { it.name to "${formatAmountEn(boxBalance(it))} ${it.currency}" }
                        printHtmlDocument(context, "الصناديق المحددة", documentHtml("الصناديق المحددة", rows))
                    },
                    onClose = { selectedIds = emptySet() }
                )
            }
            if (visibleBoxes.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("لا توجد صناديق بعد", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(
                    Modifier.weight(1f).fillMaxWidth().padding(horizontal = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 84.dp)
                ) {
                    items(visibleBoxes, key = { it.id }) { box ->
                        val boxEntries = entries.filter { it.cashBoxName == box.name && it.currency == box.currency }
                        val balance = preciseBalance(box.openingBalance, boxEntries)
                        val isSelected = box.id in selectedIds
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    onClick = {
                                        if (selectedIds.isNotEmpty()) {
                                            selectedIds = if (isSelected) selectedIds - box.id else selectedIds + box.id
                                        }
                                    },
                                    onLongClick = {
                                        selectedIds = if (isSelected) selectedIds - box.id else selectedIds + box.id
                                    }
                                ),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
                            ),
                            border = if (isSelected) null else BorderStroke(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f))
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                                    Text(
                                        box.name,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                    Text(
                                        "${currencyArabicName(box.currency)} (${box.currency}) • عدد العمليات: ${boxEntries.size}",
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 11.sp
                                    )
                                }
                                Text(
                                    formatAmountEn(balance),
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    if (showAdd) AlertDialog(
        onDismissRequest = { showAdd = false },
        title = { Text("إضافة صندوق") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("اسم الصندوق") })
                Text("العملة")
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    getConfiguredCurrencies(context).forEach { code ->
                        FilterChip(selected = currency == code, onClick = { currency = code }, label = { Text(code) })
                    }
                }
                OutlinedTextField(opening, { opening = normalizeNumericInput(it) }, label = { Text("الرصيد الافتتاحي") })
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    if (LicenseVerifier.requireWriteAccess(context)) scope.launch {
                        dao.insertCashBox(
                            CashBoxEntity(
                                name = name.trim(),
                                currency = currency.trim(),
                                openingBalance = parseLocalizedDecimal(opening) ?: BigDecimal.ZERO
                            )
                        )
                        showAdd = false
                        name = ""
                        currency = getConfiguredCurrencies(context).first()
                        opening = ""
                    }
                }
            ) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = { showAdd = false }) { Text("إلغاء") } }
    )
}

@Composable
private fun EntryCard(entry: LedgerEntryEntity) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(12.dp)) {
        Column(Modifier.padding(12.dp)) {
            Text(entry.kind, fontWeight = FontWeight.Bold)
            if (entry.accountName.isNotBlank()) Text(entry.accountName)
            if (entry.counterpartyName.isNotBlank()) Text("إلى: ${entry.counterpartyName}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("${formatNumber(entry.amount)} ${entry.currency}", color = MeyarGreen, fontWeight = FontWeight.Bold)
            if (entry.description.isNotBlank()) Text(entry.description, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WelcomeScreen(onEnter: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(painterResource(R.drawable.ic_meyar_logo), contentDescription = "شعار معيار برو", modifier = Modifier.size(112.dp))
        Spacer(Modifier.height(18.dp))
        Text("معيار برو", fontWeight = FontWeight.Bold, fontSize = 28.sp, color = MeyarGreen)
        Text("MEYAR PRO", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        Text("تطوير ${DeveloperContact.NAME}", textAlign = TextAlign.Center)
        Spacer(Modifier.height(24.dp))
        Button(onClick = onEnter, modifier = Modifier.fillMaxWidth()) { Text("دخول التطبيق") }
        Text("تسجيل دخول محلي إلى التطبيق على هذا الجهاز.", Modifier.padding(top = 10.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
    }
}

@Composable
private fun StartupSplashScreen() {
    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF104D43), MeyarGreen, Color(0xFF398A72)))
        ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(painterResource(R.drawable.ic_meyar_logo), "شعار معيار برو", Modifier.size(112.dp))
            Spacer(Modifier.height(20.dp))
            Text("معيار برو", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 30.sp)
            Text("MEYAR PRO", color = Color(0xFFE0F2EA), fontSize = 16.sp)
            Spacer(Modifier.height(28.dp))
            Text("تطوير", color = Color(0xFFE0F2EA), fontSize = 13.sp)
            Text(DeveloperContact.NAME, color = Color.White, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun AppLockScreen(
    biometricEnabled: Boolean,
    onUnlock: () -> Unit,
    onBiometric: ((String) -> Unit) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var verifying by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(painterResource(R.drawable.ic_meyar_logo), "شعار معيار برو", Modifier.size(88.dp))
        Spacer(Modifier.height(16.dp))
        Text("معيار برو", color = MeyarGreen, fontWeight = FontWeight.Bold, fontSize = 26.sp)
        Text("MEYAR PRO", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(28.dp))
        Text("التطبيق مقفل", fontWeight = FontWeight.Bold, fontSize = 19.sp)
        Text("أدخل رمز القفل للمتابعة", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp, bottom = 16.dp))
        OutlinedTextField(
            value = pin,
            onValueChange = { value ->
                val normalized = normalizePinInput(value)
                if (normalized.length <= 8) {
                    pin = normalized
                    error = ""
                }
            },
            label = { Text("رمز القفل") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        if (error.isNotBlank()) {
            Text(error, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp))
        }
        Button(
            enabled = !verifying && pin.length in 4..8,
            onClick = {
                verifying = true
                scope.launch {
                    val result = withContext(Dispatchers.Default) { AppLockSettings.verifyPin(context, pin) }
                    verifying = false
                    when (result) {
                        AppLockSettings.PinVerification.Success -> {
                            pin = ""
                            onUnlock()
                        }
                        AppLockSettings.PinVerification.Invalid -> error = "رمز القفل غير صحيح."
                        is AppLockSettings.PinVerification.TemporarilyLocked ->
                            error = "محاولات كثيرة؛ أعد المحاولة بعد ${result.remainingSeconds} ثانية."
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
        ) { Text(if (verifying) "جارٍ التحقق..." else "فتح التطبيق") }
        if (biometricEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            TextButton(
                onClick = { onBiometric { message -> error = message } },
                modifier = Modifier.padding(top = 8.dp)
            ) { Text("استخدام البصمة أو القياسات الحيوية") }
        }
        Text(
            "تطوير ${DeveloperContact.NAME}",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 28.dp)
        )
    }
}

@Composable
private fun AppPinSetupDialog(
    onDismiss: () -> Unit,
    onSave: (String) -> Boolean
) {
    val scope = rememberCoroutineScope()
    var pin by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إعداد رمز القفل") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("اختر رمزاً من 4 إلى 8 أرقام. لن يُحفظ الرمز نفسه داخل التطبيق.")
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = normalizePinInput(it) },
                    label = { Text("رمز القفل") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true
                )
                OutlinedTextField(
                    value = confirmation,
                    onValueChange = { confirmation = normalizePinInput(it) },
                    label = { Text("تأكيد الرمز") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true
                )
                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(
                enabled = !saving,
                onClick = {
                    when {
                        pin.length !in 4..8 -> error = "يجب أن يتكون الرمز من 4 إلى 8 أرقام."
                        pin != confirmation -> error = "الرمزان غير متطابقين."
                        else -> scope.launch {
                            saving = true
                            val saved = withContext(Dispatchers.Default) { onSave(pin) }
                            saving = false
                            if (saved) onDismiss() else error = "تعذر حفظ رمز القفل؛ حاول مرة أخرى."
                        }
                    }
                }
            ) { Text(if (saving) "جارٍ الحفظ..." else "حفظ الرمز") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

private fun normalizePinInput(value: String): String =
    value.mapNotNull { digit ->
        digit.digitToIntOrNull()?.let { ('0'.code + it).toChar() }
    }.take(8).joinToString("")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ContactScreen(onBack: () -> Unit, suggestions: Boolean = false) {
    val context = LocalContext.current
    Scaffold(
        topBar = { TopAppBar(title = { Text(if (suggestions) "المقترحات" else "تواصل معنا") }, navigationIcon = { IconButton(onClick = onBack) { Icon(MeyarIcons.ArrowBackRtl, contentDescription = "رجوع") } }) }
    ) { padding ->
        Column(
            Modifier.fillMaxWidth().padding(padding).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("المطور: ${DeveloperContact.NAME}", fontWeight = FontWeight.Bold)
            Text("رقم التواصل: ${DeveloperContact.PHONE}")
            Button(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    context.startActivity(Intent(Intent.ACTION_DIAL, android.net.Uri.parse("tel:${DeveloperContact.PHONE}")))
                }
            ) { Text("اتصال") }
            Button(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://wa.me/${DeveloperContact.PHONE}"))
                    context.startActivity(intent)
                }
            ) { Text("واتساب") }
            if (suggestions) {
                TextButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val intent = Intent(Intent.ACTION_SENDTO, android.net.Uri.parse("smsto:${DeveloperContact.PHONE}"))
                        context.startActivity(intent)
                    }
                ) { Text("إرسال مقترح برسالة") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PolicyScreen(title: String, onBack: () -> Unit) {
    val paragraphs = if (title == "سياسة الخصوصية") {
        listOf(
            "تُحفظ الحسابات والحركات والفواتير محلياً على جهازك باستخدام قاعدة بيانات التطبيق.",
            "تُرسل البيانات إلى Supabase فقط عند إعداد الخدمة وتسجيل الدخول والموافقة على المزامنة. الجلسة السحابية تحفظ مشفرة على الجهاز.",
            "يمكن أن تتضمن النسخ الاحتياطية جميع بيانات قاعدة البيانات. احفظها في مكان آمن ولا تشاركها مع غير المصرح لهم.",
            "يمكن فتح الاتصال أو الواتساب للمطور يدوياً؛ التطبيق لا يرسل رسائل تلقائياً من دون إجراء المستخدم.",
            "للاستفسارات حول البيانات تواصل مع ${DeveloperContact.NAME} على ${DeveloperContact.PHONE}."
        )
    } else {
        listOf(
            "استخدم التطبيق لإدارة حساباتك وسجلاتك التي تملك صلاحية التعامل معها.",
            "أنت مسؤول عن دقة البيانات المدخلة وحفظ نسخ احتياطية آمنة والتحقق من صحة السجلات المحاسبية.",
            "المزامنة والنسخ السحابي يعتمدان على تهيئة الخدمة والاتصال والصلاحيات. لا تعتبر نسخة غير مكتملة نسخة احتياطية سليمة.",
            "لا تشارك كلمة المرور أو ملفات النسخ الاحتياطي. عند تفعيل الخادم المحلي، شغله فقط على شبكة موثوقة وبمصادقة.",
            "هذه الشروط والخصوصية معلومات تعريفية داخل التطبيق وليست استشارة قانونية أو ضريبية."
        )
    }
    Scaffold(
        topBar = { TopAppBar(title = { Text(title) }, navigationIcon = { IconButton(onClick = onBack) { Icon(MeyarIcons.ArrowBackRtl, contentDescription = "رجوع") } }) }
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(paragraphs) { paragraph ->
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Text(paragraph, Modifier.padding(16.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun SimpleScreen(title: String, db: MeyarDatabase, onBack: () -> Unit) {
    val context = LocalContext.current
    val entries by db.accountingDao().observeEntries().collectAsState(initial = emptyList())
    val baseCurrency = remember {
        context.getSharedPreferences("meyar_currencies", android.content.Context.MODE_PRIVATE)
            .getString("base", "YER") ?: "YER"
    }
    val currencies = (getConfiguredCurrencies(context) + entries.map { it.currency }).distinct().sorted()
    var period by remember { mutableStateOf("الكل") }
    var offset by remember { mutableStateOf(0) }
    var customFrom by remember { mutableStateOf<Long?>(null) }
    var customTo by remember { mutableStateOf<Long?>(null) }
    var selectedCurrency by remember { mutableStateOf(baseCurrency) }
    var filterByCurrency by remember { mutableStateOf(false) }
    var showFilters by remember { mutableStateOf(true) }
    var showSearch by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var showEditUnavailable by remember { mutableStateOf(false) }

    val displayRange = computeDisplayDateRange(period, offset, customFrom, customTo)
    val filterByDate = period != "الكل" || customFrom != null || customTo != null
    val baseEntries = when (title) {
        "الديون" -> entries.filter { it.kind.contains("مدين") || it.kind.contains("دين") || it.debit > 0 }
        "الصرفيات" -> entries.filter { it.kind.contains("صرف") || it.kind.contains("مصروف") }
        else -> entries
    }
    val filteredEntries = baseEntries.filter { entry ->
        val matchesDate = !filterByDate || entry.dateMillis in displayRange.first..displayRange.second
        val matchesCurrency = !filterByCurrency || entry.currency == selectedCurrency
        val term = search.trim()
        val matchesSearch = term.isBlank() ||
            entry.kind.contains(term, true) ||
            entry.accountName.contains(term, true) ||
            entry.description.contains(term, true)
        matchesDate && matchesCurrency && matchesSearch
    }.sortedByDescending { it.dateMillis }

    val totalDebit = filteredEntries.fold(BigDecimal.ZERO) { sum, e -> sum + e.debit }
    val totalCredit = filteredEntries.fold(BigDecimal.ZERO) { sum, e -> sum + e.credit }
    val allSelected = filteredEntries.isNotEmpty() && filteredEntries.all { it.id in selectedIds }

    @Composable
    fun SimpleSelectionBar() {
        SelectionActionBar(
            selectedCount = selectedIds.size,
            allSelected = allSelected,
            onToggleSelectAll = {
                selectedIds = if (allSelected) {
                    selectedIds - filteredEntries.map { it.id }.toSet()
                } else {
                    selectedIds + filteredEntries.map { it.id }.toSet()
                }
            },
            onMessageOrShare = {
                val chosen = filteredEntries.filter { it.id in selectedIds }
                shareText(context, title, chosen.joinToString("\n") { "${it.kind} — ${it.accountName}: ${formatAmountEn(it.amount)} ${it.currency}" })
            },
            onPrint = {
                val rows = filteredEntries.filter { it.id in selectedIds }.map {
                    "${it.kind} • ${it.accountName.ifBlank { it.counterpartyName }}" to "${formatAmountEn(it.amount)} ${it.currency} — ${it.description}"
                }
                printHtmlDocument(context, title, documentHtml(title, rows))
            },
            onClose = { selectedIds = emptySet() }
        )
    }

    Scaffold(
        topBar = {
            MeyarScreenTopBar(
                title = title,
                onBack = onBack,
                onSearchClick = { showSearch = !showSearch },
                onPrintClick = {
                    val rows = filteredEntries.map {
                        "${it.kind} • ${it.accountName.ifBlank { it.counterpartyName }}" to "${formatAmountEn(it.amount)} ${it.currency} — ${it.description}"
                    }
                    printHtmlDocument(context, title, documentHtml(title, rows))
                },
                onFilterClick = { showFilters = !showFilters }
            )
        },
        bottomBar = {
            BottomSummaryBar(
                owed = totalDebit,
                due = totalCredit,
                currencySuffix = if (filterByCurrency) currencyShortSuffix(selectedCurrency) else "",
                menuContent = { expanded, onDismiss ->
                    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
                        DropdownMenuItem(text = { Text("تحديد الكل") }, onClick = {
                            onDismiss()
                            selectedIds = filteredEntries.map { it.id }.toSet()
                        })
                        DropdownMenuItem(text = { Text("طباعة") }, onClick = {
                            onDismiss()
                            val rows = filteredEntries.map {
                                "${it.kind} • ${it.accountName.ifBlank { it.counterpartyName }}" to "${formatAmountEn(it.amount)} ${it.currency} — ${it.description}"
                            }
                            printHtmlDocument(context, title, documentHtml(title, rows))
                        })
                    }
                }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).background(MaterialTheme.colorScheme.background)) {
            if (showSearch) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("ابحث بالنوع أو الحساب أو البيان") },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                    singleLine = true
                )
            }
            if (showFilters) {
                Surface(modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                    Column(Modifier.fillMaxWidth().padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        PeriodRadioRow(
                            selectedPeriod = period,
                            onSelect = { period = it; offset = 0; customFrom = null; customTo = null }
                        )
                        CurrencyFilterRow(
                            currencies = currencies,
                            selectedCurrency = selectedCurrency,
                            onCurrencySelect = { selectedCurrency = it },
                            filterByCurrency = filterByCurrency,
                            onFilterByCurrencyChange = { filterByCurrency = it }
                        )
                        if (selectedIds.isNotEmpty()) SimpleSelectionBar()
                        DateRangeBar(
                            fromMillis = displayRange.first,
                            toMillis = displayRange.second,
                            onPickFrom = { showDatePicker(context, displayRange.first, false) { customFrom = it } },
                            onPickTo = { showDatePicker(context, displayRange.second, true) { customTo = it } },
                            onPrevPeriod = { if (period == "الكل") period = "شهري"; customFrom = null; customTo = null; offset -= 1 },
                            onNextPeriod = { if (period == "الكل") period = "شهري"; customFrom = null; customTo = null; offset += 1 }
                        )
                    }
                }
            } else if (selectedIds.isNotEmpty()) {
                SimpleSelectionBar()
            }
            LedgerTableHeader(col1 = "النوع", col2 = "المبلغ", col3 = "التفاصيل", col4 = "الرصيد")
            if (filteredEntries.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("لا توجد بيانات مسجلة بعد", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(bottom = 16.dp)) {
                    items(filteredEntries.take(200), key = { it.id }) { entry ->
                        val isSelected = entry.id in selectedIds
                        val isDebit = entry.debit > 0.0
                        LedgerTransactionRow(
                            entryId = entry.id,
                            kind = entry.kind,
                            amount = entry.amount,
                            isDebit = isDebit,
                            details = listOfNotNull(entry.accountName.takeIf { it.isNotBlank() }, entry.description.takeIf { it.isNotBlank() }).joinToString(" — "),
                            runningBalance = if (isDebit) entry.debit else entry.credit,
                            dateMillis = entry.dateMillis,
                            showDate = true,
                            isSelected = isSelected,
                            onClick = {
                                if (selectedIds.isNotEmpty()) selectedIds = if (isSelected) selectedIds - entry.id else selectedIds + entry.id
                            },
                            onLongClick = {
                                selectedIds = if (isSelected) selectedIds - entry.id else selectedIds + entry.id
                            },
                            onEdit = { showEditUnavailable = true },
                            onPdf = {
                                val rows = listOf(
                                    "النوع" to entry.kind,
                                    "الحساب" to entry.accountName,
                                    "المبلغ" to "${formatAmountEn(entry.amount)} ${entry.currency}",
                                    "التفاصيل" to entry.description,
                                    "التاريخ" to formatDateTimeEn(entry.dateMillis)
                                )
                                printHtmlDocument(context, "عملية ${entry.kind}", documentHtml("تفاصيل العملية", rows))
                            },
                            onShare = {
                                shareText(context, "مشاركة العملية", "${entry.kind} — ${entry.accountName}\n${formatAmountEn(entry.amount)} ${entry.currency}\n${entry.description}")
                            }
                        )
                    }
                }
            }
        }
    }
    if (showEditUnavailable) {
        AlertDialog(
            onDismissRequest = { showEditUnavailable = false },
            title = { Text("تعديل العملية") },
            text = { Text("تعديل/حذف قيود دفتر الأستاذ المباشر غير متاح حفاظاً على توازن القيد المحاسبي.") },
            confirmButton = { TextButton(onClick = { showEditUnavailable = false }) { Text("حسناً") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfessionalDashboard(
    db: MeyarDatabase,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val dao = remember(db) { db.accountingDao() }
    val invoices by dao.observeInvoices().collectAsState(initial = emptyList())
    val accounts by dao.observeAccounts().collectAsState(initial = emptyList())
    val items by dao.observeItems().collectAsState(initial = emptyList())
    val entries by dao.observeEntries().collectAsState(initial = emptyList())
    val stockMovements by dao.observeStockMovements().collectAsState(initial = emptyList())
    val baseCurrency = remember {
        context.getSharedPreferences("meyar_currencies", android.content.Context.MODE_PRIVATE)
            .getString("base", "YER") ?: "YER"
    }
    val defaultCurrency = remember {
        context.getSharedPreferences("meyar_settings", android.content.Context.MODE_PRIVATE)
            .getString("default_currency", baseCurrency) ?: baseCurrency
    }
    val availableCurrencies = remember(entries, invoices, baseCurrency) {
        (getConfiguredCurrencies(context) + invoices.map { it.currency } + entries.map { it.currency })
            .distinct()
    }
    var selectedCurrency by remember {
        mutableStateOf(defaultCurrency.takeIf { it in availableCurrencies } ?: baseCurrency)
    }
    val monthStart = remember {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val previousMonthStart = remember(monthStart) {
        Calendar.getInstance().apply {
            timeInMillis = monthStart
            add(Calendar.MONTH, -1)
        }.timeInMillis
    }
    val metrics = remember(
        selectedCurrency, baseCurrency, monthStart, previousMonthStart,
        invoices, accounts, entries, items, stockMovements
    ) {
        computeCurrencyDashboardMetrics(
            currency = selectedCurrency,
            baseCurrency = baseCurrency,
            monthStartMillis = monthStart,
            previousMonthStartMillis = previousMonthStart,
            invoices = invoices,
            accounts = accounts,
            entries = entries,
            items = items,
            stockMovements = stockMovements
        )
    }
    val monthlyPoints = remember(selectedCurrency, invoices, entries) {
        computeMonthlySalesSeries(selectedCurrency, invoices, entries, months = 6)
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("لوحة المعلومات") }, navigationIcon = {
                IconButton(onClick = onBack) { Icon(MeyarIcons.ArrowBackRtl, contentDescription = "رجوع") }
            })
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("مؤشرات المتجر", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = MeyarGreen)
            }
            item {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    availableCurrencies.forEach { code ->
                        FilterChip(
                            selected = selectedCurrency == code,
                            onClick = { selectedCurrency = code },
                            label = { Text(code) }
                        )
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Card(Modifier.weight(1f)) {
                        Column(Modifier.padding(14.dp)) {
                            Text("مبيعات الشهر", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                            Text(
                                "${formatNumber(metrics.salesThisMonth)} $selectedCurrency",
                                fontWeight = FontWeight.Bold,
                                color = MeyarGreen
                            )
                        }
                    }
                    Card(Modifier.weight(1f)) {
                        Column(Modifier.padding(14.dp)) {
                            Text("نمو الشهر", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                            Text(
                                "${formatNumber(metrics.salesGrowthPercent)}%",
                                fontWeight = FontWeight.Bold,
                                color = if (metrics.salesGrowthPercent.signum() < 0) DebitColor else MeyarGreen
                            )
                        }
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Card(Modifier.weight(1f)) {
                        Column(Modifier.padding(14.dp)) {
                            Text("مستحقات لك", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                            Text(
                                "${formatNumber(metrics.receivables)} $selectedCurrency",
                                fontWeight = FontWeight.Bold,
                                color = MeyarGreen
                            )
                        }
                    }
                    Card(Modifier.weight(1f)) {
                        Column(Modifier.padding(14.dp)) {
                            Text("التزامات عليك", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                            Text(
                                "${formatNumber(metrics.payables)} $selectedCurrency",
                                fontWeight = FontWeight.Bold,
                                color = DebitColor
                            )
                        }
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Card(Modifier.weight(1f)) {
                        Column(Modifier.padding(14.dp)) {
                            Text("المصروفات والصرف", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                            Text(
                                "${formatNumber(metrics.expenses)} $selectedCurrency",
                                fontWeight = FontWeight.Bold,
                                color = DebitColor
                            )
                        }
                    }
                    Card(Modifier.weight(1f)) {
                        Column(Modifier.padding(14.dp)) {
                            Text("نقص مخزون فعلي", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                            Text(
                                "${metrics.lowStockCount}",
                                fontWeight = FontWeight.Bold,
                                color = if (metrics.lowStockCount > 0) DebitColor else MeyarGreen
                            )
                        }
                    }
                }
            }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("ملخص المحاسبة ($selectedCurrency)", fontWeight = FontWeight.Bold, color = MeyarGreen)
                        Text("إجمالي المدين: ${formatNumber(metrics.totalDebit)} $selectedCurrency")
                        Text("إجمالي الدائن: ${formatNumber(metrics.totalCredit)} $selectedCurrency")
                        val balanced = metrics.totalDebit.compareTo(metrics.totalCredit) == 0
                        Text(
                            if (balanced) "الميزان متوازن" else "يوجد فرق ميزان يحتاج مراجعة",
                            color = if (balanced) MeyarGreen else DebitColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            item {
                MonthlyBarChartCard(
                    title = "المبيعات والمصروفات (آخر 6 أشهر)",
                    currency = selectedCurrency,
                    points = monthlyPoints
                )
            }
            item {
                Text("التقارير والأدوات المالية", fontWeight = FontWeight.Bold, color = MeyarGreen, fontSize = 15.sp)
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            onClick = { onNavigate("تقارير الربح") }
                        ) {
                            Icon(MeyarIcons.Chart, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("صافي الربح", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            onClick = { onNavigate("الميزانية العمومية") }
                        ) {
                            Icon(MeyarIcons.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("الميزانية والإقفال", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        androidx.compose.material3.OutlinedButton(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            onClick = { onNavigate("أعمار الديون") }
                        ) {
                            Icon(MeyarIcons.Debt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("أعمار الديون", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                        androidx.compose.material3.OutlinedButton(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            onClick = { onNavigate("تصدير واستيراد Excel") }
                        ) {
                            Icon(MeyarIcons.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Excel / CSV", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
            item {
                Text(
                    "أداء المبيعات ($selectedCurrency): الشهر الحالي ${formatNumber(metrics.salesThisMonth)} مقابل ${formatNumber(metrics.salesPreviousMonth)} في الشهر السابق",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BranchesAndRolesScreen(db: MeyarDatabase, onBack: () -> Unit) {
    val context = LocalContext.current
    val dao = remember(db) { db.accountingDao() }
    val scope = rememberCoroutineScope()
    val branches by dao.observeBranches().collectAsState(initial = emptyList())
    val roles by dao.observeStaffRoles().collectAsState(initial = emptyList())
    var branchName by remember { mutableStateOf("") }
    var branchAddress by remember { mutableStateOf("") }
    var staffName by remember { mutableStateOf("") }
    var staffPin by remember { mutableStateOf("") }
    var roleName by remember { mutableStateOf("كاشير") }
    var activeBranchId by remember { mutableStateOf(ActiveBranchAndStaffPrefs.activeBranchId(context)) }
    var activeStaffName by remember { mutableStateOf(ActiveBranchAndStaffPrefs.activeStaffName(context)) }
    var activeStaffRole by remember { mutableStateOf(ActiveBranchAndStaffPrefs.activeStaffRole(context)) }
    var showStaffSwitch by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("الفروع والموظفون") }, navigationIcon = {
                IconButton(onClick = onBack) { Icon(MeyarIcons.ArrowBackRtl, contentDescription = "رجوع") }
            })
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Card(
                    Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("الجلسة النشطة", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("$activeStaffName ($activeStaffRole)", fontWeight = FontWeight.Bold)
                            Text("الفرع: ${ActiveBranchAndStaffPrefs.activeBranchName(context)}", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                        }
                        Button(onClick = { showStaffSwitch = true }) {
                            Text("تبديل الموظف", fontSize = 12.sp)
                        }
                    }
                }
            }
            item { Text("الفروع", fontWeight = FontWeight.Bold, color = MeyarGreen) }
            item {
                OutlinedTextField(
                    value = branchName,
                    onValueChange = { branchName = it },
                    label = { Text("اسم الفرع") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
            item {
                OutlinedTextField(
                    value = branchAddress,
                    onValueChange = { branchAddress = it },
                    label = { Text("عنوان الفرع") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
            item {
                Button(
                    enabled = branchName.trim().isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val deviceId = runCatching {
                            com.meyarpro.app.cloud.DeviceIdentity.get(context)
                        }.getOrDefault("")
                        val cleanName = branchName.trim()
                        val cleanAddress = branchAddress.trim()
                        scope.launch {
                            val newBranch = BranchEntity(
                                name = cleanName,
                                address = cleanAddress,
                                deviceId = deviceId
                            )
                            dao.insertBranch(newBranch)
                            dao.insertAuditLog(
                                AuditLogEntity(
                                    action = "إضافة",
                                    entityType = "فرع",
                                    entityId = cleanName,
                                    staffName = activeStaffName,
                                    deviceId = deviceId,
                                    newValue = cleanAddress
                                )
                            )
                        }
                        branchName = ""
                        branchAddress = ""
                    }
                ) { Text("إضافة فرع") }
            }
            items(branches, key = { it.id }) { branch ->
                val isSelected = activeBranchId == branch.syncId
                Card(
                    Modifier.fillMaxWidth().clickable {
                        activeBranchId = branch.syncId
                        ActiveBranchAndStaffPrefs.setActiveBranch(context, branch.syncId, branch.name)
                        android.widget.Toast.makeText(context, "تم التبديل إلى فرع: ${branch.name}", android.widget.Toast.LENGTH_SHORT).show()
                    },
                    border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null
                ) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(branch.name, fontWeight = FontWeight.Bold)
                            if (branch.address.isNotBlank()) Text(branch.address, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                        }
                        Text(
                            if (isSelected) "الفرع النشط ✓" else "تفعيل",
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            item { Text("الموظفون والصلاحيات (PIN)", fontWeight = FontWeight.Bold, color = MeyarGreen) }
            item {
                OutlinedTextField(
                    value = staffName,
                    onValueChange = { staffName = it },
                    label = { Text("اسم الموظف") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
            item {
                OutlinedTextField(
                    value = staffPin,
                    onValueChange = { staffPin = normalizeNumericInput(it).take(8) },
                    label = { Text("رمز PIN للدخول (4-8 أرقام، اختياري)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
            item {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("مدير", "محاسب", "كاشير", "مخزن").forEach { role ->
                        FilterChip(
                            selected = roleName == role,
                            onClick = { roleName = role },
                            label = { Text(role) }
                        )
                    }
                }
            }
            item {
                Button(
                    enabled = staffName.trim().isNotBlank() && (staffPin.isEmpty() || staffPin.length in 4..8),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val deviceId = runCatching {
                            com.meyarpro.app.cloud.DeviceIdentity.get(context)
                        }.getOrDefault("")
                        val cleanName = staffName.trim()
                        val pinHash = if (staffPin.length in 4..8) StaffPinCrypto.hashPin(staffPin) else ""
                        scope.launch {
                            dao.insertStaffRole(
                                StaffRoleEntity(
                                    staffName = cleanName,
                                    role = roleName,
                                    pinHash = pinHash,
                                    deviceId = deviceId
                                )
                            )
                            dao.insertAuditLog(
                                AuditLogEntity(
                                    action = "إضافة صلاحية",
                                    entityType = "موظف",
                                    entityId = cleanName,
                                    staffName = activeStaffName,
                                    deviceId = deviceId,
                                    newValue = if (pinHash.isNotEmpty()) "$roleName (محمي بـ PIN)" else roleName
                                )
                            )
                        }
                        staffName = ""
                        staffPin = ""
                    }
                ) { Text("حفظ الموظف والصلاحية") }
            }
            items(roles, key = { it.id }) { role ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(role.staffName, fontWeight = FontWeight.Bold)
                            Text(
                                "${role.role} ${if (role.pinHash.isNotBlank()) "• محمي بـ PIN" else "• بدون PIN"}",
                                color = MeyarGreen,
                                fontSize = 12.sp
                            )
                        }
                        if (activeStaffName == role.staffName) {
                            Text("نشط", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }

    if (showStaffSwitch) {
        StaffLoginDialog(
            roles = roles,
            onDismiss = { showStaffSwitch = false },
            onAuthenticated = { staff ->
                activeStaffName = staff.staffName
                activeStaffRole = staff.role
                ActiveBranchAndStaffPrefs.setActiveStaff(context, staff.staffName, staff.role)
                showStaffSwitch = false
                android.widget.Toast.makeText(context, "تم تسجيل دخول: ${staff.staffName} (${staff.role})", android.widget.Toast.LENGTH_SHORT).show()
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsScreen(
    onBack: () -> Unit,
    onNavigate: (String) -> Unit,
    onThemeChanged: (String) -> Unit = {},
    onLockSettingsChanged: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("meyar_settings", android.content.Context.MODE_PRIVATE) }
    var accountStatement by remember { mutableStateOf(prefs.getBoolean("account_statement", true)) }
    var openingBalance by remember { mutableStateOf(prefs.getBoolean("opening_balance", true)) }
    var voucherDescription by remember { mutableStateOf(prefs.getBoolean("voucher_description", true)) }
    var invoiceDiscount by remember { mutableStateOf(prefs.getBoolean("invoice_discount", true)) }
    var invoiceTax by remember { mutableStateOf(prefs.getBoolean("invoice_tax", true)) }
    var printHeader by remember { mutableStateOf(prefs.getBoolean("print_header", true)) }
    var voucherDate by remember { mutableStateOf(prefs.getBoolean("voucher_show_date", true)) }
    var voucherCurrency by remember { mutableStateOf(prefs.getBoolean("voucher_show_currency", true)) }
    var voucherSides by remember { mutableStateOf(prefs.getBoolean("voucher_show_sides", true)) }
    var defaultSide by remember { mutableStateOf(prefs.getString("voucher_default_side", "عليه") ?: "عليه") }
    var themeMode by remember { mutableStateOf(prefs.getString("theme_mode", "أخضر") ?: "أخضر") }
    var defaultCurrency by remember {
        mutableStateOf(prefs.getString("default_currency", "YER")?.takeIf { it in getConfiguredCurrencies(context) } ?: "YER")
    }
    var appLockEnabled by remember { mutableStateOf(AppLockSettings.isEnabled(context)) }
    var biometricEnabled by remember { mutableStateOf(AppLockSettings.isBiometricEnabled(context)) }
    var showPinSetup by remember { mutableStateOf(false) }

    fun saveSetting(key: String, value: Boolean) {
        prefs.edit().putBoolean(key, value).apply()
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("الإعدادات") }, navigationIcon = { IconButton(onClick = onBack) { Icon(MeyarIcons.ArrowBackRtl, contentDescription = "رجوع") } }) }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item { Text("المظهر والألوان", fontWeight = FontWeight.Bold, color = MeyarGreen) }
            item {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("أخضر", "أزرق", "بنفسجي", "داكن", "تلقائي").forEach { mode ->
                        FilterChip(
                            selected = themeMode == mode,
                            onClick = {
                                themeMode = mode
                                prefs.edit().putString("theme_mode", mode).apply()
                                onThemeChanged(mode)
                            },
                            label = { Text(mode) }
                        )
                    }
                }
            }
            item { Text("العملة الافتراضية", fontWeight = FontWeight.Bold, color = MeyarGreen) }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    getConfiguredCurrencies(context).forEach { currency ->
                        FilterChip(
                            selected = defaultCurrency == currency,
                            onClick = {
                                defaultCurrency = currency
                                prefs.edit().putString("default_currency", currency).apply()
                            },
                            label = { Text(currency) }
                        )
                    }
                }
            }
            item { Text("الأمان والخصوصية", fontWeight = FontWeight.Bold, color = MeyarGreen) }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("قفل التطبيق برمز")
                        Text("يُطلب الرمز عند فتح التطبيق أو العودة إليه", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    }
                    Switch(
                        checked = appLockEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled && !AppLockSettings.hasPin(context)) {
                                showPinSetup = true
                            } else {
                                appLockEnabled = enabled
                                AppLockSettings.setEnabled(context, enabled)
                                if (!enabled) {
                                    biometricEnabled = false
                                    AppLockSettings.setBiometricEnabled(context, false)
                                }
                                onLockSettingsChanged()
                            }
                        }
                    )
                }
            }
            if (AppLockSettings.hasPin(context)) {
                item {
                    TextButton(onClick = { showPinSetup = true }) { Text("تغيير رمز القفل") }
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("السماح بالبصمة أو القياسات الحيوية")
                        Text("يتطلب جهازاً مدعوماً مع بصمة مسجلة", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    }
                    Switch(
                        checked = biometricEnabled,
                        enabled = appLockEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P,
                        onCheckedChange = {
                            biometricEnabled = it
                            AppLockSettings.setBiometricEnabled(context, it)
                            onLockSettingsChanged()
                        }
                    )
                }
            }
            item { Text("إعدادات الحسابات", fontWeight = FontWeight.Bold, color = MeyarGreen) }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("كشف مديونية الحساب", Modifier.weight(1f))
                    Switch(checked = accountStatement, onCheckedChange = { accountStatement = it; saveSetting("account_statement", it) })
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("عرض الرصيد الافتتاحي", Modifier.weight(1f))
                    Switch(checked = openingBalance, onCheckedChange = { openingBalance = it; saveSetting("opening_balance", it) })
                }
            }
            item { Text("إعدادات السندات والفواتير", fontWeight = FontWeight.Bold, color = MeyarGreen) }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("حقل البيان في السند", Modifier.weight(1f))
                    Switch(checked = voucherDescription, onCheckedChange = { voucherDescription = it; saveSetting("voucher_description", it) })
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("إظهار التاريخ في السندات والحركات", Modifier.weight(1f))
                    Switch(checked = voucherDate, onCheckedChange = { voucherDate = it; saveSetting("voucher_show_date", it) })
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("اختيار العملة في السندات والحركات", Modifier.weight(1f))
                    Switch(checked = voucherCurrency, onCheckedChange = { voucherCurrency = it; saveSetting("voucher_show_currency", it) })
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("إظهار زري عليه وله", Modifier.weight(1f))
                    Switch(checked = voucherSides, onCheckedChange = { voucherSides = it; saveSetting("voucher_show_sides", it) })
                }
            }
            item { Text("العملية الافتراضية عند إخفاء الزرين", fontWeight = FontWeight.Bold) }
            item {
                Row {
                    listOf("عليه", "له").forEach { side ->
                        FilterChip(
                            selected = defaultSide == side,
                            onClick = {
                                defaultSide = side
                                prefs.edit().putString("voucher_default_side", side).apply()
                            },
                            label = { Text(side) },
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("الخصم في الفاتورة", Modifier.weight(1f))
                    Switch(checked = invoiceDiscount, onCheckedChange = { invoiceDiscount = it; saveSetting("invoice_discount", it) })
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("الضريبة في الفاتورة", Modifier.weight(1f))
                    Switch(checked = invoiceTax, onCheckedChange = { invoiceTax = it; saveSetting("invoice_tax", it) })
                }
            }
            item { Text("إعدادات الطباعة", fontWeight = FontWeight.Bold, color = MeyarGreen) }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("عرض ترويسة المستند", Modifier.weight(1f))
                    Switch(checked = printHeader, onCheckedChange = { printHeader = it; saveSetting("print_header", it) })
                }
            }
            item { Text("إعدادات وأدوات إضافية", fontWeight = FontWeight.Bold, color = MeyarGreen) }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("العملات", "الفروع والموظفون", "النسخ الاحتياطي", "البيانات الشخصية", "تصميم المستندات والمعاينة", "خادم الويب المحلي")
                        .forEach { destination ->
                            TextButton(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { onNavigate(destination) }
                            ) { Text(destination, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start) }
                        }
                }
            }
        }
    }
    if (showPinSetup) {
        AppPinSetupDialog(
            onDismiss = {
                showPinSetup = false
                appLockEnabled = AppLockSettings.isEnabled(context)
                biometricEnabled = AppLockSettings.isBiometricEnabled(context)
                onLockSettingsChanged()
            },
            onSave = { pin -> AppLockSettings.setPin(context, pin) }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PersonalDataScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("meyar_personal", android.content.Context.MODE_PRIVATE) }
    var country by remember { mutableStateOf(prefs.getString("country", "اليمن") ?: "اليمن") }
    var shopNameArabic by remember { mutableStateOf(prefs.getString("shop_name_ar", "") ?: "") }
    var shopNameEnglish by remember { mutableStateOf(prefs.getString("shop_name_en", "") ?: "") }
    var address by remember { mutableStateOf(prefs.getString("shop_address", "") ?: "") }
    var phone by remember { mutableStateOf(prefs.getString("phone", "") ?: "") }
    var headerFont by remember { mutableStateOf(prefs.getString("header_font", "Sans") ?: "Sans") }
    var logoSize by remember { mutableStateOf(prefs.getString("logo_size", "متوسط") ?: "متوسط") }

    Scaffold(
        topBar = { TopAppBar(title = { Text("البيانات الشخصية") }, navigationIcon = { IconButton(onClick = onBack) { Icon(MeyarIcons.ArrowBackRtl, contentDescription = "رجوع") } }) }
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { Text("بيانات المحل التي ستظهر في المستندات المطبوعة", fontWeight = FontWeight.Bold, color = MeyarGreen) }
            item { OutlinedTextField(shopNameArabic, { shopNameArabic = it }, label = { Text("اسم المحل بالعربية") }, modifier = Modifier.fillMaxWidth(), singleLine = true) }
            item { OutlinedTextField(shopNameEnglish, { shopNameEnglish = it }, label = { Text("اسم المحل بالإنجليزية") }, modifier = Modifier.fillMaxWidth(), singleLine = true) }
            item { OutlinedTextField(address, { address = it }, label = { Text("العنوان") }, modifier = Modifier.fillMaxWidth(), minLines = 2) }
            item { OutlinedTextField(country, { country = it }, label = { Text("الدولة") }, modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(phone, { phone = normalizeNumericInput(it) }, label = { Text("أرقام التواصل") }, modifier = Modifier.fillMaxWidth()) }
            item { Text("حجم الشعار عند الطباعة", fontWeight = FontWeight.Bold) }
            item { Row { listOf("صغير", "متوسط", "كبير").forEach { option -> FilterChip(selected = logoSize == option, onClick = { logoSize = option }, label = { Text(option) }, modifier = Modifier.padding(horizontal = 2.dp)) } } }
            item { Text("نوع خط رأس الصفحة", fontWeight = FontWeight.Bold) }
            item { Row { listOf("Sans", "Serif", "Monospace").forEach { option -> FilterChip(selected = headerFont == option, onClick = { headerFont = option }, label = { Text(option) }, modifier = Modifier.padding(horizontal = 2.dp)) } } }
            item {
                TextButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        prefs.edit()
                            .putString("shop_name_ar", shopNameArabic.trim())
                            .putString("shop_name_en", shopNameEnglish.trim())
                            .putString("shop_address", address.trim())
                            .putString("country", country.trim())
                            .putString("phone", phone.trim())
                            .putString("header_font", headerFont)
                            .putString("logo_size", logoSize)
                            .apply()
                        android.widget.Toast.makeText(
                            context,
                            "تم حفظ البيانات الشخصية",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    }
                ) { Text("حفظ") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CurrenciesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("meyar_currencies", android.content.Context.MODE_PRIVATE) }
    var baseCurrency by remember { mutableStateOf(prefs.getString("base", "YER") ?: "YER") }
    var currencies by remember { mutableStateOf(getConfiguredCurrencies(context)) }
    var newCurrency by remember { mutableStateOf("") }

    Scaffold(
        topBar = { TopAppBar(title = { Text("العملات") }, navigationIcon = { IconButton(onClick = onBack) { Icon(MeyarIcons.ArrowBackRtl, contentDescription = "رجوع") } }) }
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { Text("العملة الأساسية", fontWeight = FontWeight.Bold) }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(newCurrency, { newCurrency = it.uppercase() }, label = { Text("أضف عملة") }, modifier = Modifier.weight(1f))
                    TextButton(
                        enabled = newCurrency.isNotBlank(),
                        onClick = {
                            val code = newCurrency.trim()
                            currencies = (currencies + code).distinct()
                            prefs.edit().putStringSet("list", currencies.toSet()).apply()
                            newCurrency = ""
                        }
                    ) { Text("إضافة") }
                }
            }
            items(currencies) { currency ->
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = if (baseCurrency == currency) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface)) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = baseCurrency == currency, onClick = {
                            baseCurrency = currency
                            prefs.edit().putString("base", currency).apply()
                            context.getSharedPreferences("meyar_settings", android.content.Context.MODE_PRIVATE)
                                .edit().putString("default_currency", currency).apply()
                        })
                        TextButton(onClick = {
                            baseCurrency = currency
                            prefs.edit().putString("base", currency).apply()
                            context.getSharedPreferences("meyar_settings", android.content.Context.MODE_PRIVATE)
                                .edit().putString("default_currency", currency).apply()
                        }) { Text("العملة الأساسية") }
                        Text(currency, Modifier.weight(1f), fontWeight = if (baseCurrency == currency) FontWeight.Bold else FontWeight.Normal)
                        if (currency !in setOf("YER", "USD", "SAR")) {
                            TextButton(onClick = {
                                currencies = currencies - currency
                                prefs.edit().putStringSet("list", currencies.toSet()).apply()
                                if (baseCurrency == currency) {
                                    baseCurrency = currencies.firstOrNull() ?: "YER"
                                    prefs.edit().putString("base", baseCurrency).apply()
                                }
                            }) { Text("حذف") }
                        }
                    }
                }
            }
        }
    }
}

internal fun getConfiguredCurrencies(context: android.content.Context): List<String> {
    val prefs = context.getSharedPreferences("meyar_currencies", android.content.Context.MODE_PRIVATE)
    val values = prefs.getStringSet("list", null)?.toList().orEmpty()
    val base = prefs.getString("base", "YER") ?: "YER"
    return (listOf(base, "YER", "USD", "SAR") + values).distinct()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LocalWebServerScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("meyar_local_server", android.content.Context.MODE_PRIVATE) }
    var enabled by remember { mutableStateOf(LocalWebServer.isRunning()) }
    var portText by remember { mutableStateOf(prefs.getString("port", "8080") ?: "8080") }
    var requireAuth by remember { mutableStateOf(prefs.getBoolean("auth", true)) }
    var username by remember { mutableStateOf(prefs.getString("username", "admin") ?: "admin") }
    var password by remember { mutableStateOf("") }
    var message by remember { mutableStateOf(if (enabled) "الخادم يعمل" else "الخادم متوقف") }

    Scaffold(
        topBar = { TopAppBar(title = { Text("خادم الويب المحلي (الكمبيوتر)") }, navigationIcon = { IconButton(onClick = onBack) { Icon(MeyarIcons.ArrowBackRtl, contentDescription = "رجوع") } }) }
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("تشغيل الخادم", Modifier.weight(1f), fontWeight = FontWeight.Bold)
                    Switch(checked = enabled, onCheckedChange = { checked ->
                        val port = parseLocalizedInt(portText) ?: 8080
                        try {
                            if (checked) {
                                if (requireAuth && password.isBlank()) {
                                    message = "أدخل كلمة مرور للمصادقة قبل تشغيل الخادم"
                                } else {
                                    LocalWebServer.start(context, port, requireAuth, username.trim(), password)
                                    prefs.edit()
                                        .putString("port", port.toString())
                                        .putBoolean("auth", requireAuth)
                                        .putString("username", username.trim())
                                        .remove("password")
                                        .apply()
                                    enabled = true
                                    message = "الخادم يعمل على المنفذ $port"
                                }
                            } else {
                                LocalWebServer.stop()
                                enabled = false
                                message = "الخادم متوقف"
                            }
                        } catch (error: Exception) {
                            enabled = false
                            message = error.message ?: "تعذر تشغيل الخادم"
                        }
                    })
                }
            }
            item { Text("حالة الخادم: $message", color = MeyarGreen, fontWeight = FontWeight.Bold) }
            item { OutlinedTextField(portText, { portText = normalizeNumericInput(it) }, label = { Text("المنفذ") }, modifier = Modifier.fillMaxWidth()) }
            item {
                val address = if (enabled) LocalWebServer.localAddress(context) else "غير متصل"
                val port = LocalWebServer.portOrNull() ?: portText
                OutlinedTextField("$address:$port", {}, label = { Text("عنوان الخادم") }, readOnly = true, modifier = Modifier.fillMaxWidth())
            }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("إعدادات المصادقة", Modifier.weight(1f), fontWeight = FontWeight.Bold)
                    Switch(checked = requireAuth, onCheckedChange = { requireAuth = it })
                }
            }
            item { OutlinedTextField(username, { username = it }, label = { Text("اسم مستخدم الويب") }, modifier = Modifier.fillMaxWidth(), enabled = requireAuth) }
            item { OutlinedTextField(password, { password = it }, label = { Text("كلمة المرور") }, modifier = Modifier.fillMaxWidth(), enabled = requireAuth) }
            item { Text("الوضع: قراءة فقط وطباعة آمنة", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            item { Text("تنبيه: اتصال الخادم المحلي غير مشفر؛ استخدم شبكة موثوقة وكلمة مرور مخصصة.", color = DebitColor) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DocumentDesignScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("meyar_document", android.content.Context.MODE_PRIVATE) }
    var documentType by remember { mutableStateOf(prefs.getString("document_type", "فاتورة") ?: "فاتورة") }
    var template by remember { mutableStateOf(prefs.getString("template", "كلاسيكي") ?: "كلاسيكي") }

    fun saveTemplate() {
        prefs.edit().putString("document_type", documentType).putString("template", template).apply()
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("تصميم المستندات والمعاينة") }, navigationIcon = { IconButton(onClick = onBack) { Icon(MeyarIcons.ArrowBackRtl, contentDescription = "رجوع") } }) }
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { Text("نوع المستند", fontWeight = FontWeight.Bold) }
            item {
                LazyVerticalGrid(columns = GridCells.Fixed(3), modifier = Modifier.fillMaxWidth().height(116.dp), userScrollEnabled = false, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("سند", "حوالة", "إشعار", "فاتورة", "عرض / طلب", "مستند آخر")) { type ->
                        FilterChip(selected = documentType == type, onClick = { documentType = type }, label = { Text(type) })
                    }
                }
            }
            item { Text("القالب", fontWeight = FontWeight.Bold) }
            item { Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf("كلاسيكي", "مخطط", "حديث").forEach { option -> FilterChip(selected = template == option, onClick = { template = option }, label = { Text(option) }) } } }
            item {
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = if (template == "حديث") MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(12.dp)) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("معيار برو", color = MeyarGreen, fontWeight = FontWeight.Bold)
                        HorizontalDivider()
                        Text(documentType, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                        Text("اسم العميل: __________________")
                        Text("البيان: ______________________")
                        Text("الإجمالي: __________", fontWeight = FontWeight.Bold)
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onBack) { Text("إلغاء") }
                    TextButton(onClick = {
                        saveTemplate()
                        printHtmlDocument(context, "معاينة $documentType", documentHtml(documentType, listOf("القالب" to template, "العميل" to "________________", "الإجمالي" to "0")))
                    }) { Text("فتح PDF") }
                    TextButton(onClick = { saveTemplate(); onBack() }) { Text("حفظ") }
                }
            }
        }
    }
}

private fun formatNumber(value: Double): String = formatQuantityEn(value)
private fun formatNumber(value: BigDecimal): String = formatDecimalEn(value)
