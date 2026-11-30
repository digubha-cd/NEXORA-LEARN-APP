package com.example.ui.screens.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.storage.StudentPreferences
import com.example.ui.components.OfficialLogo
import kotlinx.coroutines.launch

private val ObsidianTop = Color(0xFF05070E)
private val ObsidianMid = Color(0xFF0A0F1F)
private val ObsidianBase = Color(0xFF04060C)
private val GlassCardBg = Color(0xFF0E1528)
private val IvoryText = Color(0xFFF8FAFC)
private val MutedSlateText = Color(0xFF9AA8C2)

/**
 * Brand-new Premium Aesthetic Genius Topper Introduction showcasing every core and new
 * feature across NEXORA LEARN right when opening the app.
 */
@Composable
fun TopperIntroScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()

    val chapters = remember { TopperIntroCatalog.chapters }
    val pagerState = rememberPagerState(pageCount = { chapters.size })
    val activeChapter = chapters[pagerState.currentPage]
    val isLastChapter = pagerState.currentPage == chapters.lastIndex

    val animatedAccent by animateColorAsState(
        targetValue = activeChapter.accentPrimary,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "intro_accent_primary"
    )
    val animatedSecondary by animateColorAsState(
        targetValue = activeChapter.accentSecondary,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "intro_accent_secondary"
    )

    val ambientTransition = rememberInfiniteTransition(label = "intro_ambient_pulse")
    val glowPulse by ambientTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "intro_glow_pulse"
    )

    fun completeIntro() {
        if (StudentPreferences.isHapticEnabled(context)) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        StudentPreferences.setOnboardingCompleted(context, true)
        onFinished()
    }

    BackHandler(enabled = pagerState.currentPage > 0) {
        coroutineScope.launch {
            pagerState.animateScrollToPage(pagerState.currentPage - 1)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(ObsidianTop, ObsidianMid, ObsidianBase)
                )
            )
            .drawBehind {
                // Subtle architectural scholar grid
                val gridStep = 34.dp.toPx()
                val gridColor = Color.White.copy(alpha = 0.025f)
                var x = 0f
                while (x <= size.width) {
                    drawLine(
                        color = gridColor,
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 1f
                    )
                    x += gridStep
                }
                var y = 0f
                while (y <= size.height) {
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1f
                    )
                    y += gridStep
                }

                // Soft breathing top-right luxury aura
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            animatedAccent.copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.85f, size.height * 0.14f),
                        radius = size.width * 0.72f * glowPulse
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.14f),
                    radius = size.width * 0.72f * glowPulse
                )

                // Soft bottom-left secondary aura
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            animatedSecondary.copy(alpha = 0.12f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.12f, size.height * 0.88f),
                        radius = size.width * 0.65f
                    ),
                    center = Offset(size.width * 0.12f, size.height * 0.88f),
                    radius = size.width * 0.65f
                )
            }
            .testTag("topper_intro_root")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.Center)
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            // 1. Editorial Masthead & Tappable Segmented Story Progress Bar
            TopperIntroHeader(
                chapters = chapters,
                currentPage = pagerState.currentPage,
                accentColor = animatedAccent,
                onSelectPage = { index ->
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(index)
                    }
                },
                onEnterNow = { completeIntro() }
            )

            // 2. Full-App Feature Showcase Pager
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { pageIndex ->
                TopperIntroChapterPage(
                    chapter = chapters[pageIndex],
                    totalChapters = chapters.size
                )
            }

            // 3. Architectural Bottom Action Dock
            TopperIntroBottomDock(
                currentPage = pagerState.currentPage,
                totalChapters = chapters.size,
                activeChapter = activeChapter,
                isLastChapter = isLastChapter,
                accentColor = animatedAccent,
                secondaryAccent = animatedSecondary,
                onBack = {
                    coroutineScope.launch {
                        pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0))
                    }
                },
                onAdvance = {
                    if (isLastChapter) {
                        completeIntro()
                    } else {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun TopperIntroHeader(
    chapters: List<TopperIntroChapter>,
    currentPage: Int,
    accentColor: Color,
    onSelectPage: (Int) -> Unit,
    onEnterNow: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Segmented Story Progress Bars (tappable to jump to any chapter)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("topper_intro_progress_segments"),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            chapters.forEachIndexed { index, _ ->
                val fillFraction by animateFloatAsState(
                    targetValue = when {
                        index < currentPage -> 1f
                        index == currentPage -> 1f
                        else -> 0f
                    },
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "segment_fill_$index"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(24.dp)
                        .clickable { onSelectPage(index) },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fillFraction)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(
                                    if (index == currentPage) accentColor
                                    else accentColor.copy(alpha = 0.55f)
                                )
                        )
                    }
                }
            }
        }

        // Brand Wordmark + Direct Enter Chip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OfficialLogo(size = 34.dp)
                Column {
                    Text(
                        text = "NEXORA LEARN",
                        color = IvoryText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.4.sp
                    )
                    Text(
                        text = stringResource(R.string.intro_topper_edition_label),
                        color = TopperIntroCatalog.ChampagneGold,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp
                    )
                }
            }

            Surface(
                onClick = onEnterNow,
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.06f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("topper_intro_enter_now_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.intro_enter_app_action),
                        color = IvoryText.copy(alpha = 0.92f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = stringResource(R.string.intro_enter_app_action),
                        tint = accentColor,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TopperIntroChapterPage(
    chapter: TopperIntroChapter,
    totalChapters: Int,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Spacer(modifier = Modifier.height(2.dp))

        // Editorial Framed Hero Artwork Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
                .clip(RoundedCornerShape(24.dp))
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            chapter.accentPrimary.copy(alpha = 0.55f),
                            Color.White.copy(alpha = 0.08f),
                            chapter.accentSecondary.copy(alpha = 0.35f)
                        )
                    ),
                    shape = RoundedCornerShape(24.dp)
                )
        ) {
            Image(
                painter = painterResource(id = chapter.heroArtRes),
                contentDescription = chapter.headline,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Luxury bottom dark vignette for razor-sharp overlays
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF05070E).copy(alpha = 0.28f),
                                Color.Transparent,
                                Color(0xFF05070E).copy(alpha = 0.88f)
                            )
                        )
                    )
            )

            // Top-left Chapter Index Badge
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xFF05070E).copy(alpha = 0.72f),
                border = BorderStroke(1.dp, chapter.accentPrimary.copy(alpha = 0.45f)),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Canvas(modifier = Modifier.size(6.dp)) {
                        drawCircle(color = chapter.accentPrimary)
                    }
                    Text(
                        text = "${chapter.chapterCode} / 0$totalChapters • ${chapter.eyebrow}",
                        color = IvoryText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.9.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Bottom floating Metric Pills inside the artwork frame
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                chapter.metricPills.forEach { metric ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF0B1224).copy(alpha = 0.82f))
                            .border(
                                1.dp,
                                chapter.accentPrimary.copy(alpha = 0.30f),
                                RoundedCornerShape(10.dp)
                            )
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = metric,
                            color = chapter.accentPrimary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Editorial Headline + Bilingual Topper Tagline
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = chapter.headline,
                color = IvoryText,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 30.sp,
                letterSpacing = (-0.4).sp
            )

            Text(
                text = chapter.gujaratiTagline,
                color = chapter.accentPrimary.copy(alpha = 0.94f),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 18.sp
            )

            Text(
                text = chapter.subtitle,
                color = MutedSlateText,
                fontSize = 13.sp,
                fontWeight = FontWeight.Normal,
                lineHeight = 19.sp
            )
        }

        // 2x2 Glassmorphic Bento Grid showcasing all chapter features cleanly
        val rows = remember(chapter.features) { chapter.features.chunked(2) }
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            rows.forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { feature ->
                        TopperFeatureBentoTile(
                            feature = feature,
                            accentColor = chapter.accentPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun TopperFeatureBentoTile(
    feature: TopperFeatureTile,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = GlassCardBg.copy(alpha = 0.82f),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.12f),
                    accentColor.copy(alpha = 0.12f)
                )
            )
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentColor.copy(alpha = 0.14f))
                        .border(1.dp, accentColor.copy(alpha = 0.30f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = feature.icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }

                if (!feature.badgeTag.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(accentColor.copy(alpha = 0.18f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = feature.badgeTag,
                            color = accentColor,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.7.sp
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = feature.title,
                    color = IvoryText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = feature.detail,
                    color = MutedSlateText,
                    fontSize = 11.5.sp,
                    lineHeight = 15.5.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun TopperIntroBottomDock(
    currentPage: Int,
    totalChapters: Int,
    activeChapter: TopperIntroChapter,
    isLastChapter: Boolean,
    accentColor: Color,
    secondaryAccent: Color,
    onBack: () -> Unit,
    onAdvance: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (currentPage > 0) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(GlassCardBg.copy(alpha = 0.9f))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
                        .testTag("topper_intro_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.intro_previous_chapter_desc),
                        tint = IvoryText,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Button(
                onClick = onAdvance,
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .testTag(
                        if (isLastChapter) "topper_intro_launch_button"
                        else "topper_intro_continue_button"
                    ),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                contentPadding = PaddingValues()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            brush = if (isLastChapter) {
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        TopperIntroCatalog.ChampagneGold,
                                        TopperIntroCatalog.WarmAmber
                                    )
                                )
                            } else {
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        accentColor.copy(alpha = 0.24f),
                                        secondaryAccent.copy(alpha = 0.20f)
                                    )
                                )
                            },
                            shape = RoundedCornerShape(18.dp)
                        )
                        .border(
                            width = 1.dp,
                            color = if (isLastChapter) {
                                Color.White.copy(alpha = 0.45f)
                            } else {
                                accentColor.copy(alpha = 0.55f)
                            },
                            shape = RoundedCornerShape(18.dp)
                        )
                        .padding(horizontal = 18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isLastChapter) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = Color(0xFF0A0D16),
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = stringResource(R.string.intro_launch_workspace_cta),
                                color = Color(0xFF0A0D16),
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.3.sp
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = activeChapter.nextChapterHint
                                        ?: stringResource(R.string.intro_continue_action),
                                    color = IvoryText,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Chapter ${currentPage + 1} of $totalChapters • Swipe or Tap",
                                    color = MutedSlateText,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(accentColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = stringResource(R.string.intro_continue_action),
                                    tint = Color(0xFF060912),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
