package com.example.nightshift

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.nightshift.ui.DashboardScreen
import com.example.nightshift.ui.DimmerViewModel
import com.example.nightshift.ui.theme.NightShiftTheme

class MainActivity : ComponentActivity() {

    private val viewModel: DimmerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NightShiftTheme {
                DashboardScreen(viewModel = viewModel)
            }
        }
    }
}
