package com.cadock.gym.ui.exercises

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cadock.gym.ui.components.BigButton
import com.cadock.gym.ui.components.CustomExerciseDialog
import com.cadock.gym.ui.components.ExerciseBrowser
import com.cadock.gym.ui.components.ExerciseDetail
import com.cadock.gym.ui.theme.Card

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExercisesScreen() {
    var viewId by rememberSaveable { mutableStateOf<String?>(null) }
    var form by rememberSaveable { mutableStateOf<String?>(null) } // "" = novo, id = editar

    ExerciseBrowser(
        onSelect = { viewId = it.id },
        header = {
            Row(Modifier.fillMaxWidth().padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Exercícios", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                BigButton("Novo", icon = Icons.Default.Add, height = 44) { form = "" }
            }
        },
    )

    viewId?.let { id ->
        ModalBottomSheet(onDismissRequest = { viewId = null }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = Card) {
            ExerciseDetail(id, onEditCustom = { viewId = null; form = it }, onDeleted = { viewId = null })
        }
    }
    form?.let { f ->
        CustomExerciseDialog(editId = f.ifEmpty { null }, onDismiss = { form = null }) { id -> form = null; viewId = id }
    }
}
