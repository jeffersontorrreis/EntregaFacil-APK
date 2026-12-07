package com.segepi.entregafacil

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.segepi.entregafacil.navigation.AppNavGraph
import com.segepi.entregafacil.ui.theme.EntregaFacilTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EntregaFacilTheme {
                AppNavGraph()
            }
        }
    }
}
