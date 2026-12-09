package pl.airmove.app.data.model

import com.google.gson.annotations.SerializedName

//konto na liscie w panelu admina
data class UzytkownikAdmin(
    val id: Int,
    val imie: String,
    val email: String,
    val rola: String,
    val utworzono: String?,
    @SerializedName("ostatnio_aktywny") val ostatnioAktywny: String?
)

//jeden wpis z logow
data class WpisLogu(
    val id: Int,
    @SerializedName("uzytkownik_id") val uzytkownikId: Int?,
    val email: String?,
    val akcja: String?,
    val szczegoly: String?,
    val czas: String?
)

//odpowiedz z /admin/logi
data class ListaLogow(
    val strona: Int,
    @SerializedName("liczba_stron") val liczbaStron: Int,
    val wszystkich: Int,
    val logi: List<WpisLogu>
)

//odpowiedz z /admin/statystyki
data class StatystykiAdmina(
    val uzytkownikow: Int,
    @SerializedName("aktywni_dzis") val aktywniDzis: Int,
    @SerializedName("aktywni_tydzien") val aktywniTydzien: Int,
    @SerializedName("nowi_tydzien") val nowiTydzien: Int,
    @SerializedName("z_powiadomieniami") val zPowiadomieniami: Int,
    @SerializedName("powiadomien_dzis") val powiadomienDzis: Int,
    @SerializedName("wyjsc_tydzien") val wyjscTydzien: Int,
    @SerializedName("miejsc_w_harmonogramie") val miejscWHarmonogramie: Int
)