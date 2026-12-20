package com.cadock.gym

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.cadock.gym.timer.RestTimer
import com.cadock.gym.ui.calendar.CalendarScreen
import com.cadock.gym.ui.calendar.SettingsScreen
import com.cadock.gym.ui.components.BorderedBox
import com.cadock.gym.ui.components.LocalContainer
import com.cadock.gym.ui.components.SecondaryButton
import com.cadock.gym.ui.exercises.ExercisesScreen
import com.cadock.gym.ui.routines.RoutineEditorScreen
import com.cadock.gym.ui.theme.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.graphics.Color
import com.cadock.gym.ui.theme.Card
import com.cadock.gym.ui.theme.Card2
import com.cadock.gym.ui.theme.Emerald
import com.cadock.gym.ui.theme.GymTheme
import com.cadock.gym.ui.theme.Line
import com.cadock.gym.ui.theme.Muted
import com.cadock.gym.ui.train.TrainScreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Bg.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(Bg.toArgb()),
        )
        super.onCreate(savedInstanceState)
        val container = (application as GymApp).container
        setContent {
            GymTheme {
                CompositionLocalProvider(LocalContainer provides container) { GymRoot() }
            }
        }
    }
}

private data class Tab(
    val route: String, val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector, val iconOn: androidx.compose.ui.graphics.vector.ImageVector,
)

private val TABS = listOf(
    Tab("train", "Treinar", Icons.Outlined.FitnessCenter, Icons.Rounded.FitnessCenter),
    Tab("exercises", "Exercícios", Icons.AutoMirrored.Outlined.MenuBook, Icons.AutoMirrored.Rounded.MenuBook),
    Tab("calendar", "Calendário", Icons.Outlined.CalendarMonth, Icons.Rounded.CalendarMonth),
)

@Composable
private fun GymRoot() {
    val container = LocalContainer.current
    val ready by container.catalogReady.collectAsState()
    val nav = rememberNavController()
    val scope = rememberCoroutineScope()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route ?: "train"
    val currentTab = when {
        route.startsWith("routine/") -> "train"
        route == "settings" -> "calendar"
        else -> route
    }

    Scaffold(
        containerColor = Bg,
        bottomBar = {
            GymBottomBar(currentTab) { nav.goTab(it) }
        },
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(pad).background(Bg)) {
            if (!ready) {
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    CircularProgressIndicator(color = Emerald)
                    Text("Preparando o catálogo de exercícios…", color = Muted, modifier = Modifier.padding(top = 12.dp))
                }
            } else {
                NavHost(nav, startDestination = "train") {
                    composable("train") {
                        TrainScreen(
                            onCreateRoutine = {
                                scope.launch { nav.navigate("routine/${container.repo.createRoutine()}") }
                            },
                            onOpenRoutine = { nav.navigate("routine/$it") },
                            onOpenCalendar = { nav.goTab("calendar") },
                        )
                    }
                    composable("routine/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { e ->
                        val id = e.arguments?.getLong("id") ?: 0L
                        RoutineEditorScreen(
                            id, onBack = { nav.popBackStack() },
                            onOpen = { newId -> nav.popBackStack(); nav.navigate("routine/$newId") },
                        )
                    }
                    composable("exercises") { ExercisesScreen() }
                    composable("calendar") { CalendarScreen(onOpenSettings = { nav.navigate("settings") }) }
                    composable("settings") { SettingsScreen(onBack = { nav.popBackStack() }) }
                }
            }
            RestTimerBar(Modifier.align(Alignment.BottomCenter))
        }
    }
}

/** Barra inferior compacta (68dp): fundo liso, linha fina no topo, indicador discreto. */
@Composable
private fun GymBottomBar(current: String, onSelect: (String) -> Unit) {
    Column(Modifier.background(SurfaceNav).navigationBarsPadding()) {
        HorizontalDivider(thickness = 1.dp, color = NavLine)
        Row(Modifier.fillMaxWidth().height(68.dp), verticalAlignment = Alignment.CenterVertically) {
            TABS.forEach { t ->
                val selected = current == t.route
                val tint by animateColorAsState(if (selected) Accent else NavInactive, tween(180), label = "tab")
                Column(
                    Modifier.weight(1f).fillMaxHeight().clickable(
                        interactionSource = remember { MutableInteractionSource() }, indication = null,
                    ) { onSelect(t.route) },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        Modifier.size(width = 56.dp, height = 30.dp).clip(RoundedCornerShape(15.dp))
                            .background(if (selected) NavIndicator else Color.Transparent),
                        contentAlignment = Alignment.Center,
                    ) { Icon(if (selected) t.iconOn else t.icon, null, tint = tint, modifier = Modifier.size(22.dp)) }
                    Text(t.label, color = tint, fontSize = 11.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium, modifier = Modifier.padding(top = 3.dp))
                }
            }
        }
    }
}

private val NavLine = Color(0xFF1D2128)
private val NavInactive = Color(0xFF68707D)
private val NavIndicator = Color(0xFF132B23)

private fun NavHostController.goTab(route: String) = navigate(route) {
    popUpTo(graph.startDestinationId) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

/** Barra flutuante do cronômetro de descanso (o Foreground Service mantém a contagem com a tela apagada). */
@Composable
private fun RestTimerBar(modifier: Modifier) {
    val st by RestTimer.state.collectAsState()
    val s = st ?: return
    val ctx = LocalContext.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(s) { while (true) { now = System.currentTimeMillis(); delay(200) } }
    val remaining = if (s.finished) 0L else maxOf(0L, (s.endAt - now + 999) / 1000)
    val done = s.finished || remaining == 0L
    val shape = RoundedCornerShape(16.dp)
    Box(modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp)) {
        Column(
            Modifier.fillMaxWidth().clip(shape).background(Card2)
                .border(1.dp, if (done) Accent.copy(alpha = 0.5f) else Line, shape),
        ) {
                val p by animateFloatAsState(if (s.totalSec == 0) 0f else (remaining.toFloat() / s.totalSec).coerceIn(0f, 1f), tween(180), label = "rest")
                Box(Modifier.fillMaxWidth().height(2.dp).background(Line)) {
                    Box(Modifier.fillMaxWidth(p).fillMaxHeight().background(Accent))
                }
                Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Timer, null, tint = if (done) Accent else TextSecondary, modifier = Modifier.size(22.dp))
                    Column(Modifier.weight(1f).padding(start = 10.dp)) {
                        Text(
                            if (done) "Bora" else "%d:%02d".format(remaining / 60, remaining % 60),
                            fontSize = 30.sp, lineHeight = 34.sp, fontWeight = FontWeight.ExtraBold, color = if (done) Accent else TextPrimary,
                        )
                        Text(if (done) "Descanso concluído" else "Descanso · ${s.label}", color = TextSecondary, fontSize = 12.sp, maxLines = 1)
                    }
                    if (!done) {
                        SecondaryButton("+15s", Modifier.padding(end = 8.dp)) { RestTimer.add(ctx) }
                    }
                    SecondaryButton(if (done) "Fechar" else "Pular", icon = Icons.Default.SkipNext) { RestTimer.skip(ctx) }
                }
        }
    }
}
