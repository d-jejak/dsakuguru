package com.example.ui.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.Bitmap
import android.view.View
import android.view.WindowManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.StatusErrorBg
import com.example.ui.theme.StatusErrorFg
import com.example.ui.theme.StatusSuccessFg
import com.example.ui.theme.VioletDeep
import com.example.ui.theme.VioletPrimary
import com.example.util.ExamUrlValidator
import kotlinx.coroutines.delay

/**
 * Anti-cheat Google Form Exam Browser:
 * - FLAG_SECURE (blocks screenshots & screen recording)
 * - Activity.startLockTask() (screen pinning to prevent leaving/app switching)
 * - Immersive fullscreen & disabled back navigation
 * - Tracks tab/app switching violations via Lifecycle ON_PAUSE
 * - Blocks copy/paste/long-press selection & non-Google-Form navigation
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ExamLockScreen(
    formUrl: String,
    onExitExam: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var isPageLoading by remember { mutableStateOf(true) }
    var blockedUrlNotice by remember { mutableStateOf<String?>(null) }
    var violationCount by remember { mutableIntStateOf(0) }
    var showViolationWarning by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }
    var elapsedSeconds by remember { mutableLongStateOf(0L) }
    var leftOnceGuard by remember { mutableStateOf(false) }

    // Disable Android Back button during exam
    BackHandler(enabled = true) {
        showExitConfirm = true
    }

    // Live exam timer
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000L)
            elapsedSeconds += 1L
        }
    }

    // Clear blocked URL toast automatically
    LaunchedEffect(blockedUrlNotice) {
        if (blockedUrlNotice != null) {
            delay(3_000L)
            blockedUrlNotice = null
        }
    }

    // Activate FLAG_SECURE, Screen Pinning (Lock Task), and Immersive Fullscreen while active
    DisposableEffect(activity, view, lifecycleOwner) {
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        val insetsController = activity?.window?.let { WindowCompat.getInsetsController(it, view) }
        insetsController?.apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.navigationBars())
        }
        runCatching { activity?.startLockTask() }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    leftOnceGuard = true
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (leftOnceGuard) {
                        leftOnceGuard = false
                        violationCount += 1
                        showViolationWarning = true
                    }
                    // Re-apply pinning prompt if user unpinned
                    runCatching { activity?.startLockTask() }
                    insetsController?.hide(WindowInsetsCompat.Type.navigationBars())
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { activity?.stopLockTask() }
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            insetsController?.show(WindowInsetsCompat.Type.navigationBars())
        }
    }

    val timerText = remember(elapsedSeconds) {
        val h = elapsedSeconds / 3600
        val m = (elapsedSeconds % 3600) / 60
        val s = elapsedSeconds % 60
        if (h > 0) String.format("%02d:%02d:%02d", h, m, s)
        else String.format("%02d:%02d", m, s)
    }

    val antiCopyJs = """
        (function() {
            var style = document.createElement('style');
            style.innerHTML = 'body, p, span, div, label { -webkit-user-select: none !important; user-select: none !important; } input, textarea, [contenteditable="true"] { -webkit-user-select: text !important; user-select: text !important; }';
            document.head.appendChild(style);
            document.addEventListener('copy', function(e){ e.preventDefault(); });
            document.addEventListener('cut', function(e){ e.preventDefault(); });
            document.addEventListener('contextmenu', function(e){ e.preventDefault(); });
        })();
    """.trimIndent()

    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.fillMaxSize().imePadding()) {
            // Minimal Anti-Cheat Header Bar
            Surface(
                color = if (violationCount > 0) Color(0xFF991B1B) else VioletDeep,
                shadowElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.logo_dsaku_guru),
                        contentDescription = "Logo EXAM GO D'SAKU GURU",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(32.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "EXAM GO",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                            color = Color.White,
                            maxLines = 1
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "D'SAKU GURU",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = GoldAccent,
                                maxLines = 1
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Timer, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(timerText, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.9f))
                            }
                            Text(
                                text = "• Pelanggaran: $violationCount",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (violationCount > 0) Color(0xFFFDE68A) else StatusSuccessFg
                            )
                        }
                    }
                    IconButton(
                        onClick = { webViewRef?.reload() },
                        modifier = Modifier.testTag("exam_reload_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Muat ulang soal",
                            tint = Color.White
                        )
                    }
                    OutlinedButton(
                        onClick = { showExitConfirm = true },
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .testTag("exam_exit_button")
                    ) {
                        Icon(Icons.Rounded.Logout, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Selesai", color = Color.White, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }

            if (isPageLoading) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = VioletPrimary
                )
            }

            if (blockedUrlNotice != null) {
                Surface(
                    color = StatusErrorBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = blockedUrlNotice.orEmpty(),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = StatusErrorFg,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            // Locked Google Form WebView
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        isLongClickable = false
                        setOnLongClickListener { true }
                        isHapticFeedbackEnabled = false
                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            setSupportMultipleWindows(false)
                            javaScriptCanOpenWindowsAutomatically = false
                            cacheMode = WebSettings.LOAD_DEFAULT
                            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                            allowFileAccess = false
                            allowContentAccess = false
                        }
                        webChromeClient = object : WebChromeClient() {
                            override fun onCreateWindow(
                                view: WebView?,
                                isDialog: Boolean,
                                isUserGesture: Boolean,
                                resultMsg: android.os.Message?
                            ): Boolean = false
                        }
                        webViewClient = object : WebViewClient() {
                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                isPageLoading = true
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                isPageLoading = false
                                view?.evaluateJavascript(antiCopyJs, null)
                            }

                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val target = request?.url?.toString().orEmpty()
                                return if (ExamUrlValidator.isAllowedDuringExamNavigation(target)) {
                                    false
                                } else {
                                    blockedUrlNotice = "Akses tautan eksternal / aplikasi lain diblokir selama ujian berlangsung."
                                    true
                                }
                            }
                        }
                        webViewRef = this
                        loadUrl(formUrl)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        }

        if (isPageLoading && elapsedSeconds < 4L) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(shape = RoundedCornerShape(18.dp), shadowElevation = 6.dp) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator()
                        Text("Membuka lembar soal ujian...", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Violation Warning Overlay when student tries to switch apps/screens
        if (showViolationWarning) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xEE7F1D1D))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = "Peringatan pelanggaran",
                            tint = StatusErrorFg,
                            modifier = Modifier.size(52.dp)
                        )
                        Text(
                            text = "Peringatan Pindah Layar!",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = StatusErrorFg,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Sistem mendeteksi Anda meninggalkan layar ujian. Pelanggaran ke-$violationCount tercatat selama sesi ini. Mohon tetap berada di halaman soal hingga ujian selesai.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = { showViolationWarning = false },
                            colors = ButtonDefaults.buttonColors(containerColor = StatusErrorFg),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("exam_violation_ack_button")
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Kembali ke Soal Ujian", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            title = { Text("Akhiri Mode Ujian?", fontWeight = FontWeight.ExtraBold) },
            text = {
                Text(
                    buildString {
                        append("Pastikan Anda sudah menekan tombol Kirim (Submit) di Google Form sebelum keluar.")
                        if (violationCount > 0) {
                            append("\n\nTotal catatan pindah layar: $violationCount kali.")
                        }
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showExitConfirm = false
                        onExitExam()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusErrorFg),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Ya, Keluar Ujian", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirm = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Lanjutkan Ujian")
                }
            }
        )
    }
}
