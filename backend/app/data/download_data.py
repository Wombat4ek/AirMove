from datetime import datetime
from zoneinfo import ZoneInfo

import requests

from app.data.gios_data import pobierz_stacje, najblizsza_stacja, pm_ze_stacji
from app.data.open_meteo_data import prognoza_24h
from app.models import Pomiar, StacjaPomiarowa

#jak najblizsza stacja GIOS jest dalej niz 30 km, to jej smog nie pasuje do miejsca - wtedy bierzemy smog z open-meteo
MAKS_ODLEGLOSC_STACJI_KM = 30


#aktualny czas polski bez strefy
def teraz_pl():
    return datetime.now(ZoneInfo("Europe/Warsaw")).replace(tzinfo=None)


#aktualna pelna godzina
def aktualna_godzina():
    return teraz_pl().replace(minute=0, second=0, microsecond=0)


#zaokraglamy wspolrzedne, np. 50.04 do 50.0 - ludzie mieszkajacy blisko siebie dostaja te same dane z bazy
def zaokraglij(wspolrzedna):
    return round(wspolrzedna, 1)


#pobiera swieze dane z GIOS i open-meteo i zapisuje 24 godziny w tabeli pomiary
def odswiez_miejsce(db, lat, lon):
    lat = zaokraglij(lat)
    lon = zaokraglij(lon)
    teraz = aktualna_godzina()

    #prognoza 24h z open meteo
    godziny = prognoza_24h(lat, lon)

    #2.smog dla danego miejsca i aktualnej godziny
    if db.query(StacjaPomiarowa).count() == 0:
        pobierz_stacje(db)
    stacja, odleglosc = najblizsza_stacja(db, lat, lon)

    id_stacji = None
    pm_gios = {"pm10": None, "pm25": None}
    if stacja is not None and odleglosc <= MAKS_ODLEGLOSC_STACJI_KM:
        id_stacji = stacja.id
        try:
            pm_gios = pm_ze_stacji(stacja.id)
        except requests.RequestException:
            pass  #jak gios nie odpowiada to pobiera smog z open meteo

    #podmiana smogu dla aktuialnej godziny
    for godzina in godziny:
        if godzina["godzina"] == teraz:
            if pm_gios["pm10"] is not None:
                godzina["pm10"] = pm_gios["pm10"]
            if pm_gios["pm25"] is not None:
                godzina["pm25"] = pm_gios["pm25"]

    #usuwa stare dane i zapisuje nowe
    db.query(Pomiar).filter(
        Pomiar.lat == lat,
        Pomiar.lon == lon,
        Pomiar.godzina >= teraz,
    ).delete()

    pobrano = teraz_pl()
    for godzina in godziny: #pomiary - godzina i slownik co pobbralo
        pomiar = Pomiar(lat=lat, lon=lon, stacja_id=id_stacji, pobrano=pobrano, **godzina)
        db.add(pomiar)

    db.commit()


#funkcja zwraca informacje z ostatnich 24h dla danego miejsca
def dane_dla_miejsca(db, lat, lon):
    lat = zaokraglij(lat)
    lon = zaokraglij(lon)
    teraz = aktualna_godzina()

    pomiary = (
        db.query(Pomiar)
        .filter(Pomiar.lat == lat, Pomiar.lon == lon, Pomiar.godzina >= teraz)
        .order_by(Pomiar.godzina)
        .all()
    )

    #najnowsze dane - pierwszy wiersz
    swieze = len(pomiary) > 0 and pomiary[0].godzina == teraz and pomiary[0].pobrano >= teraz
    if swieze:
        return pomiary, True

    #pobieranie z api jak nie ma najnowszych danych
    try:
        odswiez_miejsce(db, lat, lon)
    except requests.RequestException:
        #API nie dziala - oddaje ostatnie dane jakie ma zapisne
        db.rollback()
        stare = (
            db.query(Pomiar)
            .filter(Pomiar.lat == lat, Pomiar.lon == lon)
            .order_by(Pomiar.godzina.desc())
            .limit(24)
            .all()
        )
        stare.reverse()  #od najstarszej godziny do najnowszej
        return stare, False

    pomiary = (
        db.query(Pomiar)
        .filter(Pomiar.lat == lat, Pomiar.lon == lon, Pomiar.godzina >= teraz)
        .order_by(Pomiar.godzina)
        .all()
    )
    return pomiary, True