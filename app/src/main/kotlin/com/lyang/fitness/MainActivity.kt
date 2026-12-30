package com.lyang.fitness

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lyang.fitness.ui.navigation.LyangNavHost
import com.lyang.fitness.ui.theme.LyangFitnessTheme
import com.lyang.fitness.ui.viewmodel.FitnessViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        splashScreen.setOnExitAnimationListener { it.remove() }
        enableEdgeToEdge()
        setContent {
            LyangFitnessTheme {
                val vm: FitnessViewModel = viewModel()
                LyangNavHost(viewModel = vm)
            }
        }
    }
}
