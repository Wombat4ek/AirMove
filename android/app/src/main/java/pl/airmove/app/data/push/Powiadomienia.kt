package pl.airmove.app.data.push

import android.app.NotificationChannel
import android.app.NotificationManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import pl.airmove.app.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import pl.airmove.app.data.auth.Logowanie

//odbiera powiadomienia push wyslane z backendu przez firebase
class PowiadomieniaService : FirebaseMessagingService() {

    //firebase dal nowy token - jak ktos jest zalogowany, od razu idzie na backend
    override fun onNewToken(token: String) {
        if (Logowanie.czyZalogowany()) {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    Logowanie.wyslijTokenPowiadomien()
                } catch (e: Exception) {
                    Log.d("AirMoveFCM", "nie udalo sie wyslac tokenu: " + e.message)
                }
            }
        }
    }

    //przyszlo powiadomienie przy otwartej aplikacji - android sam go wtedy nie pokaze, wiec pokazuje go recznie
    override fun onMessageReceived(wiadomosc: RemoteMessage) {
        var tytul = "AirMove"
        var tresc = ""
        if (wiadomosc.notification != null) {
            tytul = wiadomosc.notification!!.title ?: "AirMove"  //?: = jak puste, to wez "AirMove"
            tresc = wiadomosc.notification!!.body ?: ""
        }
        pokaz(tytul, tresc)
    }

    private fun pokaz(tytul: String, tresc: String) {
        val menedzer = getSystemService(NOTIFICATION_SERVICE) as NotificationManager

        //kanal powiadomien
        val kanal = NotificationChannel("airmove", "Warunki na zewnatrz", NotificationManager.IMPORTANCE_HIGH)  //HIGH = wyskakuje baner
        menedzer.createNotificationChannel(kanal)

        val powiadomienie = NotificationCompat.Builder(this, "airmove")
            .setSmallIcon(R.drawable.ic_powiadomienie)
            .setContentTitle(tytul)
            .setContentText(tresc)
            .setAutoCancel(true)  //znika po kliknieciu
            .build()

        menedzer.notify(System.currentTimeMillis().toInt(), powiadomienie)
    }
}