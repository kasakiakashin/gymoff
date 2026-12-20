package com.cadock.gym.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.cadock.gym.AppContainer
import com.cadock.gym.data.db.ExerciseEntity
import com.cadock.gym.ui.theme.HairlineBorder
import com.cadock.gym.ui.theme.TextTertiary
import kotlinx.coroutines.delay

private val NoImageBg = Color(0xFF1A1D24)
private val NoImageBorder = Color(0xFF262A32)

val LocalContainer = staticCompositionLocalOf<AppContainer> { error("AppContainer não fornecido") }

/**
 * Player tipo GIF nativo: alterna suavemente 0.jpg ↔ 1.jpg (ou as fotos do usuário) a cada 750 ms.
 * Lê só do armazenamento interno; se faltar a imagem, baixa sob demanda.
 */
@Composable
fun ExerciseAnimator(
    exercise: ExerciseEntity,
    modifier: Modifier = Modifier,
    showControls: Boolean = true,
    cornerRadius: Int = 14,
    /** Miniatura: corta e amplia levemente para sumir com as margens brancas das fotos do catálogo. */
    crop: Boolean = !showControls,
) {
    val container = LocalContainer.current
    val settings by container.settings.state.collectAsState()
    val ctx = LocalContext.current
    var version by remember { mutableIntStateOf(0) }
    val frames = remember(exercise.id, exercise.userImageCount, exercise.updatedAt, version) { container.images.frames(exercise) }
    val available = frames.map { it.exists() }
    var playing by rememberSaveable(exercise.id) { mutableStateOf(true) }
    var frame by remember(exercise.id) { mutableIntStateOf(0) }

    LaunchedEffect(exercise.id, version) {
        if (available.any { !it } && exercise.userImageCount == 0 && exercise.remoteImageList.isNotEmpty()) {
            if (container.images.ensure(exercise)) version++
        }
    }
    LaunchedEffect(playing, frames.size, settings.animMs) {
        while (playing && frames.size > 1) {
            delay(settings.animMs)
            frame = (frame + 1) % frames.size
        }
    }

    val shape = RoundedCornerShape(cornerRadius.dp)
    val hasImage = frames.isNotEmpty() && available.any { it }
    Box(
        modifier.clip(shape)
            .background(if (hasImage) Color.White else NoImageBg)
            .border(1.dp, if (hasImage) HairlineBorder else NoImageBorder, shape),
    ) {
        if (!hasImage) {
            // Sem foto: container discreto com ícone vetorial (nada de quadradão cinza)
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center) {
                Icon(Icons.Outlined.FitnessCenter, null, tint = TextTertiary, modifier = Modifier.size(if (showControls) 32.dp else 20.dp))
                if (showControls && frames.isNotEmpty()) Text("sem imagem offline", color = TextTertiary, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
            }
        } else {
            frames.forEachIndexed { i, f ->
                if (available.getOrElse(i) { false }) {
                    val alpha by animateFloatAsState(if (i == frame % frames.size) 1f else 0f, tween(300), label = "frame")
                    AsyncImage(
                        model = ImageRequest.Builder(ctx).data(f).memoryCacheKey(f.path + ":" + f.lastModified()).build(),
                        contentDescription = if (i == 0) exercise.name else null,
                        contentScale = if (crop) ContentScale.Crop else ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                            .then(if (crop) Modifier.graphicsLayer { scaleX = 1.18f; scaleY = 1.18f } else Modifier)
                            .alpha(alpha),
                    )
                }
            }
            if (showControls && frames.size > 1) {
                IconButton(
                    onClick = { playing = !playing },
                    modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp).size(36.dp).clip(CircleShape).background(Color(0x99000000)),
                ) {
                    Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, if (playing) "Pausar" else "Reproduzir", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
