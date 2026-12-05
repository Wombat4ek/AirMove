from fastapi import APIRouter, Depends, Query
from sqlalchemy.orm import Session

from app.connection import get_db
from app.data.gios_data import pobierz_stacje, najblizsza_stacja, pm_ze_stacji
from app.models import StacjaPomiarowa
from app.data.open_meteo_data import prognoza_24h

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