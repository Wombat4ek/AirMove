package pl.airmove.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import com.google.firebase.messaging.FirebaseMessaging
import pl.airmove.app.nawigacja.AppNavigation
import pl.airmove.app.ui.theme.AirMoveTheme

//start aplikacji - odpala motyw i dolna nawigacje z zakladkami
class MainActivity : ComponentActivity() {

    //okienko z pytaniem o zgode na powiadomienia (android 13+)
    private val zgodaNaPowiadomienia = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        //pyta o zgode tylko raz - jak user juz zgodzil sie albo odmowil, okienko sie nie pokaze
        if (Build.VERSION.SDK_INT >= 33) {
            zgodaNaPowiadomienia.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        //tymczasowo - wypisuje token fcm w logcat, zeby wkleic go w swaggerze
        FirebaseMessaging.getInstance().token.addOnCompleteListener { zadanie ->
            if (zadanie.isSuccessful) {
                Log.d("AirMoveFCM", "token: " + zadanie.result)
            }
        }

        setContent {
            AirMoveTheme {
                AppNavigation()
            }
        }
    }
}