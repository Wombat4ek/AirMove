package pl.airmove.app.data.api

import pl.airmove.app.data.model.StatusSerwera
import retrofit2.http.GET
import pl.airmove.app.data.model.DaneMiejsca
import retrofit2.http.Query
import pl.airmove.app.data.model.Konto
import pl.airmove.app.data.model.Komunikat
import pl.airmove.app.data.model.TokenUrzadzenia
import retrofit2.http.Body
import retrofit2.http.POST

//tu endpointy backendu
interface AirMoveApi {

    //test czy serwer zyje - zwraca {"status": "ok"}
    @GET("/")
    suspend fun status(): StatusSerwera

    //dane pogodowe dla miejsca - retrofit sam dokleja wspolrzedne do adresu
    @GET("dane/miejsce")
    suspend fun daneMiejsca(
        @Query("lat") lat: Double,
        @Query("lon") lon: Double
    ): DaneMiejsca

    //dane zalogowanego usera
    @GET("konto/ja")
    suspend fun mojeKonto(): Konto

    //zapis tokenu powiadomien telefonu
    @POST("powiadomienia/token")
    suspend fun zapiszToken(@Body dane: TokenUrzadzenia): Komunikat

}