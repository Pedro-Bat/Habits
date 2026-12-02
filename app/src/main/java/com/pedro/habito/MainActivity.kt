package com.pedro.habito

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.pedro.habito.notify.Scheduler
import com.pedro.habito.ui.Confetti
import com.pedro.habito.ui.DetailScreen
import com.pedro.habito.ui.EditHabitScreen
import com.pedro.habito.ui.HabitoTheme
import com.pedro.habito.ui.HomeScreen
import com.pedro.habito.ui.MainViewModel
import com.pedro.habito.ui.ProfileScreen
import com.pedro.habito.ui.RewardDialog
import com.pedro.habito.ui.Template
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    private val askNotif = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33) askNotif.launch(Manifest.permission.POST_NOTIFICATIONS)
        lifecycleScope.launch(Dispatchers.IO) { Scheduler.scheduleAll(applicationContext) }
        setContent { HabitoTheme { Surface(color = MaterialTheme.colorScheme.background) { AppRoot(vm) } } }
    }

    override fun onResume() {
        super.onResume()
        vm.onResume()
    }
}

@Composable
private fun AppRoot(vm: MainViewModel) {
    val nav = rememberNavController()
    val habits by vm.habits.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val achievements by vm.achievements.collectAsStateWithLifecycle()
    val checkins by vm.allCheckins.collectAsStateWithLifecycle()
    val result by vm.lastResult.collectAsStateWithLifecycle()
    val frozen by vm.frozenNotice.collectAsStateWithLifecycle()
    val widgetHintHidden by vm.widgetHintHidden.collectAsStateWithLifecycle()
    var template by remember { mutableStateOf<Template?>(null) }
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route

    Box(Modifier.fillMaxSize()) {
        NavHost(nav, startDestination = "home") {
            composable("home") {
                MainTabs(route = "home", onTab = { nav.navigate(it) { launchSingleTop = true; popUpTo("home") } },
                    onAdd = { template = null; nav.navigate("edit/-1") }) { pad ->
                    HomeScreen(vm, habits, profile, frozen, onOpen = { nav.navigate("detail/$it") },
                        onAdd = { t -> template = t; nav.navigate("edit/-1") }, contentPadding = pad,
                        widgetHintHidden = widgetHintHidden)
                }
            }
            composable("profile") {
                MainTabs(route = "profile", onTab = { nav.navigate(it) { launchSingleTop = true; popUpTo("home") } },
                    onAdd = { template = null; nav.navigate("edit/-1") }) { pad ->
                    ProfileScreen(vm, profile, habits, checkins, achievements, pad)
                }
            }
            composable("edit/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { be ->
                val id = be.arguments?.getLong("id") ?: -1L
                EditHabitScreen(vm, id, if (id > 0) null else template) { nav.popBackStack() }
            }
            composable("detail/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { be ->
                val id = be.arguments?.getLong("id") ?: -1L
                DetailScreen(vm, habits.firstOrNull { it.habit.id == id }, onBack = { nav.popBackStack() },
                    onEdit = { nav.navigate("edit/$id") })
            }
        }
        result?.takeIf { it.partial }?.let { r ->
            LaunchedEffect(r) { delay(1600); if (vm.lastResult.value === r) vm.lastResult.value = null }
            Confetti(key = r, intensity = 25)
            Box(Modifier.fillMaxSize().padding(bottom = 110.dp), contentAlignment = Alignment.BottomCenter) {
                Text(
                    "${r.praise}  +${r.xp} XP",
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.inverseSurface)
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    color = MaterialTheme.colorScheme.inverseOnSurface, fontWeight = FontWeight.Bold,
                )
            }
        }
        result?.takeIf { !it.partial }?.let { r ->
            val big = r.chest != null || r.milestone != null || r.levelUp != null || r.newAchievements.isNotEmpty()
            Confetti(key = r, intensity = if (big) 160 else 70)
            RewardDialog(r) { vm.lastResult.value = null }
        }
    }
}

@Composable
private fun MainTabs(
    route: String,
    onTab: (String) -> Unit,
    onAdd: () -> Unit,
    content: @Composable (androidx.compose.foundation.layout.PaddingValues) -> Unit,
) {
    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(selected = route == "home", onClick = { onTab("home") },
                    icon = { Icon(Icons.Filled.Today, null) }, label = { Text("Hoje") })
                NavigationBarItem(selected = route == "profile", onClick = { onTab("profile") },
                    icon = { Icon(Icons.Filled.EmojiEvents, null) }, label = { Text("Progresso") })
            }
        },
        floatingActionButton = {
            if (route == "home") ExtendedFloatingActionButton(
                onClick = onAdd, icon = { Icon(Icons.Filled.Add, null) }, text = { Text("Novo hábito") },
            )
        },
    ) { pad -> content(pad) }
}
