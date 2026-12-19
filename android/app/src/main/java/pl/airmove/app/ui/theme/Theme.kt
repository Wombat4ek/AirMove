package pl.airmove.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import android.app.Activity
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.graphics.Color

//przypisanie kolorow do rol w material 3
//dzieki temu przyciski, paski, nawigacja itd. same biora dobre kolory
private val JasneKolory = lightColorScheme(
    primary = Zielony,
    onPrimary = Color.White,
    primaryContainer = ZielonyJasny,
    onPrimaryContainer = ZielonyTekst,
    secondary = ZielonyCiemny,
    onSecondary = Color.White,
    secondaryContainer = ZielonyJasny,      //tlo aktywnej zakladki na dole
    onSecondaryContainer = ZielonyTekst,
    tertiary = OcenaSrednia,
    tertiaryContainer = OcenaSredniaTlo,
    error = OcenaZla,
    errorContainer = OcenaZlaTlo,
    background = Tlo,
    onBackground = Tekst,
    surface = Karta,
    onSurface = Tekst,
    surfaceVariant = Pasek,
    onSurfaceVariant = TekstSzary,
    outline = Ramka,
    outlineVariant = Ramka,
    surfaceContainer = Karta,          //tlo dolnej nawigacji
    surfaceContainerHigh = Karta,      //tlo okienek i menu
    surfaceContainerLow = Tlo,
)

private val CiemneKolory = darkColorScheme(
    primary = ZielonyNoc,
    onPrimary = Color.White,
    primaryContainer = ZielonyJasnyNoc,
    onPrimaryContainer = ZielonyTekstNoc,
    secondary = ZielonyNoc,
    onSecondary = Color.White,
    secondaryContainer = ZielonyJasnyNoc,
    onSecondaryContainer = ZielonyTekstNoc,
    tertiary = OcenaSrednia,
    error = OcenaZla,
    background = TloNoc,
    onBackground = TekstNoc,
    surface = KartaNoc,
    onSurface = TekstNoc,
    surfaceVariant = PasekNoc,
    onSurfaceVariant = TekstSzaryNoc,
    outline = RamkaNoc,
    outlineVariant = RamkaNoc,
    surfaceContainer = KartaNoc,
    surfaceContainerHigh = KartaNoc,
    surfaceContainerLow = TloNoc,
)

//motyw aplikacji - jasny albo ciemny zaleznie od ustawien (Konto -> Wyglad aplikacji)
@Composable
fun AirMoveTheme(
    darkTheme: Boolean = Wyglad.czyCiemny(isSystemInDarkTheme()),
    content: @Composable () -> Unit
) {
    var kolory = JasneKolory
    if (darkTheme) {
        kolory = CiemneKolory
    }

    if (Wyglad.akcent != 0xFF269362) {
        val akcent = Color(Wyglad.akcent)
        kolory = kolory.copy(primary = akcent, secondary = akcent)
    }

    if (Wyglad.kontrast) {
        if (darkTheme) {
            kolory = kolory.copy(outline = TekstSzaryNoc, outlineVariant = TekstSzaryNoc, onSurfaceVariant = TekstNoc)
        } else {
            kolory = kolory.copy(outline = TekstSzary, outlineVariant = TekstSzary, onSurfaceVariant = Tekst)
        }
    }

    //kolor ikon paska statusu pod motyw aplikacji
    val widok = LocalView.current
    if (!widok.isInEditMode) {
        SideEffect {
            val okno = (widok.context as Activity).window
            WindowCompat.getInsetsController(okno, widok).isAppearanceLightStatusBars = !darkTheme
            WindowCompat.getInsetsController(okno, widok).isAppearanceLightNavigationBars = !darkTheme
        }
    }

    val gestosc = LocalDensity.current
    val nowaGestosc = Density(gestosc.density, gestosc.fontScale * Wyglad.skalaTekstu())

    CompositionLocalProvider(LocalDensity provides nowaGestosc) {
        MaterialTheme(
            colorScheme = kolory,
            typography = Typography,  //z pliku Type.kt
            content = content
        )
    }
}
