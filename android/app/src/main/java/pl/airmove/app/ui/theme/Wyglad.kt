package pl.airmove.app.ui.theme

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

//ustawienia zapisane na telefonie; jednostki: temperatura "C"/"F", wiatr "kmh"/"ms"
object Wyglad {

    private const val PLIK = "airmove_wyglad"

    var motyw by mutableStateOf("system")  //"jasny", "ciemny" albo "system"
    var akcent by mutableStateOf(0xFF269362)
    var rozmiarTekstu by mutableStateOf(50f)  //0-100, 50 = normalny
    var temperatura by mutableStateOf("C")
    var wiatr by mutableStateOf("kmh")
    var kontrast by mutableStateOf(false)
    var animacje by mutableStateOf(true)

    val kolory = listOf(0xFF269362, 0xFF3987D2, 0xFF8067CF, 0xFFE18A3C, 0xFFD85F91)

    fun wczytaj(context: Context) {
        val p = context.getSharedPreferences(PLIK, Context.MODE_PRIVATE)
        motyw = p.getString("motyw", "system") ?: "system"
        akcent = p.getLong("akcent", 0xFF269362)
        rozmiarTekstu = p.getFloat("rozmiar", 50f)
        temperatura = p.getString("temperatura", "C") ?: "C"
        wiatr = p.getString("wiatr", "kmh") ?: "kmh"
        kontrast = p.getBoolean("kontrast", false)
        animacje = p.getBoolean("animacje", true)
    }

    fun zapisz(context: Context) {
        context.getSharedPreferences(PLIK, Context.MODE_PRIVATE).edit()
            .putString("motyw", motyw)
            .putLong("akcent", akcent)
            .putFloat("rozmiar", rozmiarTekstu)
            .putString("temperatura", temperatura)
            .putString("wiatr", wiatr)
            .putBoolean("kontrast", kontrast)
            .putBoolean("animacje", animacje)
            .apply()
    }

    fun czyCiemny(systemCiemny: Boolean): Boolean {
        if (motyw == "ciemny") {
            return true
        }
        if (motyw == "jasny") {
            return false
        }
        return systemCiemny
    }

    fun skalaTekstu(): Float {
        return 0.85f + rozmiarTekstu / 100f * 0.3f
    }
}
