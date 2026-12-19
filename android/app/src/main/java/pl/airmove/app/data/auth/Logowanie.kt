package pl.airmove.app.data.auth

import android.util.Log
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.tasks.await
import pl.airmove.app.data.api.ApiClient
import pl.airmove.app.data.model.TokenUrzadzenia

//logowanie przez firebase - ekrany wywoluja tylko te funkcje
object Logowanie {

    private val auth = FirebaseAuth.getInstance()

    //czy ktos jest zalogowany na tym telefonie
    fun czyZalogowany(): Boolean {
        return auth.currentUser != null
    }

    fun email(): String? {
        return auth.currentUser?.email
    }

    suspend fun zaloguj(email: String, haslo: String) {
        auth.signInWithEmailAndPassword(email.trim(), haslo).await()
        wyslijTokenBezBledu()
    }

    //backend bierze imie z tokenu przy pierwszym logowaniu
    suspend fun zarejestruj(email: String, haslo: String, imie: String? = null) {
        val wynik = auth.createUserWithEmailAndPassword(email.trim(), haslo).await()
        val user = wynik.user
        if (user != null && !imie.isNullOrBlank()) {
            val profil = UserProfileChangeRequest.Builder().setDisplayName(imie.trim()).build()
            user.updateProfile(profil).await()
            user.getIdToken(true).await()
        }
        wyslijTokenBezBledu()
    }

    suspend fun resetujHaslo(email: String) {
        auth.sendPasswordResetEmail(email.trim()).await()
    }

    //firebase wymaga ponownego logowania przed zmiana hasla
    suspend fun zmienHaslo(obecne: String, nowe: String) {
        val user = auth.currentUser ?: throw IllegalStateException("Nikt nie jest zalogowany")
        val dane = EmailAuthProvider.getCredential(user.email ?: "", obecne)
        user.reauthenticate(dane).await()
        user.updatePassword(nowe).await()
    }

    //blad backendu nie blokuje logowania
    private suspend fun wyslijTokenBezBledu() {
        try {
            wyslijTokenPowiadomien()
        } catch (e: Exception) {
            Log.d("AirMoveFCM", "nie udalo sie wyslac tokenu: " + e.message)
        }
    }

    fun wyloguj() {
        auth.signOut()
    }

    //token logowania do backendu - firebase sam go odswieza, jak wygasnie
    suspend fun token(): String? {
        val user = auth.currentUser
        if (user == null) {
            return null
        }
        return user.getIdToken(false).await().token
    }

    //wysyla token powiadomien telefonu na backend
    suspend fun wyslijTokenPowiadomien() {
        val fcm = FirebaseMessaging.getInstance().token.await()
        ApiClient.api.zapiszToken(TokenUrzadzenia(fcm))
    }

    //zamienia blad z firebase na polski komunikat dla usera
    fun komunikatBledu(blad: Exception): String {
        if (blad is FirebaseAuthWeakPasswordException) {
            return "Hasło musi mieć minimum 6 znaków"
        }
        if (blad is FirebaseAuthUserCollisionException) {
            return "Konto z tym mailem już istnieje"
        }
        if (blad is FirebaseAuthInvalidUserException || blad is FirebaseAuthInvalidCredentialsException) {
            return "Zły email albo hasło"
        }
        if (blad is FirebaseNetworkException) {
            return "Brak połączenia z internetem"
        }
        if (blad is FirebaseTooManyRequestsException) {
            return "Za dużo prób, spróbuj za chwilę"
        }
        return "Coś poszło nie tak, spróbuj ponownie"
    }
}