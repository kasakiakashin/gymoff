package com.cadock.gym.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cadock.gym.data.catalog.EQUIPMENTS
import com.cadock.gym.data.catalog.MUSCLE_GROUPS
import com.cadock.gym.data.db.ExerciseEntity
import com.cadock.gym.ui.theme.Amber
import com.cadock.gym.ui.theme.Card
import com.cadock.gym.ui.theme.Line
import com.cadock.gym.ui.theme.Muted
import kotlinx.coroutines.delay

/** Etiqueta curta mostrada no topo do card (ex.: "Mesmo movimento" em verde). */
data class CardTag(val text: String, val color: Color)

/** Busca visual: digitação (nome/apelido) ou só toques em grupo muscular + equipamento. */
@Composable
fun ExerciseBrowser(
    onSelect: (ExerciseEntity) -> Unit,
    modifier: Modifier = Modifier,
    initialGroup: String? = null,
    excludeId: String? = null,
    excludeIds: Set<String> = emptySet(),
    header: @Composable (() -> Unit)? = null,
    bottomPadding: Int = 24,
    showGroupChips: Boolean = true,
    /** Reordena/filtra os resultados e dá uma etiqueta a cada um (ex.: "Mesmo movimento"). Mude [rankKey] quando ele mudar. */
    rank: ((List<ExerciseEntity>) -> List<Pair<ExerciseEntity, CardTag?>>)? = null,
    rankKey: Any? = null,
    emptyText: String? = null,
) {
    val container = LocalContainer.current
    val catalog by container.repo.catalog.collectAsState()
    var query by rememberSaveable { mutableStateOf("") }
    var group by rememberSaveable { mutableStateOf(initialGroup) }
    var equip by rememberSaveable { mutableStateOf<String?>(null) }
    var results by remember { mutableStateOf<List<Pair<ExerciseEntity, CardTag?>>>(emptyList()) }

    LaunchedEffect(query, group, equip, catalog.size, catalog.hashCode(), showGroupChips, rankKey, excludeId, excludeIds) {
        delay(120)
        val blocked = if (excludeId != null) excludeIds + excludeId else excludeIds
        val found = container.repo.search(query, if (showGroupChips) group else null, equip).filter { it.id !in blocked }
        results = rank?.invoke(found) ?: found.map { it to null }
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = bottomPadding.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(2) }) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                header?.invoke()
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Buscar: voadora, pulley, leg 45...") },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Default.Close, "Limpar") }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = gymTextFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (showGroupChips) LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { SelectChip("Todos", group == null) { group = null } }
                    items(MUSCLE_GROUPS) { g -> SelectChip(g, group == g) { group = if (group == g) null else g } }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(EQUIPMENTS) { e -> SelectChip(e, equip == e) { equip = if (equip == e) null else e } }
                }
                Text("${results.size} exercício${if (results.size == 1) "" else "s"}", color = Muted, fontSize = 12.sp)
                if (results.isEmpty() && emptyText != null) Text(emptyText, color = Muted, fontSize = 14.sp, modifier = Modifier.padding(vertical = 12.dp))
            }
        }
        items(results, key = { it.first.id }) { (e, tag) -> ExerciseCardItem(e, tag) { onSelect(e) } }
    }
}

@Composable
fun ExerciseCardItem(e: ExerciseEntity, tag: CardTag? = null, onClick: () -> Unit) {
    // Imagem full-bleed recortada (sem barras brancas) e texto alinhado à esquerda, sem borda
    val shape = RoundedCornerShape(14.dp)
    Column(Modifier.clip(shape).background(Card).clickable(onClick = onClick)) {
        ExerciseAnimator(e, Modifier.fillMaxWidth().aspectRatio(4f / 3f), showControls = false, cornerRadius = 0)
        Column(Modifier.padding(horizontal = 10.dp, vertical = 9.dp)) {
            if (tag != null) Text(tag.text, color = tag.color, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(e.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 18.sp)
            Text("${e.muscleGroup} · ${e.equipment}", color = Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val aliases = e.aliasList
            if (aliases.isNotEmpty()) {
                Text("Também: " + aliases.take(3).joinToString(", "), color = com.cadock.gym.ui.theme.TextTertiary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
