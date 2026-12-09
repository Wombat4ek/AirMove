package pl.airmove.app.data.api

import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import pl.airmove.app.data.auth.Logowanie
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

//jeden wspolny obiekt do laczenia z backendem dla calej aplikacji
object ApiClient {

    //adb reverse przekierowuje port 8000 telefonu na komputer
    private const val ADRES = "http://127.0.0.1:8000/"

    //do kazdego zapytania dokleja token zalogowanego usera
    private val klient = OkHttpClient.Builder()
        .addInterceptor { lancuch ->
            val token = runBlocking { Logowanie.token() }
            val zapytanie = lancuch.request().newBuilder()
            if (token != null) {
                zapytanie.header("Authorization", "Bearer " + token)
            }
            lancuch.proceed(zapytanie.build())
        }
        .build()

    val api: AirMoveApi = Retrofit.Builder()
        .baseUrl(ADRES)
        .client(klient)
        .addConverterFactory(GsonConverterFactory.create()) //json -> obiekty kotlina
        .build()
        .create(AirMoveApi::class.java)
}