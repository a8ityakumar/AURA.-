package com.example

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.database.AppDatabase
import com.example.data.repository.ChatRepository
import com.example.ui.AuthScreen
import com.example.ui.AuthViewModel
import com.example.ui.ChatScreen
import com.example.ui.ChatViewModel
import com.example.ui.ChatViewModelFactory
import com.example.ui.OnboardingScreen
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        // Initialize local persistence database, DAO, and Repository
        val database = AppDatabase.getDatabase(applicationContext)
        val repository = ChatRepository(database.chatDao())

        // Create ChatViewModel using constructor injection factory
        val viewModel: ChatViewModel by viewModels {
            ChatViewModelFactory(repository)
        }

        val authViewModel: AuthViewModel by viewModels()

        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = androidx.compose.material3.MaterialTheme.colorScheme.background
                ) {
                    val onboardingPrefs = remember {
                        applicationContext.getSharedPreferences("aura_onboarding_prefs", Context.MODE_PRIVATE)
                    }
                    var onboardingCompleted by remember {
                        mutableStateOf(onboardingPrefs.getBoolean("onboardingCompleted", false))
                    }
                    val currentUser by authViewModel.currentUser.collectAsStateWithLifecycle()

                    // Wrap navigation in a 220ms Crossfade for premium, smooth transitions
                    androidx.compose.animation.Crossfade(
                        targetState = onboardingCompleted to (currentUser != null),
                        animationSpec = androidx.compose.animation.core.tween(220),
                        label = "screen_transitions"
                    ) { (completed, loggedIn) ->
                        if (!completed) {
                            OnboardingScreen(
                                onCompleteWithAccount = {
                                    onboardingCompleted = true
                                },
                                onCompleteWithoutAccount = {
                                    onboardingCompleted = true
                                    // If currentUser is null, auto-login with local guest account in sandbox mode
                                    if (currentUser == null) {
                                        if (!authViewModel.isRealFirebase) {
                                            val randomId = (100000..999999).random()
                                            val guestEmail = "guest_$randomId@aura.ai"
                                            val guestPass = "aura_guest_pass"
                                            val customDisplayName = onboardingPrefs.getString("displayName", "Guest User") ?: "Guest User"
                                            authViewModel.signUp(guestEmail, guestPass, customDisplayName)
                                        } else {
                                            android.widget.Toast.makeText(
                                                applicationContext,
                                                "Account required for cloud-powered features.",
                                                android.widget.Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                },
                                isRealFirebase = authViewModel.isRealFirebase
                            )
                        } else {
                            if (!loggedIn) {
                                AuthScreen(
                                    viewModel = authViewModel,
                                    onAuthSuccess = {}
                                )
                            } else {
                                ChatScreen(
                                    viewModel = viewModel,
                                    authViewModel = authViewModel,
                                    onResetOnboarding = {
                                        onboardingPrefs.edit().putBoolean("onboardingCompleted", false).apply()
                                        onboardingCompleted = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
