package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.service.RelayNotificationManager
import com.example.ui.RelayKeyApp
import com.example.ui.RelayKeyViewModel
import com.example.ui.theme.RelayKeyTheme

class MainActivity : ComponentActivity() {

    private var requestedTab by mutableStateOf<String?>(null)

    private val viewModel: RelayKeyViewModel by viewModels {
        val app = application as RelayKeyApplication
        RelayKeyViewModel.Factory(app.repository, app.notificationManager)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestedTab = intent?.getStringExtra(RelayNotificationManager.EXTRA_START_TAB)

        setContent {
            RelayKeyTheme {
                RelayKeyApp(
                    viewModel = viewModel,
                    initialTab = requestedTab
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        requestedTab = intent.getStringExtra(RelayNotificationManager.EXTRA_START_TAB)
    }
}
