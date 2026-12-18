package pl.airmove.app.pogoda

import android.content.Context
import com.google.gson.Gson
import pl.airmove.app.data.model.AlergiaWybor
import pl.airmove.app.data.model.DaneMiejsca
import pl.airmove.app.data.model.Godzina
import pl.airmove.app.data.model.Miejsce
import pl.airmove.app.data.model.Miejscowosc
import pl.airmove.app.data.model.OcenaGodziny
import pl.airmove.app.data.model.OcenaPrognoza
import pl.airmove.app.data.model.OcenaTeraz
import pl.airmove.app.data.model.Powiadomienie
import pl.airmove.app.data.model.Powod
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

import androidx.compose.ui.graphics.Color

internal data class DemoCzynnikPogody(
    val nazwa: String,
    val szczegoly: String,
    val wartoscPaska: Float,
    val kolorPaska: Color,
    val wyrozniony: Boolean = false,
    val opis: String? = null
)

internal data class DemoPrognozaDnia(
    val dzien: String,
    val opis: String,
    val temperatura: String,
    val minimum: String,
    val ocena: Int,
    val pogoda: DemoTypPogody
)

internal enum class DemoTypPogody {
    SLONCE,
    CHMURY,
    DESZCZ
}

internal object PogodaDemoData {
    const val MIASTO = "Rzeszów, Śródmieście"
    const val GODZINA_AKTUALIZACJI = "13:00"
    const val OCENA = 86
    const val KATEGORIA = "BARDZO DOBRE"
    const val REKOMENDACJA = "Idealna pora, żeby wyjść"
    const val OPIS = "Powietrze jest czyste, a temperatura sprzyja aktywności."

    val czynniki = listOf(
        DemoCzynnikPogody(
            nazwa = "Smog PM2.5 / PM10",
            szczegoly = "12 / 21 µg/m³",
            wartoscPaska = 0.23f,
            kolorPaska = Color(0xFF53A982)
        ),
        DemoCzynnikPogody(
            nazwa = "Pyłki",
            szczegoly = "Brzoza: 42 ziarna/m³",
            wartoscPaska = 0.64f,
            kolorPaska = Color(0xFFE2AD45),
            wyrozniony = true,
            opis = "Najbardziej obniża: pyłki brzozy"
        ),
        DemoCzynnikPogody(
            nazwa = "Temperatura odczuwalna",
            szczegoly = "19°C",
            wartoscPaska = 0.18f,
            kolorPaska = Color(0xFF53A982)
        ),
        DemoCzynnikPogody(
            nazwa = "Wiatr",
            szczegoly = "14 km/h",
            wartoscPaska = 0.28f,
            kolorPaska = Color(0xFF53A982)
        ),
        DemoCzynnikPogody(
            nazwa = "Deszcz",
            szczegoly = "10%",
            wartoscPaska = 0.10f,
            kolorPaska = Color(0xFF65AFC2)
        )
    )

    val dni = listOf(
        DemoPrognozaDnia("Dzisiaj", "Słonecznie", "19°", "11°", 86, DemoTypPogody.SLONCE),
        DemoPrognozaDnia("Jutro", "Lekki deszcz", "16°", "9°", 71, DemoTypPogody.DESZCZ),
        DemoPrognozaDnia("Środa", "Pochmurno", "14°", "8°", 78, DemoTypPogody.CHMURY),
        DemoPrognozaDnia("Czwartek", "Słonecznie", "18°", "10°", 91, DemoTypPogody.SLONCE),
        DemoPrognozaDnia("Piątek", "Przelotne opady", "15°", "7°", 68, DemoTypPogody.DESZCZ)
    )

    val godzinyOceny = listOf(
        32f, 33f, 34f, 36f, 43f, 50f, 54f, 51f,
        47f, 54f, 66f, 80f, 94f, 87f, 76f, 62f,
        55f, 51f, 46f, 42f, 38f, 34f, 29f, 23f
    )
}


internal data class WybranaLokalizacja(
    val nazwa: String,
    val lat: Double,
    val lon: Double
)

internal data class PogodaDaneEkranu(
    val ocena: OcenaTeraz?,
    val dane: DaneMiejsca?,
    val prognoza: OcenaPrognoza?,
    val nieaktualne: Boolean,
    val uzytoCache: Boolean,
    val ostatniaAktualizacja: Long?,
    val komunikatBledu: String? = null
) {
    val maDane: Boolean
        get() = ocena != null || dane != null || prognoza != null
}

internal object PogodaLokalizacjaStore {
    private const val PREFS = "airmove_pogoda"
    private const val KEY_NAME = "location_name"
    private const val KEY_LAT = "location_lat"
    private const val KEY_LON = "location_lon"

    fun wczytaj(context: Context): WybranaLokalizacja {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return WybranaLokalizacja(
            nazwa = prefs.getString(KEY_NAME, null) ?: PogodaDemoData.MIASTO,
            lat = prefs.getString(KEY_LAT, null)?.toDoubleOrNull() ?: 50.04,
            lon = prefs.getString(KEY_LON, null)?.toDoubleOrNull() ?: 22.0
        )
    }

    fun zapisz(context: Context, lokalizacja: WybranaLokalizacja) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_NAME, lokalizacja.nazwa)
            .putString(KEY_LAT, lokalizacja.lat.toString())
            .putString(KEY_LON, lokalizacja.lon.toString())
            .apply()
    }
}

internal object PogodaRepository {
    private const val PREFS = "airmove_pogoda_local"
    private const val KEY_ACTIVITY = "activity"
    private const val KEY_FAVORITES = "favorites"
    private val gson = Gson()
    private val formatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME

    private val miasta = listOf(
        Miejscowosc("Rzeszów", "Podkarpackie", 50.0413, 21.9990),
        Miejscowosc("Kraków", "Małopolskie", 50.0647, 19.9450),
        Miejscowosc("Warszawa", "Mazowieckie", 52.2297, 21.0122),
        Miejscowosc("Lublin", "Lubelskie", 51.2465, 22.5684),
        Miejscowosc("Przemyśl", "Podkarpackie", 49.7839, 22.7678),
        Miejscowosc("Łańcut", "Podkarpackie", 50.0687, 22.2291),
        Miejscowosc("Krosno", "Podkarpackie", 49.6887, 21.7706),
        Miejscowosc("Tarnów", "Małopolskie", 50.0121, 20.9858)
    )

    fun wczytajCache(context: Context, lokalizacja: WybranaLokalizacja): PogodaDaneEkranu =
        utworzDaneDemo(lokalizacja)

    suspend fun odswiez(
        context: Context,
        lokalizacja: WybranaLokalizacja
    ): PogodaDaneEkranu = utworzDaneDemo(lokalizacja)

    fun wczytajAktywnosc(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_ACTIVITY, "bieganie") ?: "bieganie"

    fun zapiszAktywnosc(context: Context, aktywnosc: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_ACTIVITY, aktywnosc).apply()
    }

    fun alergieDemo(): List<AlergiaWybor> = listOf(
        AlergiaWybor(id = 1, nazwa = "Brzoza", wybrana = true)
    )

    fun szukajMiejscowosci(query: String): List<Miejscowosc> {
        val normalized = query.trim().lowercase(Locale.ROOT)
        if (normalized.isBlank()) return emptyList()
        return miasta.filter {
            it.nazwa.lowercase(Locale.ROOT).contains(normalized) ||
                it.wojewodztwo.orEmpty().lowercase(Locale.ROOT).contains(normalized)
        }
    }

    fun wczytajUlubione(context: Context): List<Miejsce> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_FAVORITES, null) ?: return emptyList()
        return runCatching {
            gson.fromJson(raw, Array<Miejsce>::class.java)?.toList().orEmpty()
        }.getOrDefault(emptyList())
    }

    fun dodajUlubione(context: Context, miasto: Miejscowosc): List<Miejsce> {
        val current = wczytajUlubione(context)
        if (current.any { it.nazwa.equals(miasto.nazwa, ignoreCase = true) }) return current
        val next = current + Miejsce(
            id = (current.maxOfOrNull { it.id } ?: 0) + 1,
            nazwa = miasto.nazwa,
            lat = miasto.lat,
            lon = miasto.lon,
            powiadomienia = true
        )
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_FAVORITES, gson.toJson(next)).apply()
        return next
    }

    fun powiadomieniaDemo(): List<Powiadomienie> = listOf(
        Powiadomienie(
            id = 1,
            typ = "dobra_pora",
            tytul = "Dobra pora na aktywność",
            tresc = "Warunki na zewnątrz sprzyjają spacerowi.",
            przeczytane = false,
            wyslano = LocalDateTime.now().minusMinutes(18).format(formatter)
        ),
        Powiadomienie(
            id = 2,
            typ = "test",
            tytul = "AirMove",
            tresc = "To przykładowe powiadomienie w wersji demonstracyjnej.",
            przeczytane = true,
            wyslano = LocalDateTime.now().minusHours(2).format(formatter)
        )
    )

    fun wiekDanychTekst(timestamp: Long?): String {
        if (timestamp == null) return "dane demonstracyjne"
        val ageHours = Duration.ofMillis(System.currentTimeMillis() - timestamp).toHours().coerceAtLeast(0)
        return when {
            ageHours < 1 -> "dane sprzed mniej niż godziny"
            ageHours == 1L -> "dane sprzed 1 godz."
            else -> "dane sprzed $ageHours godz."
        }
    }

    private fun utworzDaneDemo(lokalizacja: WybranaLokalizacja): PogodaDaneEkranu {
        val now = LocalDateTime.now().withMinute(0).withSecond(0).withNano(0)
        val hours = (0 until 24).map { index ->
            now.plusHours(index.toLong()).format(formatter)
        }
        val values = PogodaDemoData.godzinyOceny
        val scoreHours = hours.mapIndexed { index, hour ->
            OcenaGodziny(
                godzina = hour,
                ocena = values[index].toInt(),
                powody = emptyList()
            )
        }
        val best = scoreHours.maxByOrNull { it.ocena }
        val reasons = listOf(
            Powod(czynnik = "smog", obnizenie = 4),
            Powod(czynnik = "pylki", obnizenie = 12),
            Powod(czynnik = "temperatura", obnizenie = 3),
            Powod(czynnik = "wiatr", obnizenie = 5),
            Powod(czynnik = "deszcz", obnizenie = 2)
        )
        val weatherHours = hours.map { hour ->
            Godzina(
                godzina = hour,
                pm10 = 21.0,
                pm25 = 12.0,
                tempOdczuwalna = 19.0,
                wiatr = 14.0,
                szansaDeszczu = 10,
                pylkiBrzoza = 42.0,
                pylkiOlcha = 8.0,
                pylkiTrawy = 15.0,
                pylkiBylica = 4.0,
                pylkiAmbrozja = 2.0,
                pylkiOliwka = 0.0
            )
        }
        val nowText = now.format(formatter)
        val score = OcenaTeraz(
            ocena = PogodaDemoData.OCENA,
            godzina = nowText,
            aktualne = true,
            powody = reasons
        )
        val weather = DaneMiejsca(
            lat = lokalizacja.lat,
            lon = lokalizacja.lon,
            idStacji = null,
            pobrano = nowText,
            aktualne = true,
            godziny = weatherHours
        )
        val forecast = OcenaPrognoza(
            aktualne = true,
            najlepsza = best,
            godziny = scoreHours
        )
        return PogodaDaneEkranu(
            ocena = score,
            dane = weather,
            prognoza = forecast,
            nieaktualne = false,
            uzytoCache = false,
            ostatniaAktualizacja = System.currentTimeMillis()
        )
    }
}
