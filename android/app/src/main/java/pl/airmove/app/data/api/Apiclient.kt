package pl.airmove.app.data.api

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

//jeden wspolny obiekt do laczenia z backendem dla calej aplikacji
object ApiClient {

    //10.0.2.2 to komputer widziany z emulatora (localhost emulatora to sam telefon)
    private const val ADRES = "http://127.0.0.1:8000/"

    val api: AirMoveApi = Retrofit.Builder()
        .baseUrl(ADRES)
        .addConverterFactory(GsonConverterFactory.create()) //json -> obiekty kotlina
        .build()
        .create(AirMoveApi::class.java)
}