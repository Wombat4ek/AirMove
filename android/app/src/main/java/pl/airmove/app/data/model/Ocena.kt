package pl.airmove.app.data.model
import com.google.gson.annotations.SerializedName
//co obnizylo ocene, np. czynnik "temperatura", obnizenie 12
data class Powod(
    val czynnik: String,
    val obnizenie: Int
)

//odpowiedz z /ocena/teraz
data class OcenaTeraz(
    val ocena: Int,
    val godzina: String,
    val aktualne: Boolean,
    val powody: List<Powod>
)

//jedna godzina z prognozy ocen
data class OcenaGodziny(
    val godzina: String,
    val ocena: Int,
    val powody: List<Powod>
) {
    //"2026-12-09T12:00:00" -> "12:00"
    fun godzinaKrotko(): String {
        return godzina.substring(11, 16)
    }
}

//odpowiedz z /ocena/prognoza
data class OcenaPrognoza(
    val aktualne: Boolean,
    val najlepsza: OcenaGodziny?,   //null jak w 24h nie ma godziny 6-22
    val godziny: List<OcenaGodziny>
)

// jedna godzina w szczegolach dnia, np. "13:00" i ocena 91
data class GodzinaDnia(
    val godzina: String,
    val ocena: Int
)

// jeden dzien w prognozie na kilka dni
data class DzienPrognozy(
    val data: String,
    val dzien: String,
    val opis: String,
    val ikona: String,
    @SerializedName("temp_max") val tempMax: Int,
    @SerializedName("temp_min") val tempMin: Int,
    val ocena: Int,
    @SerializedName("najlepsza_godzina") val najlepszaGodzina: String?, //null jak caly dzien jest slaby
    @SerializedName("szansa_deszczu") val szansaDeszczu: Int,
    @SerializedName("wiatr_max") val wiatrMax: Int,
    val pm25: Int?,
    @SerializedName("najgorszy_pylek") val najgorszyPylek: String?, //null jak user nie ma alergii
    val powody: List<Powod>,
    val godziny: List<GodzinaDnia>
)

// lista dni z endpointu /ocena/dni
data class PrognozaDni(
    val dni: List<DzienPrognozy>
)