package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.cloudinary.CloudinaryService
import com.example.data.firebase.CoAdminSecurity
import com.example.data.model.LiveClass
import com.example.data.model.StudyMaterial
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSecondary
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.NavyDark
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.VividCoral
import kotlinx.coroutines.delay

/**
 * Home Page 16:9 Featured Live Zoom Classes Carousel.
 * Displays all Live Classes pinned to Home by Admin; automatically rotates every 3 seconds when >1 item.
 */
@Composable
fun HomeFeaturedLiveZoomCarousel(
    featuredLiveClasses: List<LiveClass>,
    onJoinLiveClass: (LiveClass) -> Unit,
    modifier: Modifier = Modifier
) {
    if (featuredLiveClasses.isEmpty()) return

    val pagerState = rememberPagerState(pageCount = { featuredLiveClasses.size })

    val pulseTransition = rememberInfiniteTransition(label = "home_live_pulse")
    val livePulseAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "home_live_dot_alpha"
    )

    LaunchedEffect(pagerState.settledPage, pagerState.isScrollInProgress, featuredLiveClasses.size) {
        if (!pagerState.isScrollInProgress && featuredLiveClasses.size > 1) {
            delay(3000L)
            val next = (pagerState.currentPage + 1) % featuredLiveClasses.size
            pagerState.animateScrollToPage(next, animationSpec = tween(520))
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            pageSpacing = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_featured_zoom_carousel")
        ) { page ->
            val live = featuredLiveClasses[page]
            val hasThumb = CoAdminSecurity.isValidHttpsUrl(live.thumbnailUrl)
            Card(
                shape = RoundedCornerShape(22.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 5.dp),
                border = BorderStroke(
                    width = if (live.isLiveNow) 1.5.dp else 1.dp,
                    color = if (live.isLiveNow) ErrorRed.copy(alpha = 0.65f) else ElectricCyan.copy(alpha = 0.45f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clickable { onJoinLiveClass(live) }
                    .testTag("home_featured_zoom_card_${live.id}")
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (hasThumb) {
                        AsyncImage(
                            model = live.thumbnailUrl,
                            contentDescription = live.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        // Small minimal LIVE dot pill at top-start only when live
                        if (live.isLiveNow) {
                            Surface(
                                shape = CircleShape,
                                color = ErrorRed,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .alpha(livePulseAlpha)
                                            .clip(CircleShape)
                                            .background(Color.White)
                                    )
                                    Text(
                                        text = "LIVE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                        // Small subtle bottom-right video badge so thumbnail stays completely clean
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.75f)),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(10.dp)
                                .size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Videocam,
                                    contentDescription = "Join Zoom Live Class",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        if (live.isLiveNow) listOf(Color(0xFF2B0A1A), NavyDark, ErrorRed.copy(alpha = 0.72f))
                                        else listOf(NavyDark, NavyPrimary, RoyalPurple)
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (live.isLiveNow) ErrorRed else AmberAccent
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        if (live.isLiveNow) {
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .alpha(livePulseAlpha)
                                                    .clip(CircleShape)
                                                    .background(Color.White)
                                            )
                                        } else {
                                            Icon(Icons.Filled.Schedule, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                        }
                                        Text(
                                            text = if (live.isLiveNow) "LIVE" else "ZOOM",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f).padding(end = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = live.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${live.subject} • ${live.scheduleLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.45f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.7f)),
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Filled.Videocam, contentDescription = "Join", tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (featuredLiveClasses.size > 1) {
            CarouselDotIndicators(
                count = featuredLiveClasses.size,
                currentPage = pagerState.currentPage,
                activeColor = ErrorRed
            )
        }
    }
}

/**
 * Home Page 16:9 Featured Recorded Video Lectures Carousel.
 * Displays all Video Lectures pinned to Home by Admin; automatically rotates every 3 seconds when >1 item.
 */
@Composable
fun HomeFeaturedLectureCarousel(
    featuredLectures: List<StudyMaterial>,
    onWatchLecture: (StudyMaterial) -> Unit,
    modifier: Modifier = Modifier
) {
    if (featuredLectures.isEmpty()) return

    val pagerState = rememberPagerState(pageCount = { featuredLectures.size })

    LaunchedEffect(pagerState.settledPage, pagerState.isScrollInProgress, featuredLectures.size) {
        if (!pagerState.isScrollInProgress && featuredLectures.size > 1) {
            delay(3000L)
            val next = (pagerState.currentPage + 1) % featuredLectures.size
            pagerState.animateScrollToPage(next, animationSpec = tween(520))
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            pageSpacing = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_featured_lecture_carousel")
        ) { page ->
            val lecture = featuredLectures[page]
            val thumbUrl = remember(lecture.thumbnailUrl, lecture.videoUrl) {
                lecture.thumbnailUrl.takeIf { CoAdminSecurity.isValidHttpsUrl(it) }
                    ?: CloudinaryService.deriveVideoThumbnailUrl(lecture.videoUrl)
            }
            Card(
                shape = RoundedCornerShape(22.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 5.dp),
                border = BorderStroke(1.dp, EmeraldSecondary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clickable { onWatchLecture(lecture) }
                    .testTag("home_featured_lecture_card_${lecture.id}")
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (thumbUrl != null) {
                        AsyncImage(
                            model = thumbUrl,
                            contentDescription = lecture.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        // Small subtle bottom-right Play indicator so thumbnail stays 100% clean
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.78f)),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(10.dp)
                                .size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = "Watch Lecture",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(listOf(NavyDark, NavyPrimary, EmeraldSecondary.copy(alpha = 0.85f)))
                                )
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f).padding(end = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = lecture.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${lecture.subject} • ${lecture.classLevel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.75f)),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = "Watch", tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        if (featuredLectures.size > 1) {
            CarouselDotIndicators(
                count = featuredLectures.size,
                currentPage = pagerState.currentPage,
                activeColor = EmeraldSecondary
            )
        }
    }
}

@Composable
private fun CarouselDotIndicators(
    count: Int,
    currentPage: Int,
    activeColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(count) { idx ->
            val selected = idx == currentPage
            val width by animateDpAsState(if (selected) 22.dp else 7.dp, label = "dot_w_$idx")
            val color by animateColorAsState(
                if (selected) activeColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                label = "dot_c_$idx"
            )
            Box(
                modifier = Modifier
                    .padding(horizontal = 3.dp)
                    .height(6.dp)
                    .width(width)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}
