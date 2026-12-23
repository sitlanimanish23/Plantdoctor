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
import androidx.compose.ui.text.font.FontWeight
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
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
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
    val a by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(700),
        label = "alpha"
    )
    Aurora {
        Column(
            Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painterResource(R.drawable.app_logo),
                contentDescription = "Plant Doctor",
                modifier = Modifier
                    .size(150.dp)
                    .graphicsLayer { scaleX = s; scaleY = s; alpha = a }
                    .clip(RoundedCornerShape(percent = 20))
            )
            Spacer(Modifier.height(24.dp))
            Txt("Plant Doctor", 34, FontWeight.ExtraBold, serif = true, modifier = Modifier.graphicsLayer { alpha = a })
            Spacer(Modifier.height(6.dp))
            Txt("by STW Studio", 14, color = PD.muted, modifier = Modifier.graphicsLayer { alpha = a })
        }
    }
}

@Composable
fun PlantApp(startPlant: String?, consumed: () -> Unit) {
    var splash by remember { mutableStateOf(true) }
    val nav = rememberNavController()
    val ctx = LocalContext.current
    val notifPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    LaunchedEffect(Unit) {
        delay(1500)
        splash = false
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) notifPerm.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
    LaunchedEffect(startPlant, splash) {
        if (!splash && startPlant != null) {
            nav.navigate("doctor?plantId=" + startPlant + "&followup=true")
            consumed()
        }
    }

    Box(Modifier.fillMaxSize()) {
        NavHost(
            navController = nav,
            startDestination = "home",
            enterTransition = { fadeIn(tween(300)) + slideInHorizontally(tween(300)) { it / 10 } },
            exitTransition = { fadeOut(tween(200)) },
            popEnterTransition = { fadeIn(tween(300)) },
            popExitTransition = { fadeOut(tween(200)) + slideOutHorizontally(tween(250)) { it / 10 } }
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
            composable("plants") { PlantsScreen(nav) }
            composable("plant/{id}") { e -> PlantDetailScreen(nav, e.arguments?.getString("id") ?: "") }
            composable("settings") { SettingsScreen(nav) }
        }
        AnimatedVisibility(splash, exit = fadeOut(tween(450))) { SplashScreen() }
    }
}
