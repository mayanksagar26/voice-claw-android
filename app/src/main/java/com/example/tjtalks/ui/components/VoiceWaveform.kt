package com.example.tjtalks.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

sealed interface VoiceState {
  object Idle : VoiceState
  object Listening : VoiceState
  object Processing : VoiceState
  object Speaking : VoiceState
}

@Composable
fun VoiceWaveform(
  state: VoiceState,
  rmsDb: Float,
  modifier: Modifier = Modifier
) {
  val infiniteTransition = rememberInfiniteTransition(label = "VoiceVisualizer")
  
  // Clean breathing animation
  val breatheScale by infiniteTransition.animateFloat(
    initialValue = 0.98f,
    targetValue = 1.02f,
    animationSpec = infiniteRepeatable(
      animation = tween(2000, easing = LinearEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "Breathing"
  )

  // Rotating animation for processing (pure math spin)
  val rotation by infiniteTransition.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(
      animation = tween(2500, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "Rotation"
  )

  // Wave phase animation for speaking
  val wavePhase by infiniteTransition.animateFloat(
    initialValue = 0f,
    targetValue = 2f * Math.PI.toFloat(),
    animationSpec = infiniteRepeatable(
      animation = tween(1200, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "WavePhase"
  )

  Box(
    modifier = modifier,
    contentAlignment = Alignment.Center
  ) {
    // Underlay subtle frosted halo
    Box(
      modifier = Modifier
        .size(130.dp)
        .blur(30.dp)
        .clip(CircleShape)
        .background(
          brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.05f), Color.Transparent)
          )
        )
    )

    // Steve Jobs & Jony Ive Monochromatic Canvas
    Canvas(
      modifier = Modifier.fillMaxSize()
    ) {
      val center = Offset(size.width / 2f, size.height / 2f)
      val baseRadius = size.width.coerceAtMost(size.height) * 0.32f

      // Premium aluminum & matte glass gradients
      val satinSilver = Brush.linearGradient(
        colors = listOf(Color(0xFFE5E5EA), Color(0xFFC7C7CC)),
        start = Offset(center.x - baseRadius, center.y - baseRadius),
        end = Offset(center.x + baseRadius, center.y + baseRadius)
      )

      when (state) {
        VoiceState.Idle -> {
          // Perfectly precise silver-white satin solid circle
          val radius = baseRadius * breatheScale
          drawCircle(
            brush = satinSilver,
            radius = radius,
            center = center
          )
          // Fine outer stroke indicating glass shell
          drawCircle(
            color = Color.White.copy(alpha = 0.25f),
            radius = radius,
            center = center,
            style = Stroke(width = 1.dp.toPx())
          )
        }

        VoiceState.Listening -> {
          // Normalised mic db levels
          val dbMultiplier = (1f + (rmsDb.coerceAtLeast(0f) / 12f)).coerceAtMost(1.8f)
          val targetRadius = baseRadius * breatheScale * dbMultiplier

          // Solid satin core remains pristine
          drawCircle(
            brush = satinSilver,
            radius = baseRadius * 0.9f,
            center = center
          )

          // Wavy outline concentric thin white hair-lines pulsing outward
          val waveCount = 2
          for (i in 0 until waveCount) {
            val progress = (i.toFloat() / waveCount)
            val ringRadius = baseRadius * 0.9f + (targetRadius - baseRadius * 0.9f) * (progress + 0.3f)
            val alpha = (1f - progress).coerceIn(0f, 1f) * 0.3f
            drawCircle(
              color = Color.White.copy(alpha = alpha),
              radius = ringRadius,
              center = center,
              style = Stroke(width = 0.75.dp.toPx())
            )
          }
        }

        VoiceState.Processing -> {
          // Classic Jony Ive spinner: Solid satin core surrounded by a perfectly thin rotating arc
          val radius = baseRadius * 0.9f
          drawCircle(
            brush = satinSilver,
            radius = radius * 0.8f,
            center = center
          )

          // Thin slate-gray circular outline
          drawCircle(
            color = Color(0xFF3A3A3C).copy(alpha = 0.5f),
            radius = radius * 1.1f,
            center = center,
            style = Stroke(width = 1.dp.toPx())
          )

          // Dynamic thin white indicator rotating with mathematical precision
          val numPoints = 120
          for (i in 0 until numPoints) {
            val angleDeg = (i.toFloat() / numPoints) * 360f + rotation
            val angleRad = Math.toRadians(angleDeg.toDouble()).toFloat()
            // Fade the trail to create a clean swept outline
            val alpha = (i.toFloat() / numPoints) * 0.7f
            val x = center.x + (radius * 1.1f) * cos(angleRad)
            val y = center.y + (radius * 1.1f) * sin(angleRad)

            drawCircle(
              color = Color.White.copy(alpha = alpha),
              radius = 0.75.dp.toPx(),
              center = Offset(x, y)
            )
          }
        }

        VoiceState.Speaking -> {
          // Matte solid core
          drawCircle(
            brush = satinSilver,
            radius = baseRadius * 0.85f,
            center = center
          )

          // Perfect overlapping thin monochromatic sinusoidal outlines
          val numPoints = 180
          val radius = baseRadius * 1.05f

          // Wave 1: Gentle slate-gray wave outline
          for (i in 0 until numPoints) {
            val angle = (i.toFloat() / numPoints) * 2f * Math.PI.toFloat()
            val waveOffset = sin(angle * 6f + wavePhase) * 6.dp.toPx()
            val pointRadius = radius + waveOffset

            val x = center.x + pointRadius * cos(angle)
            val y = center.y + pointRadius * sin(angle)

            drawCircle(
              color = Color.White.copy(alpha = 0.35f),
              radius = 0.5.dp.toPx(),
              center = Offset(x, y)
            )
          }

          // Wave 2: Opposing phase secondary wave outline
          for (i in 0 until numPoints) {
            val angle = (i.toFloat() / numPoints) * 2f * Math.PI.toFloat()
            val waveOffset = sin(angle * 4f - wavePhase * 1.1f) * 4.dp.toPx()
            val pointRadius = radius * 1.08f + waveOffset

            val x = center.x + pointRadius * cos(angle)
            val y = center.y + pointRadius * sin(angle)

            drawCircle(
              color = Color(0xFFC7C7CC).copy(alpha = 0.2f),
              radius = 0.5.dp.toPx(),
              center = Offset(x, y)
            )
          }
        }
      }
    }
  }
}
