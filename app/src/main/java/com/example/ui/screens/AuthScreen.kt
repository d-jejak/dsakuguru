package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.UserRole
import com.example.ui.components.SoftCard
import com.example.ui.components.SoftGlowingPillButton
import com.example.ui.components.SoftIconCircleButton
import com.example.ui.components.SoftSegmentedControl
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.StatusErrorBg
import com.example.ui.theme.StatusErrorFg
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessFg
import com.example.ui.theme.VioletBright
import com.example.ui.theme.VioletDeep
import com.example.ui.theme.VioletPrimary
import com.example.util.SavedLoginAccount

private enum class AuthTab(val label: String) {
    LOGIN("Masuk"),
    REGISTER("Daftar Guru")
}

@Composable
fun AuthScreen(
    isDarkTheme: Boolean,
    hasAdminAccount: Boolean,
    isCloudSyncing: Boolean,
    cloudSyncHint: String?,
    savedAccounts: List<SavedLoginAccount>,
    initialSavedEmail: String,
    initialSavedPassword: String,
    bannerMessage: String?,
    bannerIsError: Boolean,
    onToggleTheme: () -> Unit,
    onOpenGuide: () -> Unit,
    onSyncCloudAccounts: () -> Unit,
    onLogin: (String, String, Boolean) -> Unit,
    onQuickLoginSavedAccount: (String) -> Unit,
    onForgetSavedAccount: (String) -> Unit,
    onRegisterTeacher: (String, String, String, String, String) -> Unit,
    onSetupInitialAdmin: (fullName: String, email: String, password: String, schoolName: String) -> Unit,
    onResetTeacherAccount: (String, String, String) -> Unit,
    onClearBanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableStateOf(AuthTab.LOGIN) }
    var fullName by remember { mutableStateOf("") }
    var nip by remember { mutableStateOf("") }
    var schoolName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf(initialSavedEmail) }
    var password by remember { mutableStateOf(initialSavedPassword) }
    var rememberCredentials by remember { mutableStateOf(true) }
    var passwordVisible by remember { mutableStateOf(false) }

    var showResetDialog by remember { mutableStateOf(false) }
    var showSetupAdminDialog by remember { mutableStateOf(false) }

    LaunchedEffect(initialSavedEmail, initialSavedPassword) {
        if (email.isBlank() && initialSavedEmail.isNotBlank()) {
            email = initialSavedEmail
            password = initialSavedPassword
        }
    }

    LaunchedEffect(activeTab) {
        onClearBanner()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top bar with Guide & Theme Switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onOpenGuide,
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("auth_open_panduan_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                            contentDescription = "Panduan Penggunaan",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Panduan Aplikasi",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                SoftIconCircleButton(
                    icon = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = if (isDarkTheme) "Mode Siang" else "Mode Malam",
                    onClick = onToggleTheme,
                    tint = if (isDarkTheme) GoldAccent else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("auth_theme_toggle")
                )
            }

            // Brand Hero Card with Custom D'SAKU GURU Logo & Signature Gradient Title + Tagline
            val heroTitleBrush = remember {
                Brush.linearGradient(
                    colors = listOf(
                        Color.White,
                        Color(0xFFFFF4CC),
                        GoldAccent,
                        Color(0xFFFFD54F)
                    )
                )
            }
            val heroTaglineTextBrush = remember {
                Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFFFFF8DC),
                        GoldAccent,
                        Color(0xFFFDE68A)
                    )
                )
            }
            val heroTaglineBorderBrush = remember {
                Brush.horizontalGradient(
                    colors = listOf(
                        GoldAccent.copy(alpha = 0.72f),
                        Color(0xFFFDE68A).copy(alpha = 0.82f),
                        Color(0xFFE879F9).copy(alpha = 0.72f)
                    )
                )
            }
            val heroTaglineBgBrush = remember {
                Brush.horizontalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.16f),
                        GoldAccent.copy(alpha = 0.22f),
                        Color(0xFFE879F9).copy(alpha = 0.18f)
                    )
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = 16.dp,
                        shape = RoundedCornerShape(28.dp),
                        ambientColor = VioletPrimary.copy(alpha = 0.35f),
                        spotColor = VioletDeep.copy(alpha = 0.45f)
                    )
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                VioletBright,
                                VioletPrimary,
                                VioletDeep,
                                Color(0xFF311068)
                            ),
                            start = Offset(0f, 0f),
                            end = Offset(900f, 700f)
                        )
                    )
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(GoldAccent.copy(alpha = 0.26f), Color.Transparent),
                                center = Offset(size.width * 0.88f, size.height * 0.16f),
                                radius = size.width * 0.55f
                            ),
                            radius = size.width * 0.55f,
                            center = Offset(size.width * 0.88f, size.height * 0.16f)
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFF38BDF8).copy(alpha = 0.22f), Color.Transparent),
                                center = Offset(size.width * 0.12f, size.height * 0.86f),
                                radius = size.width * 0.52f
                            ),
                            radius = size.width * 0.52f,
                            center = Offset(size.width * 0.12f, size.height * 0.86f)
                        )
                    }
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.38f),
                                GoldAccent.copy(alpha = 0.35f),
                                Color.White.copy(alpha = 0.12f)
                            )
                        ),
                        shape = RoundedCornerShape(28.dp)
                    )
                    .padding(horizontal = 20.dp, vertical = 22.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.logo_dsaku_guru),
                        contentDescription = stringResource(id = R.string.app_display_name),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(116.dp)
                    )
                    Text(
                        text = stringResource(id = R.string.app_display_name),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.9.sp,
                            brush = heroTitleBrush
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("auth_gradient_title")
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(heroTaglineBgBrush)
                            .border(1.dp, heroTaglineBorderBrush, RoundedCornerShape(50))
                            .padding(horizontal = 16.dp, vertical = 7.dp)
                            .testTag("auth_gradient_tagline")
                    ) {
                        Text(
                            text = stringResource(id = R.string.app_tagline),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                brush = heroTaglineTextBrush
                            ),
                            textAlign = TextAlign.Center
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(56.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        GoldAccent,
                                        Color(0xFFE879F9),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Text(
                        text = if (activeTab == AuthTab.LOGIN) {
                            "Satu portal login untuk semua guru — kelola kelas, presensi, jurnal, nilai & Asisten AI."
                        } else {
                            "Daftar akun guru sekali saja tanpa pemisahan jenjang. Akun akan disetujui Admin."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f),
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Unified Login / Register Tabs
            SoftSegmentedControl(
                items = AuthTab.entries,
                selectedItem = activeTab,
                labelProvider = { it.label },
                onSelect = { activeTab = it }
            )

            AnimatedVisibility(
                visible = !bannerMessage.isNullOrBlank(),
                enter = expandVertically(
                    animationSpec = spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessMediumLow)
                ) + fadeIn(tween(220)) + scaleIn(
                    initialScale = 0.94f,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium)
                ),
                exit = shrinkVertically(tween(200)) + fadeOut(tween(160))
            ) {
                val msg = bannerMessage.orEmpty()
                val accentColor = if (bannerIsError) StatusErrorFg else StatusSuccessFg
                val containerBg = if (bannerIsError) StatusErrorBg else StatusSuccessBg
                Surface(
                    color = containerBg,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, accentColor.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
                        .testTag("auth_status_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(accentColor.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (bannerIsError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = accentColor,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onClearBanner) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Tutup pesan",
                                tint = accentColor.copy(alpha = 0.75f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Unified Teacher Login / Registration Card (No SD/SMP Split)
            SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 20.dp) {
                if (activeTab == AuthTab.LOGIN && savedAccounts.isNotEmpty()) {
                    Text(
                        text = "Akun Tersimpan (Masuk 1-Klik)",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        savedAccounts.forEach { saved ->
                            Surface(
                                onClick = {
                                    if (!isCloudSyncing) {
                                        onQuickLoginSavedAccount(saved.email)
                                    }
                                },
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .testTag("saved_account_card_${saved.email}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (saved.role == UserRole.ADMIN) {
                                                Icons.Rounded.AdminPanelSettings
                                            } else {
                                                Icons.Rounded.Person
                                            },
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${saved.fullName} (${saved.role.label})",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = saved.email,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            onForgetSavedAccount(saved.email)
                                            if (email.equals(saved.email, ignoreCase = true)) {
                                                email = ""
                                                password = ""
                                            }
                                        },
                                        modifier = Modifier.testTag("forget_saved_account_${saved.email}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Hapus akun tersimpan",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(14.dp))
                }

                if (activeTab == AuthTab.REGISTER) {
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("Nama Lengkap Guru") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_fullname_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = nip,
                        onValueChange = { nip = it },
                        label = { Text("NIP / NUPTK (Opsional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = schoolName,
                        onValueChange = { schoolName = it },
                        label = { Text("Nama Sekolah") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_school_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email Pengguna") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_email_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Kata Sandi (min. 6 karakter)") },
                    singleLine = true,
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (passwordVisible) "Sembunyikan sandi" else "Lihat sandi"
                            )
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_password_input")
                )

                if (activeTab == AuthTab.LOGIN) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Checkbox(
                                checked = rememberCredentials,
                                onCheckedChange = { rememberCredentials = it },
                                modifier = Modifier.testTag("auth_remember_me_checkbox")
                            )
                            Text(
                                text = "Ingat login",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(
                            onClick = { showResetDialog = true },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("auth_reset_account_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LockReset,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Lupa Sandi?",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(16.dp))
                }

                SoftGlowingPillButton(
                    text = if (activeTab == AuthTab.LOGIN) "Masuk Pengguna" else "Ajukan Pendaftaran Guru",
                    icon = if (activeTab == AuthTab.LOGIN) Icons.Rounded.Login else Icons.Rounded.PersonAdd,
                    onClick = {
                        if (activeTab == AuthTab.LOGIN) {
                            onLogin(email, password, rememberCredentials)
                        } else {
                            onRegisterTeacher(fullName, email, password, nip, schoolName)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_submit_button")
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(modifier = Modifier.weight(1f))
                    Text(
                        text = "Akses Admin",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    HorizontalDivider(modifier = Modifier.weight(1f))
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (!hasAdminAccount) {
                    OutlinedButton(
                        onClick = {
                            onClearBanner()
                            showSetupAdminDialog = true
                        },
                        enabled = !isCloudSyncing,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("admin_initial_setup_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Aktivasi Akun Admin (Pertama Kali)",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Belum ada akun Admin di perangkat/cloud. Buat akun Admin atau ketuk Sinkron Akun Cloud di bawah jika akun sudah pernah dibuat.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text(
                        text = "Admin & Guru masuk menggunakan Email dan Kata Sandi pada formulir di atas. Seluruh data kelas, siswa & nilai otomatis pulih dari Cloud saat login.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    onClick = { if (!isCloudSyncing) onSyncCloudAccounts() },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("auth_sync_cloud_accounts_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (isCloudSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.CloudSync,
                                contentDescription = "Sinkron Akun Cloud",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isCloudSyncing) {
                                "Menyinkronkan akun & data Cloud..."
                            } else {
                                "Sinkron Akun & Pulihkan Data Cloud"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (!cloudSyncHint.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = cloudSyncHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showResetDialog) {
        ResetTeacherAccountDialog(
            initialEmail = email,
            onDismiss = { showResetDialog = false },
            onConfirmReset = { resetEmail, schoolOrNip, newPass ->
                showResetDialog = false
                onResetTeacherAccount(resetEmail, schoolOrNip, newPass)
            }
        )
    }

    if (showSetupAdminDialog && !hasAdminAccount) {
        SetupInitialAdminDialog(
            onDismiss = { showSetupAdminDialog = false },
            onConfirmSetup = { adminName, adminEmail, adminPass, adminSchool ->
                showSetupAdminDialog = false
                onSetupInitialAdmin(adminName, adminEmail, adminPass, adminSchool)
            }
        )
    }
}

@Composable
private fun SetupInitialAdminDialog(
    onDismiss: () -> Unit,
    onConfirmSetup: (fullName: String, email: String, password: String, schoolName: String) -> Unit
) {
    var adminName by remember { mutableStateOf("") }
    var adminSchool by remember { mutableStateOf("") }
    var adminEmail by remember { mutableStateOf("") }
    var adminPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null) },
        title = { Text("Aktivasi Akun Admin", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Buat akun Admin utama menggunakan email dan kata sandi pilihan Anda. Setelah aktif, menu aktivasi ini otomatis terkunci.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = adminName,
                    onValueChange = { adminName = it; localError = null },
                    label = { Text("Nama Lengkap Admin") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("setup_admin_name_input")
                )
                OutlinedTextField(
                    value = adminSchool,
                    onValueChange = { adminSchool = it; localError = null },
                    label = { Text("Nama Sekolah / Instansi") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("setup_admin_school_input")
                )
                OutlinedTextField(
                    value = adminEmail,
                    onValueChange = { adminEmail = it; localError = null },
                    label = { Text("Email Admin") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("setup_admin_email_input")
                )
                OutlinedTextField(
                    value = adminPassword,
                    onValueChange = { adminPassword = it; localError = null },
                    label = { Text("Kata Sandi Admin (min. 8 karakter)") },
                    singleLine = true,
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (passwordVisible) "Sembunyikan sandi" else "Lihat sandi"
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("setup_admin_password_input")
                )
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it; localError = null },
                    label = { Text("Ulangi Kata Sandi Admin") },
                    singleLine = true,
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (!localError.isNullOrBlank()) {
                    Text(
                        text = localError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusErrorFg
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        adminName.trim().length < 3 -> localError = "Nama lengkap minimal 3 karakter."
                        adminSchool.trim().length < 3 -> localError = "Nama sekolah minimal 3 karakter."
                        !adminEmail.trim().contains("@") -> localError = "Masukkan format email yang valid."
                        adminPassword.length < 8 -> localError = "Kata sandi Admin minimal 8 karakter."
                        adminPassword != confirmPassword -> localError = "Konfirmasi kata sandi tidak cocok."
                        else -> onConfirmSetup(adminName, adminEmail, adminPassword, adminSchool)
                    }
                },
                modifier = Modifier.testTag("confirm_setup_admin_button")
            ) {
                Text("Aktifkan Admin")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

@Composable
private fun ResetTeacherAccountDialog(
    initialEmail: String,
    onDismiss: () -> Unit,
    onConfirmReset: (email: String, schoolOrNip: String, newPassword: String) -> Unit
) {
    var resetEmail by remember { mutableStateOf(initialEmail) }
    var schoolOrNip by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.LockReset, contentDescription = null) },
        title = { Text("Reset Akun Pengguna", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Masukkan email terdaftar beserta Nama Sekolah atau NIP untuk mengatur ulang kata sandi akun Anda.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = resetEmail,
                    onValueChange = { resetEmail = it; localError = null },
                    label = { Text("Email Terdaftar") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reset_email_input")
                )
                OutlinedTextField(
                    value = schoolOrNip,
                    onValueChange = { schoolOrNip = it; localError = null },
                    label = { Text("Nama Sekolah atau NIP") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reset_verification_input")
                )
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it; localError = null },
                    label = { Text("Kata Sandi Baru (min. 6 karakter)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reset_new_password_input")
                )
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it; localError = null },
                    label = { Text("Ulangi Kata Sandi Baru") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (!localError.isNullOrBlank()) {
                    Text(
                        text = localError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusErrorFg
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        newPassword.length < 6 -> localError = "Kata sandi baru minimal 6 karakter."
                        newPassword != confirmPassword -> localError = "Konfirmasi kata sandi tidak cocok."
                        else -> onConfirmReset(resetEmail, schoolOrNip, newPassword)
                    }
                },
                modifier = Modifier.testTag("confirm_reset_account_button")
            ) {
                Text("Reset Sandi")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}
