package com.cadock.gym.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.cadock.gym.data.catalog.musclePt
import com.cadock.gym.data.db.ExerciseHistory
import com.cadock.gym.ui.theme.Card2
import com.cadock.gym.ui.theme.Danger
import com.cadock.gym.ui.theme.Emerald
import com.cadock.gym.ui.theme.Muted
import com.cadock.gym.ui.theme.Sky
import com.cadock.gym.ui.theme.Soft
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Conteúdo do "Ver execução" (compacto) e do detalhe completo no catálogo. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExerciseDetail(
    exerciseId: String,
    compact: Boolean = false,
    actionButton: (@Composable () -> Unit)? = null,
    onEditCustom: ((String) -> Unit)? = null,
    onDeleted: (() -> Unit)? = null,
) {
    val container = LocalContainer.current
    val repo = container.repo
    val catalog by repo.catalog.collectAsState()
    val e = catalog[exerciseId] ?: return
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    var showMore by remember { mutableStateOf(!compact) }
    var history by remember { mutableStateOf<List<ExerciseHistory>>(emptyList()) }
    var aliasText by remember { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(exerciseId, showMore) { if (showMore) history = repo.history(exerciseId, -1, 5) }

    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(2)) { uris ->
        if (uris.isNotEmpty()) scope.launch { repo.setUserImages(e.id, uris) }
    }
    val cameraFile = remember { File(ctx.cacheDir, "camera/capture.jpg").apply { parentFile?.mkdirs() } }
    val cameraUri: Uri = remember { FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", cameraFile) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) scope.launch { repo.setUserImages(e.id, listOf(cameraUri)) }
    }

    val tips = e.tipList.ifEmpty { e.instructionList.drop(1).take(2) }
    var showHistory by remember { mutableStateOf(false) }
    if (showHistory) ExerciseHistorySheet(e.id) { showHistory = false }

    Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 28.dp)) {
        ExerciseAnimator(e, Modifier.fillMaxWidth().aspectRatio(4f / 3f))
        Spacer(Modifier.height(12.dp))
        // Toque no nome abre o histórico rápido (recorde, maior volume, últimas 8 sessões)
        Row(Modifier.clip(RoundedCornerShape(8.dp)).clickable { showHistory = true }, verticalAlignment = Alignment.CenterVertically) {
            Text(e.name, fontSize = 21.sp, fontWeight = FontWeight.Bold, lineHeight = 25.sp, modifier = Modifier.weight(1f, fill = false))
            Icon(Icons.Default.History, "Ver histórico", tint = Muted, modifier = Modifier.padding(start = 6.dp).size(20.dp))
        }
        Text(
            listOfNotNull(e.muscleGroup, e.equipment, e.nameEn.takeIf { it.isNotBlank() && it != e.name }).joinToString(" · "),
            color = Muted, fontSize = 13.sp,
        )
        if (e.aliasList.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                e.aliasList.forEach { Pill(it) }
            }
        }
        actionButton?.let { Spacer(Modifier.height(12.dp)); it() }

        if (tips.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            BorderedBox(Emerald, Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Lightbulb, null, tint = Emerald, modifier = Modifier.size(18.dp))
                        Text("  Dicas rápidas de postura", color = Emerald, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    }
                    tips.take(2).forEach { Text("• $it", fontSize = 15.sp, modifier = Modifier.padding(top = 6.dp)) }
                    if (e.tipList.isEmpty()) Text("(dicas originais em inglês)", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }

        if (!showMore) {
            Text(
                "Mais detalhes, histórico e fotos",
                color = Soft, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.fillMaxWidth().clickable { showMore = true }.padding(vertical = 14.dp),
            )
            return@Column
        }

        if (e.primaryList.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Text(
                "Músculos: " + e.primaryList.joinToString { musclePt(it) } +
                    if (e.secondaryList.isNotEmpty()) " (secundários: ${e.secondaryList.joinToString { musclePt(it) }})" else "",
                color = Soft, fontSize = 14.sp,
            )
        }

        if (history.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            Text("Últimos treinos", fontWeight = FontWeight.Bold)
            val df = SimpleDateFormat("dd MMM yyyy", Locale("pt", "BR"))
            history.forEach { h ->
                Column(Modifier.padding(top = 6.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Card2).padding(10.dp)) {
                    Text(df.format(Date(h.finishedAt)), color = Muted, fontSize = 12.sp)
                    Text(
                        h.doneSets.joinToString("  ·  ") { h.describe(it) },
                        fontSize = 14.sp,
                    )
                }
            }
        }

        if (e.instructionList.isNotEmpty()) {
            var open by remember { mutableStateOf(false) }
            Spacer(Modifier.height(16.dp))
            Text(
                (if (open) "▾ " else "▸ ") + "Instruções completas (inglês)",
                fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { open = !open }.padding(vertical = 4.dp),
            )
            if (open) e.instructionList.forEachIndexed { i, t -> Text("${i + 1}. $t", color = Soft, fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp)) }
        }

        // Apelidos
        Spacer(Modifier.height(18.dp))
        Text("Adicionar apelido", fontWeight = FontWeight.Bold)
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = aliasText, onValueChange = { aliasText = it }, singleLine = true,
                placeholder = { Text("Como chamam na sua academia?") },
                colors = gymTextFieldColors(), shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.size(8.dp))
            SecondaryButton("Salvar", enabled = aliasText.isNotBlank()) {
                val own = if (e.isCustom) e.aliasList else com.cadock.gym.data.db.ExerciseEntity.split(e.userAliases)
                scope.launch { repo.setUserAliases(e.id, own + aliasText.trim()) }
                aliasText = ""
            }
        }
        val removable = if (e.isCustom) e.aliasList else com.cadock.gym.data.db.ExerciseEntity.split(e.userAliases)
        if (removable.isNotEmpty()) {
            FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                removable.forEach { a -> Pill(a, removable = true) { scope.launch { repo.setUserAliases(e.id, removable - a) } } }
            }
        }
        Text("Apelidos encontram o mesmo exercício e compartilham o histórico de cargas.", color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))

        // Fotos próprias
        Spacer(Modifier.height(18.dp))
        Text("Fotos da máquina da sua academia", fontWeight = FontWeight.Bold)
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SecondaryButton("Câmera", Modifier.weight(1f), icon = Icons.Default.PhotoCamera) { camera.launch(cameraUri) }
            SecondaryButton("Galeria", Modifier.weight(1f), icon = Icons.Default.PhotoLibrary) {
                gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
        }
        if (e.userImageCount > 0) {
            SecondaryButton("Restaurar imagens padrão", Modifier.fillMaxWidth().padding(top = 8.dp), icon = Icons.Default.Restore) {
                scope.launch { repo.clearUserImages(e.id) }
            }
        }
        Text("Escolha 2 fotos (início e fim) na galeria para animar o movimento.", color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))

        if (e.isCustom) {
            Row(Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (onEditCustom != null) SecondaryButton("Editar", Modifier.weight(1f), icon = Icons.Default.Edit) { onEditCustom(e.id) }
                SecondaryButton("Excluir", Modifier.weight(1f), icon = Icons.Default.Delete, color = Danger) { confirmDelete = true }
            }
        }
    }

    if (confirmDelete) {
        ConfirmDialog("Excluir exercício", "Excluir \"${e.name}\" do catálogo? O histórico de treinos é mantido.", "Excluir", { confirmDelete = false }, danger = true) {
            // Escopo do app: o exercício some da tela ao ser excluído e cancelaria a própria exclusão
            container.appScope.launch { repo.deleteCustomExercise(e.id) }
            onDeleted?.invoke()
        }
    }
}

@Composable
fun Pill(text: String, removable: Boolean = false, onClick: (() -> Unit)? = null) {
    Row(
        Modifier.clip(RoundedCornerShape(8.dp)).background(Card2)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, fontSize = 12.sp, color = Soft)
        if (removable) Icon(
            Icons.Rounded.Close, "Remover", tint = com.cadock.gym.ui.theme.TextTertiary,
            modifier = Modifier.padding(start = 6.dp).size(14.dp),
        )
    }
}

@Suppress("unused")
private val unusedSky = Sky
