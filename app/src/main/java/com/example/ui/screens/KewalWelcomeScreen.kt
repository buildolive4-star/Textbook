package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.firebase.onGoogleSignInClicked
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.KewalBlack
import com.example.ui.theme.KewalGold
import com.example.ui.theme.KewalGoldBright
import com.example.ui.theme.KewalGoldDeep
import com.example.ui.theme.KewalMutedText
import com.example.ui.theme.KewalObsidian
import com.example.ui.theme.KewalWhite
import kotlinx.coroutines.launch

@Composable
fun KewalWelcomeScreen(
    isBusy: Boolean = false,
    errorMessage: String? = null,
    onSkipToHome: () -> Unit,
    onGetStarted: () -> Unit,
    onLoginClick: () -> Unit
) {
    // Smooth entrance animations for Hero Logo, Teacher Sticker, and Title
    val heroScale = remember { Animatable(0.84f) }
    val heroAlpha = remember { Animatable(0f) }
    val titleOffsetY = remember { Animatable(24f) }
    val contentAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            heroAlpha.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
        }
        launch {
            heroScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
        launch {
            titleOffsetY.animateTo(0f, tween(550, delayMillis = 120, easing = FastOutSlowInEasing))
        }
        launch {
            contentAlpha.animateTo(1f, tween(600, delayMillis = 160, easing = FastOutSlowInEasing))
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "kewal_ambient")
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "gold_glow_pulse"
    )
    val particleAlpha by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.80f,
        animationSpec = infiniteRepeatable(tween(1800), RepeatMode.Reverse),
        label = "particle_shimmer"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(KewalBlack)
            .testTag("kewal_welcome_screen")
    ) {
        // Section 8: Luxury Black + Golden Ribbons + Particles + Subtle Academic Watermarks
        KewalLuxuryBackground(
            glowPulse = glowPulse,
            particleAlpha = particleAlpha
        )

        // Subtle golden frame inner border
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(6.dp)
                .clip(RoundedCornerShape(26.dp))
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            KewalGoldBright.copy(alpha = 0.45f),
                            KewalGold.copy(alpha = 0.14f),
                            KewalGoldDeep.copy(alpha = 0.40f)
                        )
                    ),
                    shape = RoundedCornerShape(26.dp)
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // SECTION 1: TOP HEADER (Small KEWAL BOARD branding + Golden Outlined Skip ->)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = KewalBlack,
                        border = BorderStroke(1.2.dp, KewalGold),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.app_icon_kewal_board),
                            contentDescription = "KEWAL BOARD Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = KewalWhite, fontWeight = FontWeight.ExtraBold)) {
                                append("KEWAL ")
                            }
                            withStyle(SpanStyle(color = KewalGold, fontWeight = FontWeight.ExtraBold)) {
                                append("BOARD")
                            }
                        },
                        fontSize = 14.sp,
                        letterSpacing = 1.sp
                    )
                }

                // Golden Outlined Skip Button with Arrow Icon
                val skipInteraction = remember { MutableInteractionSource() }
                val skipPressed by skipInteraction.collectIsPressedAsState()
                val skipScale by animateFloatAsState(if (skipPressed) 0.94f else 1f, label = "skip_scale")
                Surface(
                    shape = CircleShape,
                    color = KewalGold.copy(alpha = 0.08f),
                    border = BorderStroke(1.2.dp, KewalGold),
                    modifier = Modifier
                        .scale(skipScale)
                        .height(48.dp)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = skipInteraction,
                            indication = null,
                            enabled = !isBusy,
                            onClick = onSkipToHome
                        )
                        .testTag("welcome_skip_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = "Skip",
                            color = KewalGoldBright,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Skip to Home",
                            tint = KewalGoldBright,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // SECTION 2: HERO SECTION (Teacher Sticker Left + Large KEWAL BOARD Logo Right with Golden Circular Glow)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(182.dp)
                    .graphicsLayer {
                        alpha = heroAlpha.value
                        scaleX = heroScale.value
                        scaleY = heroScale.value
                    }
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Teacher Sticker on Left (original identity, white kurta, beard, hairstyle preserved)
                    Box(
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(140.dp)
                                .background(
                                    Brush.radialGradient(
                                        listOf(
                                            KewalGold.copy(alpha = 0.24f),
                                            Color.Transparent
                                        )
                                    ),
                                    CircleShape
                                )
                        )
                        Image(
                            painter = painterResource(id = R.drawable.kewal_teacher_sticker),
                            contentDescription = "KEWAL BOARD Mentor",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(2.dp)
                        )
                    }

                    // Large KEWAL BOARD Logo on Right with Golden Circular Glow & 3D depth
                    Box(
                        modifier = Modifier
                            .weight(1.05f)
                            .fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        // Outer pulsing golden radial halo
                        Box(
                            modifier = Modifier
                                .size((164 * glowPulse).dp)
                                .background(
                                    Brush.radialGradient(
                                        listOf(
                                            KewalGoldBright.copy(alpha = 0.42f),
                                            KewalGold.copy(alpha = 0.20f),
                                            Color.Transparent
                                        )
                                    ),
                                    CircleShape
                                )
                        )
                        // Subtle circular golden rim behind the emblem
                        Box(
                            modifier = Modifier
                                .size(144.dp)
                                .clip(CircleShape)
                                .background(KewalBlack.copy(alpha = 0.65f))
                                .border(
                                    width = 1.5.dp,
                                    brush = Brush.linearGradient(listOf(KewalGoldBright, KewalGoldDeep, KewalGoldBright)),
                                    shape = CircleShape
                                )
                        )
                        Image(
                            painter = painterResource(id = R.drawable.kewal_board_logo),
                            contentDescription = "KEWAL BOARD Official Emblem",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(152.dp)
                                .shadow(10.dp, RoundedCornerShape(18.dp), ambientColor = KewalGold, spotColor = KewalGold)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // SECTION 3: WELCOME TITLE ("Welcome to", "KEWAL BOARD", "Learn • Prepare • Excel")
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        translationY = titleOffsetY.value
                        alpha = contentAlpha.value
                    }
            ) {
                Text(
                    text = "Welcome to",
                    color = KewalWhite.copy(alpha = 0.86f),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.6.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = KewalWhite, fontWeight = FontWeight.ExtraBold)) {
                            append("KEWAL ")
                        }
                        withStyle(SpanStyle(color = KewalGold, fontWeight = FontWeight.ExtraBold)) {
                            append("BOARD")
                        }
                    },
                    fontSize = 31.sp,
                    letterSpacing = 1.5.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Learn  •  Prepare  •  Excel",
                    color = KewalGoldBright,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.8.sp
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // SECTION 4: 4 FEATURE CARDS (2x2 Black Glass + Golden Border Grid)
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(contentAlpha.value)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KewalFeatureGlassCard(
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        title = "Free Study Material",
                        subtitle = "Quality Notes & PDFs",
                        modifier = Modifier.weight(1f)
                    )
                    KewalFeatureGlassCard(
                        icon = Icons.Filled.PlayCircle,
                        title = "Video Lectures",
                        subtitle = "Learn Anytime",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KewalFeatureGlassCard(
                        icon = Icons.Filled.Assignment,
                        title = "Test & Quiz",
                        subtitle = "Practice & Improve",
                        modifier = Modifier.weight(1f)
                    )
                    KewalFeatureGlassCard(
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        title = "Track Progress",
                        subtitle = "Monitor Your Growth",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // SECTION 5: MOTIVATIONAL GOLDEN-WHITE BANNER
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(contentAlpha.value)
                    .shadow(8.dp, RoundedCornerShape(16.dp), ambientColor = KewalGold, spotColor = KewalGold)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                KewalGoldBright,
                                Color(0xFFFFF8E1),
                                KewalGold
                            )
                        )
                    )
                    .border(1.2.dp, KewalWhite.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 11.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(KewalBlack),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.TrackChanges,
                                contentDescription = "Target Mission",
                                tint = KewalGoldBright,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = "Your Success\nOur Mission",
                            color = KewalBlack,
                            fontSize = 13.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(32.dp)
                            .background(KewalBlack.copy(alpha = 0.22f))
                    )

                    Text(
                        text = "Dream Big...\nAchieve Bigger...",
                        color = KewalBlack,
                        fontSize = 12.5.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.Bold,
                        fontStyle = FontStyle.Italic,
                        textAlign = TextAlign.End,
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 8.dp)
                    )
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ErrorRed.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage,
                        color = KewalWhite,
                        style = MaterialTheme.typography.labelMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // SECTION 6: MAIN CTA BUTTON ("Get Started ->" Golden Gradient Pill)
            val ctaInteraction = remember { MutableInteractionSource() }
            val ctaPressed by ctaInteraction.collectIsPressedAsState()
            val ctaScale by animateFloatAsState(if (ctaPressed) 0.96f else 1f, label = "cta_scale")

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .scale(ctaScale)
                    .shadow(14.dp, CircleShape, ambientColor = KewalGold, spotColor = KewalGoldBright)
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(KewalGoldBright, KewalGold, KewalGoldDeep)
                        )
                    )
                    .clickable(
                        interactionSource = ctaInteraction,
                        indication = null,
                        enabled = !isBusy,
                        onClick = onGetStarted
                    )
                    .testTag("welcome_get_started_button"),
                contentAlignment = Alignment.Center
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        color = KewalBlack,
                        strokeWidth = 2.6.dp,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Get Started",
                            color = KewalBlack,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Get Started",
                            tint = KewalBlack,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // SECTION 7: OR DIVIDER + BLACK TRANSPARENT GOLDEN OUTLINED LOGIN BUTTON
            Row(
                modifier = Modifier.fillMaxWidth(0.75f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    color = KewalGold.copy(alpha = 0.30f)
                )
                Text(
                    text = "OR",
                    color = KewalGoldBright.copy(alpha = 0.85f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                )
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    color = KewalGold.copy(alpha = 0.30f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            val loginInteraction = remember { MutableInteractionSource() }
            val loginPressed by loginInteraction.collectIsPressedAsState()
            val loginScale by animateFloatAsState(if (loginPressed) 0.96f else 1f, label = "login_scale")

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .scale(loginScale)
                    .clip(CircleShape)
                    .background(KewalBlack.copy(alpha = 0.65f))
                    .border(
                        width = 1.4.dp,
                        brush = Brush.horizontalGradient(listOf(KewalGoldDeep, KewalGoldBright, KewalGoldDeep)),
                        shape = CircleShape
                    )
                    .clickable(
                        interactionSource = loginInteraction,
                        indication = null,
                        enabled = !isBusy,
                        onClick = onLoginClick
                    )
                    .testTag("welcome_login_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Person,
                        contentDescription = "Login",
                        tint = KewalGoldBright,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Login",
                        color = KewalWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun KewalFeatureGlassCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .shadow(6.dp, RoundedCornerShape(16.dp), ambientColor = KewalGold.copy(alpha = 0.45f), spotColor = KewalGold.copy(alpha = 0.35f))
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xE61A1A20),
                        Color(0xD90B0B0E)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        KewalGoldBright.copy(alpha = 0.72f),
                        KewalGold.copy(alpha = 0.28f),
                        KewalGoldDeep.copy(alpha = 0.65f)
                    )
                ),
                shape = RoundedCornerShape(16.dp)
            )
            .padding(horizontal = 11.dp, vertical = 11.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(KewalGold.copy(alpha = 0.14f))
                    .border(0.8.dp, KewalGold.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = KewalGoldBright,
                    modifier = Modifier.size(19.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = title,
                    color = KewalWhite,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    color = KewalMutedText,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun KewalLuxuryBackground(
    glowPulse: Float,
    particleAlpha: Float
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Curved golden ribbons + glowing radial light + golden particles
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Soft golden radial ambient lights
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(KewalGold.copy(alpha = 0.18f), Color.Transparent),
                    center = Offset(w * 0.74f, h * 0.22f),
                    radius = w * 0.62f * glowPulse
                ),
                radius = w * 0.62f * glowPulse,
                center = Offset(w * 0.74f, h * 0.22f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(KewalGoldDeep.copy(alpha = 0.12f), Color.Transparent),
                    center = Offset(w * 0.18f, h * 0.78f),
                    radius = w * 0.55f
                ),
                radius = w * 0.55f,
                center = Offset(w * 0.18f, h * 0.78f)
            )

            // Elegant curved golden ribbon 1 (upper sweep)
            val ribbon1 = Path().apply {
                moveTo(-w * 0.1f, h * 0.16f)
                cubicTo(w * 0.28f, h * 0.04f, w * 0.66f, h * 0.30f, w * 1.1f, h * 0.14f)
            }
            drawPath(
                path = ribbon1,
                brush = Brush.horizontalGradient(
                    listOf(Color.Transparent, KewalGoldBright.copy(alpha = 0.35f), KewalGold.copy(alpha = 0.18f), Color.Transparent)
                ),
                style = Stroke(width = 2.4f, cap = StrokeCap.Round)
            )

            // Elegant curved golden ribbon 2 (lower sweep)
            val ribbon2 = Path().apply {
                moveTo(-w * 0.1f, h * 0.72f)
                cubicTo(w * 0.35f, h * 0.84f, w * 0.70f, h * 0.62f, w * 1.1f, h * 0.76f)
            }
            drawPath(
                path = ribbon2,
                brush = Brush.horizontalGradient(
                    listOf(Color.Transparent, KewalGold.copy(alpha = 0.26f), KewalGoldBright.copy(alpha = 0.32f), Color.Transparent)
                ),
                style = Stroke(width = 2f, cap = StrokeCap.Round)
            )

            // Subtle golden particles
            val particles = listOf(
                Triple(0.12f, 0.11f, 3.5f),
                Triple(0.86f, 0.09f, 4.2f),
                Triple(0.48f, 0.14f, 2.8f),
                Triple(0.92f, 0.32f, 3.6f),
                Triple(0.08f, 0.39f, 3.0f),
                Triple(0.24f, 0.64f, 2.6f),
                Triple(0.88f, 0.68f, 3.8f),
                Triple(0.14f, 0.88f, 3.4f),
                Triple(0.82f, 0.91f, 3.0f)
            )
            particles.forEachIndexed { index, (px, py, radius) ->
                val a = if (index % 2 == 0) particleAlpha else (1.05f - particleAlpha).coerceIn(0.2f, 0.75f)
                drawCircle(
                    color = KewalGoldBright.copy(alpha = a * 0.7f),
                    radius = radius,
                    center = Offset(w * px, h * py)
                )
            }
        }

        // Subtle Academic Watermark Illustrations (Books, Cap, Trophy, Bulb, Pencil, Sparkle)
        Icon(
            imageVector = Icons.Filled.School,
            contentDescription = null,
            tint = KewalGold.copy(alpha = 0.07f),
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = 14.dp, y = 76.dp)
                .size(56.dp)
        )
        Icon(
            imageVector = Icons.Filled.EmojiEvents,
            contentDescription = null,
            tint = KewalGold.copy(alpha = 0.07f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-18).dp, y = 220.dp)
                .size(50.dp)
        )
        Icon(
            imageVector = Icons.Filled.Lightbulb,
            contentDescription = null,
            tint = KewalGold.copy(alpha = 0.06f),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = 12.dp, y = 40.dp)
                .size(48.dp)
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.MenuBook,
            contentDescription = null,
            tint = KewalGold.copy(alpha = 0.06f),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = (-14).dp, y = 130.dp)
                .size(54.dp)
        )
        Icon(
            imageVector = Icons.Filled.Edit,
            contentDescription = null,
            tint = KewalGold.copy(alpha = 0.06f),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = 20.dp, y = (-120).dp)
                .size(42.dp)
        )
        Icon(
            imageVector = Icons.Filled.AutoAwesome,
            contentDescription = null,
            tint = KewalGold.copy(alpha = 0.07f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = (-22).dp, y = (-100).dp)
                .size(44.dp)
        )
    }
}

/**
 * Dedicated KEWAL BOARD Login Screen reached via the "Login" button on KewalWelcomeScreen.
 */
@Composable
fun KewalLoginScreen(
    isAlreadySignedIn: Boolean,
    signedInEmail: String?,
    onBackToWelcome: () -> Unit,
    onContinueToHome: () -> Unit,
    onOpenAdminLogin: (() -> Unit)? = null,
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isSigningIn by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(KewalBlack)
            .testTag("kewal_login_screen")
    ) {
        KewalLuxuryBackground(glowPulse = 0.96f, particleAlpha = 0.55f)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 16.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBackToWelcome,
                    modifier = Modifier.testTag("login_back_welcome_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Welcome",
                        tint = KewalGoldBright
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Student & Faculty Login",
                    color = KewalWhite,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            Box(
                modifier = Modifier.size(160.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(156.dp)
                        .background(
                            Brush.radialGradient(listOf(KewalGold.copy(alpha = 0.36f), Color.Transparent)),
                            CircleShape
                        )
                )
                Image(
                    painter = painterResource(id = R.drawable.kewal_board_logo),
                    contentDescription = "KEWAL BOARD Logo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().padding(8.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = KewalWhite, fontWeight = FontWeight.ExtraBold)) {
                        append("KEWAL ")
                    }
                    withStyle(SpanStyle(color = KewalGold, fontWeight = FontWeight.ExtraBold)) {
                        append("BOARD")
                    }
                },
                fontSize = 28.sp,
                letterSpacing = 1.4.sp
            )
            Text(
                text = "Sign in to sync your courses, test ranks & progress",
                color = KewalMutedText,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp)
            )

            Spacer(modifier = Modifier.height(26.dp))

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = KewalObsidian.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, KewalGold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (isAlreadySignedIn && !signedInEmail.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = KewalGold.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, KewalGold.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "Currently Signed In",
                                    color = KewalGoldBright,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = signedInEmail,
                                    color = KewalWhite,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .clip(CircleShape)
                                .background(Brush.horizontalGradient(listOf(KewalGoldBright, KewalGold, KewalGoldDeep)))
                                .clickable(onClick = onContinueToHome)
                                .testTag("login_continue_home_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Continue to Home →",
                                color = KewalBlack,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp
                            )
                        }

                        if (onOpenAdminLogin != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(CircleShape)
                                    .border(1.2.dp, KewalGold, CircleShape)
                                    .clickable(onClick = onOpenAdminLogin)
                                    .testTag("login_admin_access_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = KewalGoldBright, modifier = Modifier.size(18.dp))
                                    Text("Admin / Co-Admin Panel Login", color = KewalWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                            }
                        }
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ErrorRed.copy(alpha = 0.18f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage!!,
                                color = KewalWhite,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .clip(CircleShape)
                            .background(
                                brush = if (isAlreadySignedIn) {
                                    Brush.horizontalGradient(
                                        listOf(
                                            KewalBlack.copy(alpha = 0.7f),
                                            KewalBlack.copy(alpha = 0.7f)
                                        )
                                    )
                                } else {
                                    Brush.horizontalGradient(
                                        listOf(KewalGoldBright, KewalGold, KewalGoldDeep)
                                    )
                                }
                            )
                            .then(
                                if (isAlreadySignedIn) Modifier.border(1.2.dp, KewalGold.copy(alpha = 0.6f), CircleShape)
                                else Modifier
                            )
                            .clickable(enabled = !isSigningIn) {
                                errorMessage = null
                                isSigningIn = true
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        isSigningIn = false
                                        onAuthSuccess()
                                    },
                                    onAuthError = { msg ->
                                        isSigningIn = false
                                        errorMessage = msg
                                    },
                                    scope = scope,
                                    onAuthCancelled = {
                                        isSigningIn = false
                                    }
                                )
                            }
                            .testTag("kewal_google_sign_in_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSigningIn) {
                            CircularProgressIndicator(
                                color = if (isAlreadySignedIn) KewalGold else KewalBlack,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(22.dp)
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.VerifiedUser,
                                    contentDescription = null,
                                    tint = if (isAlreadySignedIn) KewalGoldBright else KewalBlack,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = if (isAlreadySignedIn) "Switch Google Account" else "Continue with Google",
                                    color = if (isAlreadySignedIn) KewalWhite else KewalBlack,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    Text(
                        text = "Protected by Firebase Authentication & Cloud Sync",
                        color = KewalMutedText,
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
