package pl.airmove.app.pogoda

import android.content.Context
import com.google.gson.Gson
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.CancellationException
import com.google.firebase.auth.FirebaseAuth
import pl.airmove.app.data.api.ApiClient
import pl.airmove.app.data.model.DaneMiejsca
import pl.airmove.app.data.model.OcenaPrognoza
import pl.airmove.app.data.model.OcenaTeraz
import pl.airmove.app.data.model.PrognozaDni
import java.time.Duration
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.Instant
import java.time.ZoneId

internal data class WybranaLokalizacja(
    val nazwa: String,
    val lat: Double,
    val lon: Double
)

internal data class PogodaDaneEkranu(
    val ocena: OcenaTeraz?,
    val dane: DaneMiejsca?,
    val prognoza: OcenaPrognoza?,
    val prognozaDni: PrognozaDni?,
    val nieaktualne: Boolean,
    val uzytoCache: Boolean,
    val ostatniaAktualizacja: Long?,
    val komunikatBledu: String? = null
) {
    val maDane: Boolean
        get() = ocena != null || dane != null || prognoza != null || prognozaDni != null
}

/**
 * Lokalizacja wybrana na ekranie Pogoda jest przechowywana lokalnie.
 * Po ukończeniu integracji z ekranem Mapa można podłączyć ten sam store
 * również do MapaScreen, bez dodawania kolejnego endpointu.
 */
internal object PogodaLokalizacjaStore {
    private const val PREFS = "airmove_pogoda"
    private const val KEY_NAME = "location_name"
    private const val KEY_LAT = "location_lat"
    private const val KEY_LON = "location_lon"

    fun wczytaj(context: Context): WybranaLokalizacja {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return WybranaLokalizacja(
            nazwa = prefs.getString(KEY_NAME, null) ?: "Rzeszów, Śródmieście",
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

/**
 * Cache ostatniej poprawnej odpowiedzi API. Pozwala pokazać ostatnio pobraną
 * pogodę, jeśli samo połączenie z backendem jest niedostępne.
 */
internal object PogodaRepository {
    private const val PREFS = "airmove_pogoda_cache"
    private val gson = Gson()
    private val warsawZone = ZoneId.of("Europe/Warsaw")

    fun wczytajCache(context: Context, lokalizacja: WybranaLokalizacja): PogodaDaneEkranu? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val prefix = prefix(lokalizacja)
        val ocena = odczytaj<OcenaTeraz>(prefs.getString("${prefix}_ocena", null))
        val dane = odczytaj<DaneMiejsca>(prefs.getString("${prefix}_dane", null))
        val prognoza = odczytaj<OcenaPrognoza>(prefs.getString("${prefix}_prognoza", null))
        val prognozaDni = odczytaj<PrognozaDni>(prefs.getString("${prefix}_prognoza_dni", null))
        if (ocena == null && dane == null && prognoza == null && prognozaDni == null) return null

        val timestamps = listOf(
            prefs.getLong("${prefix}_ocena_saved", 0L),
            prefs.getLong("${prefix}_dane_saved", 0L),
            prefs.getLong("${prefix}_prognoza_saved", 0L),
            prefs.getLong("${prefix}_prognoza_dni_saved", 0L)
        ).filter { it > 0L }

        // Wiek danych liczony od czasu rzeczywistego pomiaru, a nie od chwili
        // zapisania odpowiedzi w telefonie. Pole "pobrano" oznacza pobranie API.
        val measurementTimestamp = parseTimestamp(dane?.godziny?.firstOrNull()?.godzina)
        return PogodaDaneEkranu(
            ocena = ocena,
            dane = dane,
            prognoza = prognoza,
            prognozaDni = prognozaDni,
            nieaktualne = true,
            uzytoCache = true,
            ostatniaAktualizacja = measurementTimestamp ?: timestamps.minOrNull()
        )
    }

    suspend fun odswiez(
        context: Context,
        lokalizacja: WybranaLokalizacja
    ): PogodaDaneEkranu = coroutineScope {
        val scoreTask = async {
            zapytajBezAnulowania { ApiClient.api.ocenaTeraz(lokalizacja.lat, lokalizacja.lon) }
        }
        val weatherTask = async {
            zapytajBezAnulowania { ApiClient.api.daneMiejsca(lokalizacja.lat, lokalizacja.lon) }
        }
        val forecastTask = async {
            zapytajBezAnulowania { ApiClient.api.ocenaPrognoza(lokalizacja.lat, lokalizacja.lon) }
        }
        val dailyForecastTask = async {
            zapytajBezAnulowania { ApiClient.api.prognozaDni(lokalizacja.lat, lokalizacja.lon) }
        }

        val scoreResult = scoreTask.await()
        val weatherResult = weatherTask.await()
        val forecastResult = forecastTask.await()
        val dailyForecastResult = dailyForecastTask.await()

        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val prefix = prefix(lokalizacja)
        val now = System.currentTimeMillis()

        val score = scoreResult.getOrNull()?.also {
            zapis(prefs, "${prefix}_ocena", "${prefix}_ocena_saved", it, now)
        } ?: odczytaj<OcenaTeraz>(prefs.getString("${prefix}_ocena", null))

        val weather = weatherResult.getOrNull()?.also {
            zapis(prefs, "${prefix}_dane", "${prefix}_dane_saved", it, now)
        } ?: odczytaj<DaneMiejsca>(prefs.getString("${prefix}_dane", null))

        val forecast = forecastResult.getOrNull()?.also {
            zapis(prefs, "${prefix}_prognoza", "${prefix}_prognoza_saved", it, now)
        } ?: odczytaj<OcenaPrognoza>(prefs.getString("${prefix}_prognoza", null))

        val dailyForecast = dailyForecastResult.getOrNull()?.also {
            zapis(prefs, "${prefix}_prognoza_dni", "${prefix}_prognoza_dni_saved", it, now)
        } ?: odczytaj<PrognozaDni>(prefs.getString("${prefix}_prognoza_dni", null))

        val usedCache = scoreResult.isFailure || weatherResult.isFailure || forecastResult.isFailure || dailyForecastResult.isFailure
        val stale = usedCache || score?.aktualne == false || weather?.aktualne == false || forecast?.aktualne == false

        val savedTimes = listOf(
            prefs.getLong("${prefix}_ocena_saved", 0L),
            prefs.getLong("${prefix}_dane_saved", 0L),
            prefs.getLong("${prefix}_prognoza_saved", 0L),
            prefs.getLong("${prefix}_prognoza_dni_saved", 0L)
        ).filter { it > 0L }

        // Godzina pierwszego pomiaru pokazuje rzeczywisty wiek danych.
        // Pole "pobrano" oznacza czas pobrania odpowiedzi, a nie godzinę pomiaru.
        val measurementTimestamp = parseTimestamp(weather?.godziny?.firstOrNull()?.godzina)
        val lastUpdated = listOfNotNull(
            measurementTimestamp,
            if (usedCache) savedTimes.minOrNull() else null
        ).minOrNull() ?: savedTimes.minOrNull() ?: parseTimestamp(weather?.pobrano)
        val firstError = listOf(scoreResult, weatherResult, forecastResult, dailyForecastResult)
            .firstOrNull { it.isFailure }
            ?.exceptionOrNull()
            ?.message

        PogodaDaneEkranu(
            ocena = score,
            dane = weather,
            prognoza = forecast,
            prognozaDni = dailyForecast,
            nieaktualne = stale,
            uzytoCache = usedCache,
            ostatniaAktualizacja = lastUpdated,
            komunikatBledu = firstError
        )
    }

    private fun prefix(lokalizacja: WybranaLokalizacja): String {
        val lat = String.format(java.util.Locale.US, "%.3f", lokalizacja.lat).replace('.', '_')
        val lon = String.format(java.util.Locale.US, "%.3f", lokalizacja.lon).replace('.', '_')
        // Ocena, alergie i prognozy zależą od profilu, więc cache musi być rozdzielony per użytkownik.
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: "guest"
        return "${userId}_${lat}_${lon}"
    }

    private suspend fun <T> zapytajBezAnulowania(block: suspend () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Result.failure(error)
        }
    }

    private fun zapis(
        prefs: android.content.SharedPreferences,
        dataKey: String,
        savedKey: String,
        value: Any,
        timestamp: Long
    ) {
        prefs.edit()
            .putString(dataKey, gson.toJson(value))
            .putLong(savedKey, timestamp)
            .apply()
    }

    private inline fun <reified T> odczytaj(json: String?): T? {
        if (json.isNullOrBlank()) return null
        return runCatching { gson.fromJson(json, T::class.java) }.getOrNull()
    }

    private fun parseTimestamp(raw: String?): Long? {
        if (raw.isNullOrBlank()) return null
        return runCatching { LocalDateTime.parse(raw).atZone(warsawZone).toInstant().toEpochMilli() }
            .recoverCatching { OffsetDateTime.parse(raw).toInstant().toEpochMilli() }
            .recoverCatching { Instant.parse(raw).toEpochMilli() }
            .getOrNull()
    }

    fun wiekDanychTekst(timestamp: Long?): String {
        if (timestamp == null) return "dane nieaktualne"
        val ageHours = Duration.ofMillis(System.currentTimeMillis() - timestamp).toHours().coerceAtLeast(0)
        return when {
            ageHours < 1 -> "dane sprzed mniej niż godziny"
            ageHours == 1L -> "dane sprzed 1 godz."
            else -> "dane sprzed $ageHours godz."
        }
    }
}
