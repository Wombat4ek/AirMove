package pl.airmove.app.data.model

import com.google.gson.annotations.SerializedName

//odpowiedz z /dane/miejsce - dane pogodowe dla jednego miejsca
//@SerializedName = nazwa klucza w jsonie, a obok nazwa w kotlinie - bo json nie przetwarza podkreslen
data class DaneMiejsca(
    val lat: Double,
    val lon: Double,
    @SerializedName("id_stacji") val idStacji: Int?,   //? = moze byc puste (np. brak stacji w 30 km)
    val pobrano: String?,                               //data jako tekst, np. "2026-12-09T12:00:00"
    val aktualne: Boolean,                              //false = api nie dziala i to stare dane
    val godziny: List<Godzina>                          //24 godziny prognozy
)

//jedna godzina progrozy - pola moga byc puste bo api nie zawsze cos zwroci
data class Godzina(
    val godzina: String,
    val pm10: Double?,
    val pm25: Double?,
    @SerializedName("temp_odczuwalna") val tempOdczuwalna: Double?,
    val wiatr: Double?,
    @SerializedName("szansa_deszczu") val szansaDeszczu: Int?,
    @SerializedName("pylki_brzoza") val pylkiBrzoza: Double?,
    @SerializedName("pylki_olcha") val pylkiOlcha: Double?,
    @SerializedName("pylki_trawy") val pylkiTrawy: Double?,
    @SerializedName("pylki_bylica") val pylkiBylica: Double?,
    @SerializedName("pylki_ambrozja") val pylkiAmbrozja: Double?,
    @SerializedName("pylki_oliwka") val pylkiOliwka: Double?
) {
    //"2026-12-09T12:00:00" -> "12:00"
    fun godzinaKrotko(): String {
        return godzina.substring(11, 16)
    }
}