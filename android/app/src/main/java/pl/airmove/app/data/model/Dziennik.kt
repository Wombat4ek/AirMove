package pl.airmove.app.data.model

import com.google.gson.annotations.SerializedName

//jedno wyjscie z dziennika
data class Wyjscie(
    val id: Int,
    val aktywnosc: String,
    val start: String,
    @SerializedName("czas_min") val czasMin: Int,
    val ocena: Int?
)

data class NoweWyjscie(
    val aktywnosc: String,   //bieganie, rower albo spacer
    @SerializedName("czas_min") val czasMin: Int,
    val lat: Double,
    val lon: Double
)

//odpowiedz z /dziennik
data class ListaWyjsc(
    val wszystkich: Int,
    @SerializedName("czy_wiecej") val czyWiecej: Boolean,
    val wyjscia: List<Wyjscie>
)

//dzien z wyjsciem w kalendarzu
data class DzienKalendarza(
    val dzien: Int,
    val ocena: Int?
)

//odpowiedz z /dziennik/statystyki - pola moga byc null, wtedy pokazac "-"
data class StatystykiDziennika(
    @SerializedName("wyjscia_w_miesiacu") val wyjsciaWMiesiacu: Int,
    @SerializedName("srednia_ocena") val sredniaOcena: Int?,
    @SerializedName("ulubiona_pora") val ulubionaPora: String?
)