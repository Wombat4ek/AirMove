package pl.airmove.app.data.model

//ulubione miejsce usera
data class Miejsce(
    val id: Int,
    val nazwa: String,
    val lat: Double,
    val lon: Double,
    val powiadomienia: Boolean
)

data class NoweMiejsce(
    val nazwa: String,
    val lat: Double,
    val lon: Double,
    val powiadomienia: Boolean = true
)

data class EdycjaMiejsca(
    val nazwa: String? = null,
    val powiadomienia: Boolean? = null
)

//wynik wyszukiwarki miejscowosci z /dane/szukaj
data class Miejscowosc(
    val nazwa: String,
    val wojewodztwo: String?,
    val lat: Double,
    val lon: Double
)

//stacja GIOS do pinezek na mapie
data class Stacja(
    val id: Int,
    val nazwa: String,
    val lat: Double,
    val lon: Double
)