package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import com.example.model.JenjangPendidikan
import com.example.model.NpsnHelper
import com.example.model.RegistrationRoleType
import com.example.model.UserRole
import com.example.model.WhatsAppHelper
import com.example.ui.components.SoftCard
import com.example.ui.components.SoftGlowingPillButton
import com.example.ui.components.SoftIconCircleButton
import com.example.ui.components.SoftSegmentedControl
import com.example.ui.components.TeacherDoorIntroOverlay
import com.example.ui.components.TeacherHeroStageAnimation
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.StatusErrorBg
import com.example.ui.theme.StatusErrorFg
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessFg
import com.example.ui.theme.VioletBright
import com.example.ui.theme.VioletDeep
import com.example.ui.theme.VioletPrimary
import com.example.ui.RegistrationConfirmationInfo
import com.example.util.SavedLoginAccount
import java.net.URLEncoder

private enum class AuthTab(val label: String) {
    LOGIN("Masuk"),
    REGISTER("Daftar Akun")
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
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
    onRegisterTeacher: (
        fullName: String,
        email: String,
        password: String,
        nip: String,
        schoolName: String,
        npsn: String,
        requestedRoleType: RegistrationRoleType,
        jenjang: JenjangPendidikan,
        selectedSubjects: List<String>,
        whatsappNumber: String
    ) -> Unit,
    onSetupInitialAdmin: (fullName: String, email: String, password: String, schoolName: String) -> Unit,
    onResetTeacherAccount: (String, String, String) -> Unit,
    onClearBanner: () -> Unit,
    onOpenExamQr: () -> Unit = {},
    registrationSuccessInfo: RegistrationConfirmationInfo? = null,
    onDismissRegistrationSuccess: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableStateOf(AuthTab.LOGIN) }
    var fullName by remember { mutableStateOf("") }
    var nip by remember { mutableStateOf("") }
    var schoolName by remember { mutableStateOf("") }
    var npsn by remember { mutableStateOf("") }
    var whatsappNumber by remember { mutableStateOf("") }
    var requestedRoleType by remember { mutableStateOf(RegistrationRoleType.GURU_KELAS) }
    var roleDropdownExpanded by remember { mutableStateOf(false) }
    var selectedJenjang by remember { mutableStateOf(JenjangPendidikan.SD) }
    var selectedSubjects by remember { mutableStateOf<List<String>>(emptyList()) }
    var email by remember { mutableStateOf(initialSavedEmail) }
    var password by remember { mutableStateOf(initialSavedPassword) }
    var rememberCredentials by remember { mutableStateOf(true) }
    var passwordVisible by remember { mutableStateOf(false) }

    var showResetDialog by remember { mutableStateOf(false) }
    var showSetupAdminDialog by remember { mutableStateOf(false) }
    var showDoorIntro by rememberSaveable { mutableStateOf(true) }
    val formRevealed = !showDoorIntro

    // Tactile click spinner / micro-animation states for every button on the Auth screen
    val uiScope = rememberCoroutineScope()
    var submitSpinning by remember { mutableStateOf(false) }
    var examSpinning by remember { mutableStateOf(false) }
    var guideSpinning by remember { mutableStateOf(false) }
    var forgotSpinning by remember { mutableStateOf(false) }
    var themeSpinTarget by remember { mutableFloatStateOf(0f) }
    val themeIconSpin by animateFloatAsState(
        targetValue = themeSpinTarget,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMediumLow),
        label = "auth_theme_spin"
    )
    val forgotIconSpin by animateFloatAsState(
        targetValue = if (forgotSpinning) 360f else 0f,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "auth_forgot_spin"
    )
    LaunchedEffect(bannerMessage, bannerIsError) {
        if (!bannerMessage.isNullOrBlank() && bannerIsError) {
            submitSpinning = false
        }
    }

    // Staggered entrance values driven right after the teacher door intro opens
    val topBarAlpha by animateFloatAsState(
        targetValue = if (formRevealed) 1f else 0f,
        animationSpec = tween(durationMillis = 360, delayMillis = 20),
        label = "auth_topbar_alpha"
    )
    val topBarOffsetY by animateFloatAsState(
        targetValue = if (formRevealed) 0f else -24f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
        label = "auth_topbar_y"
    )
    val heroAlpha by animateFloatAsState(
        targetValue = if (formRevealed) 1f else 0f,
        animationSpec = tween(durationMillis = 420, delayMillis = 80),
        label = "auth_hero_alpha"
    )
    val heroScale by animateFloatAsState(
        targetValue = if (formRevealed) 1f else 0.90f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "auth_hero_scale"
    )
    val tabsAlpha by animateFloatAsState(
        targetValue = if (formRevealed) 1f else 0f,
        animationSpec = tween(durationMillis = 380, delayMillis = 160),
        label = "auth_tabs_alpha"
    )
    val tabsOffsetY by animateFloatAsState(
        targetValue = if (formRevealed) 0f else 22f,
        animationSpec = spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessMediumLow),
        label = "auth_tabs_y"
    )
    val cardAlpha by animateFloatAsState(
        targetValue = if (formRevealed) 1f else 0f,
        animationSpec = tween(durationMillis = 460, delayMillis = 220),
        label = "auth_card_alpha"
    )
    val cardOffsetY by animateFloatAsState(
        targetValue = if (formRevealed) 0f else 38f,
        animationSpec = spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessMediumLow),
        label = "auth_card_y"
    )

    // Ambient living animations inside the Login screen
    val infiniteTransition = rememberInfiniteTransition(label = "auth_ambient")
    val orbDrift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "auth_orb_drift"
    )
    val logoFloatY by infiniteTransition.animateFloat(
        initialValue = -3.5f,
        targetValue = 3.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "auth_logo_float"
    )
    val titleShimmerX by infiniteTransition.animateFloat(
        initialValue = -220f,
        targetValue = 680f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "auth_title_shimmer"
    )
    val btnShimmerProgress by infiniteTransition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.45f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, delayMillis = 700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "auth_btn_shimmer"
    )
    val examShimmerProgress by infiniteTransition.animateFloat(
        initialValue = -0.45f,
        targetValue = 1.45f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, delayMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "auth_exam_shimmer"
    )

    // Horizontal shake feedback on error banner
    val cardShakeX = remember { Animatable(0f) }
    LaunchedEffect(bannerMessage, bannerIsError) {
        if (!bannerMessage.isNullOrBlank() && bannerIsError) {
            listOf(-18f, 16f, -12f, 10f, -6f, 4f, 0f).forEach { target ->
                cardShakeX.animateTo(target, animationSpec = tween(durationMillis = 48))
            }
        }
    }

    // Subtle rotation/pop when toggling password visibility
    val eyeSpin by animateFloatAsState(
        targetValue = if (passwordVisible) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium),
        label = "auth_eye_spin"
    )

    LaunchedEffect(initialSavedEmail, initialSavedPassword) {
        if (email.isBlank() && initialSavedEmail.isNotBlank()) {
            email = initialSavedEmail
            password = initialSavedPassword
        }
    }

    LaunchedEffect(activeTab) {
        onClearBanner()
    }

    // Silent background cloud account sync whenever Login screen appears
    LaunchedEffect(Unit) {
        onSyncCloudAccounts()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars),
        contentAlignment = Alignment.TopCenter
    ) {
        // Subtle ambient floating background orbs
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(VioletBright.copy(alpha = if (isDarkTheme) 0.16f else 0.14f), Color.Transparent),
                    center = Offset(w * (0.14f + orbDrift * 0.08f), h * (0.10f + orbDrift * 0.05f)),
                    radius = w * 0.52f
                ),
                radius = w * 0.52f,
                center = Offset(w * (0.14f + orbDrift * 0.08f), h * (0.10f + orbDrift * 0.05f))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(GoldAccent.copy(alpha = if (isDarkTheme) 0.10f else 0.13f), Color.Transparent),
                    center = Offset(w * (0.86f - orbDrift * 0.07f), h * (0.82f - orbDrift * 0.06f)),
                    radius = w * 0.48f
                ),
                radius = w * 0.48f,
                center = Offset(w * (0.86f - orbDrift * 0.07f), h * (0.82f - orbDrift * 0.06f))
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top bar with Guide & Theme Switch
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = topBarAlpha
                        translationY = topBarOffsetY
                    },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = {
                        if (!guideSpinning) {
                            guideSpinning = true
                            uiScope.launch {
                                delay(220)
                                guideSpinning = false
                                onOpenGuide()
                            }
                        }
                    },
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("auth_open_panduan_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (guideSpinning) {
                            OrbitalButtonSpinner(
                                primaryColor = MaterialTheme.colorScheme.primary,
                                secondaryColor = GoldAccent,
                                sizeDp = 17.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                                contentDescription = "Panduan Penggunaan",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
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
                    onClick = {
                        themeSpinTarget += 360f
                        onToggleTheme()
                    },
                    tint = if (isDarkTheme) GoldAccent else MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .graphicsLayer { rotationZ = themeIconSpin }
                        .testTag("auth_theme_toggle")
                )
            }

            // Brand Hero Card with Custom D'SAKU GURU Logo & Animated Gold Shimmer Title + Tagline
            val heroTitleBrush = Brush.linearGradient(
                colors = listOf(
                    Color.White,
                    Color(0xFFFFF4CC),
                    GoldAccent,
                    Color(0xFFFFF8DC),
                    Color(0xFFFFD54F)
                ),
                start = Offset(titleShimmerX, 0f),
                end = Offset(titleShimmerX + 260f, 40f)
            )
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
                    .graphicsLayer {
                        alpha = heroAlpha
                        scaleX = heroScale
                        scaleY = heroScale
                    }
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
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    TeacherHeroStageAnimation(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(132.dp)
                    )
                    Text(
                        text = stringResource(id = R.string.app_display_name),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 22.sp,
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
                            .padding(horizontal = 14.dp, vertical = 4.dp)
                            .testTag("auth_gradient_tagline")
                    ) {
                        Text(
                            text = stringResource(id = R.string.app_tagline),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                brush = heroTaglineTextBrush
                            ),
                            textAlign = TextAlign.Center
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(52.dp)
                            .height(2.5.dp)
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
                }
            }

            // Unified Login / Register Tabs
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = tabsAlpha
                        translationY = tabsOffsetY
                    }
            ) {
                SoftSegmentedControl(
                    items = AuthTab.entries,
                    selectedItem = activeTab,
                    labelProvider = { it.label },
                    onSelect = { activeTab = it }
                )
            }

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
            SoftCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = cardAlpha
                        translationY = cardOffsetY
                        translationX = cardShakeX.value
                    },
                contentPadding = 14.dp
            ) {
                if (activeTab == AuthTab.REGISTER) {
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("Nama Lengkap & Gelar") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_fullname_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Peran / Jenis Akun",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    val roleChevronRotation by animateFloatAsState(
                        targetValue = if (roleDropdownExpanded) 180f else 0f,
                        animationSpec = tween(durationMillis = 200),
                        label = "auth_role_chevron"
                    )
                    fun roleIcon(roleType: RegistrationRoleType) = when (roleType) {
                        RegistrationRoleType.GURU_KELAS -> Icons.Rounded.School
                        RegistrationRoleType.GURU_MAPEL -> Icons.Rounded.MenuBook
                        RegistrationRoleType.GURU_BK -> Icons.Rounded.SupportAgent
                        RegistrationRoleType.KEPALA_SEKOLAH -> Icons.Rounded.AdminPanelSettings
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_role_selector")
                    ) {
                        Surface(
                            onClick = { roleDropdownExpanded = !roleDropdownExpanded },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (roleDropdownExpanded) 2.dp else 1.dp,
                                color = if (roleDropdownExpanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .testTag("auth_role_dropdown_field")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = roleIcon(requestedRoleType),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Pilih Peran / Jenis Akun",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = requestedRoleType.label,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.ExpandMore,
                                    contentDescription = if (roleDropdownExpanded) "Tutup pilihan peran" else "Buka pilihan peran",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .size(24.dp)
                                        .graphicsLayer { rotationZ = roleChevronRotation }
                                )
                            }
                        }
                        AnimatedVisibility(
                            visible = roleDropdownExpanded,
                            enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                            exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    RegistrationRoleType.entries.forEach { roleOpt ->
                                        val isSelected = roleOpt == requestedRoleType
                                        Surface(
                                            onClick = {
                                                requestedRoleType = roleOpt
                                                roleDropdownExpanded = false
                                                selectedSubjects = when (roleOpt) {
                                                    RegistrationRoleType.GURU_BK -> listOf(RegistrationRoleType.SUBJECT_BK)
                                                    RegistrationRoleType.GURU_MAPEL ->
                                                        RegistrationRoleType.sanitizeSelectedSubjects(roleOpt, selectedJenjang, selectedSubjects)
                                                    else -> emptyList()
                                                }
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("auth_role_option_${roleOpt.code}")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Icon(
                                                    imageVector = roleIcon(roleOpt),
                                                    contentDescription = null,
                                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Text(
                                                    text = roleOpt.label,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                    ),
                                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (isSelected) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = "Terpilih",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Text(
                        text = "Peran yang diajukan akan diverifikasi Admin sebelum akun aktif.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Jenjang Sekolah",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    SoftSegmentedControl(
                        items = JenjangPendidikan.entries,
                        selectedItem = selectedJenjang,
                        labelProvider = { it.label },
                        onSelect = { nextJenjang ->
                            selectedJenjang = nextJenjang
                            selectedSubjects = when (requestedRoleType) {
                                RegistrationRoleType.GURU_BK -> listOf(RegistrationRoleType.SUBJECT_BK)
                                RegistrationRoleType.GURU_MAPEL ->
                                    RegistrationRoleType.sanitizeSelectedSubjects(requestedRoleType, nextJenjang, selectedSubjects)
                                else -> emptyList()
                            }
                        }
                    )
                    if (requestedRoleType != RegistrationRoleType.KEPALA_SEKOLAH) {
                        Spacer(modifier = Modifier.height(10.dp))
                        val allowedPool = RegistrationRoleType.allowedSubjectsFor(requestedRoleType, selectedJenjang)
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_mapel_section")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Mata Pelajaran yang Diampu",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                when (requestedRoleType) {
                                    RegistrationRoleType.GURU_KELAS -> {
                                        Text(
                                            text = if (selectedJenjang == JenjangPendidikan.SD) {
                                                "Semua mapel kelas SD otomatis aktif kecuali Pendidikan Agama & PJOK (${allowedPool.size} mapel)."
                                            } else {
                                                "Semua mata pelajaran ${selectedJenjang.code} otomatis tampil & aktif di aplikasi (${allowedPool.size} mapel)."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = allowedPool.joinToString(" • "),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    RegistrationRoleType.GURU_BK -> {
                                        Surface(
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            shape = RoundedCornerShape(50)
                                        ) {
                                            Text(
                                                text = "✓ ${RegistrationRoleType.SUBJECT_BK}",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                            )
                                        }
                                        Text(
                                            text = "Otomatis ditetapkan untuk peran Guru BK.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    RegistrationRoleType.GURU_MAPEL -> {
                                        Text(
                                            text = if (selectedJenjang == JenjangPendidikan.SD) {
                                                "Pilih mata pelajaran Guru Mapel SD yang Anda ampu (Pendidikan Agama / PJOK):"
                                            } else {
                                                "Pilih 1 atau lebih mata pelajaran ${selectedJenjang.code} yang Anda ampu:"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            allowedPool.forEach { mapel ->
                                                val isChecked = selectedSubjects.any { it.equals(mapel, ignoreCase = true) }
                                                FilterChip(
                                                    selected = isChecked,
                                                    onClick = {
                                                        selectedSubjects = if (isChecked) {
                                                            selectedSubjects.filterNot { it.equals(mapel, ignoreCase = true) }
                                                        } else {
                                                            selectedSubjects + mapel
                                                        }
                                                    },
                                                    label = { Text(mapel) },
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .testTag("auth_mapel_chip_${mapel.lowercase().replace(" ", "_")}")
                                                )
                                            }
                                        }
                                    }
                                    RegistrationRoleType.KEPALA_SEKOLAH -> Unit
                                }
                            }
                        }
                    }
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
                    val waHasError = whatsappNumber.isNotEmpty() && !WhatsAppHelper.isValid(whatsappNumber)
                    OutlinedTextField(
                        value = whatsappNumber,
                        onValueChange = { input ->
                            whatsappNumber = WhatsAppHelper.formatInput(input)
                        },
                        label = { Text("Nomor WhatsApp (WA) *") },
                        placeholder = { Text("cth: 081234567890") },
                        singleLine = true,
                        isError = waHasError,
                        supportingText = {
                            Text(
                                text = if (waHasError) {
                                    "Nomor WA minimal 10 digit angka (contoh: 081234567890)."
                                } else {
                                    "Digunakan untuk kontak & koordinasi akun sekolah."
                                }
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_wa_input")
                    )
                    Spacer(modifier = Modifier.height(6.dp))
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
                    val npsnHasError = npsn.isNotEmpty() && !NpsnHelper.isValid(npsn)
                    OutlinedTextField(
                        value = npsn,
                        onValueChange = { input ->
                            npsn = NpsnHelper.normalize(input)
                        },
                        label = { Text("NPSN Sekolah (8 Digit Angka) *") },
                        placeholder = { Text("cth: 20219876") },
                        singleLine = true,
                        isError = npsnHasError,
                        supportingText = {
                            Text(
                                text = if (npsnHasError) {
                                    "NPSN harus tepat 8 digit angka (${npsn.length}/8)."
                                } else {
                                    "Menghubungkan akun Anda dengan sekolah yang sama."
                                }
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_npsn_input")
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }

                CompactAuthInputField(
                    value = email,
                    onValueChange = { email = it },
                    placeholder = "Email Pengguna",
                    leadingIcon = Icons.Rounded.Email,
                    keyboardType = KeyboardType.Email,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_email_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                CompactAuthInputField(
                    value = password,
                    onValueChange = { password = it },
                    placeholder = "Kata Sandi (min. 6 karakter)",
                    leadingIcon = Icons.Rounded.Lock,
                    keyboardType = KeyboardType.Password,
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingContent = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (passwordVisible) "Sembunyikan sandi" else "Lihat sandi",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(20.dp)
                                    .graphicsLayer { rotationY = eyeSpin }
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_password_input")
                )

                if (activeTab == AuthTab.LOGIN) {
                    Spacer(modifier = Modifier.height(2.dp))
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
                            onClick = {
                                if (!forgotSpinning) {
                                    forgotSpinning = true
                                    uiScope.launch {
                                        delay(240)
                                        forgotSpinning = false
                                        showResetDialog = true
                                    }
                                }
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("auth_reset_account_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LockReset,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(16.dp)
                                    .graphicsLayer { rotationZ = forgotIconSpin }
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Lupa Sandi?",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(12.dp))
                }

                val isSubmitBusy = submitSpinning || isCloudSyncing
                AnimatedAuthActionButton(
                    text = if (activeTab == AuthTab.LOGIN) "LOGIN" else "Ajukan Pendaftaran",
                    busyText = if (activeTab == AuthTab.LOGIN) "Memproses..." else "Mendaftar...",
                    icon = if (activeTab == AuthTab.LOGIN) Icons.Rounded.Login else Icons.Rounded.PersonAdd,
                    isBusy = isSubmitBusy,
                    shimmerProgress = if (formRevealed && !isSubmitBusy) btnShimmerProgress else -1f,
                    shimmerColor = Color.White.copy(alpha = 0.28f),
                    gradientColors = listOf(VioletBright, VioletPrimary),
                    onClick = {
                        if (isSubmitBusy) return@AnimatedAuthActionButton
                        submitSpinning = true
                        if (activeTab == AuthTab.LOGIN) {
                            onLogin(email, password, rememberCredentials)
                        } else {
                            val resolvedSubjectsForSubmit = RegistrationRoleType.sanitizeSelectedSubjects(
                                roleType = requestedRoleType,
                                jenjang = selectedJenjang,
                                selected = selectedSubjects
                            )
                            onRegisterTeacher(
                                fullName,
                                email,
                                password,
                                nip,
                                schoolName,
                                npsn,
                                requestedRoleType,
                                selectedJenjang,
                                resolvedSubjectsForSubmit,
                                whatsappNumber
                            )
                        }
                        uiScope.launch {
                            delay(650)
                            if (!isCloudSyncing) submitSpinning = false
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_submit_button")
                )

                if (activeTab == AuthTab.LOGIN) {
                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                    Spacer(modifier = Modifier.height(8.dp))
                    AnimatedAuthActionButton(
                        text = "EXAM GO",
                        busyText = "Membuka Exam...",
                        icon = Icons.Rounded.QrCodeScanner,
                        isBusy = examSpinning,
                        shimmerProgress = if (formRevealed && !examSpinning) examShimmerProgress else -1f,
                        shimmerColor = GoldAccent.copy(alpha = 0.24f),
                        gradientColors = listOf(VioletBright, VioletPrimary),
                        onClick = {
                            if (examSpinning) return@AnimatedAuthActionButton
                            examSpinning = true
                            uiScope.launch {
                                delay(280)
                                examSpinning = false
                                onOpenExamQr()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_exam_qr_button")
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Ujian online anti-nyontek (QR Code & semua link soal) tanpa login guru.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (!hasAdminAccount && !isCloudSyncing) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            onClearBanner()
                            showSetupAdminDialog = true
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("admin_initial_setup_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Aktivasi Akun Admin (Pertama Kali)",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }

        if (showDoorIntro) {
            TeacherDoorIntroOverlay(
                isDarkTheme = isDarkTheme,
                onFinished = { showDoorIntro = false }
            )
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

    if (registrationSuccessInfo != null) {
        RegistrationSuccessConfirmDialog(
            info = registrationSuccessInfo,
            onDismiss = {
                onDismissRegistrationSuccess()
                activeTab = AuthTab.LOGIN
            }
        )
    }
}

@Composable
private fun CompactAuthInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    leadingIcon: ImageVector,
    keyboardType: KeyboardType,
    modifier: Modifier = Modifier,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingContent: (@Composable () -> Unit)? = null
) {
    var focused by remember { mutableStateOf(false) }
    val borderColor = if (focused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    val borderWidth = if (focused) 1.8.dp else 1.dp
    val bgColor = MaterialTheme.colorScheme.surface.copy(alpha = if (focused) 1f else 0.78f)

    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .border(borderWidth, borderColor, RoundedCornerShape(14.dp))
            .padding(start = 12.dp, end = if (trailingContent != null) 0.dp else 12.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = if (focused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                    visualTransformation = visualTransformation,
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focused = it.isFocused }
                )
            }
            if (trailingContent != null) {
                trailingContent()
            }
        }
    }
}

@Composable
private fun OrbitalButtonSpinner(
    primaryColor: Color = Color.White,
    secondaryColor: Color = GoldAccent,
    sizeDp: androidx.compose.ui.unit.Dp = 20.dp
) {
    val infinite = rememberInfiniteTransition(label = "orbital_btn_spinner")
    val angle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 720, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbital_angle"
    )
    Canvas(modifier = Modifier.size(sizeDp)) {
        val strokeOuter = 2.6.dp.toPx()
        val strokeInner = 2.0.dp.toPx()
        drawCircle(
            color = primaryColor.copy(alpha = 0.22f),
            radius = (size.minDimension - strokeOuter) / 2f,
            style = Stroke(width = strokeOuter)
        )
        rotate(degrees = angle) {
            drawArc(
                color = primaryColor,
                startAngle = 0f,
                sweepAngle = 115f,
                useCenter = false,
                topLeft = Offset(strokeOuter / 2f, strokeOuter / 2f),
                size = Size(size.width - strokeOuter, size.height - strokeOuter),
                style = Stroke(width = strokeOuter, cap = StrokeCap.Round)
            )
        }
        val inset = strokeOuter + 2.2.dp.toPx()
        rotate(degrees = -angle * 1.45f) {
            drawArc(
                color = secondaryColor,
                startAngle = 40f,
                sweepAngle = 130f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size((size.width - inset * 2f).coerceAtLeast(2f), (size.height - inset * 2f).coerceAtLeast(2f)),
                style = Stroke(width = strokeInner, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
private fun AnimatedAuthActionButton(
    text: String,
    busyText: String,
    icon: ImageVector,
    isBusy: Boolean,
    shimmerProgress: Float,
    shimmerColor: Color,
    gradientColors: List<Color>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (isBusy) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMedium),
        label = "auth_btn_scale"
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = Color.Transparent,
        shadowElevation = if (isBusy) 4.dp else 10.dp,
        modifier = modifier
            .height(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(50))
            .background(Brush.horizontalGradient(gradientColors))
            .drawWithContent {
                drawContent()
                if (shimmerProgress in 0f..1f) {
                    val bandW = size.width * 0.28f
                    val x = size.width * shimmerProgress - bandW / 2f
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.Transparent, shimmerColor, Color.Transparent),
                            start = Offset(x, 0f),
                            end = Offset(x + bandW, size.height)
                        ),
                        size = size
                    )
                }
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (isBusy) {
                OrbitalButtonSpinner(
                    primaryColor = Color.White,
                    secondaryColor = GoldAccent,
                    sizeDp = 19.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = busyText,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun RegistrationSuccessConfirmDialog(
    info: RegistrationConfirmationInfo,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val waMessage = remember(info) {
        buildString {
            appendLine("Halo Admin ${RegistrationConfirmationInfo.ADMIN_CONFIRM_NAME},")
            appendLine("Saya baru saja berhasil mendaftar akun D'SAKU GURU dan memohon persetujuan pendaftaran akun.")
            appendLine()
            appendLine("Nama : ${info.fullName}")
            appendLine("Email : ${info.email}")
            appendLine("Peran : ${info.roleLabel}")
            appendLine("Jenjang : ${info.jenjangLabel}")
            appendLine("Sekolah : ${info.schoolName}")
            if (info.npsn.isNotBlank()) appendLine("NPSN : ${info.npsn}")
            if (info.whatsappNumber.isNotBlank()) appendLine("No. WA : ${info.whatsappNumber}")
            appendLine()
            append("Terima kasih atas bantuannya.")
        }
    }
    val waUrl = remember(waMessage) {
        "https://wa.me/${RegistrationConfirmationInfo.ADMIN_CONFIRM_WA_URL_DIGITS}?text=" +
            URLEncoder.encode(waMessage, "UTF-8")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = StatusSuccessBg
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Pendaftaran berhasil",
                    tint = StatusSuccessFg,
                    modifier = Modifier
                        .padding(10.dp)
                        .size(28.dp)
                )
            }
        },
        title = {
            Text(
                text = "Pendaftaran Berhasil!",
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Akun Anda telah terdaftar dan menunggu persetujuan Admin sebelum dapat digunakan untuk masuk. Silakan hubungi Admin untuk mempercepat verifikasi pendaftaran.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = StatusSuccessBg,
                    border = BorderStroke(1.dp, StatusSuccessFg.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "KONTAK ADMIN PERSETUJUAN",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            ),
                            color = StatusSuccessFg
                        )
                        Text(
                            text = "Nama Admin : ${RegistrationConfirmationInfo.ADMIN_CONFIRM_NAME}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Nomor WA : ${RegistrationConfirmationInfo.ADMIN_CONFIRM_WA_DISPLAY}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Text(
                    text = "Tekan tombol Konfirmasi Pendaftaran di bawah untuk langsung menghubungi Admin melalui WhatsApp dengan data pendaftaran Anda.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val opened = runCatching {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(waUrl)).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                    }.isSuccess
                    if (!opened) {
                        Toast.makeText(
                            context,
                            "Tidak dapat membuka WhatsApp. Hubungi ${RegistrationConfirmationInfo.ADMIN_CONFIRM_WA_DISPLAY}.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("auth_confirm_registration_wa_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Chat,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Konfirmasi Pendaftaran", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("auth_registration_success_close_button")
            ) {
                Text("Mengerti / Masuk")
            }
        }
    )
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
