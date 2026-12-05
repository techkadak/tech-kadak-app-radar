package com.techkadak.appradar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.techkadak.appradar.ui.navigation.AppRadarNavigation
import com.techkadak.appradar.ui.theme.TechKadakAppRadarTheme
import com.techkadak.appradar.ui.viewmodel.AppRadarViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: AppRadarViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val themeConfig by viewModel.themeConfig.collectAsState()
            TechKadakAppRadarTheme(config = themeConfig) {
                AppRadarNavigation(vm = viewModel)
            }
        }
    }
}
