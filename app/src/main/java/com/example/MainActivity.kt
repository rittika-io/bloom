package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.BloomAiRepository
import com.example.data.BloomRepository
import com.example.data.configureAppCheck
import com.example.ui.auth.AuthScreen
import com.example.ui.navigation.BloomApp
import com.example.ui.theme.BloomTheme
import com.example.ui.viewmodel.BloomViewModel
import com.example.ui.viewmodel.UiDataState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            BloomRoot()
        }
    }
}

@Composable
private fun BloomRoot(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        BloomTheme {
            AuthScreen(onAuthSuccess = {})
        }
    } else {
        key(user.uid) {
            val vm: BloomViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                        val dbId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(dbId)
                        val repo = BloomRepository(db, auth)
                        val aiRepo = BloomAiRepository()
                        val displayName = user.displayName
                            ?.substringBefore(" ")
                            ?.takeIf { it.isNotBlank() }
                            ?: "Friend"
                        BloomViewModel(repo, aiRepo, user.uid, displayName)
                    }
                }
            )
            val profileState by vm.profileState.collectAsStateWithLifecycle()
            val profile = (profileState as? UiDataState.Success)?.data
            BloomTheme(profile = profile) {
                BloomApp(viewModel = vm)
            }
        }
    }
}
