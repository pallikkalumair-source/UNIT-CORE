package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.UnitDatabase
import com.example.data.UnitRepository
import com.example.ui.ParuthikodeApp
import com.example.ui.UnitViewModel
import com.example.ui.theme.ParuthikodeUnitTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = UnitDatabase.getInstance(applicationContext)
        val repository = UnitRepository(database)

        setContent {
            ParuthikodeUnitTheme {
                val unitViewModel: UnitViewModel = viewModel(
                    factory = UnitViewModel.factory(repository),
                )
                ParuthikodeApp(viewModel = unitViewModel)
            }
        }
    }
}
