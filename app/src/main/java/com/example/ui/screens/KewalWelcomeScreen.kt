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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.firebase.onGoogleSignInClicked
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FinzoAmberText
import com.example.ui.theme.FinzoCharcoal
import com.example.ui.theme.FinzoCreamBg
import com.example.ui.theme.FinzoEspresso
import com.example.ui.theme.FinzoYellow
import com.example.ui.theme.FinzoYellowBright
import com.example.ui.theme.FinzoYellowCard
import com.example.ui.theme.FinzoYellowDeep
import com.example.ui.theme.FinzoYellowOutline
import com.example.ui.theme.FinzoYellowSoft
import com.example.ui.theme.SurfaceWhite
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.launch

@Composable
fun KewalWelcomeScreen(
    isBusy: Boolean = false,
    errorMessage: String? = null,
    onSkipToHome: () -> Unit,
    onGetStarted: () -> Unit,
    onLoginClick: () -> Unit
) {
    val heroScale = remember { Animatable(0.84f) }
    val heroAlpha = remember { Animatable(0f) }
    val titleOffsetY = remember { Animatable(24f) }
    val contentAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            heroAlpha.animateTo(1f, tween(480, easing = FastOutSlowInEasing))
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
            titleOffsetY.animateTo(0f, tween(500, delayMillis = 100, easing = FastOutSlowInEasing))
        }
        launch {
            contentAlpha.animateTo(1f, tween(560, delayMillis = 140, easing = FastOutSlowInEasing))
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "finzo_ambient")
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "finzo_glow_pulse"
    )
    val particleAlpha by infiniteTransition.animateFloat(
        initialValue = 0.30f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(1800), RepeatMode.Reverse),
        label = "finzo_particle_alpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FinzoCreamBg)
            .testTag("finzo_welcome_screen")
    ) {
        // Radiant Yellow-Based Background Canvas + Academic Watermarks
        FinzoYellowBackground(
            glowPulse = glowPulse,
            particleAlpha = particleAlpha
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
            // SECTION 1: TOP HEADER (Finzo Branding + Charcoal Outlined Skip ->)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = FinzoYellow,
                        border = BorderStroke(1.5.dp, FinzoCharcoal),
                        shadowElevation = 3.dp,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.app_icon_finzo),
                            contentDescription = "Finzo Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Text(
                        text = "FINZO",
                        color = FinzoCharcoal,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.6.sp
                    )
                }

                val skipInteraction = remember { MutableInteractionSource() }
                val skipPressed by skipInteraction.collectIsPressedAsState()
                val skipScale by animateFloatAsState(if (skipPressed) 0.94f else 1f, label = "skip_scale")
                Surface(
                    shape = CircleShape,
                    color = SurfaceWhite.copy(alpha = 0.88f),
                    border = BorderStroke(1.4.dp, FinzoCharcoal),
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
                            color = FinzoCharcoal,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Skip to Home",
                            tint = FinzoCharcoal,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // SECTION 2: HERO MEDALLION (Glowing Finzo Yellow Emblem + Floating Study Pills)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .graphicsLayer {
                        alpha = heroAlpha.value
                        scaleX = heroScale.value
                        scaleY = heroScale.value
                    },
                contentAlignment = Alignment.Center
            ) {
                // Pulsing sunlit aura
                Box(
                    modifier = Modifier
                        .size((168 * glowPulse).dp)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    SurfaceWhite.copy(alpha = 0.85f),
                                    FinzoYellowBright.copy(alpha = 0.45f),
                                    Color.Transparent
                                )
                            ),
                            CircleShape
                        )
                )

                // Elevated Finzo Yellow Brand Medallion
                Surface(
                    shape = RoundedCornerShape(34.dp),
                    color = FinzoYellow,
                    border = BorderStroke(3.dp, FinzoCharcoal),
                    shadowElevation = 12.dp,
                    modifier = Modifier.size(128.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.app_icon_finzo),
                        contentDescription = "Finzo Official Emblem",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Floating Left Micro-Badge
                Surface(
                    shape = CircleShape,
                    color = FinzoCharcoal,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset(x = 8.dp, y = (-16).dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = FinzoYellow,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "AI Tutor",
                            color = SurfaceWhite,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Floating Right Micro-Badge
                Surface(
                    shape = CircleShape,
                    color = SurfaceWhite,
                    border = BorderStroke(1.2.dp, FinzoCharcoal.copy(alpha = 0.22f)),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-6).dp, y = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayCircle,
                            contentDescription = null,
                            tint = FinzoAmberText,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Live & HD",
                            color = FinzoCharcoal,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // SECTION 3: WELCOME TITLE ("Welcome to FINZO", "Learn • Prepare • Excel")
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
                    color = FinzoCharcoal.copy(alpha = 0.78f),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.4.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "FIN",
                        color = FinzoCharcoal,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 2.sp
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = FinzoCharcoal,
                        shadowElevation = 4.dp,
                        modifier = Modifier.padding(start = 3.dp)
                    ) {
                        Text(
                            text = "ZO",
                            color = FinzoYellow,
                            fontSize = 34.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 2.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 1.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = CircleShape,
                    color = FinzoYellowSoft,
                    border = BorderStroke(1.dp, FinzoYellowDeep.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = "Learn  •  Prepare  •  Excel",
                        color = FinzoCharcoal,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // SECTION 4: 4 FEATURE CARDS (2x2 Warm Sunlit Yellow-Bordered Cards)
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
                    FinzoFeatureCard(
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        title = "Free Study Material",
                        subtitle = "Quality Notes & PDFs",
                        modifier = Modifier.weight(1f)
                    )
                    FinzoFeatureCard(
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
                    FinzoFeatureCard(
                        icon = Icons.Filled.Assignment,
                        title = "Test & Quiz",
                        subtitle = "Practice & Improve",
                        modifier = Modifier.weight(1f)
                    )
                    FinzoFeatureCard(
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        title = "Track Progress",
                        subtitle = "Monitor Your Growth",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // SECTION 5: MOTIVATIONAL BANNER (High-Contrast Charcoal + Finzo Yellow)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = FinzoCharcoal,
                border = BorderStroke(1.5.dp, FinzoYellow),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(contentAlpha.value)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    FinzoCharcoal,
                                    FinzoEspresso,
                                    FinzoCharcoal
                                )
                            )
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1.1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(FinzoYellow),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.TrackChanges,
                                contentDescription = "Target Mission",
                                tint = FinzoCharcoal,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Your Success",
                                color = FinzoYellow,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                lineHeight = 16.sp
                            )
                            Text(
                                text = "Our Mission",
                                color = SurfaceWhite,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 16.sp
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(34.dp)
                            .background(FinzoYellow.copy(alpha = 0.45f))
                    )

                    Column(
                        horizontalAlignment = Alignment.End,
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 8.dp)
                    ) {
                        Text(
                            text = "Dream Big...",
                            color = FinzoYellowBright,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontStyle = FontStyle.Italic,
                            lineHeight = 16.sp
                        )
                        Text(
                            text = "Achieve Bigger...",
                            color = SurfaceWhite,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontStyle = FontStyle.Italic,
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ErrorRed.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage,
                        color = FinzoCharcoal,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // SECTION 6: MAIN CTA BUTTON (Vibrant Finzo Yellow Gradient Pill + Charcoal Bold Text)
            val startInteraction = remember { MutableInteractionSource() }
            val startPressed by startInteraction.collectIsPressedAsState()
            val startScale by animateFloatAsState(if (startPressed) 0.96f else 1f, label = "start_scale")

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .scale(startScale)
                    .shadow(
                        elevation = 10.dp,
                        shape = CircleShape,
                        ambientColor = FinzoYellowDeep,
                        spotColor = FinzoYellowDeep
                    )
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(FinzoYellowBright, FinzoYellow, FinzoYellowDeep)
                        )
                    )
                    .border(1.5.dp, FinzoCharcoal.copy(alpha = 0.22f), CircleShape)
                    .clickable(
                        interactionSource = startInteraction,
                        indication = null,
                        enabled = !isBusy,
                        onClick = onGetStarted
                    )
                    .testTag("welcome_get_started_button"),
                contentAlignment = Alignment.Center
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        color = FinzoCharcoal,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Get Started",
                            color = FinzoCharcoal,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Get Started",
                            tint = FinzoCharcoal,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // SECTION 7: OR DIVIDER + LOGIN BUTTON
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    thickness = 1.dp,
                    color = FinzoYellowOutline
                )
                Text(
                    text = "OR",
                    color = FinzoAmberText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp
                )
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    thickness = 1.dp,
                    color = FinzoYellowOutline
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            val loginInteraction = remember { MutableInteractionSource() }
            val loginPressed by loginInteraction.collectIsPressedAsState()
            val loginScale by animateFloatAsState(if (loginPressed) 0.96f else 1f, label = "login_scale")

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .scale(loginScale)
                    .clip(CircleShape)
                    .background(SurfaceWhite)
                    .border(
                        width = 1.6.dp,
                        color = FinzoCharcoal,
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
                        tint = FinzoCharcoal,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Login",
                        color = FinzoCharcoal,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun FinzoFeatureCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.2.dp, FinzoYellowOutline),
        shadowElevation = 3.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            SurfaceWhite,
                            FinzoYellowCard.copy(alpha = 0.65f)
                        )
                    )
                )
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(FinzoYellow)
                    .border(1.dp, FinzoCharcoal.copy(alpha = 0.14f), RoundedCornerShape(11.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = FinzoCharcoal,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = title,
                color = FinzoCharcoal,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = FinzoCharcoal.copy(alpha = 0.68f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FinzoYellowBackground(
    glowPulse: Float,
    particleAlpha: Float
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Top radiant Finzo Yellow curved hero backdrop
            val heroWave = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.34f)
                cubicTo(w * 0.72f, h * 0.44f, w * 0.28f, h * 0.28f, 0f, h * 0.38f)
                close()
            }
            drawPath(
                path = heroWave,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        FinzoYellow,
                        FinzoYellowBright,
                        FinzoYellowSoft
                    ),
                    startY = 0f,
                    endY = h * 0.44f
                )
            )

            // Soft sunlit orb top-center
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(SurfaceWhite.copy(alpha = 0.42f), Color.Transparent),
                    center = Offset(w * 0.50f, h * 0.16f),
                    radius = w * 0.52f * glowPulse
                ),
                radius = w * 0.52f * glowPulse,
                center = Offset(w * 0.50f, h * 0.16f)
            )

            // Bottom subtle golden glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(FinzoYellow.copy(alpha = 0.20f), Color.Transparent),
                    center = Offset(w * 0.85f, h * 0.90f),
                    radius = w * 0.55f
                ),
                radius = w * 0.55f,
                center = Offset(w * 0.85f, h * 0.90f)
            )

            // Elegant sweeping golden ribbon accents
            val ribbonTop = Path().apply {
                moveTo(-w * 0.05f, h * 0.36f)
                cubicTo(w * 0.30f, h * 0.26f, w * 0.72f, h * 0.45f, w * 1.05f, h * 0.33f)
            }
            drawPath(
                path = ribbonTop,
                brush = Brush.horizontalGradient(
                    listOf(Color.Transparent, FinzoYellowDeep.copy(alpha = 0.55f), FinzoCharcoal.copy(alpha = 0.16f), Color.Transparent)
                ),
                style = Stroke(width = 3f, cap = StrokeCap.Round)
            )

            // Subtle sunlit sparkle particles
            val particles = listOf(
                Triple(0.14f, 0.12f, 4.5f),
                Triple(0.86f, 0.10f, 5.5f),
                Triple(0.24f, 0.26f, 3.5f),
                Triple(0.78f, 0.25f, 4.5f),
                Triple(0.10f, 0.56f, 4f),
                Triple(0.90f, 0.62f, 4.5f),
                Triple(0.20f, 0.86f, 4f),
                Triple(0.82f, 0.84f, 3.5f)
            )
            particles.forEachIndexed { idx, (px, py, r) ->
                val a = if (idx % 2 == 0) particleAlpha else (1f - particleAlpha).coerceIn(0.2f, 0.85f)
                drawCircle(
                    color = if (py < 0.36f) SurfaceWhite.copy(alpha = a * 0.75f) else FinzoYellowDeep.copy(alpha = a * 0.45f),
                    radius = r,
                    center = Offset(w * px, h * py)
                )
            }
        }

        // Subtle Academic Background Watermarks
        Icon(
            imageVector = Icons.Filled.School,
            contentDescription = null,
            tint = FinzoCharcoal.copy(alpha = 0.06f),
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = 12.dp, y = 76.dp)
                .size(54.dp)
        )
        Icon(
            imageVector = Icons.Filled.EmojiEvents,
            contentDescription = null,
            tint = FinzoCharcoal.copy(alpha = 0.06f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-14).dp, y = 84.dp)
                .size(50.dp)
        )
        Icon(
            imageVector = Icons.Filled.Lightbulb,
            contentDescription = null,
            tint = FinzoYellowDeep.copy(alpha = 0.09f),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = (-8).dp, y = 40.dp)
                .size(48.dp)
        )
        Icon(
            imageVector = Icons.Filled.Edit,
            contentDescription = null,
            tint = FinzoYellowDeep.copy(alpha = 0.09f),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = 6.dp, y = 70.dp)
                .size(46.dp)
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.MenuBook,
            contentDescription = null,
            tint = FinzoYellowDeep.copy(alpha = 0.08f),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = 10.dp, y = (-100).dp)
                .size(52.dp)
        )
    }
}

/**
 * Dedicated Finzo Login Screen reached via the "Login" button on KewalWelcomeScreen.
 */
@Composable
fun KewalLoginScreen(
    isAlreadySignedIn: Boolean,
    signedInEmail: String?,
    onBackToWelcome: () -> Unit,
    onContinueToHome: () -> Unit,
    onOpenAdminLogin: (() -> Unit)? = null,
    onAuthSuccess: (FirebaseUser?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isSigningIn by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FinzoCreamBg)
            .testTag("finzo_login_screen")
    ) {
        FinzoYellowBackground(glowPulse = 0.96f, particleAlpha = 0.55f)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .widthIn(max = 500.dp)
                .align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBackToWelcome,
                    modifier = Modifier.testTag("login_back_to_welcome")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Welcome",
                        tint = FinzoCharcoal
                    )
                }
                Text(
                    text = "Back",
                    color = FinzoCharcoal,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Glowing Finzo Brand Emblem
            Box(
                modifier = Modifier.size(132.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(132.dp)
                        .background(
                            Brush.radialGradient(listOf(SurfaceWhite.copy(alpha = 0.85f), Color.Transparent)),
                            CircleShape
                        )
                )
                Surface(
                    shape = RoundedCornerShape(30.dp),
                    color = FinzoYellow,
                    border = BorderStroke(2.5.dp, FinzoCharcoal),
                    shadowElevation = 10.dp,
                    modifier = Modifier.size(104.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.app_icon_finzo),
                        contentDescription = "Finzo Logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "FIN",
                    color = FinzoCharcoal,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.6.sp
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = FinzoCharcoal,
                    modifier = Modifier.padding(start = 2.dp)
                ) {
                    Text(
                        text = "ZO",
                        color = FinzoYellow,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.6.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Sign in to sync your courses, progress & cloud library",
                color = FinzoCharcoal.copy(alpha = 0.72f),
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(22.dp))

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = SurfaceWhite,
                border = BorderStroke(1.4.dp, FinzoYellowOutline),
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (isAlreadySignedIn && !signedInEmail.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = FinzoYellowCard,
                            border = BorderStroke(1.dp, FinzoYellowDeep.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Signed In Account",
                                    color = FinzoAmberText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = signedInEmail,
                                    color = FinzoCharcoal,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .clip(CircleShape)
                                .background(Brush.horizontalGradient(listOf(FinzoYellowBright, FinzoYellow, FinzoYellowDeep)))
                                .border(1.2.dp, FinzoCharcoal.copy(alpha = 0.2f), CircleShape)
                                .clickable(onClick = onContinueToHome)
                                .testTag("login_continue_home_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Continue to Home",
                                color = FinzoCharcoal,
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
                                    .background(FinzoCharcoal)
                                    .clickable(onClick = onOpenAdminLogin)
                                    .testTag("login_admin_panel_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = FinzoYellow, modifier = Modifier.size(18.dp))
                                    Text("Admin / Co-Admin Panel Login", color = SurfaceWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                            }
                        }
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ErrorRed.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage!!,
                                color = FinzoCharcoal,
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
                                    Brush.horizontalGradient(listOf(SurfaceWhite, FinzoYellowCard))
                                } else {
                                    Brush.horizontalGradient(listOf(FinzoYellowBright, FinzoYellow, FinzoYellowDeep))
                                }
                            )
                            .border(
                                width = 1.4.dp,
                                color = if (isAlreadySignedIn) FinzoCharcoal else FinzoCharcoal.copy(alpha = 0.22f),
                                shape = CircleShape
                            )
                            .clickable(enabled = !isSigningIn) {
                                errorMessage = null
                                isSigningIn = true
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = { signedInUser ->
                                        isSigningIn = false
                                        onAuthSuccess(signedInUser)
                                    },
                                    onAuthError = { msg ->
                                        isSigningIn = false
                                        errorMessage = msg
                                    },
                                    scope = scope,
                                    onAuthCancelled = { reason ->
                                        isSigningIn = false
                                        errorMessage = if (!reason.isNullOrBlank()) {
                                            "Sign-in did not complete ($reason). Please tap Continue with Google and select your account again."
                                        } else {
                                            "Sign-in was cancelled. Tap Continue with Google to select an account."
                                        }
                                    }
                                )
                            }
                            .testTag("finzo_google_sign_in_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSigningIn) {
                            CircularProgressIndicator(
                                color = FinzoCharcoal,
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
                                    tint = FinzoCharcoal,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = if (isAlreadySignedIn) "Switch Google Account" else "Continue with Google",
                                    color = FinzoCharcoal,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    Text(
                        text = "Secured with Google Sign-In & Cloud Sync",
                        color = FinzoCharcoal.copy(alpha = 0.62f),
                        fontSize = 11.5.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
