package pl.airmove.app.mapa

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.location.LocationListener
import android.location.Location
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import pl.airmove.app.data.api.ApiClient
import pl.airmove.app.data.model.Stacja
import pl.airmove.app.data.model.Miejscowosc
import pl.airmove.app.pogoda.PogodaLokalizacjaStore
import pl.airmove.app.pogoda.WybranaLokalizacja

@Composable
fun MapaScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var szukaneMiasto by remember { mutableStateOf("") }
    var wyniki by remember { mutableStateOf<List<Miejscowosc>>(emptyList()) }
    var szukanieMiasta by remember { mutableStateOf(false) }
    var bladSzukania by remember { mutableStateOf<String?>(null) }
    var stacje by remember { mutableStateOf<List<Stacja>>(emptyList()) }
    var wczytywanie by remember { mutableStateOf(true) }
    var blad by remember { mutableStateOf(false) }
    var mojaPozycja by remember { mutableStateOf<GeoPoint?>(null) }
    var komunikat by remember { mutableStateOf<String?>(null) }
    var szukanieGps by remember { mutableStateOf(false) }

    val mapView = remember(context) {
        Configuration.getInstance().load(
            context.applicationContext,
            context.getSharedPreferences("osmdroid", 0)
        )
        Configuration.getInstance().userAgentValue = context.packageName

        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            controller.setZoom(12.0)
            controller.setCenter(GeoPoint(50.0412, 21.9991))
        }
    }

    fun pobierzLokalizacje() {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val dostepGps = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val dostepSiec = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

        if (!dostepGps && !dostepSiec) {
            komunikat = "Brak dostępu do lokalizacji"
            return
        }

        val provider = when {
            dostepGps && manager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            else -> {
                komunikat = "Włącz lokalizację w telefonie"
                return
            }
        }

        szukanieGps = true
        komunikat = null
        try {
            manager.requestSingleUpdate(provider, object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    szukanieGps = false
                    val punkt = GeoPoint(location.latitude, location.longitude)
                    mojaPozycja = punkt
                    mapView.controller.setZoom(15.0)
                    mapView.controller.animateTo(punkt)
                }
            }, Looper.getMainLooper())
        } catch (e: SecurityException) {
            szukanieGps = false
            komunikat = "Brak dostępu do lokalizacji"
        }
    }

    val prosbaOLokalizacje = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { wynik ->
        if (wynik.values.any { it }) {
            pobierzLokalizacje()
        } else {
            komunikat = "Brak dostępu do lokalizacji"
        }
    }


    LaunchedEffect(Unit) {
        try {
            stacje = ApiClient.api.stacje()
        } catch (e: Exception) {
            blad = true
        } finally {
            wczytywanie = false
        }
    }

    DisposableEffect(mapView) {
        mapView.onResume()
        onDispose {
            mapView.onPause()
            mapView.onDetach()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize(),
            update = { mapa ->
                mapa.overlays.removeAll { it is Marker }
                stacje.forEach { stacja ->
                    val marker = Marker(mapa)
                    marker.position = GeoPoint(stacja.lat, stacja.lon)
                    marker.title = stacja.nazwa
                    marker.snippet = "${stacja.lat}, ${stacja.lon}"
                    marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    mapa.overlays.add(marker)
                }
                mojaPozycja?.let { punkt ->
                    val marker = Marker(mapa)
                    marker.position = punkt
                    marker.title = "Moja lokalizacja"
                    marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    mapa.overlays.add(marker)
                }
                mapa.invalidate()
            }
        )

        Card(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = szukaneMiasto,
                        onValueChange = {
                            szukaneMiasto = it
                            wyniki = emptyList()
                            bladSzukania = null
                        },
                        label = { Text("Miejscowość") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        enabled = szukaneMiasto.trim().length >= 2 && !szukanieMiasta,
                        onClick = {
                            scope.launch {
                                szukanieMiasta = true
                                bladSzukania = null
                                try {
                                    wyniki = ApiClient.api.szukajMiejscowosci(szukaneMiasto.trim())
                                    if (wyniki.isEmpty()) bladSzukania = "Brak wyników"
                                } catch (e: Exception) {
                                    bladSzukania = "Nie udało się wyszukać miejscowości"
                                } finally {
                                    szukanieMiasta = false
                                }
                            }
                        }
                    ) {
                        Text(if (szukanieMiasta) "Szukam" else "Szukaj")
                    }
                }
                bladSzukania?.let { Text(it) }
                if (wyniki.isNotEmpty()) {
                    Column(modifier = Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState())) {
                        wyniki.forEach { miasto ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val nazwa = listOfNotNull(miasto.nazwa, miasto.wojewodztwo).joinToString(", ")
                                        szukaneMiasto = miasto.nazwa
                                        wyniki = emptyList()
                                        bladSzukania = null
                                        val punkt = GeoPoint(miasto.lat, miasto.lon)
                                        mapView.controller.setZoom(13.0)
                                        mapView.controller.animateTo(punkt)
                                        PogodaLokalizacjaStore.zapisz(
                                            context,
                                            WybranaLokalizacja(nazwa, miasto.lat, miasto.lon)
                                        )
                                    }
                                    .padding(vertical = 9.dp)
                            ) {
                                Text(miasto.nazwa)
                                miasto.wojewodztwo?.let { Text(it) }
                            }
                        }
                    }
                }
            }
        }

        Button(
            onClick = {
                val gps = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                val siec = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                if (gps || siec) {
                    pobierzLokalizacje()
                } else {
                    prosbaOLokalizacje.launch(
                        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                    )
                }
            },
            enabled = !szukanieGps,
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
        ) {
            Text(if (szukanieGps) "Szukam..." else "Moja lokalizacja")
        }

        komunikat?.let {
            Text(
                text = it,
                modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)
            )
        }

        if (wczytywanie) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        }

        if (blad) {
            Text(
                text = "Nie udało się pobrać stacji",
                modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)
            )
        }
    }
}
