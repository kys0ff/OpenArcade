package off.kys.openarcade.features.games_launcher.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import off.kys.openarcade.R
import off.kys.openarcade.core.domain.model.GameEntry
import off.kys.openarcade.core.ui.components.ArcadeGameIcon
import off.kys.openarcade.features.games_launcher.ui.GamesLauncherUiState
import kotlin.math.absoluteValue

@Composable
fun ConsoleModeLauncher(
    state: GamesLauncherUiState,
    onGameClick: (String) -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val configuration = LocalConfiguration.current
    val scope = rememberCoroutineScope()
    val games = state.filteredGames
    if (games.isEmpty()) {
        EmptyGamesState(modifier = modifier)
        return
    }

    val pagerState = rememberPagerState { games.size }

    val currentIdx = pagerState.currentPage
    val currentGame = games.getOrNull(currentIdx)
    val bgColor by animateColorAsState(
        targetValue = currentGame?.getPrimaryColor(alpha = 0.15f) ?: MaterialTheme.colorScheme.background,
        animationSpec = tween(500),
        label = "bgColor"
    )

    // A quiet tactile tick whenever the centered game changes.
    LaunchedEffect(pagerState.currentPage) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Dynamic Blurred Background
        currentGame?.let { game ->
            val context = LocalContext.current
            val iconModel = remember(game.packageName, game.customIconPath) {
                game.customIconPath ?: try {
                    context.packageManager.getApplicationIcon(game.packageName)
                } catch (_: Exception) { null }
            }
            AsyncImage(
                model = iconModel,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.3f)
                    .blur(64.dp),
                contentScale = ContentScale.Crop
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(bgColor, Color.Transparent, Color.Black.copy(alpha = 0.7f))
                    )
                )
        )

        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "OpenArcade",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Black,
                        letterSpacing = 2.sp
                    ),
                    // Pinned to white: this header always sits over a dynamic,
                    // often-dark blurred background, so it needs guaranteed contrast
                    // rather than a theme color that can wash out against certain games.
                    color = Color.White
                )

                IconButton(onClick = onSettingsClick) {
                    Icon(
                        painter = painterResource(R.drawable.round_settings_24),
                        contentDescription = "Settings",
                        tint = Color.White.copy(alpha = 0.75f)
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            // Game Pager
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = (configuration.screenWidthDp / 3).dp),
                pageSpacing = 48.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp),
                verticalAlignment = Alignment.CenterVertically
            ) { page ->
                val game = games[page]
                val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                // Selected card pops slightly larger instead of only receding neighbors shrinking —
                // gives the centered game a subtle "lift off the shelf" feel.
                val scale = 1.05f - (pageOffset.absoluteValue * 0.25f).coerceAtMost(0.25f)
                val alpha = 1f - (pageOffset.absoluteValue * 0.5f).coerceAtMost(0.7f)

                ConsoleGameCard(
                    game = game,
                    isSelected = pagerState.currentPage == page,
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .alpha(alpha)
                        .clickable {
                            if (pagerState.currentPage == page) {
                                onGameClick(game.packageName)
                            } else {
                                // Tapping a neighbor glides the carousel to it,
                                // matching how a coverflow is expected to behave.
                                scope.launch { pagerState.animateScrollToPage(page) }
                            }
                        }
                )
            }

            if (games.size > 1) {
                Spacer(Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        games.forEachIndexed { index, game ->
                            val isActive = pagerState.currentPage == index
                            val dotWidth by animateDpAsState(
                                targetValue = if (isActive) 22.dp else 7.dp,
                                animationSpec = tween(250),
                                label = "dotWidth"
                            )
                            Box(
                                modifier = Modifier
                                    .size(width = dotWidth, height = 7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isActive) game.getPrimaryColor()
                                        else Color.White.copy(alpha = 0.28f)
                                    )
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            // Footer - Game Info & Hints
            currentGame?.let { game ->
                Crossfade(
                    targetState = game,
                    animationSpec = tween(220),
                    label = "footerGame",
                    modifier = Modifier.fillMaxWidth()
                ) { footerGame ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = footerGame.displayName,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.White
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            HintItem(icon = R.drawable.round_play_arrow_24, label = "Play")
                            HintItem(icon = R.drawable.round_settings_24, label = "Options")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConsoleGameCard(
    game: GameEntry,
    isSelected: Boolean,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val highlightAlpha by animateFloatAsState(
        targetValue = if (isSelected || isFocused) 1f else 0f,
        label = "highlightAlpha"
    )

    // Signature moment: a soft glow "spotlight" behind the selected cabinet,
    // pulsing gently — echoes a console dashboard's focus highlight.
    val infiniteTransition = rememberInfiniteTransition(label = "cardGlowPulse")
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowPulse"
    )

    Box(
        modifier = modifier
            .focusable(interactionSource = interactionSource),
        contentAlignment = Alignment.Center
    ) {
        // Glow puddle — only visible on the selected/focused card
        Box(
            modifier = Modifier
                .size(232.dp)
                .alpha(highlightAlpha * glowPulse)
                .blur(40.dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            game.getPrimaryColor().copy(alpha = 0.6f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                )
        )

        Box(
            modifier = Modifier
                .size(200.dp)
                .clip(MaterialTheme.shapes.extraLarge)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .border(
                    width = 4.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            game.getPrimaryColor().copy(alpha = highlightAlpha),
                            game.getTertiaryColor().copy(alpha = highlightAlpha)
                        )
                    ),
                    shape = MaterialTheme.shapes.extraLarge
                ),
            contentAlignment = Alignment.Center
        ) {
            ArcadeGameIcon(
                icon = game.customIconPath ?: game.cachedIconPath ?: game.packageName,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(0.7f),
                primaryColor = game.getPrimaryColor(),
                tertiaryColor = game.getTertiaryColor(),
                iconSize = 80.dp
            )
        }
    }
}

@Composable
private fun HintItem(icon: Int, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.2f))
                .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(14.dp)
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = Color.White.copy(alpha = 0.8f)
        )
    }
}