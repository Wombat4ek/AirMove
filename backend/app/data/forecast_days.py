from datetime import datetime, date, timedelta

import requests

from app.data.download_data import aktualna_godzina, zaokraglij

ADRES_POGODY = "https://api.open-meteo.com/v1/forecast"
ADRES_POWIETRZA = "https://air-quality-api.open-meteo.com/v1/air-quality"
ILE_DNI = 5

#klucz pylku w open-meteo i kolumna w tabeli pomiary
PYLKI = {
    "birch_pollen": "pylki_brzoza",
    "alder_pollen": "pylki_olcha",
    "grass_pollen": "pylki_trawy",
    "mugwort_pollen": "pylki_bylica",
    "ragweed_pollen": "pylki_ambrozja",
    "olive_pollen": "pylki_oliwka",
}

DNI_TYGODNIA = ["Poniedziałek", "Wtorek", "Środa", "Czwartek", "Piątek", "Sobota", "Niedziela"]

#zapamietane prognozy, zeby nie pytac api przy kazdym otwarciu ekranu
pamiec = {}


#zamienia brak wartosci na 0
def albo_zero(wartosc):
    if wartosc is None:
        return 0
    return wartosc


#"Dzisiaj", "Jutro" albo nazwa dnia tygodnia
def nazwa_dnia(dzien, dzis):
    if dzien == dzis:
        return "Dzisiaj"
    if dzien == dzis + timedelta(days=1):
        return "Jutro"
    return DNI_TYGODNIA[dzien.weekday()]


#kod pogody z open-meteo zamienia na opis i ikone
def opis_pogody(kod):
    if kod in (0, 1):
        return "Słonecznie", "slonce"
    if kod == 2:
        return "Częściowe zachmurzenie", "chmury"
    if kod == 3:
        return "Pochmurno", "chmury"
    if kod in (45, 48):
        return "Mgła", "mgla"
    if kod in (51, 53, 55, 56, 57):
        return "Mżawka", "deszcz"
    if kod == 61:
        return "Lekki deszcz", "deszcz"
    if kod in (63, 66):
        return "Deszcz", "deszcz"
    if kod in (65, 67):
        return "Ulewa", "deszcz"
    if kod in (80, 81, 82):
        return "Przelotne opady", "deszcz"
    if kod in (71, 73, 75, 77, 85, 86):
        return "Śnieg", "snieg"
    if kod in (95, 96, 99):
        return "Burza", "burza"
    return "Pochmurno", "chmury"


#pobiera pogode, smog i pylki na 5 dni - godzinowo i podsumowanie kazdego dnia
def pobierz_prognoze_dni(lat, lon):
    lat = zaokraglij(lat)
    lon = zaokraglij(lon)
    teraz = aktualna_godzina()

    #jak w tej godzinie juz pobieralo to oddaje z pamieci
    klucz = (lat, lon)
    if klucz in pamiec and pamiec[klucz]["pobrano"] == teraz:
        return pamiec[klucz]["godziny"], pamiec[klucz]["dni"]

    odp = requests.get(ADRES_POGODY, params={
        "latitude": lat,
        "longitude": lon,
        "hourly": "apparent_temperature,wind_speed_10m,precipitation_probability",
        "daily": "weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,wind_speed_10m_max",
        "timezone": "Europe/Warsaw",
        "forecast_days": ILE_DNI,
    }, timeout=10)
    odp.raise_for_status()
    pogoda = odp.json()

    odp = requests.get(ADRES_POWIETRZA, params={
        "latitude": lat,
        "longitude": lon,
        "hourly": "pm10,pm2_5," + ",".join(PYLKI.keys()),
        "timezone": "Europe/Warsaw",
        "forecast_days": ILE_DNI,
    }, timeout=10)
    odp.raise_for_status()
    powietrze = odp.json()

    #ktora pozycja w danych powietrza to dana godzina
    indeks_powietrza = {}
    czasy_powietrza = powietrze["hourly"]["time"]
    for i in range(len(czasy_powietrza)):
        indeks_powietrza[czasy_powietrza[i]] = i

    #godziny w takim ksztalcie jak wiersz w tabeli pomiary
    godziny = []
    czasy = pogoda["hourly"]["time"]
    for i in range(len(czasy)):
        godzina = {
            "godzina": datetime.fromisoformat(czasy[i]),
            "temp_odczuwalna": albo_zero(pogoda["hourly"]["apparent_temperature"][i]),
            "wiatr": albo_zero(pogoda["hourly"]["wind_speed_10m"][i]),
            "szansa_deszczu": albo_zero(pogoda["hourly"]["precipitation_probability"][i]),
            "pm10": None,
            "pm25": None,
        }
        for kolumna in PYLKI.values():
            godzina[kolumna] = 0

        #smog i pylki doklada, jak api powietrza ma ta godzine
        j = indeks_powietrza.get(czasy[i])
        if j is not None:
            godzina["pm10"] = powietrze["hourly"]["pm10"][j]
            godzina["pm25"] = powietrze["hourly"]["pm2_5"][j]
            for klucz_api, kolumna in PYLKI.items():
                godzina[kolumna] = albo_zero(powietrze["hourly"][klucz_api][j])
        godziny.append(godzina)

    #podsumowanie kazdego dnia
    dni = []
    dzienne = pogoda["daily"]
    for i in range(len(dzienne["time"])):
        dni.append({
            "data": date.fromisoformat(dzienne["time"][i]),
            "kod": dzienne["weather_code"][i],
            "temp_max": albo_zero(dzienne["temperature_2m_max"][i]),
            "temp_min": albo_zero(dzienne["temperature_2m_min"][i]),
            "szansa_deszczu": albo_zero(dzienne["precipitation_probability_max"][i]),
            "wiatr_max": albo_zero(dzienne["wind_speed_10m_max"][i]),
        })

    pamiec[klucz] = {"pobrano": teraz, "godziny": godziny, "dni": dni}
    return godziny, dni