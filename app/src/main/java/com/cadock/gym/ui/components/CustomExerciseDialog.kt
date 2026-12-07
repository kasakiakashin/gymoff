package com.cadock.gym.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.cadock.gym.data.catalog.EQUIPMENTS
import com.cadock.gym.data.catalog.MUSCLE_GROUPS
import com.cadock.gym.ui.theme.Amber
import com.cadock.gym.ui.theme.Bg
import com.cadock.gym.ui.theme.Muted
import kotlinx.coroutines.launch

/** Cadastro/edição de exercício personalizado. onSaved devolve o id. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomExerciseDialog(editId: String?, initialGroup: String? = null, onDismiss: () -> Unit, onSaved: (String) -> Unit) {
    val repo = LocalContainer.current.repo
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var aliases by remember { mutableStateOf("") }
    var group by remember { mutableStateOf(initialGroup ?: "Peito") }
    var equip by remember { mutableStateOf("Máquina") }
    var tip1 by remember { mutableStateOf("") }
    var tip2 by remember { mutableStateOf("") }
    var photos by remember { mutableStateOf<List<Uri>>(emptyList()) }

    LaunchedEffect(editId) {
        val e = editId?.let { repo.catalog.value[it] } ?: return@LaunchedEffect
        name = e.name; aliases = e.aliasList.joinToString(", "); group = e.muscleGroup; equip = e.equipment
        tip1 = e.tipList.getOrElse(0) { "" }; tip2 = e.tipList.getOrElse(1) { "" }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(2)) { photos = it }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(Bg).imePadding()) {
            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, "Fechar") }
                Text(if (editId != null) "Editar exercício" else "Novo exercício", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Field("Nome", name, "Ex.: Remada máquina Hammer") { name = it }
                Field("Apelidos (separados por vírgula)", aliases, "Ex.: Remada hammer, Remada articulada") { aliases = it }
                SectionLabel("Grupo muscular")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MUSCLE_GROUPS.forEach { g -> SelectChip(g, group == g) { group = g } }
                }
                SectionLabel("Equipamento")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    EQUIPMENTS.forEach { g -> SelectChip(g, equip == g, selectedColor = Amber) { equip = g } }
                }
                Field("Dica de postura 1 (opcional)", tip1, "") { tip1 = it }
                Field("Dica de postura 2 (opcional)", tip2, "") { tip2 = it }
                SecondaryButton(
                    if (photos.isEmpty()) "Fotos da galeria (início e fim)" else "${photos.size} foto(s) selecionada(s)",
                    Modifier.fillMaxWidth(), icon = Icons.Default.PhotoLibrary,
                ) { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                Text("Também dá para tirar foto com a câmera depois, no detalhe do exercício.", color = Muted, fontSize = 12.sp)
                Spacer(Modifier.height(12.dp))
            }
            BigButton("Salvar", Modifier.fillMaxWidth().padding(16.dp), enabled = name.isNotBlank()) {
                scope.launch {
                    val id = repo.saveCustomExercise(
                        editId, name, group, equip,
                        aliases.split(',').map { it.trim() }.filter { it.isNotEmpty() },
                        listOf(tip1.trim(), tip2.trim()).filter { it.isNotEmpty() },
                    )
                    if (photos.isNotEmpty()) repo.setUserImages(id, photos)
                    onSaved(id)
                }
            }
        }
    }
}

@Composable
private fun Field(label: String, value: String, placeholder: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value, onValueChange = onChange, label = { Text(label) },
        placeholder = { if (placeholder.isNotEmpty()) Text(placeholder) },
        singleLine = true, colors = gymTextFieldColors(), shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
    )
}
