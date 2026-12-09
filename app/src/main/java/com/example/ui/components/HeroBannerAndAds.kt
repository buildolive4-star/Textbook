package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSecondary
import com.example.ui.theme.NavyDark
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.VividCoral
import kotlinx.coroutines.delay

private data class HeroSlide(
    val id: String,
    val badge: String,
    val title: String,
    val subtitle: String,
    val ctaLabel: String,
    val accent: Color,
    val gradientStart: Color,
    val gradientMid: Color,
    @DrawableRes val imageRes: Int,
    val icon: ImageVector,
    val onClick: () -> Unit
)

/**
 * Editorial Home Page Hero Banner Carousel that auto-rotates smoothly every 3 seconds (3000ms).
 * Supports swipe gestures, pauses while user drags, and shows animated capsule page indicators.
 */
@Composable
fun AutoRotatingHeroBannerCarousel(
    isPaidUser: Boolean,
    liveClassCount: Int,
    onOpenLiveClasses: () -> Unit,
    onOpenTestSeries: () -> Unit,
    onOpenAiTeacher: () -> Unit,
    onOpenPdfNotes: () -> Unit,
    onOpenProPlans: () -> Unit,
    modifier: Modifier = Modifier
) {
    val slides = remember(isPaidUser, liveClassCount) {
        buildList {
            add(
                HeroSlide(
                    id = "live_classes",
                    badge = if (liveClassCount > 0) "LIVE • $liveClassCount ACTIVE" else "FINZO ZOOM • HD LIVE",
                    title = "Live & Recorded Classes",
                    subtitle = "Join live Zoom doubt sessions & watch HD recorded video lectures anytime.",
                    ctaLabel = "Join Classes",
                    accent = Color(0xFFFABD02),
                    gradientStart = Color(0xEE1A1405),
                    gradientMid = Color(0xBA7A5200),
                    imageRes = R.drawable.img_banner_live_classes,
                    icon = Icons.Filled.Videocam,
                    onClick = onOpenLiveClasses
                )
            )
            add(
                HeroSlide(
                    id = "test_series",
                    badge = "FINZO EXAM • LIVE RANKS",
                    title = "All-India Test Series",
                    subtitle = "Compare marks, questions attempted & speed rank live with every candidate.",
                    ctaLabel = "Start Test",
                    accent = AmberAccent,
                    gradientStart = Color(0xEE221905),
                    gradientMid = Color(0xBA9A6200),
                    imageRes = R.drawable.img_banner_test_series,
                    icon = Icons.Filled.EmojiEvents,
                    onClick = onOpenTestSeries
                )
            )
            add(
                HeroSlide(
                    id = "ai_and_pdfs",
                    badge = "AI TUTOR • 15 LANGUAGES",
                    title = "Smart AI & Course PDFs",
                    subtitle = "Solve doubts in Hindi, Tamil, English & 12+ languages with unlimited course PDFs.",
                    ctaLabel = "Ask AI Tutor",
                    accent = Color(0xFFFFE047),
                    gradientStart = Color(0xEC181406),
                    gradientMid = Color(0xB5694B00),
                    imageRes = R.drawable.img_banner_ai_notes,
                    icon = Icons.Filled.AutoAwesome,
                    onClick = onOpenAiTeacher
                )
            )
            add(
                HeroSlide(
                    id = "ad_free_pro",
                    badge = if (isPaidUser) "FINZO PRO • AD-FREE" else "FINZO PRO • ZERO ADS",
                    title = if (isPaidUser) "Ad-Free Pro Unlocked" else "Study 100% Ad-Free",
                    subtitle = if (isPaidUser) {
                        "Enjoy unlimited AI doubts, all course PDFs & zero ads across Finzo."
                    } else {
                        "Upgrade once to remove all ads & unlock unlimited AI Teacher + PDFs."
                    },
                    ctaLabel = if (isPaidUser) "Explore PDFs" else "Remove Ads",
                    accent = if (isPaidUser) EmeraldSecondary else Color(0xFFFABD02),
                    gradientStart = Color(0xEE1F1704),
                    gradientMid = Color(0xBD8A5D00),
                    imageRes = R.drawable.img_banner_test_series,
                    icon = Icons.Filled.WorkspacePremium,
                    onClick = if (isPaidUser) onOpenPdfNotes else onOpenProPlans
                )
            )
        }
    }

    val pagerState = rememberPagerState(pageCount = { slides.size })

    // Smooth 3-second auto-rotation that pauses while the user is actively swiping
    LaunchedEffect(pagerState.settledPage, pagerState.isScrollInProgress) {
        if (!pagerState.isScrollInProgress && slides.size > 1) {
            delay(3000L)
            val nextPage = (pagerState.currentPage + 1) % slides.size
            pagerState.animateScrollToPage(
                page = nextPage,
                animationSpec = tween(durationMillis = 550)
            )
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 0.dp),
            pageSpacing = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(194.dp)
                .testTag("home_hero_banner_carousel")
        ) { page ->
            val slide = slides[page]
            Card(
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 5.dp),
                border = BorderStroke(1.dp, slide.accent.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(onClick = slide.onClick)
                    .testTag("hero_banner_slide_${slide.id}")
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = slide.imageRes),
                        contentDescription = slide.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    // Editorial directional gradient scrim for crisp contrast on left
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        slide.gradientStart,
                                        slide.gradientMid,
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = slide.accent.copy(alpha = 0.24f),
                            border = BorderStroke(1.dp, slide.accent.copy(alpha = 0.65f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = slide.icon,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = slide.badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                            }
                        }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth(0.76f)
                        ) {
                            Text(
                                text = slide.title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = slide.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.90f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White,
                            shadowElevation = 2.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = slide.ctaLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = NavyDark
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = NavyDark,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Animated Capsule Page Indicators
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            slides.forEachIndexed { idx, slide ->
                val selected = pagerState.currentPage == idx
                val dotWidth by animateDpAsState(
                    targetValue = if (selected) 24.dp else 7.dp,
                    animationSpec = tween(260),
                    label = "banner_dot_width"
                )
                val dotColor by animateColorAsState(
                    targetValue = if (selected) NavyPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                    animationSpec = tween(260),
                    label = "banner_dot_color"
                )
                Box(
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .height(7.dp)
                        .width(dotWidth)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
        }
    }
}

/**
 * Policy-compliant Sponsored Banner Ad slot shown EXCLUSIVELY to Free-tier users.
 * Automatically hides completely (0dp) when the user subscribes to any Paid Plan (Monthly/Quarterly/Half-Yearly/Yearly).
 */
@Composable
fun SponsoredAdBannerCard(
    isPaidUser: Boolean,
    onUpgradeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (isPaidUser) return

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("free_user_ad_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            AmberAccent.copy(alpha = 0.08f),
                            RoyalPurple.copy(alpha = 0.05f)
                        )
                    )
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = AmberAccent.copy(alpha = 0.22f)
                    ) {
                        Text(
                            text = "AD",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = AmberAccent,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                    Text(
                        text = "Sponsored • Free Tier",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = "Go 100% Ad-Free with Textbook Pro Pass",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Paid users never see ads + get unlimited AI doubts & test analytics.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
            }
            Surface(
                onClick = onUpgradeClick,
                shape = RoundedCornerShape(12.dp),
                color = NavyPrimary,
                modifier = Modifier.testTag("remove_ads_upgrade_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Block,
                        contentDescription = "Remove Ads",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "No Ads",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}
