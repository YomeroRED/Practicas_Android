package com.example.miniproyecto03

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.miniproyecto03.presentation.ListaScreen
import com.example.miniproyecto03.presentation.NuevaPublicacionScreen
import com.example.miniproyecto03.presentation.PublicacionViewModel
import com.example.miniproyecto03.ui.theme.Miniproyecto03Theme

class MainActivity : ComponentActivity() {
    private val viewModel: PublicacionViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Miniproyecto03Theme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val navController = rememberNavController()

                    NavHost(navController = navController, startDestination = "lista") {
                        composable("lista") {
                            ListaScreen(
                                viewModel = viewModel,
                                onNueva = { navController.navigate("nueva") }
                            )
                        }
                        composable("nueva") {
                            NuevaPublicacionScreen(
                                viewModel = viewModel,
                                onVolver = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}