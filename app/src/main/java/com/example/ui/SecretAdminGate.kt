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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.data.BOOTSTRAPPED_ADMIN_EMAIL
import com.example.firebase.ensureFirebaseSafe
import com.example.firebase.safeFirebaseAuth
import com.example.firebase.signOutAndAwait
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Super Admin Email + Password Gate (Firebase Authentication).
 * - Uses Firebase Auth `signInWithEmailAndPassword` — NO hardcoded passwords or local bypasses.
 * - Shows clear Bengali status & error messages for invalid credentials, disabled provider,
 *   network errors, or unverified admin email.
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

    var emailInput by remember { mutableStateOf(BOOTSTRAPPED_ADMIN_EMAIL) }
    var passwordInput by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }
    var isSigningIn by remember { mutableStateOf(false) }
    var needsEmailVerification by remember { mutableStateOf(false) }

    val firebaseAvailable = remember(context) {
        ensureFirebaseSafe(context) && safeFirebaseAuth() != null
    }

    LaunchedEffect(isVerifiedAdmin) {
        if (isVerifiedAdmin) {
            onAdminUnlocked()
        }
    }

    LaunchedEffect(isSignedIn, currentSignedInEmail) {
        val currentUser = safeFirebaseAuth()?.currentUser
        needsEmailVerification = currentUser != null &&
            currentUser.email?.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) == true &&
            !currentUser.isEmailVerified
    }

    fun performEmailPasswordLogin() {
        val cleanEmail = emailInput.trim()
        val cleanPassword = passwordInput
        if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
            errorMessage = "সঠিক ইমেইল ঠিকানা লিখুন।"
            infoMessage = null
            return
        }
        if (cleanPassword.length < 6) {
            errorMessage = "কমপক্ষে ৬ অক্ষরের পাসওয়ার্ড লিখুন।"
            infoMessage = null
            return
        }
        val auth = safeFirebaseAuth()
        if (auth == null) {
            errorMessage = "Firebase Auth চালু নেই। ইন্টারনেট ও সেটআপ চেক করুন।"
            infoMessage = null
            return
        }
        isSigningIn = true
        errorMessage = null
        infoMessage = null
        needsEmailVerification = false
        onBeginAdminGoogleSignIn()

        scope.launch {
            try {
                if (auth.currentUser != null &&
                    !auth.currentUser?.email.equals(cleanEmail, ignoreCase = true)
                ) {
                    signOutAndAwait(credentialManager)
                }
                val result = auth.signInWithEmailAndPassword(cleanEmail, cleanPassword).await()
                val user = result.user
                if (user == null) {
                    errorMessage = "লগইন সফল হয়নি, আবার চেষ্টা করুন।"
                    return@launch
                }
                user.reload().await()
                val refreshed = auth.currentUser ?: user
                val isAdminEmail = refreshed.email?.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) == true
                if (isAdminEmail && refreshed.isEmailVerified) {
                    passwordInput = ""
                    onAdminUnlocked()
                } else if (isAdminEmail && !refreshed.isEmailVerified) {
                    needsEmailVerification = true
                    errorMessage = "এই অ্যাডমিন ইমেইলটি এখনো ভেরিফাই করা হয়নি। নিচের বাটনে ট্যাপ করে ভেরিফিকেশন ইমেইল পাঠান ও ইমেইলে ক্লিক করার পর আবার চেক করুন।"
                } else {
                    // Check if user exists in /admins/{uid} before rejecting
                    val db = com.example.firebase.safeFirebaseFirestore(
                        context.getString(com.example.R.string.firestore_database_id)
                    )
                    val repo = com.example.data.ZaraFirestoreRepository(db, auth)
                    val adminDocExists = repo.checkIsAdmin(refreshed)
                    if (adminDocExists) {
                        passwordInput = ""
                        onAdminUnlocked()
                    } else {
                        errorMessage = "${refreshed.email.orEmpty()} অনুমোদিত অ্যাডমিন অ্যাকাউন্ট নয়।"
                    }
                }
            } catch (e: FirebaseAuthInvalidCredentialsException) {
                errorMessage = "ইমেইল বা পাসওয়ার্ড ভুল হয়েছে। আবার মিলিয়ে দেখুন।"
            } catch (e: FirebaseAuthInvalidUserException) {
                errorMessage = "এই ইমেইল দিয়ে কোনো Firebase অ্যাকাউন্ট পাওয়া যায়নি।"
            } catch (e: FirebaseNetworkException) {
                errorMessage = "ইন্টারনেট সংযোগ পাওয়া যায়নি। নেটওয়ার্ক চেক করে আবার চেষ্টা করুন।"
            } catch (e: FirebaseAuthException) {
                errorMessage = when (e.errorCode) {
                    "ERROR_OPERATION_NOT_ALLOWED" ->
                        "Firebase Console-এ Email/Password লগইন এখনো চালু করা হয়নি। Authentication → Sign-in method থেকে Email/Password চালু করুন।"
                    "ERROR_TOO_MANY_REQUESTS" ->
                        "অনেকবার ভুল চেষ্টা হয়েছে। কিছুক্ষণ অপেক্ষা করে আবার চেষ্টা করুন।"
                    else ->
                        "লগইন ব্যর্থ হয়েছে (${e.errorCode}): ${e.localizedMessage ?: "আবার চেষ্টা করুন।"}"
                }
            } catch (e: Exception) {
                errorMessage = "লগইন সমস্যা: ${e.localizedMessage ?: "আবার চেষ্টা করুন।"}"
            } finally {
                isSigningIn = false
            }
        }
    }

    HighGraphicsBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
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
                    text = "Admin Login Vault",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    color = TextPrimary
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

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
                        text = "Super Admin Login",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 21.sp,
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "আপনার Firebase অ্যাডমিন ইমেইল ও পাসওয়ার্ড দিয়ে লগইন করুন। পাসওয়ার্ড অ্যাপের কোডে সংরক্ষণ করা হয় না।",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 13.sp,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                        lineHeight = 19.sp
                    )

                    if (firebaseAvailable) {
                        OutlinedTextField(
                            value = emailInput,
                            onValueChange = { emailInput = it },
                            label = { Text("অ্যাডমিন ইমেইল") },
                            leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = NeonCyan) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Next
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = ElectricViolet.copy(alpha = 0.55f),
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedLabelColor = NeonCyan,
                                unfocusedLabelColor = TextSecondary,
                                cursorColor = NeonCyan
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("secret_admin_email_input")
                        )

                        OutlinedTextField(
                            value = passwordInput,
                            onValueChange = { passwordInput = it },
                            label = { Text("পাসওয়ার্ড") },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = NeonCyan) },
                            trailingIcon = {
                                IconButton(
                                    onClick = { passwordVisible = !passwordVisible },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                        tint = TextSecondary
                                    )
                                }
                            },
                            singleLine = true,
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = { performEmailPasswordLogin() }),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = ElectricViolet.copy(alpha = 0.55f),
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedLabelColor = NeonCyan,
                                unfocusedLabelColor = TextSecondary,
                                cursorColor = NeonCyan
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("secret_admin_password_input")
                        )
                    } else {
                        Text(
                            text = "Firebase চালু করা যাচ্ছে না। ইন্টারনেট ও Google Play Services চেক করে অ্যাপটি আবার চালু করুন।",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 12.5.sp,
                            color = CrimsonAlert,
                            textAlign = TextAlign.Center
                        )
                    }

                    if (!infoMessage.isNullOrBlank()) {
                        Text(
                            text = infoMessage.orEmpty(),
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 12.5.sp,
                            color = EmeraldPulse,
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
                            onClick = { performEmailPasswordLogin() },
                            enabled = !isSigningIn,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("secret_admin_login_button"),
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
                                            text = "ইমেইল ও পাসওয়ার্ডে লগইন",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }

                        if (needsEmailVerification) {
                            OutlinedButton(
                                onClick = {
                                    val user = safeFirebaseAuth()?.currentUser ?: return@OutlinedButton
                                    isSigningIn = true
                                    scope.launch {
                                        try {
                                            user.sendEmailVerification().await()
                                            errorMessage = null
                                            infoMessage = "ভেরিফিকেশন ইমেইল পাঠানো হয়েছে। ইনবক্সে লিংকটি ক্লিক করে নিচের চেক বাটনে চাপুন।"
                                        } catch (e: Exception) {
                                            errorMessage = "ভেরিফিকেশন ইমেইল পাঠানো যায়নি: ${e.localizedMessage ?: "পরে চেষ্টা করুন।"}"
                                        } finally {
                                            isSigningIn = false
                                        }
                                    }
                                },
                                enabled = !isSigningIn,
                                border = BorderStroke(1.dp, NeonCyan),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("secret_admin_send_verify_button")
                            ) {
                                Text(
                                    text = "ভেরিফিকেশন ইমেইল পাঠান",
                                    color = NeonCyan,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    val user = safeFirebaseAuth()?.currentUser ?: return@OutlinedButton
                                    isSigningIn = true
                                    scope.launch {
                                        try {
                                            user.reload().await()
                                            if (user.isEmailVerified) {
                                                errorMessage = null
                                                infoMessage = "ইমেইল ভেরিফাই হয়েছে! অ্যাডমিন প্যানেল খুলছে..."
                                                onAdminUnlocked()
                                            } else {
                                                errorMessage = "এখনো ইমেইল ভেরিফাই হয়নি। ইমেইল লিংক ক্লিক করার পর আবার চেষ্টা করুন।"
                                            }
                                        } catch (e: Exception) {
                                            errorMessage = "চেক করা যায়নি: ${e.localizedMessage ?: "আবার চেষ্টা করুন।"}"
                                        } finally {
                                            isSigningIn = false
                                        }
                                    }
                                },
                                enabled = !isSigningIn,
                                border = BorderStroke(1.dp, EmeraldPulse),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("secret_admin_refresh_verify_button")
                            ) {
                                Text(
                                    text = "রিফ্রেশ ও যাচাই করুন",
                                    color = EmeraldPulse,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                            }
                        }

                        if (isSignedIn && !isVerifiedAdmin) {
                            OutlinedButton(
                                onClick = {
                                    errorMessage = null
                                    infoMessage = null
                                    needsEmailVerification = false
                                    onSignOutAndRetry()
                                },
                                border = BorderStroke(1.dp, ElectricViolet),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("secret_admin_signout_retry_button")
                            ) {
                                Text(
                                    text = "সাইন আউট করুন",
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
