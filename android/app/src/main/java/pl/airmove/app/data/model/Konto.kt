package pl.airmove.app.data.model

import com.google.gson.annotations.SerializedName

//odpowiedz z /konto/ja
data class Konto(
    val id: Int,
    val imie: String,
    val email: String,
    val telefon: String?,
    val rola: String,           //"user" albo "admin"
    val alergie: List<String>
)

//wysylany na /powiadomienia/token
data class TokenUrzadzenia(
    @SerializedName("fcm_token") val fcmToken: String
)

//zwykla odpowiedz backendu typu {"komunikat": "..."}
data class Komunikat(
    val komunikat: String
)