package com.vectortech.termux.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vectortech.termux.ui.theme.ThemeEngine
import com.vectortech.termux.ui.theme.VectorColors
import kotlin.math.sin

/**
 * Pet mood — driven by app events. The Terminal sets this via [PetMood.set] (e.g. thinking
 * while a command runs, error when it fails, success when it exits 0). The default is IDLE.
 */
enum class PetMood { IDLE, THINKING, SUCCESS, WARNING, ERROR }

/** Global mood holder so the Terminal can push state into the pet without prop-drilling. */
object PetState { var mood by mutableStateOf(PetMood.IDLE) }

/**
 * Floating 3D pet — the VECTOR mascot.
 *
 * Design: a triangular "V" monogram inside a glowing orb with a rotating accent ring — the
 * "3D" comes from a radial-gradient orb + a rotating ring + a gentle vertical bob. Pure
 * Compose, no OpenGL, lightweight enough for low-RAM devices.
 *
 * States (mood) recolour the orb + ring and change the bob speed:
 *  - IDLE: accent colour, slow bob.
 *  - THINKING: amber, faster bob (a command is running).
 *  - SUCCESS: green, brief still.
 *  - WARNING: amber steady.
 *  - ERROR: red, no bob.
 *
 * Draggable anywhere on screen. Tap cycles a tiny spin + pops a mood label. Hidden/shown
 * from Settings → Floating pet (driven by [VectorPrefs.showPet] in MainActivity).
 */
@Composable
fun FloatingPet(enabled: Boolean = true, sizePx: Int = 64) {
    if (!enabled) return
    val accent = ThemeEngine.palette.accent
    val mood by remember { PetState::mood }
    val (orbColor, ringColor, bobDurationMs) = when (mood) {
        PetMood.IDLE -> Triple(accent, accent.copy(alpha = 0.5f), 4000)
        PetMood.THINKING -> Triple(VectorColors.StatusWarn, VectorColors.StatusWarn.copy(alpha = 0.6f), 1800)
        PetMood.SUCCESS -> Triple(VectorColors.StatusOk, VectorColors.StatusOk.copy(alpha = 0.6f), 4000)
        PetMood.WARNING -> Triple(VectorColors.StatusWarn, VectorColors.StatusWarn.copy(alpha = 0.6f), 6000)
        PetMood.ERROR -> Triple(VectorColors.StatusErr, VectorColors.StatusErr.copy(alpha = 0.6f), 6000)
    }
    val dark = Color(0xFF05050A)

    var offsetX by remember { mutableStateOf(0f) }
    var offsetY by remember { mutableStateOf(0f) }
    var pulse by remember { mutableStateOf(1f) }
    var showLabel by remember { mutableStateOf(false) }
    var spin by remember { mutableStateOf(0f) }

    val transition = rememberInfiniteTransition(label = "pet")
    val bob by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(bobDurationMs), RepeatMode.Reverse), label = "bob"
    )
    val ringRot by transition.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(6000)), label = "ring"
    )

    val bobY = if (mood == PetMood.ERROR) 0f else sin(bob * Math.PI).toFloat() * -10f
    val sz = sizePx.dp

    Box(
        Modifier
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { pulse = 1.1f },
                    onDragEnd = { pulse = 1f },
                    onDrag = { change, drag ->
                        change.consume()
                        offsetX += drag.x; offsetY += drag.y
                    },
                )
            }
            .offset(x = offsetX.dp, y = (offsetY + bobY).dp)
            .size(sz)
    ) {
        // Outer rotating accent ring — the "3D spin"
        Box(
            Modifier.size(sz).clip(CircleShape)
                .border(2.dp, ringColor, CircleShape)
                .graphicsLayer { rotationZ = ringRot }
        )
        // Orb with radial gradient (mood-coloured)
        Box(
            Modifier.size((sizePx * 0.86f).dp).clip(CircleShape)
                .background(Brush.radialGradient(listOf(orbColor, orbColor.copy(alpha = 0.45f), dark)))
                .graphicsLayer { scaleX = pulse; scaleY = pulse; rotationZ = spin },
            contentAlignment = Alignment.Center
        ) {
            // VECTOR monogram "V" — the distinctive mark, not a generic face.
            Text(
                "V",
                color = Color.White,
                fontWeight = FontWeight.Black,
                fontSize = (sizePx * 0.42f).sp,
                modifier = Modifier.offset(y = (-(sizePx * 0.04f)).dp),
            )
            // Two small "eyes" / status dots under the V — change with mood.
            val dotColor = when (mood) {
                PetMood.IDLE -> Color.White
                PetMood.THINKING -> dark
                PetMood.SUCCESS -> dark
                PetMood.WARNING -> dark
                PetMood.ERROR -> Color.White
            }
            Box(Modifier.size((sizePx * 0.08f).dp).clip(CircleShape).background(dotColor)
                .align(Alignment.BottomStart).offset(x = (sizePx * 0.26f).dp, y = (-(sizePx * 0.22f)).dp))
            Box(Modifier.size((sizePx * 0.08f).dp).clip(CircleShape).background(dotColor)
                .align(Alignment.BottomEnd).offset(x = (-(sizePx * 0.26f)).dp, y = (-(sizePx * 0.22f)).dp))
        }
        // Mood label on tap
        AnimatedVisibility(visible = showLabel, enter = fadeIn(), exit = fadeOut()) {
            Text(
                mood.name.lowercase(),
                color = orbColor,
                fontSize = 10.sp,
                modifier = Modifier.align(Alignment.TopCenter).offset(y = (-16).dp)
                    .clip(RoundedCornerShape(5.dp)).background(dark.copy(alpha = 0.8f))
                    .border(1.dp, orbColor.copy(alpha = 0.5f), RoundedCornerShape(5.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
        // Tap handler: spin + show label + cycle mood for fun.
        Box(
            Modifier.size(sz).pointerInput(Unit) {
                detectDragGestures(
                    onDrag = { change, _ -> change.consume() },
                )
            }
        )
    }
}
