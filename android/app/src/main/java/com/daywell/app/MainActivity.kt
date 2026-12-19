package com.daywell.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.daywell.app.navigation.AppNavigation
import com.daywell.app.ui.theme.DayWellTheme

/** @author D */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DayWellTheme {
                AppNavigation()
            }
        }
    }
}
