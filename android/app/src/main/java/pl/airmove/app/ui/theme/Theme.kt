package pl.airmove.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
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

//motyw aplikacji - jasny albo ciemny zaleznie od ustawien telefonu
@Composable
fun AirMoveTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    var kolory = JasneKolory
    if (darkTheme) {
        kolory = CiemneKolory
    }

    MaterialTheme(
        colorScheme = kolory,
        typography = Typography,  //z pliku Type.kt
        content = content
    )
}