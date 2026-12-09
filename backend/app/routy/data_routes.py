from fastapi import APIRouter, Depends, Query, HTTPException
from sqlalchemy.orm import Session

from app.connection import get_db
from app.data.gios_data import pobierz_stacje, najblizsza_stacja, pm_ze_stacji
from app.models import StacjaPomiarowa
from app.data.open_meteo_data import prognoza_24h
from app.data.download_data import dane_dla_miejsca

router = APIRouter(prefix="/dane", tags=["dane"])


#test 1- najblizsza stacja GIOS dla punktu i jej aktualny smog
@router.get("/stacja")
def test_stacji(
    lat: float = Query(ge=-90, le=90),     #szerokosc geograficzna: -90 do 90
    lon: float = Query(ge=-180, le=180),   #dlugosc geograficzna: -180 do 180
    db: Session = Depends(get_db),
):
    #jak w bazie nie ma jeszcze stacji - pobieramy je raz z GIOS
    if db.query(StacjaPomiarowa).count() == 0:
        pobierz_stacje(db)

    stacja, odleglosc = najblizsza_stacja(db, lat, lon)
    pm = pm_ze_stacji(stacja.id)

    return {
        "stacja": stacja.nazwa,
        "id_stacji": stacja.id,
        "odleglosc_km": round(odleglosc, 1),
        "pm10": pm["pm10"],
        "pm25": pm["pm25"],
    }

#test 2 - prognoza na 24 godziny z open-meteo (pogoda, smog, pylki)
@router.get("/prognoza")
def test_prognozy(
    lat: float = Query(ge=-90, le=90),
    lon: float = Query(ge=-180, le=180),
):
    return prognoza_24h(lat, lon)

#test 3 - dane dla danego miejsca (bez powtarzania zapytania, bo juz raz je wyslal w danym czasie)
@router.get("/miejsce")
def dane_miejsca(
    lat: float = Query(ge=-90, le=90),
    lon: float = Query(ge=-180, le=180),
    db: Session = Depends(get_db),
):
    pomiary, aktualne = dane_dla_miejsca(db, lat, lon)

    #nic w bazie i API nie dziala - nie mamy czego pokazac
    if len(pomiary) == 0:
        raise HTTPException(status_code=503, detail="Brak danych - zewnetrzne API nie odpowiada")

    godziny = []
    for p in pomiary:
        godziny.append({
            "godzina": p.godzina,
            "pm10": p.pm10,
            "pm25": p.pm25,
            "temp_odczuwalna": p.temp_odczuwalna,
            "wiatr": p.wiatr,
            "szansa_deszczu": p.szansa_deszczu,
            "pylki_brzoza": p.pylki_brzoza,
            "pylki_olcha": p.pylki_olcha,
            "pylki_trawy": p.pylki_trawy,
            "pylki_bylica": p.pylki_bylica,
            "pylki_ambrozja": p.pylki_ambrozja,
            "pylki_oliwka": p.pylki_oliwka,
        })

    return {
        "lat": pomiary[0].lat,
        "lon": pomiary[0].lon,
        "id_stacji": pomiary[0].stacja_id,
        "pobrano": pomiary[0].pobrano, #jak aplikacja pobierze dane to pokaze o ktorej godzinie
        "aktualne": aktualne,          #false = API nie dziala, to sa stare dane
        "godziny": godziny,
    }

#lista wszystkich stacji GIOS - do pokazania pinezek na mapie
@router.get("/stacje")
def lista_stacji(db: Session = Depends(get_db)):
    if db.query(StacjaPomiarowa).count() == 0:
        pobierz_stacje(db)

    wynik = []
    for s in db.query(StacjaPomiarowa).all():
        wynik.append({"id": s.id, "nazwa": s.nazwa, "lat": s.lat, "lon": s.lon})
    return wynik