package pl.airmove.app.data.api

import pl.airmove.app.data.model.*
import retrofit2.http.*

//wszystkie endpointy backendu - ekrany wywoluja np. ApiClient.api.ocenaTeraz(lat, lon)
//token logowania dokleja sie sam (ApiClient)
interface AirMoveApi {

    //serwer
    @GET("/")
    suspend fun status(): StatusSerwera

    //konto
    @GET("konto/ja")
    suspend fun mojeKonto(): Konto

    @PUT("konto/ja")
    suspend fun edytujKonto(@Body dane: EdycjaKonta): Konto

    @DELETE("konto/ja")
    suspend fun usunKonto(): Komunikat

    //log + powiadomienie po zmianie hasla w firebase
    @POST("konto/haslo")
    suspend fun hasloZmienione(): Komunikat

    @GET("konto/ustawienia")
    suspend fun ustawienia(): Ustawienia

    @PUT("konto/ustawienia")
    suspend fun edytujUstawienia(@Body dane: EdycjaUstawien): Ustawienia

    @GET("konto/alergie")
    suspend fun alergie(): List<AlergiaWybor>

    @PUT("konto/alergie")
    suspend fun edytujAlergie(@Body dane: EdycjaAlergii): List<AlergiaWybor>

    //dane pogodowe
    @GET("dane/miejsce")
    suspend fun daneMiejsca(@Query("lat") lat: Double, @Query("lon") lon: Double): DaneMiejsca

    @GET("dane/stacje")
    suspend fun stacje(): List<Stacja>

    @GET("dane/szukaj")
    suspend fun szukajMiejscowosci(@Query("nazwa") nazwa: String): List<Miejscowosc>

    //ocena
    @GET("ocena/teraz")
    suspend fun ocenaTeraz(@Query("lat") lat: Double, @Query("lon") lon: Double): OcenaTeraz

    @GET("ocena/prognoza")
    suspend fun ocenaPrognoza(@Query("lat") lat: Double, @Query("lon") lon: Double): OcenaPrognoza

    // prognoza na 5 dni z ocena na kazdy dzien
    @GET("ocena/dni")
    suspend fun prognozaDni(
        @Query("lat") lat: Double,
        @Query("lon") lon: Double
    ): PrognozaDni

    //ulubione miejsca
    @GET("miejsca")
    suspend fun miejsca(): List<Miejsce>

    @POST("miejsca")
    suspend fun dodajMiejsce(@Body dane: NoweMiejsce): Miejsce

    @PUT("miejsca/{id}")
    suspend fun edytujMiejsce(@Path("id") id: Int, @Body dane: EdycjaMiejsca): Miejsce

    @DELETE("miejsca/{id}")
    suspend fun usunMiejsce(@Path("id") id: Int): Komunikat

    //powiadomienia
    @POST("powiadomienia/token")
    suspend fun zapiszToken(@Body dane: TokenUrzadzenia): Komunikat

    @GET("powiadomienia")
    suspend fun powiadomienia(@Query("strona") strona: Int = 1, @Query("na_strone") naStrone: Int = 3): ListaPowiadomien

    @POST("powiadomienia/przeczytane")
    suspend fun oznaczPrzeczytane(): Komunikat

    @POST("powiadomienia/test")
    suspend fun testowePowiadomienie(): Komunikat

    //dziennik aktywnosci
    @POST("dziennik")
    suspend fun dodajWyjscie(@Body dane: NoweWyjscie): Wyjscie

    @GET("dziennik")
    suspend fun wyjscia(@Query("strona") strona: Int = 1, @Query("na_strone") naStrone: Int = 10): ListaWyjsc

    @GET("dziennik/kalendarz")
    suspend fun kalendarz(@Query("rok") rok: Int, @Query("miesiac") miesiac: Int): List<DzienKalendarza>

    @GET("dziennik/statystyki")
    suspend fun statystykiDziennika(): StatystykiDziennika

    @DELETE("dziennik/{id}")
    suspend fun usunWyjscie(@Path("id") id: Int): Komunikat

    //admin (backend sprawdza role - zwykly user dostanie blad 403)
    @GET("admin/statystyki")
    suspend fun statystykiAdmina(): StatystykiAdmina

    @GET("admin/uzytkownicy")
    suspend fun uzytkownicy(@Query("szukaj") szukaj: String? = null): List<UzytkownikAdmin>

    @DELETE("admin/uzytkownicy/{id}")
    suspend fun usunUzytkownika(@Path("id") id: Int, @Query("powod") powod: String): Komunikat

    @GET("admin/logi")
    suspend fun logi(
        @Query("strona") strona: Int = 1,
        @Query("na_strone") naStrone: Int = 20,
        @Query("akcja") akcja: String? = null  //null = wszystkie akcje
    ): ListaLogow

    @GET("admin/logi/akcje")
    suspend fun akcjeLogow(): List<String>

    @POST("admin/odswiez-dane")
    suspend fun odswiezDane(): Komunikat
}