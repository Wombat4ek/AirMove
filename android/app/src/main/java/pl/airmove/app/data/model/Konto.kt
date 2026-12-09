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

//edycja konta - wysyla tylko to, co sie zmienia (reszta null = bez zmian)
data class EdycjaKonta(
    val imie: String? = null,
    val telefon: String? = null
)

//odpowiedz z /konto/ustawienia
data class Ustawienia(
    val aktywnosc: String,
    @SerializedName("wrazliwosc_zimno") val wrazliwoscZimno: Int,
    @SerializedName("wrazliwosc_upal") val wrazliwoscUpal: Int,
    val smog: Double,
    val pylki: Double,
    val temperatura: Double,
    val wiatr: Double,
    val deszcz: Double,
    @SerializedName("dobra_pora") val dobraPora: Boolean,
    @SerializedName("zle_warunki") val zleWarunki: Boolean,
    @SerializedName("prog_oceny") val progOceny: Int,
    @SerializedName("cisza_od") val ciszaOd: String?,   //np. "22:00:00"
    @SerializedName("cisza_do") val ciszaDo: String?
)

//edycja ustawien - wysyla tylko zmienione pola, np. EdycjaUstawien(aktywnosc = "rower")
data class EdycjaUstawien(
    val aktywnosc: String? = null,
    @SerializedName("wrazliwosc_zimno") val wrazliwoscZimno: Int? = null,
    @SerializedName("wrazliwosc_upal") val wrazliwoscUpal: Int? = null,
    val smog: Double? = null,
    val pylki: Double? = null,
    val temperatura: Double? = null,
    val wiatr: Double? = null,
    val deszcz: Double? = null,
    @SerializedName("dobra_pora") val dobraPora: Boolean? = null,
    @SerializedName("zle_warunki") val zleWarunki: Boolean? = null,
    @SerializedName("prog_oceny") val progOceny: Int? = null,
    @SerializedName("cisza_od") val ciszaOd: String? = null,
    @SerializedName("cisza_do") val ciszaDo: String? = null
)

//jedna alergia z /konto/alergie - wybrana = user ja zaznaczyl
data class AlergiaWybor(
    val id: Int,
    val nazwa: String,
    val wybrana: Boolean
)

//wysylana lista id zaznaczonych alergii
data class EdycjaAlergii(
    val alergie: List<Int>
)

//wysylany na /powiadomienia/token
data class TokenUrzadzenia(
    @SerializedName("fcm_token") val fcmToken: String
)

//zwykla odpowiedz backendu typu {"komunikat": "..."}
data class Komunikat(
    val komunikat: String
)