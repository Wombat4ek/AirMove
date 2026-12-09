package pl.airmove.app.data.api

import pl.airmove.app.data.model.StatusSerwera
import retrofit2.http.GET

//tu endpointy backendu
interface AirMoveApi {

    //test czy serwer zyje - zwraca {"status": "ok"}
    @GET("/")
    suspend fun status(): StatusSerwera
}