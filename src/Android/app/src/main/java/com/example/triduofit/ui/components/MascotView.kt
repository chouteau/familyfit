package com.example.triduofit.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.triduofit.R

@Composable
internal fun HeavyFitLogo(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.ic_pelican),
        contentDescription = null,
        modifier = modifier.background(colorResource(R.color.heavyfit_ink), RoundedCornerShape(24))
    )
}

enum class MascotMood {
    IDLE,
    WORKING_OUT,
    CHEERING,
    CELEBRATING
}

@Composable
fun MascotView(
    modifier: Modifier = Modifier,
    size: Dp = 120.dp,
    mood: MascotMood = MascotMood.IDLE
) {
    val infiniteTransition = rememberInfiniteTransition(label = "mascot_anim")

    // Rebondissement rythmique de la mascotte
    val bounceOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = when (mood) {
            MascotMood.CHEERING, MascotMood.CELEBRATING -> -12f
            MascotMood.WORKING_OUT -> -6f
            MascotMood.IDLE -> -4f
        },
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (mood) {
                    MascotMood.CHEERING -> 350
                    MascotMood.CELEBRATING -> 420
                    MascotMood.WORKING_OUT -> 500
                    MascotMood.IDLE -> 750
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bounce"
    )

    HeavyFitLogo(modifier.size(size).offset(y = bounceOffset.dp))
}
