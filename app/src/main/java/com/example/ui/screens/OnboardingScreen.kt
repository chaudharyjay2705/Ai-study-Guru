package com.example.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.LocalArtworkImage
import com.example.ui.theme.DarkCharcoal
import com.example.ui.theme.LavenderBackground
import com.example.ui.theme.PastelPurple
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PrimaryPurpleDeep
import kotlinx.coroutines.launch

private data class OnboardingPage(
    val title: String,
    val subtitle: String,
    @DrawableRes val imageRes: Int,
    val badge: String
)

private val onboardingPages = listOf(
    OnboardingPage(
        title = "Start Learning\nToday",
        subtitle = "Unlock knowledge anytime, anywhere with your personal AI study assistant.",
        imageRes = R.drawable.img_onboard_books_1798442043061,
        badge = "AI STUDY GURU"
    ),
    OnboardingPage(
        title = "Snap, Ask &\nUnderstand Fast",
        subtitle = "Scan homework photos, generate structured revision notes, and chat in English or हिंदी.",
        imageRes = R.drawable.img_onboard_ai_1798442040574,
        badge = "GEMINI VISION & NOTES"
    ),
    OnboardingPage(
        title = "Track Your\nProgress Daily",
        subtitle = "Master exams with AI quizzes, timed mock tests, smart study plans, and streak analytics.",
        imageRes = R.drawable.img_onboard_progress_1798442042984,
        badge = "QUIZZES & INSIGHTS"
    )
)

@Composable
fun OnboardingScreen(
    onFinished: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { onboardingPages.size })
    val scope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == onboardingPages.lastIndex

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFE6D6F9),
                        LavenderBackground,
                        Color(0xFFF6F1FD)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
        ) {
            // Top bar with Brand pill & Skip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, PastelPurple)
                ) {
                    Text(
                        text = onboardingPages[pagerState.currentPage].badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = PrimaryPurpleDeep,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                if (!isLastPage) {
                    TextButton(
                        onClick = onFinished,
                        modifier = Modifier.testTag("onboarding_skip_button")
                    ) {
                        Text(
                            text = "Skip",
                            style = MaterialTheme.typography.labelLarge,
                            color = DarkCharcoal.copy(alpha = 0.75f)
                        )
                    }
                } else {
                    Spacer(Modifier.height(48.dp))
                }
            }

            // Swipeable Hero Illustration
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1.15f)
                    .fillMaxWidth()
            ) { page ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    LocalArtworkImage(
                        resId = onboardingPages[page].imageRes,
                        contentDescription = onboardingPages[page].title,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(32.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
            }

            // White rounded bottom card (inspired by reference image 2)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                shape = RoundedCornerShape(34.dp),
                color = Color.White,
                shadowElevation = 6.dp
            ) {
                val pageData = onboardingPages[pagerState.currentPage]
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 26.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Animated pill indicators
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(onboardingPages.size) { idx ->
                            val selected = idx == pagerState.currentPage
                            val width by animateDpAsState(if (selected) 26.dp else 8.dp, label = "dot_w")
                            val color by animateColorAsState(
                                if (selected) PrimaryPurpleDeep else PastelPurple,
                                label = "dot_c"
                            )
                            Box(
                                modifier = Modifier
                                    .width(width)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(color)
                            )
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    Text(
                        text = pageData.title,
                        style = MaterialTheme.typography.displaySmall,
                        color = DarkCharcoal,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(10.dp))

                    Text(
                        text = pageData.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = DarkCharcoal.copy(alpha = 0.68f),
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(26.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                if (isLastPage) {
                                    onFinished()
                                } else {
                                    scope.launch {
                                        pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                    }
                                }
                            },
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("onboarding_primary_button"),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DarkCharcoal,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 30.dp)
                        ) {
                            Text(
                                text = if (isLastPage) "Get Started" else "Continue",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        IconButton(
                            onClick = {
                                if (isLastPage) {
                                    onFinished()
                                } else {
                                    scope.launch {
                                        pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                    }
                                }
                            },
                            modifier = Modifier
                                .size(54.dp)
                                .testTag("onboarding_next_arrow")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(PastelPurple.copy(alpha = 0.65f))
                                    .border(1.5.dp, PrimaryPurple.copy(alpha = 0.4f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = if (isLastPage) "Start" else "Next slide",
                                    tint = DarkCharcoal,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
