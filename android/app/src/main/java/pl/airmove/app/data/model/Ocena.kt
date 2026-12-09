package pl.airmove.app.data.model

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