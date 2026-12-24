package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AppLanguage
import com.example.data.PreferencesRepository
import com.example.data.ShopInfo
import com.example.data.WeldingRepository
import com.example.ui.AuthScreen
import com.example.ui.MainAppScaffold
import com.example.ui.WeldingViewModel
import com.example.ui.theme.ShivamWeldingTheme
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ShivamWeldingTheme {
                ShivamWeldingApp()
            }
        }
    }
}

private fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

@Composable
private fun ShivamWeldingApp() {
    val context = LocalContext.current
    val isFirebaseConfigured = remember(context) {
        FirebaseApp.getApps(context).isNotEmpty()
    }
    if (!isFirebaseConfigured) {
        MissingFirebaseConfigScreen()
        return
    }
    val auth = remember { Firebase.auth }
    val scope = rememberCoroutineScope()
    val prefsRepository = remember(context) { PreferencesRepository(context.applicationContext) }
    val preAuthLang by prefsRepository.languageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.HI)
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = {},
            language = preAuthLang,
            onToggleLanguage = {
                scope.launch {
                    prefsRepository.setLanguage(
                        if (preAuthLang == AppLanguage.HI) AppLanguage.EN else AppLanguage.HI
                    )
                }
            },
        )
    } else {
        val uid = user.uid
        val isVerifiedOwner = user.email.equals(ShopInfo.OWNER_ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
        key(uid) {
            val viewModel: WeldingViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        WeldingViewModel(
                            repository = WeldingRepository(db),
                            prefsRepository = PreferencesRepository(app),
                            currentUserId = uid,
                            userEmail = user.email,
                            userDisplayName = user.displayName,
                            isVerifiedOwnerEmail = isVerifiedOwner,
                        )
                    }
                },
            )
            MainAppScaffold(
                viewModel = viewModel,
                onSignedOut = {},
            )
        }
    }
}

@Composable
private fun MissingFirebaseConfigScreen() {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "Shivam Welding Works",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Firebase सेटअप फाइल (google-services.json) इस APK में शामिल नहीं है। GitHub में app/google-services.json या GOOGLE_SERVICES_JSON secret जोड़कर APK फिर से बनाएं।\n\nFirebase config (google-services.json) was not included in this build. Add app/google-services.json (or GitHub Secret GOOGLE_SERVICES_JSON) and rebuild.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
