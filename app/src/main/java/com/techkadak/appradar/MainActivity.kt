package com.techkadak.appradar

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.techkadak.appradar.ui.components.LiveVideoBackground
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
            val vbg by viewModel.videoBg.collectAsState()
            TechKadakAppRadarTheme(config = themeConfig) {
                Box {
                    if (vbg.enabled && vbg.uri.isNotBlank()) {
                        LiveVideoBackground(uri = Uri.parse(vbg.uri), dim = vbg.dim)
                    }
                    AppRadarNavigation(vm = viewModel)
                }
            }
        }
    }
}
