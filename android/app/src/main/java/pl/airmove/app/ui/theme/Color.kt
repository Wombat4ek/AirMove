package pl.airmove.app.ui.theme

import androidx.compose.ui.graphics.Color

//kolory wziete z projektu w figmie

//jasny motyw
val Zielony = Color(0xFF269362)            //glowny kolor aplikacji (przyciski, aktywne zakladki)
val ZielonyCiemny = Color(0xFF147550)      //koniec gradientu na karcie z ocena
val ZielonyJasny = Color(0xFFE9F7EF)       //tlo zaznaczonych chipow i plakietek
val ZielonyTekst = Color(0xFF1E8055)       //tekst na jasnozielonym tle
val Tlo = Color(0xFFF8FAF8)                //tlo ekranow
val Karta = Color(0xFFFFFFFF)              //tlo kart
val Tekst = Color(0xFF17312A)              //glowny tekst
val TekstSzary = Color(0xFF799087)         //podpisy, male napisy
val Ramka = Color(0xFFE3ECE6)              //obramowania kart
val Pasek = Color(0xFFEDF1EE)              //tlo paskow postepu

//ciemny motyw
val ZielonyNoc = Color(0xFF37A773)
val ZielonyJasnyNoc = Color(0xFF234536)
val ZielonyTekstNoc = Color(0xFF7DD7A5)
val TloNoc = Color(0xFF13231D)
val KartaNoc = Color(0xFF1C3028)
val TekstNoc = Color(0xFFEDF7F1)
val TekstSzaryNoc = Color(0xFF8FA69C)
val RamkaNoc = Color(0xFF30443B)
val PasekNoc = Color(0xFF34473F)

//kolory oceny (pinezki na mapie, kolko z ocena, plakietki)
val OcenaDobra = Color(0xFF2B9665)         //80-100
val OcenaSrednia = Color(0xFFDDA33F)       //60-79
val OcenaZla = Color(0xFFD65D50)           //0-59
val OcenaSredniaTlo = Color(0xFFFFF2D5)
val OcenaZlaTlo = Color(0xFFFDE8E5)

//zwraca kolor dla oceny - zeby kazdy ekran kolorowal tak samo
fun kolorOceny(ocena: Int): Color {
    if (ocena >= 80) {
        return OcenaDobra
    }
    if (ocena >= 60) {
        return OcenaSrednia
    }
    return OcenaZla
}