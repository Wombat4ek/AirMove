package pl.airmove.app.data.auth

import com.google.firebase.auth.FirebaseAuth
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

    suspend fun zaloguj(email: String, haslo: String) {
        auth.signInWithEmailAndPassword(email.trim(), haslo).await()
        wyslijTokenPowiadomien()
    }

    suspend fun zarejestruj(email: String, haslo: String) {
        auth.createUserWithEmailAndPassword(email.trim(), haslo).await()
        wyslijTokenPowiadomien()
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
            return "Haslo musi miec minimum 6 znakow"
        }
        if (blad is FirebaseAuthUserCollisionException) {
            return "Konto z tym mailem juz istnieje"
        }
        if (blad is FirebaseAuthInvalidUserException || blad is FirebaseAuthInvalidCredentialsException) {
            return "Zly email albo haslo"
        }
        return "Cos poszlo nie tak, sprobuj ponownie"
    }
}