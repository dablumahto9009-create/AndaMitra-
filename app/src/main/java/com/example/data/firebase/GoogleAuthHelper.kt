package com.example.data.firebase

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val TAG = "Auth"
private const val WEB_CLIENT_ID = "481372779953-1rk3e7hvmiikp95a12glrjp55fucohbf.apps.googleusercontent.com"

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: (FirebaseUser?) -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    val existingUser = Firebase.auth.currentUser
    if (existingUser != null) {
        onAuthSuccess(existingUser)
    } else {
        onUnauthenticated()
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: (FirebaseUser?) -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val activity = context.findActivity()
    if (activity == null) {
        onAuthError("Activity not found for sign-in")
        return
    }

    val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
        .requestIdToken(WEB_CLIENT_ID)
        .requestEmail()
        .build()

    val googleSignInClient = GoogleSignIn.getClient(activity, gso)

    // पुराना अटका हुआ सेशन साफ करके नया अकाउंट पिकर खोलें
    googleSignInClient.signOut().addOnCompleteListener {
        val signInIntent = googleSignInClient.signInIntent
        launchSignInFragment(
            activity = activity,
            signInIntent = signInIntent,
            onResult = { resultCode, data ->
                if (resultCode != Activity.RESULT_OK && data == null) {
                    onAuthCancelled()
                    return@launchSignInFragment
                }
                scope.launch {
                    try {
                        val task = GoogleSignIn.getSignedInAccountFromIntent(data)
                        val account = task.getResult(ApiException::class.java)
                        val idToken = account?.idToken
                        if (idToken.isNullOrBlank()) {
                            onAuthError("Google ID token missing (check SHA-1 & Web Client ID)")
                            return@launch
                        }
                        val firebaseCredential = GoogleAuthProvider.getCredential(idToken, null)
                        val authResult = Firebase.auth.signInWithCredential(firebaseCredential).await()
                        val user = authResult.user ?: Firebase.auth.currentUser
                        if (user != null) {
                            onAuthSuccess(user)
                        } else {
                            onAuthError("Firebase sign-in returned null user")
                        }
                    } catch (e: ApiException) {
                        if (e.statusCode == 12501) { // User cancelled
                            onAuthCancelled()
                        } else {
                            Log.e(TAG, "GoogleSignIn ApiException: ${e.statusCode}", e)
                            onAuthError("Google Sign-In failed (Code ${e.statusCode}): ${e.localizedMessage}")
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Firebase sign-in failed", e)
                        onAuthError("Auth failed: ${e.localizedMessage ?: e.javaClass.simpleName}")
                    }
                }
            }
        )
    }
}

@Suppress("DEPRECATION")
private fun launchSignInFragment(
    activity: Activity,
    signInIntent: Intent,
    onResult: (Int, Intent?) -> Unit
) {
    val fm = activity.fragmentManager
    val existing = fm.findFragmentByTag("google_signin_helper")
    if (existing != null) {
        fm.beginTransaction().remove(existing).commitAllowingStateLoss()
    }
    val fragment = GoogleSignInCallbackFragment().apply {
        this.pendingIntent = signInIntent
        this.callback = onResult
    }
    fm.beginTransaction()
        .add(fragment, "google_signin_helper")
        .commitAllowingStateLoss()
}

@Suppress("DEPRECATION")
class GoogleSignInCallbackFragment : android.app.Fragment() {
    var pendingIntent: Intent? = null
    var callback: ((Int, Intent?) -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val intent = pendingIntent
        if (intent != null) {
            startActivityForResult(intent, 9001)
        } else {
            fragmentManager?.beginTransaction()?.remove(this)?.commitAllowingStateLoss()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 9001) {
            callback?.invoke(resultCode, data)
            callback = null
            fragmentManager?.beginTransaction()?.remove(this)?.commitAllowingStateLoss()
        }
    }
}

fun signOutGoogle(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG, "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}
