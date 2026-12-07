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
import androidx.compose.material.icons.filled.ListAlt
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
import com.cadock.gym.ui.routines.RoutinesScreen
import com.cadock.gym.ui.theme.Bg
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

private data class Tab(val route: String, val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

private val TABS = listOf(
    Tab("train", "Treinar", Icons.Default.FitnessCenter),
    Tab("routines", "Fichas", Icons.Default.ListAlt),
    Tab("exercises", "Exercícios", Icons.Default.MenuBook),
    Tab("calendar", "Calendário", Icons.Default.CalendarMonth),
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
        route.startsWith("routine/") -> "routines"
        route == "settings" -> "calendar"
        else -> route
    }

    Scaffold(
        containerColor = Bg,
        bottomBar = {
            NavigationBar(containerColor = Bg, tonalElevation = 0.dp) {
                TABS.forEach { t ->
                    NavigationBarItem(
                        selected = currentTab == t.route,
                        onClick = { nav.goTab(t.route) },
                        icon = { Icon(t.icon, null) },
                        label = { Text(t.label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Emerald, selectedTextColor = Emerald, indicatorColor = Card2,
                            unselectedIconColor = Muted, unselectedTextColor = Muted,
                        ),
                    )
                }
            }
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
                                scope.launch {
                                    val id = container.repo.createRoutine()
                                    nav.goTab("routines")
                                    nav.navigate("routine/$id")
                                }
                            },
                            onOpenCalendar = { nav.goTab("calendar") },
                        )
                    }
                    composable("routines") { RoutinesScreen(onOpen = { nav.navigate("routine/$it") }) }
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
    Box(modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)) {
        BorderedBox(if (done) Emerald else Line, Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Card)) {
            Column {
                LinearProgressIndicator(
                    progress = { if (s.totalSec == 0) 0f else (remaining.toFloat() / s.totalSec).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(4.dp), color = Emerald, trackColor = Line, gapSize = 0.dp, drawStopIndicator = {},
                )
                Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Timer, null, tint = if (done) Emerald else Muted, modifier = Modifier.size(24.dp))
                    Column(Modifier.weight(1f).padding(start = 8.dp)) {
                        Text(if (done) "Bora!" else "%d:%02d".format(remaining / 60, remaining % 60), fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
                        Text(if (done) "Descanso concluído" else "Descanso · ${s.label}", color = Muted, fontSize = 12.sp, maxLines = 1)
                    }
                    if (!done) {
                        SecondaryButton("+15s", Modifier.padding(end = 8.dp)) { RestTimer.add(ctx) }
                    }
                    SecondaryButton(if (done) "Fechar" else "Pular", icon = Icons.Default.SkipNext) { RestTimer.skip(ctx) }
                }
            }
        }
    }
}
