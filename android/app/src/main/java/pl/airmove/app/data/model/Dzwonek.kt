package pl.airmove.app.data.model

import com.google.gson.annotations.SerializedName

//jedno powiadomienie z historii
data class Powiadomienie(
    val id: Int,
    val typ: String,          //dobra_pora, zle_warunki, konto, test
    val tytul: String?,
    val tresc: String?,
    val przeczytane: Boolean,
    val wyslano: String
)

//odpowiedz z /powiadomienia
data class ListaPowiadomien(
    val wszystkich: Int,
    val nieprzeczytane: Int,                  //wiecej niz 0 = kropka na dzwonku, czyli jest powiadomienie
    @SerializedName("czy_wiecej") val czyWiecej: Boolean,  //true = przycisk "pokaz wiecej"
    val powiadomienia: List<Powiadomienie>
)