package com.stwstudio.plantdoctor

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private var startPlant by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        )
        Services.init(this)
        startPlant = intent?.getStringExtra("plantId")
        setContent {
            PlantTheme {
                PlantApp(startPlant) { startPlant = null }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        startPlant = intent.getStringExtra("plantId")
    }
}

@Composable
fun SplashScreen() {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val s by animateFloatAsState(
        targetValue = if (shown) 1f else 0.6f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "logo"
    )
    val a by animateFloatAsState(targetValue = if (shown) 1f else 0f, animationSpec = tween(600), label = "alpha")
    Aurora {
        Column(
            Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(Modifier.graphicsLayer { scaleX = s; scaleY = s; alpha = a }) {
                NeoBox(fill = PD.yellow, corner = 34.dp, shadow = 9.dp, border = 4.dp, pad = PaddingValues(10.dp)) {
                    Image(
                        painterResource(R.drawable.app_logo),
                        contentDescription = "Plant Doctor",
                        modifier = Modifier.size(140.dp).clip(RoundedCornerShape(percent = 20))
                    )
                }
            }
            Spacer(Modifier.height(28.dp))
            Txt("Plant Doctor", 36, serif = true, caps = true, modifier = Modifier.graphicsLayer { alpha = a })
            Spacer(Modifier.height(10.dp))
            Box(Modifier.graphicsLayer { alpha = a }) { Tag("by STW Studio", PD.green) }
        }
    }
}

@Composable
fun PlantApp(startPlant: String?, consumed: () -> Unit) {
    var splash by remember { mutableStateOf(true) }
    var onboarded by remember { mutableStateOf(Services.settings.onboarded) }
    val nav = rememberNavController()
    val ctx = LocalContext.current
    val notifPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    LaunchedEffect(Unit) {
        delay(800)
        splash = false
    }
    LaunchedEffect(onboarded) {
        if (onboarded && Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) notifPerm.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
    LaunchedEffect(startPlant, splash, onboarded) {
        if (!splash && onboarded && startPlant != null) {
            nav.navigate("doctor?plantId=" + startPlant + "&followup=true")
            consumed()
        }
    }

    Box(Modifier.fillMaxSize()) {
        if (!onboarded) {
            OnboardScreen {
                Services.settings.onboarded = true
                Services.settings.save()
                onboarded = true
            }
        } else {
            NavHost(
                navController = nav,
                startDestination = "home",
                enterTransition = { fadeIn(tween(250)) + slideInHorizontally(tween(250)) { it / 10 } },
                exitTransition = { fadeOut(tween(180)) },
                popEnterTransition = { fadeIn(tween(250)) },
                popExitTransition = { fadeOut(tween(180)) + slideOutHorizontally(tween(220)) { it / 10 } }
            ) {
                composable("home") { HomeScreen(nav) }
                composable("scan") { ScanScreen(nav) }
                composable(
                    "doctor?plantId={plantId}&followup={followup}&symptom={symptom}",
                    arguments = listOf(
                        navArgument("plantId") { type = NavType.StringType; nullable = true; defaultValue = null },
                        navArgument("followup") { type = NavType.BoolType; defaultValue = false },
                        navArgument("symptom") { type = NavType.StringType; nullable = true; defaultValue = null }
                    )
                ) { e ->
                    DoctorScreen(
                        nav, e.arguments?.getString("plantId"),
                        e.arguments?.getBoolean("followup") ?: false,
                        e.arguments?.getString("symptom")
                    )
                }
                composable(
                    "ask?plantId={plantId}&autostart={autostart}",
                    arguments = listOf(
                        navArgument("plantId") { type = NavType.StringType; nullable = true; defaultValue = null },
                        navArgument("autostart") { type = NavType.BoolType; defaultValue = false }
                    )
                ) { e ->
                    AskScreen(nav, e.arguments?.getString("plantId"), e.arguments?.getBoolean("autostart") ?: false)
                }
                composable(
                    "plants?space={space}",
                    arguments = listOf(navArgument("space") { type = NavType.StringType; nullable = true; defaultValue = null })
                ) { e -> PlantsScreen(nav, e.arguments?.getString("space")) }
                composable("plant/{id}") { e -> PlantDetailScreen(nav, e.arguments?.getString("id") ?: "") }
                composable("settings") { SettingsScreen(nav) }
                composable("appdoctor") { AppDoctorScreen(nav) }
            }
        }
        val removed = Services.store.lastRemoved
        LaunchedEffect(removed?.id) {
            if (removed != null) {
                delay(8000)
                if (Services.store.lastRemoved?.id == removed.id) Services.store.clearUndo()
            }
        }
        AnimatedVisibility(removed != null, modifier = Modifier.align(Alignment.BottomCenter), enter = fadeIn(tween(200)), exit = fadeOut(tween(200))) {
            NeoBox(
                Modifier.navigationBarsPadding().padding(16.dp), fill = PD.yellow, corner = 18.dp, shadow = 4.dp,
                pad = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Txt((removed?.label() ?: "") + " hata diya", 14, FontWeight.Bold, modifier = Modifier.weight(1f, fill = false))
                    Spacer(Modifier.size(10.dp))
                    SoftButton("Wapas lao") { Services.store.undoRemove() }
                }
            }
        }
        AnimatedVisibility(splash, exit = fadeOut(tween(450))) { SplashScreen() }
    }
}
