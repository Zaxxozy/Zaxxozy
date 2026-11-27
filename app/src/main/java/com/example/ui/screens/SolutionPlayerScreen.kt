package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.PuzzleEngine
import com.example.ui.components.Puzzle3DCanvas
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.DarkSurfaceHighest
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.StickerYellow
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.PuzzleUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SolutionPlayerScreen(
    uiState: PuzzleUiState,
    onBack: () -> Unit
) {
    val moves = uiState.playerMoves
    val startState = uiState.playerStartState
    val statesByStep = remember(startState, moves) {
        val list = ArrayList<com.example.model.PuzzleState>(moves.size + 1)
        var cur = startState
        list.add(cur)
        for (m in moves) {
            cur = PuzzleEngine.applyMove(cur, m)
            list.add(cur)
        }
        list
    }

    var currentStep by remember(moves) { mutableIntStateOf(0) }
    var isPlaying by remember(moves) { mutableStateOf(false) }
    var speedMultiplier by remember { mutableFloatStateOf(1.0f) }
    var showArrows by remember { mutableStateOf(true) }

    var yaw by remember { mutableFloatStateOf(-34f) }
    var pitch by remember { mutableFloatStateOf(25f) }

    // Layer rotation animatable for smooth step animation
    val animProgress = remember { Animatable(0f) }
    var animatingMoveIndex by remember { mutableIntStateOf(-1) }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    LaunchedEffect(currentStep) {
        if (moves.isNotEmpty()) {
            listState.animateScrollToItem(currentStep.coerceIn(0, moves.lastIndex))
        }
    }

    suspend fun animateOneStepForward(stepFrom: Int) {
        if (stepFrom >= moves.size) return
        animatingMoveIndex = stepFrom
        animProgress.snapTo(0f)
        val durationMs = (520f / speedMultiplier).toInt().coerceIn(140, 1100)
        animProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing)
        )
        currentStep = stepFrom + 1
        animatingMoveIndex = -1
        animProgress.snapTo(0f)
    }

    LaunchedEffect(isPlaying, speedMultiplier) {
        while (isPlaying) {
            if (currentStep >= moves.size) {
                isPlaying = false
                break
            }
            animateOneStepForward(currentStep)
            delay((180f / speedMultiplier).toLong().coerceAtLeast(60L))
        }
    }

    val displayedState = if (animatingMoveIndex in moves.indices) {
        statesByStep[animatingMoveIndex]
    } else {
        statesByStep[currentStep.coerceIn(0, statesByStep.lastIndex)]
    }

    // Active move for 3D layer animation OR guide arrow preview of next move
    val activeMoveToken: String? = when {
        animatingMoveIndex in moves.indices -> moves[animatingMoveIndex]
        currentStep < moves.size -> moves[currentStep]
        else -> null
    }
    val activeMoveProgress: Float = if (animatingMoveIndex in moves.indices) animProgress.value else 0f

    val nextMoveDescription = if (currentStep < moves.size) {
        PuzzleEngine.moveDescriptionThai(uiState.selectedType, moves[currentStep])
    } else {
        "เสร็จสมบูรณ์แล้ว!"
    }

    Scaffold(
        containerColor = DarkBackground,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = uiState.playerTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = uiState.playerSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("player_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "ย้อนกลับ",
                            tint = TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkSurface)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top step counter & arrow toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = DarkSurface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, DarkBorder)
                ) {
                    Text(
                        text = "ขั้นที่ $currentStep / ${moves.size}",
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = if (currentStep == moves.size) EmeraldSuccess else NeonCyan,
                        modifier = Modifier
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("step_counter_text")
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "ลูกศร 3D",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Switch(
                        checked = showArrows,
                        onCheckedChange = { showArrows = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = DarkBackground,
                            checkedTrackColor = NeonCyan
                        )
                    )
                }
            }

            // Main 3D Stage
            Surface(
                color = DarkSurface,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, DarkBorder),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Puzzle3DCanvas(
                        state = displayedState,
                        yawDeg = yaw,
                        pitchDeg = pitch,
                        onRotate = { dy, dp ->
                            yaw += dy
                            pitch = (pitch - dp).coerceIn(-80f, 80f)
                        },
                        activeMove = activeMoveToken,
                        moveProgress = activeMoveProgress,
                        showDirectionArrow = showArrows && activeMoveToken != null,
                        zoomFactor = 1.15f
                    )

                    // Floating current move instruction badge
                    Surface(
                        color = DarkSurfaceElevated.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            1.dp,
                            if (currentStep == moves.size) EmeraldSuccess.copy(alpha = 0.6f)
                            else NeonCyan.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (currentStep < moves.size) {
                                Surface(
                                    color = NeonCyan,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = moves[currentStep],
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp,
                                        color = DarkBackground,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Text(
                                text = nextMoveDescription,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            // Horizontal Move Chips Strip
            if (moves.isNotEmpty()) {
                LazyRow(
                    state = listState,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp)
                ) {
                    itemsIndexed(moves) { index, mv ->
                        val isCurrent = index == currentStep
                        val isDone = index < currentStep
                        Surface(
                            color = when {
                                isCurrent -> NeonCyan
                                isDone -> DarkSurfaceElevated
                                else -> DarkSurface
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.dp,
                                when {
                                    isCurrent -> NeonCyan
                                    isDone -> EmeraldSuccess.copy(alpha = 0.4f)
                                    else -> DarkBorder
                                }
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    isPlaying = false
                                    animatingMoveIndex = -1
                                    currentStep = index
                                }
                        ) {
                            Text(
                                text = mv,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = when {
                                    isCurrent -> DarkBackground
                                    isDone -> EmeraldSuccess
                                    else -> TextPrimary
                                },
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // Playback Controls & Speed Selector
            Surface(
                color = DarkSurface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, DarkBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                isPlaying = false
                                animatingMoveIndex = -1
                                currentStep = 0
                            },
                            modifier = Modifier.testTag("player_reset_button")
                        ) {
                            Icon(Icons.Default.Replay, contentDescription = "เริ่มใหม่", tint = TextSecondary)
                        }
                        IconButton(
                            onClick = {
                                isPlaying = false
                                animatingMoveIndex = -1
                                if (currentStep > 0) currentStep--
                            },
                            enabled = currentStep > 0,
                            modifier = Modifier.testTag("player_prev_button")
                        ) {
                            Icon(
                                Icons.Default.SkipPrevious,
                                contentDescription = "ย้อนกลับ",
                                tint = if (currentStep > 0) TextPrimary else TextSecondary.copy(alpha = 0.4f),
                                modifier = Modifier.size(32.dp)
                            )
                        }

                        FilledIconButton(
                            onClick = {
                                if (currentStep >= moves.size && moves.isNotEmpty()) {
                                    currentStep = 0
                                    isPlaying = true
                                } else {
                                    isPlaying = !isPlaying
                                }
                            },
                            modifier = Modifier
                                .size(56.dp)
                                .testTag("player_play_pause_button"),
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = NeonCyan,
                                contentColor = DarkBackground
                            )
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "หยุดชั่วคราว" else "เล่นอัตโนมัติ",
                                modifier = Modifier.size(30.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                isPlaying = false
                                if (currentStep < moves.size && animatingMoveIndex == -1) {
                                    scope.launch { animateOneStepForward(currentStep) }
                                }
                            },
                            enabled = currentStep < moves.size,
                            modifier = Modifier.testTag("player_next_button")
                        ) {
                            Icon(
                                Icons.Default.SkipNext,
                                contentDescription = "ขั้นถัดไป",
                                tint = if (currentStep < moves.size) TextPrimary else TextSecondary.copy(alpha = 0.4f),
                                modifier = Modifier.size(32.dp)
                            )
                        }

                        // Speed toggle pill
                        val speeds = listOf(0.5f, 1.0f, 1.5f, 2.0f)
                        Surface(
                            color = DarkSurfaceHighest,
                            shape = CircleShape,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    val nextIdx = (speeds.indexOf(speedMultiplier) + 1) % speeds.size
                                    speedMultiplier = speeds[nextIdx]
                                }
                                .testTag("speed_toggle_button")
                        ) {
                            Text(
                                text = "${speedMultiplier}×",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = StickerYellow,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
