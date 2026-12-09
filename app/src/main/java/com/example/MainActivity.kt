package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.authStateFlow
import com.example.ui.AuthScreen
import com.example.ui.MainShellScreen
import com.example.ui.theme.WadeProTheme
import com.example.viewmodel.HardwareViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WadeProRoot()
        }
    }
}

@Composable
private fun WadeProRoot(auth: FirebaseAuth = Firebase.auth) {
    val hardwareVm: HardwareViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                HardwareViewModel(app)
            }
        }
    )
    val settings by hardwareVm.settings.collectAsStateWithLifecycle()
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var offlineFieldMode by rememberSaveable { mutableStateOf(false) }

    WadeProTheme(isSunMode = settings.sunMode) {
        val user = currentUser
        if (user == null && !offlineFieldMode) {
            AuthScreen(
                onAuthSuccess = { offlineFieldMode = false },
                onContinueOffline = { offlineFieldMode = true }
            )
        } else {
            val effectiveUserId = user?.uid ?: "offline_local"
            val isOffline = user == null
            key(effectiveUserId) {
                MainShellScreen(
                    currentUserId = effectiveUserId,
                    userEmail = user?.email,
                    isOfflineMode = isOffline,
                    onRequestSignIn = { offlineFieldMode = false },
                    hardwareVm = hardwareVm
                )
            }
        }
    }
}
