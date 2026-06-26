package com.example.ui

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.pressFeedback
import kotlinx.coroutines.launch

enum class OnboardingStep {
    WELCOME,
    FEATURES,
    PERSONALIZE,
    ACCOUNT
}

@Composable
fun OnboardingScreen(
    onCompleteWithAccount: () -> Unit,
    onCompleteWithoutAccount: () -> Unit,
    isRealFirebase: Boolean,
    modifier: Modifier = Modifier
) {
    var step by remember { mutableStateOf(OnboardingStep.WELCOME) }
    val context = LocalContext.current
    
    // Personalization inputs
    var displayName by remember { mutableStateOf("") }
    var selectedUseCase by remember { mutableStateOf("General use") }
    var preferredAnswerStyle by remember { mutableStateOf("Balanced") }

    val useCaseOptions = listOf(
        "Study",
        "Coding",
        "Content creation",
        "Business",
        "Personal assistant",
        "General use"
    )

    val answerStyleOptions = listOf(
        "Short",
        "Balanced",
        "Detailed"
    )

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        containerColor = Color.Black
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.animation.Crossfade(
                targetState = step,
                animationSpec = androidx.compose.animation.core.tween(200),
                modifier = Modifier.fillMaxWidth(),
                label = "onboarding_step_transition"
            ) { currentStep ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 460.dp)
                        .padding(horizontal = 24.dp, vertical = 20.dp)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    when (currentStep) {
                        OnboardingStep.WELCOME -> {
                            Spacer(modifier = Modifier.height(48.dp))
                            
                            // Wordmark
                            Text(
                                text = "AURA.",
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontFamily = FontFamily.SansSerif,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.5).sp,
                                    fontSize = 48.sp
                                ),
                                color = Color.White,
                                modifier = Modifier.testTag("onboarding_logo")
                            )
                            
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            Text(
                                text = "Intelligence simplified.",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = FontFamily.SansSerif,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.5.sp
                                ),
                                color = Color.White.copy(alpha = 0.7f),
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(36.dp))

                            Text(
                                text = "Your personal AI workspace for ideas, answers, planning, writing, and smarter decisions.",
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    lineHeight = 26.sp
                                ),
                                color = Color.White.copy(alpha = 0.55f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )

                            Spacer(modifier = Modifier.height(72.dp))

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .pressFeedback { step = OnboardingStep.FEATURES }
                                    .background(Color.White, RoundedCornerShape(16.dp))
                                    .testTag("btn_get_started"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Get Started",
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color.Black
                                )
                            }
                        }

                        OnboardingStep.FEATURES -> {
                            Spacer(modifier = Modifier.height(24.dp))

                            Text(
                                text = "Built for everyday intelligence.",
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.2).sp
                                ),
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(32.dp))

                            // Features List
                            val features = listOf(
                                Pair("Ask anything", "Get clear structured answers."),
                                Pair("Write better", "Improve captions, emails, notes, and ideas."),
                                Pair("Plan faster", "Organize projects, tasks, and decisions."),
                                Pair("Search when needed", "Verify current information with sources when available.")
                            )

                            Column(
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                features.forEachIndexed { index, (title, desc) ->
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("feature_card_$index"),
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F0F0F)),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(16.dp)
                                        ) {
                                            Text(
                                                text = title,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = Color.White
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = desc,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = Color.White.copy(alpha = 0.6f)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(48.dp))

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .pressFeedback { step = OnboardingStep.PERSONALIZE }
                                    .background(Color.White, RoundedCornerShape(16.dp))
                                    .testTag("btn_features_continue"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Continue",
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color.Black
                                )
                            }
                        }

                        OnboardingStep.PERSONALIZE -> {
                            Spacer(modifier = Modifier.height(16.dp))

                            Text(
                                text = "Make AURA yours.",
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.2).sp
                                ),
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(28.dp))

                            // Display Name Input
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "DISPLAY NAME",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.5f),
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                                OutlinedTextField(
                                    value = displayName,
                                    onValueChange = { displayName = it },
                                    placeholder = {
                                        Text(
                                            text = "Your name (optional)",
                                            color = Color.White.copy(alpha = 0.3f)
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboarding_name_input"),
                                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = Color.White),
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = Color.White.copy(alpha = 0.4f),
                                        unfocusedBorderColor = Color.White.copy(alpha = 0.12f),
                                        focusedContainerColor = Color(0xFF101010),
                                        unfocusedContainerColor = Color(0xFF101010)
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(24.dp))

                            // Use Case Selection
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "MAIN USE CASE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.5f),
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                                
                                // Flow layout using standard FlowRow-like behavior or custom Row grids
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    val chunks = useCaseOptions.chunked(2)
                                    chunks.forEach { rowOptions ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            rowOptions.forEach { option ->
                                                val isSelected = selectedUseCase == option
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(44.dp)
                                                        .background(
                                                            color = if (isSelected) Color.White else Color(0xFF101010),
                                                            shape = RoundedCornerShape(10.dp)
                                                        )
                                                        .border(
                                                            width = 1.dp,
                                                            color = if (isSelected) Color.White else Color.White.copy(alpha = 0.08f),
                                                            shape = RoundedCornerShape(10.dp)
                                                        )
                                                        .pressFeedback { selectedUseCase = option }
                                                        .testTag("usecase_option_$option"),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = option,
                                                        style = MaterialTheme.typography.bodyMedium.copy(
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                                        ),
                                                        color = if (isSelected) Color.Black else Color.White.copy(alpha = 0.8f),
                                                        textAlign = TextAlign.Center
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(24.dp))

                            // Preferred Answer Style
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "PREFERRED ANSWER STYLE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.5f),
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                                
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    answerStyleOptions.forEach { styleOpt ->
                                        val isSelected = preferredAnswerStyle == styleOpt
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(44.dp)
                                                .background(
                                                    color = if (isSelected) Color.White else Color(0xFF101010),
                                                    shape = RoundedCornerShape(10.dp)
                                                )
                                                .border(
                                                    width = 1.dp,
                                                    color = if (isSelected) Color.White else Color.White.copy(alpha = 0.08f),
                                                    shape = RoundedCornerShape(10.dp)
                                                )
                                                .pressFeedback { preferredAnswerStyle = styleOpt }
                                                .testTag("style_option_$styleOpt"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = styleOpt,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                                ),
                                                color = if (isSelected) Color.Black else Color.White.copy(alpha = 0.8f)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(36.dp))

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .pressFeedback {
                                        // Save locally
                                        val sharedPrefs = context.getSharedPreferences("aura_onboarding_prefs", Context.MODE_PRIVATE)
                                        sharedPrefs.edit()
                                            .putString("displayName", displayName)
                                            .putString("selectedUseCase", selectedUseCase)
                                            .putString("preferredAnswerStyle", preferredAnswerStyle)
                                            .apply()

                                        step = OnboardingStep.ACCOUNT
                                    }
                                    .background(Color.White, RoundedCornerShape(16.dp))
                                    .testTag("btn_personalize_continue"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Continue",
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color.Black
                                )
                            }
                        }

                        OnboardingStep.ACCOUNT -> {
                            Spacer(modifier = Modifier.height(32.dp))

                            Text(
                                text = "Save your workspace.",
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.2).sp
                                ),
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(20.dp))

                            Text(
                                text = "Create an account to keep your profile, chats, and preferences synced.",
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    lineHeight = 24.sp
                                ),
                                color = Color.White.copy(alpha = 0.6f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )

                            Spacer(modifier = Modifier.height(56.dp))

                            // Submit buttons
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .pressFeedback {
                                            // Save completion first
                                            val sharedPrefs = context.getSharedPreferences("aura_onboarding_prefs", Context.MODE_PRIVATE)
                                            sharedPrefs.edit()
                                                .putBoolean("onboardingCompleted", true)
                                                .apply()
                                            
                                            onCompleteWithAccount()
                                        }
                                        .background(Color.White, RoundedCornerShape(16.dp))
                                        .testTag("btn_sign_in_account"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Sign in / Create account",
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = Color.Black
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .pressFeedback {
                                            // Save completion and go locally
                                            val sharedPrefs = context.getSharedPreferences("aura_onboarding_prefs", Context.MODE_PRIVATE)
                                            sharedPrefs.edit()
                                                .putBoolean("onboardingCompleted", true)
                                                .apply()

                                            onCompleteWithoutAccount()
                                        }
                                        .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)), RoundedCornerShape(16.dp))
                                        .testTag("btn_continue_without_account"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Continue without account",
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
