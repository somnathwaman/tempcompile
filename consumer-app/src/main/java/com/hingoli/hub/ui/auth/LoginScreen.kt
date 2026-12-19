package com.hingoli.hub.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import com.google.android.gms.auth.api.identity.GetPhoneNumberHintIntentRequest
import com.google.android.gms.auth.api.identity.Identity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.hingoli.core.config.HingoliConfig
import com.hingoli.hub.ui.components.HingoliConnectLogoMark
import com.hingoli.hub.ui.theme.AccentRed
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val LoginDeepBlue = Color(0xFF0A3D91)
private val LoginBrandBlue = Color(0xFF0B63B8)
private val LoginSkyBlue = Color(0xFF0EA5E9)
private val LoginAmber = Color(0xFFF59E0B)
private val LoginAmberBright = Color(0xFFFBBF24)
private val LoginGreen = Color(0xFF10B981)
private val LoginSlate = Color(0xFF0F172A)
private val LoginMuted = Color(0xFF64748B)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit,
    viewModel: LoginViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var holdProgress by remember { mutableFloatStateOf(0f) }
    var isHoldingLogo by remember { mutableStateOf(false) }
    var isSimLocked by rememberSaveable { mutableStateOf(false) }
    var hintError by rememberSaveable { mutableStateOf<String?>(null) }

    // Navigate on successful login
    LaunchedEffect(uiState.isLoggedIn) {
        if (uiState.isLoggedIn) {
            onLoginSuccess()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        LoginDeepBlue,
                        LoginBrandBlue,
                        LoginSkyBlue,
                        Color.White,
                        Color.White
                    )
                )
            )
    ) {
        // Decorative punchy glow orbs behind the logo hero
        Box(
            modifier = Modifier
                .size(210.dp)
                .offset(x = (-65).dp, y = (-35).dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(LoginAmberBright.copy(alpha = 0.28f), Color.Transparent)
                    )
                )
        )
        Box(
            modifier = Modifier
                .size(230.dp)
                .align(Alignment.TopEnd)
                .offset(x = 70.dp, y = 24.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF38BDF8).copy(alpha = 0.36f), Color.Transparent)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Punchy Brand Hero Section — central logo supports 10s press-and-hold Play Reviewer auto-login
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 26.dp, bottom = 22.dp, start = 20.dp, end = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Live city pill
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(LoginAmberBright)
                        )
                        Text(
                            text = "हिंगोलीचे आपले सुपर अ‍ॅप",
                            color = Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Floating Hingoli Connect Logo Mark (10s press-and-hold Play Reviewer auto-login)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(136.dp)
                        .pointerInput(uiState.isLoading, uiState.isLoggedIn) {
                            detectTapGestures(
                                onPress = {
                                    if (uiState.isLoading || uiState.isLoggedIn) return@detectTapGestures
                                    isHoldingLogo = true
                                    holdProgress = 0f
                                    val timerJob = scope.launch {
                                        val totalMs = 10_000L
                                        val stepMs = 100L
                                        var elapsed = 0L
                                        while (elapsed < totalMs) {
                                            delay(stepMs)
                                            elapsed += stepMs
                                            holdProgress = (elapsed.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
                                        }
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        isHoldingLogo = false
                                        holdProgress = 0f
                                        viewModel.loginAsReviewer()
                                    }
                                    tryAwaitRelease()
                                    timerJob.cancel()
                                    isHoldingLogo = false
                                    holdProgress = 0f
                                }
                            )
                        }
                ) {
                    if (isHoldingLogo && holdProgress >= 0.10f) {
                        CircularProgressIndicator(
                            progress = { holdProgress },
                            color = LoginAmberBright,
                            trackColor = Color.White.copy(alpha = 0.25f),
                            strokeWidth = 5.dp,
                            modifier = Modifier.size(134.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(32.dp),
                        color = Color.White,
                        border = BorderStroke(2.dp, LoginAmberBright.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .size(114.dp)
                            .shadow(
                                elevation = 18.dp,
                                shape = RoundedCornerShape(32.dp),
                                ambientColor = LoginDeepBlue,
                                spotColor = LoginDeepBlue
                            )
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            HingoliConnectLogoMark(size = 86.dp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "हिंगोली कनेक्ट",
                    color = Color.White,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.3.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "HINGOLI CONNECT",
                    color = LoginAmberBright,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 2.4.sp
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Quick value chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                ) {
                    HeroFeatureChip(Icons.Default.DirectionsCar, "ऑटो/कॅब", Color(0xFF34D399))
                    HeroFeatureChip(Icons.Default.ShoppingBag, "बाजार", LoginAmberBright)
                    HeroFeatureChip(Icons.Default.Build, "सेवा", Color(0xFF7DD3FC))
                    HeroFeatureChip(Icons.Default.Call, "कॉल", Color(0xFFFDA4AF))
                }
            }

            // Elevated White Auth Sheet (OTP ONLY)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 380.dp),
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                color = Color.White,
                shadowElevation = 16.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    AnimatedContent(
                        targetState = if (uiState.currentStep == AuthStep.OTP_INPUT) AuthStep.OTP_INPUT else AuthStep.PHONE_INPUT,
                        transitionSpec = {
                            EnterTransition.None togetherWith ExitTransition.None
                        },
                        label = "auth_step"
                    ) { step ->
                        when (step) {
                            AuthStep.OTP_INPUT -> OtpInputStep(
                                uiState = uiState,
                                title = "OTP पडताळणी",
                                subtitle = "तुमच्या मोबाईलवर आलेला 6 अंकी OTP टाका",
                                onOtpChange = viewModel::updateOtp,
                                onVerify = viewModel::verifyOtp,
                                onResend = viewModel::resendOtp,
                                onBack = viewModel::goBack
                            )
                            else -> PhoneInputStep(
                                uiState = uiState,
                                isSimLocked = isSimLocked,
                                hintError = hintError,
                                onSimPhoneSelected = { digits ->
                                    viewModel.updatePhone(digits)
                                    isSimLocked = true
                                    hintError = null
                                },
                                onHintError = { msg -> hintError = msg },
                                onContinue = viewModel::continueWithPhone
                            )
                        }
                    }

                    // Footer Trust & Legal Links
                    LoginFooterLinks()
                }
            }
        }
    }
}

@Composable
private fun HeroFeatureChip(
    icon: ImageVector,
    label: String,
    accent: Color
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color.White.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                color = Color.White,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

private tailrec fun Context.findActivityForSimHint(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivityForSimHint()
    else -> null
}

@Composable
private fun PhoneInputStep(
    uiState: LoginUiState,
    isSimLocked: Boolean,
    hintError: String?,
    onSimPhoneSelected: (String) -> Unit,
    onHintError: (String?) -> Unit,
    onContinue: () -> Unit
) {
    val context = LocalContext.current
    var autoLaunched by rememberSaveable { mutableStateOf(false) }

    val phoneHintLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            runCatching {
                val rawPhone = Identity.getSignInClient(context).getPhoneNumberFromIntent(result.data)
                val digits = rawPhone.filter { it.isDigit() }.takeLast(10)
                if (digits.length == 10) {
                    onSimPhoneSelected(digits)
                } else {
                    onHintError("वैध सिम नंबर सापडला नाही. कृपया पुन्हा टॅप करा.")
                }
            }.onFailure {
                onHintError("सिम नंबर निवडताना अडचण आली. कृपया पुन्हा टॅप करा.")
            }
        } else if (!isSimLocked) {
            onHintError("पुढे जाण्यासाठी कृपया तुमचा सिम नंबर निवडा.")
        }
    }

    val launchSimHint: () -> Unit = {
        if (!isSimLocked) {
            val activity = context.findActivityForSimHint()
            if (activity == null) {
                onHintError("सिम निवडक उपलब्ध नाही.")
            } else {
                val request = GetPhoneNumberHintIntentRequest.builder().build()
                Identity.getSignInClient(activity)
                    .getPhoneNumberHintIntent(request)
                    .addOnSuccessListener { pendingIntent ->
                        runCatching {
                            phoneHintLauncher.launch(
                                IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                            )
                        }.onFailure {
                            onHintError("सिम निवडक सुरू होऊ शकला नाही. कृपया पुन्हा टॅप करा.")
                        }
                    }
                    .addOnFailureListener {
                        onHintError("या डिव्हाइसवर सिम नंबर उपलब्ध नाही. सिम तपासा व पुन्हा टॅप करा.")
                    }
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!autoLaunched && !isSimLocked && uiState.phone.length != 10) {
            autoLaunched = true
            delay(250)
            launchSimHint()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 26.dp)
    ) {
        Text(
            text = "स्वागत आहे! लॉगिन करा",
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold,
            color = LoginSlate
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = if (isSimLocked) {
                "तुमचा सिम नंबर सुरक्षितपणे निवडला गेला आहे."
            } else {
                "कृपया तुमच्या मोबाईलमधील सिम कार्ड नंबर निवडा."
            },
            fontSize = 13.sp,
            color = LoginMuted,
            lineHeight = 18.sp
        )

        Spacer(modifier = Modifier.height(22.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "सिम मोबाईल नंबर",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = LoginSlate
            )
            if (isSimLocked) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = LoginGreen,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(7.dp))

        // Strictly read-only SIM selector field — NO manual typing allowed!
        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = uiState.phone,
                onValueChange = {},
                readOnly = true,
                placeholder = {
                    Text(
                        "सिम नंबर निवडण्यासाठी टॅप करा",
                        color = Color(0xFF64748B),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                leadingIcon = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 12.dp, end = 6.dp)
                    ) {
                        Text(text = "🇮🇳", fontSize = 19.sp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "+91",
                            fontWeight = FontWeight.ExtraBold,
                            color = LoginSlate,
                            fontSize = 15.sp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(24.dp)
                                .background(Color(0xFFCBD5E1))
                        )
                    }
                },
                trailingIcon = {
                    Icon(
                        imageVector = if (isSimLocked) Icons.Default.CheckCircle else Icons.Default.SimCard,
                        contentDescription = null,
                        tint = if (isSimLocked) LoginGreen else LoginBrandBlue,
                        modifier = Modifier.size(22.dp)
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                textStyle = LocalTextStyle.current.copy(
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = LoginSlate
                ),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = if (isSimLocked) LoginGreen else LoginBrandBlue,
                    unfocusedBorderColor = if (isSimLocked) LoginGreen else Color(0xFFCBD5E1),
                    focusedContainerColor = if (isSimLocked) Color(0xFFECFDF5) else Color(0xFFF0F9FF),
                    unfocusedContainerColor = if (isSimLocked) Color(0xFFECFDF5) else Color(0xFFF8FAFC)
                )
            )
            // Intercept taps: open SIM picker when not yet locked; ignore all taps once locked!
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clickable(enabled = !isSimLocked) { launchSimHint() }
            )
        }

        if (isSimLocked) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFFECFDF5),
                border = BorderStroke(1.dp, Color(0xFF6EE7B7))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = LoginGreen,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "सिम नंबर निवडले • SIM Verified",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF065F46)
                    )
                }
            }
        } else if (!hintError.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = hintError,
                fontSize = 12.sp,
                color = AccentRed,
                fontWeight = FontWeight.Medium
            )
        }

        ErrorMessage(uiState.error)

        Spacer(modifier = Modifier.height(20.dp))

        // Punchy Gradient Continue Button (waits for user tap after SIM is selected)
        val canProceed = !uiState.isLoading && isSimLocked && uiState.phone.length == 10
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .shadow(
                    elevation = if (canProceed) 10.dp else 0.dp,
                    shape = RoundedCornerShape(16.dp),
                    ambientColor = LoginBrandBlue,
                    spotColor = LoginSkyBlue
                )
                .clip(RoundedCornerShape(16.dp))
                .background(
                    if (canProceed || uiState.isLoading) {
                        Brush.horizontalGradient(colors = listOf(LoginBrandBlue, LoginSkyBlue))
                    } else {
                        Brush.horizontalGradient(colors = listOf(Color(0xFF94A3B8), Color(0xFF94A3B8)))
                    }
                )
                .clickable(enabled = !uiState.isLoading) {
                    if (isSimLocked && uiState.phone.length == 10) {
                        onContinue()
                    } else {
                        launchSimHint()
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            if (uiState.isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = Color.White,
                    strokeWidth = 2.5.dp
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (isSimLocked) "OTP मिळवा व पुढे जा" else "सिम नंबर निवडा",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Icon(
                        imageVector = if (isSimLocked) Icons.AutoMirrored.Filled.ArrowForward else Icons.Default.SimCard,
                        contentDescription = null,
                        tint = LoginAmberBright,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Trust Pill
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFFECFDF5),
            border = BorderStroke(1.dp, Color(0xFFA7F3D0)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.VerifiedUser,
                    contentDescription = null,
                    tint = LoginGreen,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "100% सुरक्षित OTP लॉगिन • पासवर्डची गरज नाही",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF065F46)
                )
            }
        }
    }
}

@Composable
private fun OtpInputStep(
    uiState: LoginUiState,
    title: String,
    subtitle: String,
    onOtpChange: (String) -> Unit,
    onVerify: () -> Unit,
    onResend: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 22.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = Color(0xFFF1F5F9),
                modifier = Modifier
                    .size(40.dp)
                    .clickable(onClick = onBack)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = LoginSlate,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    fontSize = 21.sp,
                    color = LoginSlate,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "+91 ${uiState.phone}",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = LoginBrandBlue
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFFEFF6FF),
            border = BorderStroke(1.dp, Color(0xFFBFDBFE)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Sms,
                    contentDescription = null,
                    tint = LoginBrandBlue,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = subtitle,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = LoginSlate
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        OutlinedTextField(
            value = uiState.otp,
            onValueChange = onOtpChange,
            label = { Text("6 अंकी OTP") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = { if (uiState.otp.length == 6 && !uiState.isLoading) onVerify() }
            ),
            singleLine = true,
            textStyle = MaterialTheme.typography.headlineSmall.copy(
                letterSpacing = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                color = LoginSlate
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = LoginBrandBlue,
                unfocusedBorderColor = Color(0xFFCBD5E1),
                focusedContainerColor = Color(0xFFF0F9FF),
                unfocusedContainerColor = Color(0xFFF8FAFC)
            )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = "OTP मिळाला नाही? ",
                fontSize = 12.5.sp,
                color = LoginMuted
            )
            Text(
                text = "पुन्हा पाठवा",
                fontSize = 12.5.sp,
                color = LoginBrandBlue,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.clickable(enabled = !uiState.isLoading) { onResend() }
            )
        }

        ErrorMessage(uiState.error)

        Spacer(modifier = Modifier.height(20.dp))

        val canVerify = !uiState.isLoading && uiState.otp.length == 6
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    if (canVerify) {
                        Brush.horizontalGradient(listOf(LoginGreen, Color(0xFF059669)))
                    } else {
                        Brush.horizontalGradient(listOf(Color(0xFF94A3B8), Color(0xFF94A3B8)))
                    }
                )
                .clickable(enabled = canVerify) { onVerify() },
            contentAlignment = Alignment.Center
        ) {
            if (uiState.isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = Color.White,
                    strokeWidth = 2.5.dp
                )
            } else {
                Text(
                    text = "OTP पडताळा व सुरू करा",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun LoginFooterLinks() {
    val context = LocalContext.current
    val openUrl: (String) -> Unit = { url ->
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "पुढे जाताना तुम्ही आमच्या नियम व अटी मान्य करता:",
            fontSize = 10.5.sp,
            color = LoginMuted,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(3.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Terms of Service",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = LoginBrandBlue,
                modifier = Modifier.clickable { openUrl(HingoliConfig.TERMS_OF_SERVICE_URL) }
            )
            Text("•", fontSize = 11.sp, color = Color(0xFFCBD5E1))
            Text(
                text = "Privacy Policy",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = LoginBrandBlue,
                modifier = Modifier.clickable { openUrl(HingoliConfig.PRIVACY_POLICY_URL) }
            )
        }
    }
}

@Composable
private fun ErrorMessage(error: String?) {
    AnimatedVisibility(visible = error != null) {
        error?.let {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFFFEF2F2),
                border = BorderStroke(1.dp, Color(0xFFFECACA)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = it,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AccentRed,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}
