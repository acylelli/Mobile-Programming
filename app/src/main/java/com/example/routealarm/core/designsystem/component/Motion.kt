package com.example.routealarm.core.designsystem.component

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * 앱 전체의 짧은 움직임(iOS 의 Motion.swift 와 같은 값).
 * 모두 0.2~0.6초 안에 끝나고, 기기의 "애니메이션 삭제"(애니메이터 배율 0)를 켜면 Compose 가 바로 끝 상태로 그린다.
 */
object Motion {
    /** 누르는 동안 줄어드는 크기 */
    const val PRESS_SCALE = 0.97f

    /** 나타나기(아래에서 살짝 올라오며 진해짐) */
    const val APPEAR_MILLIS = 320
    const val STAGGER_MILLIS = 45L
    val APPEAR_OFFSET = 12.dp

    /** 노선 막대가 왼쪽부터 그려지는 시간 */
    const val REVEAL_MILLIS = 600

    /**
     * 시작 화면이 걷히는 시각(SystemClock.uptimeMillis 기준). 앱을 처음 켤 때 MainActivity 가 정한다.
     * 그 전에 그려진 화면의 나타나기 움직임은 시작 화면 뒤에 가려지지 않도록 이 시각까지 기다린다.
     */
    @Volatile var revealAtUptime: Long = 0L
}

/** 누르는 동안 살짝 작아졌다가 놓으면 튕기듯 돌아온다(버튼·카드). */
@Composable
fun Modifier.pressScale(interactionSource: InteractionSource): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) Motion.PRESS_SCALE else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "pressScale",
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/** 처음 그려질 때 아래에서 살짝 올라오며 나타난다. [index] 번째 항목은 그만큼 늦게 시작해 차례로 보인다. */
@Composable
fun Modifier.appearIn(index: Int = 0): Modifier {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay((Motion.revealAtUptime - SystemClock.uptimeMillis()).coerceIn(0L, 1500L) + index * Motion.STAGGER_MILLIS)
        progress.animateTo(1f, tween(Motion.APPEAR_MILLIS, easing = FastOutSlowInEasing))
    }
    return graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * Motion.APPEAR_OFFSET.toPx()
    }
}

/** 처음 그려질 때 왼쪽부터 오른쪽으로 그려진다(노선 막대). */
@Composable
fun Modifier.revealFromStart(delayMillis: Long = 0L): Modifier {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay((Motion.revealAtUptime - SystemClock.uptimeMillis()).coerceIn(0L, 1500L) + delayMillis)
        progress.animateTo(1f, tween(Motion.REVEAL_MILLIS, easing = FastOutSlowInEasing))
    }
    return drawWithContent {
        clipRect(right = size.width * progress.value) { this@drawWithContent.drawContent() }
    }
}
