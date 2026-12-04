package com.app.tcgscanner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.app.tcgscanner.ui.navigation.TcgScannerApp
import com.app.tcgscanner.ui.theme.TcgScannerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TcgScannerTheme {
                TcgScannerApp()
            }
        }
    }
}