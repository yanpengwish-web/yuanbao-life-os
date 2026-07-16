package com.yuanbao.schedule.pomodoro

import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.yuanbao.schedule.R
import com.yuanbao.schedule.domain.usecase.FocusMotion
import com.yuanbao.schedule.settings.PomodoroColor
import com.yuanbao.schedule.settings.PomodoroStyle
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

class PomodoroActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val minutes = intent.getIntExtra(EXTRA_MINUTES, 30).coerceIn(1, 1_440)
        val style = intent.enumExtra(EXTRA_STYLE, PomodoroStyle.CLASSIC)
        val ringColor = intent.enumExtra(EXTRA_RING_COLOR, PomodoroColor.MINT)
        val contentColor = intent.enumExtra(EXTRA_CONTENT_COLOR, PomodoroColor.PEARL)
        setContent {
            PomodoroFocusScreen(
                totalSeconds = minutes * 60,
                style = style,
                ringColor = Color(ringColor.argb),
                contentColor = Color(contentColor.argb),
                onExit = { finish() }
            )
        }
    }

    companion object {
        private const val EXTRA_MINUTES = "minutes"
        private const val EXTRA_STYLE = "style"
        private const val EXTRA_RING_COLOR = "ring_color"
        private const val EXTRA_CONTENT_COLOR = "content_color"

        fun intent(
            context: Context,
            minutes: Int,
            style: PomodoroStyle,
            ringColor: PomodoroColor,
            contentColor: PomodoroColor
        ): Intent {
            return Intent(context, PomodoroActivity::class.java)
                .putExtra(EXTRA_MINUTES, minutes)
                .putExtra(EXTRA_STYLE, style.name)
                .putExtra(EXTRA_RING_COLOR, ringColor.name)
                .putExtra(EXTRA_CONTENT_COLOR, contentColor.name)
        }
    }
}

private inline fun <reified T : Enum<T>> Intent.enumExtra(key: String, fallback: T): T {
    return getStringExtra(key)?.let { runCatching { enumValueOf<T>(it) }.getOrNull() } ?: fallback
}

@Composable
private fun PomodoroFocusScreen(
    totalSeconds: Int,
    style: PomodoroStyle,
    ringColor: Color,
    contentColor: Color,
    onExit: () -> Unit
) {
    var preparationSeconds by rememberSaveable { mutableIntStateOf(5) }
    var remainingSeconds by rememberSaveable { mutableIntStateOf(totalSeconds) }
    var running by rememberSaveable { mutableStateOf(true) }
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val landscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000)
            now = LocalDateTime.now()
            when {
                preparationSeconds > 0 -> preparationSeconds--
                running && remainingSeconds <= 1 -> {
                    remainingSeconds = 0
                    running = false
                }
                running -> remainingSeconds--
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (preparationSeconds > 0) {
            PreparationCountdown(
                seconds = preparationSeconds,
                color = contentColor,
                landscape = landscape
            )
        } else {
            val elapsedSeconds = totalSeconds - remainingSeconds
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val screenWidthPx = constraints.maxWidth
                val screenHeightPx = constraints.maxHeight
                val horizontalStepPx = if (landscape) 10 else 3
                val verticalStepPx = if (landscape) 3 else 10
                val timeShift = FocusMotion.calculate(
                    elapsedSeconds = elapsedSeconds,
                    totalSeconds = totalSeconds,
                    horizontalStepPx = horizontalStepPx,
                    verticalStepPx = verticalStepPx,
                    maxHorizontalOffsetPx = (screenWidthPx * if (landscape) 0.1f else 0.12f).roundToInt(),
                    maxVerticalOffsetPx = (screenHeightPx * if (landscape) 0.08f else 0.1f).roundToInt()
                )
                val controlShift = FocusMotion.calculate(
                    elapsedSeconds = elapsedSeconds,
                    totalSeconds = totalSeconds,
                    horizontalStepPx = horizontalStepPx,
                    verticalStepPx = verticalStepPx,
                    maxHorizontalOffsetPx = (screenWidthPx * if (landscape) 0.1f else 0.055f).roundToInt(),
                    maxVerticalOffsetPx = (screenHeightPx * 0.035f).roundToInt()
                )
                val timeCenterRatio = if (landscape) 3f / 7f else 0.4f
                val controlCenterRatio = if (landscape) 0.82f else 0.89f
                val diameter = if (landscape) {
                    minOf(maxWidth * 0.38f, maxHeight * 0.48f).coerceIn(150.dp, 280.dp)
                } else {
                    minOf(maxWidth * 0.66f, maxHeight * 0.42f).coerceIn(190.dp, 330.dp)
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset {
                            IntOffset(
                                x = timeShift.x,
                                y = ((timeCenterRatio - 0.5f) * screenHeightPx).roundToInt() + timeShift.y
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    FocusProgress(
                        progress = remainingSeconds.toFloat() / totalSeconds,
                        style = style,
                        ringColor = ringColor,
                        modifier = Modifier.size(diameter)
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            now.format(DateTimeFormatter.ofPattern("M月d日 EEEE", Locale.SIMPLIFIED_CHINESE)),
                            color = contentColor.copy(alpha = 0.7f),
                            fontSize = if (landscape) 13.sp else 15.sp
                        )
                        Text(
                            now.format(DateTimeFormatter.ofPattern("HH:mm:ss")),
                            color = contentColor.copy(alpha = 0.9f),
                            fontSize = if (landscape) 21.sp else 24.sp,
                            fontWeight = FontWeight.Light
                        )
                        Text(
                            formatDuration(remainingSeconds),
                            color = contentColor,
                            fontSize = if (landscape) 38.sp else 46.sp,
                            fontWeight = FontWeight.Light
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset {
                            IntOffset(
                                x = controlShift.x,
                                y = ((controlCenterRatio - 0.5f) * screenHeightPx).roundToInt() + controlShift.y
                            )
                        },
                    horizontalArrangement = Arrangement.spacedBy(if (landscape) 30.dp else 24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FocusIconButton(
                        icon = if (running) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                        description = if (running) "暂停" else "开始",
                        color = contentColor,
                        onClick = { if (remainingSeconds > 0) running = !running }
                    )
                    FocusIconButton(
                        icon = Icons.Outlined.Refresh,
                        description = "刷新计时",
                        color = contentColor,
                        onClick = {
                            remainingSeconds = totalSeconds
                            running = true
                        }
                    )
                    FocusIconButton(
                        icon = Icons.Outlined.ScreenRotation,
                        description = "横竖屏切换",
                        color = contentColor,
                        onClick = {
                            val activity = context as? ComponentActivity ?: return@FocusIconButton
                            activity.requestedOrientation = if (landscape) {
                                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                            } else {
                                ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                            }
                        }
                    )
                    FocusIconButton(Icons.Outlined.Close, "退出", contentColor, onExit)
                }
            }
        }
    }
}

@Composable
private fun PreparationCountdown(seconds: Int, color: Color, landscape: Boolean) {
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val baseOffset = ((0.4f - 0.5f) * constraints.maxHeight).roundToInt()
        Text(
            text = seconds.toString(),
            modifier = Modifier
                .align(Alignment.Center)
                .offset { IntOffset(0, baseOffset) },
            color = color,
            fontSize = if (landscape) 78.sp else 92.sp,
            fontWeight = FontWeight.SemiBold
        )
        WalkingDogAnimation(
            color = color.copy(alpha = 0.9f),
            modifier = Modifier
                .align(Alignment.Center)
                .offset {
                    IntOffset(
                        0,
                        baseOffset + with(density) { (if (landscape) 112.dp else 140.dp).roundToPx() }
                    )
                }
                .fillMaxWidth()
                .height(if (landscape) 64.dp else 80.dp)
        )
    }
}

@Composable
private fun WalkingDogAnimation(color: Color, modifier: Modifier = Modifier) {
    val dogImage = ImageBitmap.imageResource(R.drawable.countdown_dog_template)
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 5_000, easing = LinearEasing)
        )
    }
    Canvas(modifier) {
        val dogHeight = size.height * 0.86f
        val dogWidth = dogHeight * dogImage.width / dogImage.height
        val left = progress.value * (size.width - dogWidth).coerceAtLeast(0f)
        val stepPhase = (progress.value * PI * 12).toFloat()
        val stride = sin(stepPhase)
        val bob = abs(stride) * size.height * 0.028f
        val top = (size.height - dogHeight) / 2f - bob
        val pivot = Offset(dogWidth / 2f, dogHeight * 0.72f)
        val tint = ColorFilter.tint(color.copy(alpha = 1f), BlendMode.Modulate)

        withTransform({
            translate(left, top)
            rotate(degrees = stride * 1.1f, pivot = pivot)
        }) {
            drawImage(
                image = dogImage,
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(
                    dogWidth.roundToInt().coerceAtLeast(1),
                    dogHeight.roundToInt().coerceAtLeast(1)
                ),
                alpha = color.alpha,
                colorFilter = tint
            )
        }
    }
}

@Composable
private fun FocusIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    color: Color,
    onClick: () -> Unit
) {
    IconButton(onClick = onClick, modifier = Modifier.size(48.dp)) {
        Icon(icon, contentDescription = description, tint = color, modifier = Modifier.size(27.dp))
    }
}

@Composable
private fun FocusProgress(
    progress: Float,
    style: PomodoroStyle,
    ringColor: Color,
    modifier: Modifier = Modifier
) {
    val clamped = progress.coerceIn(0f, 1f)
    Canvas(modifier) {
        val strokeWidth = when (style) {
            PomodoroStyle.CLASSIC -> 8.dp.toPx()
            PomodoroStyle.MINIMAL -> 3.dp.toPx()
            PomodoroStyle.SEGMENTED -> 5.dp.toPx()
        }
        val inset = strokeWidth / 2
        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
        val topLeft = Offset(inset, inset)
        if (style == PomodoroStyle.SEGMENTED) {
            repeat(60) { index ->
                drawArc(
                    color = if (index / 60f < clamped) ringColor else ringColor.copy(alpha = 0.18f),
                    startAngle = -90f + index * 6f,
                    sweepAngle = 3.8f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }
        } else {
            drawArc(
                color = ringColor.copy(alpha = 0.18f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth)
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = 360f * clamped,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
    }
}

private fun formatDuration(totalSeconds: Int): String {
    val hours = totalSeconds / 3_600
    val minutes = totalSeconds % 3_600 / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) "%02d:%02d:%02d".format(hours, minutes, seconds)
    else "%02d:%02d".format(minutes, seconds)
}
