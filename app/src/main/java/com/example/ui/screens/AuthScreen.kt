package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.TrainerAvatarCatalog
import com.example.firebase.attemptAutoSignIn
import com.example.firebase.findActivity
import com.example.firebase.onGoogleSignInClicked
import com.example.ui.components.PokeMetaBentoCard
import com.example.ui.components.PokeMetaCanvasBackground
import com.example.ui.components.PokeMetaLogoMark
import com.example.ui.components.TrainerAvatarBadge
import com.example.ui.components.bounceClick
import com.example.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(
    onContinueAsGuest: () -> Unit
) {
    val colors = PokeMetaTheme.colors
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var isSigningIn by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val activity = context.findActivity() ?: return@LaunchedEffect
        attemptAutoSignIn(activity)
    }

    PokeMetaCanvasBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 440.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(28.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(BentoCardShape)
                            .background(colors.surfaceMuted),
                        contentAlignment = Alignment.Center
                    ) {
                        PokeMetaLogoMark(size = 38.dp)
                    }

                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = colors.textPrimary, fontWeight = FontWeight.Bold)) {
                                append("Poké")
                            }
                            withStyle(SpanStyle(color = colors.electricGreen, fontWeight = FontWeight.Bold)) {
                                append("Meta")
                            }
                        },
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 36.sp,
                            letterSpacing = (-1.0).sp
                        )
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TrainerAvatarBadge("trainer", TrainerAvatarCatalog.trainerUrl("cynthia"), "Cynthia", size = 48.dp, showGradientRing = false)
                    TrainerAvatarBadge("pokemon", TrainerAvatarCatalog.pokemonAvatarUrl(373), "Drattak", size = 56.dp, showGradientRing = false)
                    TrainerAvatarBadge("trainer", TrainerAvatarCatalog.trainerUrl("red"), "Red", size = 48.dp, showGradientRing = false)
                    TrainerAvatarBadge("pokemon", TrainerAvatarCatalog.pokemonAvatarUrl(445), "Carchacrok", size = 56.dp, showGradientRing = false)
                    TrainerAvatarBadge("trainer", TrainerAvatarCatalog.trainerUrl("nemona"), "Menzi", size = 48.dp, showGradientRing = false)
                }

                if (errorMessage != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = BentoSubCardShape,
                        color = colors.criticalSoft
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = colors.critical, modifier = Modifier.size(18.dp))
                            Text(
                                text = errorMessage!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.critical
                            )
                        }
                    }
                }

                // Authentic Uber Pitch-Black Primary CTA + #EEEEEE Secondary Guest CTA
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GoogleSignInPrimaryButton(
                        isSigningIn = isSigningIn,
                        onClick = {
                            val activity = context.findActivity()
                            if (activity == null) {
                                errorMessage = "Connexion Google indisponible."
                                return@GoogleSignInPrimaryButton
                            }
                            errorMessage = null
                            isSigningIn = true
                            coroutineScope.launch {
                                val result = onGoogleSignInClicked(activity)
                                isSigningIn = false
                                result.onFailure { err ->
                                    errorMessage = err.localizedMessage ?: "Échec de la connexion."
                                }
                            }
                        },
                        modifier = Modifier.testTag("btn_google_sign_in")
                    )

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(UberButtonShape)
                            .bounceClick(enabled = !isSigningIn, haptic = true, onClick = onContinueAsGuest)
                            .testTag("btn_continue_guest"),
                        shape = UberButtonShape,
                        color = colors.surfaceMuted
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "Continuer en invité",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = colors.textPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Clean Uber-style Google Sign-In prompt shown in Community / Profile when browsing in Guest Mode.
 * Never touches Firestore until authenticated.
 */
@Composable
fun GuestAccountPromptCard(
    title: String,
    modifier: Modifier = Modifier
) {
    val colors = PokeMetaTheme.colors
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var isSigningIn by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        PokeMetaBentoCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp),
            contentPadding = PaddingValues(24.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TrainerAvatarBadge("trainer", TrainerAvatarCatalog.trainerUrl("red"), "Red", size = 44.dp, showGradientRing = false)
                    TrainerAvatarBadge("pokemon", TrainerAvatarCatalog.pokemonAvatarUrl(373), "Drattak", size = 52.dp, showGradientRing = false)
                    TrainerAvatarBadge("trainer", TrainerAvatarCatalog.trainerUrl("cynthia"), "Cynthia", size = 44.dp, showGradientRing = false)
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )

                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.critical
                    )
                }

                GoogleSignInPrimaryButton(
                    isSigningIn = isSigningIn,
                    onClick = {
                        val activity = context.findActivity()
                        if (activity == null) {
                            errorMessage = "Connexion Google indisponible."
                            return@GoogleSignInPrimaryButton
                        }
                        errorMessage = null
                        isSigningIn = true
                        coroutineScope.launch {
                            val result = onGoogleSignInClicked(activity)
                            isSigningIn = false
                            result.onFailure { err ->
                                errorMessage = err.localizedMessage ?: "Échec de la connexion."
                            }
                        }
                    },
                    modifier = Modifier.testTag("guest_btn_google_sign_in")
                )
            }
        }
    }
}

/**
 * Authentic Uber Base solid pitch-black (#000000 light / #FFFFFF dark) primary Google CTA.
 */
@Composable
fun GoogleSignInPrimaryButton(
    isSigningIn: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PokeMetaTheme.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(UberButtonShape)
            .background(colors.buttonPrimaryBg)
            .bounceClick(enabled = !isSigningIn, haptic = true, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (isSigningIn) {
                CircularProgressIndicator(
                    modifier = Modifier.size(19.dp),
                    strokeWidth = 2.2.dp,
                    color = colors.buttonPrimaryFg
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Connexion…",
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                    color = colors.buttonPrimaryFg
                )
            } else {
                Surface(
                    shape = CircleShape,
                    color = colors.buttonPrimaryFg,
                    modifier = Modifier.size(24.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "G",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = colors.buttonPrimaryBg
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Continuer avec Google",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = colors.buttonPrimaryFg
                )
            }
        }
    }
}
