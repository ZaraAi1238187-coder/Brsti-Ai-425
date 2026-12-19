package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.data.BOOTSTRAPPED_ADMIN_EMAIL
import com.example.firebase.onGoogleSignInClicked
import com.example.firebase.signOutAndAwait
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

/**
 * Gmail-ONLY Super Admin Gate.
 * Strictly allows access ONLY after Google Sign-In with the verified bootstrapped admin account.
 * Password & local-mode bypasses are completely removed.
 */
@Composable
fun SecretAdminGateScreen(
    isSignedIn: Boolean,
    isVerifiedAdmin: Boolean,
    currentSignedInEmail: String,
    onBeginAdminGoogleSignIn: () -> Unit = {},
    onAdminUnlocked: () -> Unit,
    onSignOutAndRetry: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSigningIn by remember { mutableStateOf(false) }
    val firebaseAvailable = remember(context) {
        com.example.firebase.ensureFirebaseSafe(context) &&
            com.example.firebase.safeFirebaseAuth() != null
    }

    // Automatically open Admin Panel once verified Admin Google account is confirmed
    LaunchedEffect(isVerifiedAdmin) {
        if (isVerifiedAdmin) {
            onAdminUnlocked()
        }
    }

    HighGraphicsBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("secret_admin_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = TextPrimary
                    )
                }
                Text(
                    text = "Admin Google Vault",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    color = TextPrimary
                )
            }

            Spacer(modifier = Modifier.weight(0.5f))

            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColors = listOf(NeonCyan, ElectricViolet)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(NeonCyan, ElectricViolet))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AdminPanelSettings,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    Text(
                        text = "Super Admin Gmail Login",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 21.sp,
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "পাসওয়ার্ড ছাড়াই শুধুমাত্র অনুমোদিত অ্যাডমিন Gmail ($BOOTSTRAPPED_ADMIN_EMAIL) দিয়ে সাইন ইন করলে অ্যাডমিন প্যানেল ও লাইভ ইউজার তালিকা খুলবে।",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 13.sp,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                        lineHeight = 19.sp
                    )

                    if (isSignedIn && !isVerifiedAdmin) {
                        Text(
                            text = "${currentSignedInEmail.ifBlank { "এই অ্যাকাউন্ট" }} অ্যাডমিন অ্যাকাউন্ট নয়। অনুগ্রহ করে $BOOTSTRAPPED_ADMIN_EMAIL দিয়ে সাইন ইন করুন।",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 12.5.sp,
                            color = CrimsonAlert,
                            textAlign = TextAlign.Center
                        )
                    }

                    if (!firebaseAvailable) {
                        Text(
                            text = "Firebase চালু করা যাচ্ছে না। ইন্টারনেট ও Google Play Services চেক করে অ্যাপটি আবার চালু করুন।",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 12.5.sp,
                            color = CrimsonAlert,
                            textAlign = TextAlign.Center
                        )
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Text(
                            text = errorMessage.orEmpty(),
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 12.5.sp,
                            color = CrimsonAlert,
                            textAlign = TextAlign.Center
                        )
                    }

                    if (firebaseAvailable) {
                        Button(
                            onClick = {
                                isSigningIn = true
                                errorMessage = null
                                onBeginAdminGoogleSignIn()
                                scope.launch {
                                    if (isSignedIn && !isVerifiedAdmin) {
                                        signOutAndAwait(credentialManager)
                                    }
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onAuthSuccess = {
                                            isSigningIn = false
                                        },
                                        onAuthError = { msg ->
                                            isSigningIn = false
                                            errorMessage = msg
                                        },
                                        scope = scope,
                                        onAuthCancelled = {
                                            isSigningIn = false
                                        }
                                    )
                                }
                            },
                            enabled = !isSigningIn,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("secret_admin_google_signin_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Transparent,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.horizontalGradient(listOf(NeonCyan, ElectricViolet)),
                                        shape = RoundedCornerShape(16.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSigningIn) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(22.dp)
                                    )
                                } else {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, tint = Color.White)
                                        Text(
                                            text = if (isSignedIn && !isVerifiedAdmin) {
                                                "অ্যাডমিন Gmail পরিবর্তন করুন"
                                            } else {
                                                "Admin Google Sign-In"
                                            },
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }

                        if (isSignedIn && !isVerifiedAdmin) {
                            OutlinedButton(
                                onClick = {
                                    errorMessage = null
                                    onSignOutAndRetry()
                                },
                                border = BorderStroke(1.dp, NeonCyan),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("secret_admin_signout_retry_button")
                            ) {
                                Text(
                                    text = "সাইন আউট করে অন্য Gmail বাছাই করুন",
                                    color = NeonCyan,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))
        }
    }
}
