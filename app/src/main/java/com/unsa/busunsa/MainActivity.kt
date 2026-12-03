package com.unsa.busunsa

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.viewmodel.compose.viewModel
import com.unsa.busunsa.ui.AppViewModel
import com.unsa.busunsa.ui.navigation.BusUnsaApp
import com.unsa.busunsa.ui.theme.BusUNSATheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val vm: AppViewModel = viewModel()
            BusUNSATheme(
                darkTheme = vm.darkMode,
                highContrast = vm.highContrast,
                textScale = vm.textScale
            ) {
                BusUnsaApp(vm)
            }
        }
    }
}
