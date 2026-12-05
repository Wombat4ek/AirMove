from datetime import datetime
from zoneinfo import ZoneInfo

import requests

ADRES_POGODA = "https://api.open-meteo.com/v1/forecast"
ADRES_POWIETRZE = "https://air-quality-api.open-meteo.com/v1/air-quality"

#nazwy pylkow w open-meteo odpowiadaja nazwa kolumn w tabeli pomiary
PYLKI = {
    "birch_pollen": "pylki_brzoza",
    "alder_pollen": "pylki_olcha",
    "grass_pollen": "pylki_trawy",
    "mugwort_pollen": "pylki_bylica",
    "ragweed_pollen": "pylki_ambrozja",
    "olive_pollen": "pylki_oliwka",
}


#pobiera z open-meteo prognoze na najblizsze 24 godziny dla punktu
#zwraca liste 24 slownikow - jeden na godzine, z tymi samymi polami co tabela pomiary
def prognoza_24h(lat, lon):
    #pogoda - wiatr w km/h, szansa deszczu w %
    pogoda = requests.get(ADRES_POGODA, params={
        "latitude": lat,
        "longitude": lon,
        "hourly": "apparent_temperature,wind_speed_10m,precipitation_probability",
        "forecast_days": 2,  #2 dni, zeby od teraz zawsze starczylo na 24 godziny
        "timezone": "Europe/Warsaw",
    }, timeout=20)
    pogoda.raise_for_status()
    pogoda = pogoda.json()["hourly"]

    #powietrze - smog i pylki (pylki tylko w europie i tylko w sezonie, poza nim bywa null/0)
    powietrze = requests.get(ADRES_POWIETRZE, params={
        "latitude": lat,
        "longitude": lon,
        "hourly": "pm10,pm2_5," + ",".join(PYLKI.keys()),
        "forecast_days": 2,
        "timezone": "Europe/Warsaw",
    }, timeout=20)
    powietrze.raise_for_status()
    powietrze = powietrze.json()["hourly"]

    #open-meteo zwraca listy: hourly["time"][i] to godzina, hourly["pm10"][i] to pm10 o tej godzinie itd.
    #szuka aktualnej pelnej godziny czasu polskiego
    teraz = datetime.now(ZoneInfo("Europe/Warsaw")).replace(minute=0, second=0, microsecond=0, tzinfo=None)

    wynik = []
    for i in range(len(pogoda["time"])):
        godzina = datetime.fromisoformat(pogoda["time"][i])
        if godzina < teraz:
            continue #pomija wczesniejsze godziny

        #obie odpowiedzi maja te same godziny pod tymi samymi numerami - i
        pomiar = {
            "godzina": godzina,
            "pm10": powietrze["pm10"][i],
            "pm25": powietrze["pm2_5"][i],
            "temp_odczuwalna": pogoda["apparent_temperature"][i],
            "wiatr": pogoda["wind_speed_10m"][i],
            "szansa_deszczu": pogoda["precipitation_probability"][i],
        }
        for nazwa_api in PYLKI:
            pomiar[PYLKI[nazwa_api]] = powietrze[nazwa_api][i]

        wynik.append(pomiar)
        if len(wynik) == 24:
            break  # tu jest do 24h

    return wynik