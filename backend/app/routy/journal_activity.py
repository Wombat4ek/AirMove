from datetime import datetime, timedelta
from typing import Literal

from fastapi import APIRouter, Depends, HTTPException, Query
from pydantic import BaseModel, Field
from sqlalchemy.orm import Session

from app.auth import aktualny_uzytkownik
from app.connection import get_db
from app.data.download_data import dane_dla_miejsca, teraz_pl
from app.fuzzy.grade import oblicz_ocene
from app.models import Uzytkownik, WpisDziennika

router = APIRouter(prefix="/dziennik", tags=["dziennik aktywnosci"])


class NoweWyjscie(BaseModel):
    aktywnosc: Literal["bieganie", "rower", "spacer"]
    czas_min: int = Field(ge=1, le=600)  #max 10 godzin
    lat: float = Field(ge=-90, le=90)
    lon: float = Field(ge=-180, le=180)


#zamienia wpis z bazy na slownik do odpowiedzi
def dane_wpisu(w):
    return {
        "id": w.id,
        "aktywnosc": w.aktywnosc,
        "start": w.start,
        "czas_min": w.czas_min,
        "ocena": w.ocena,
    }


#zapis wyjscia - ocena 0-100 (taka jak na ekranie pogody) z warunkow w miejscu, gdzie user byl
@router.post("")
def dodaj_wyjscie(dane: NoweWyjscie, uzytkownik: Uzytkownik = Depends(aktualny_uzytkownik), db: Session = Depends(get_db)):
    ocena = None
    pomiary, aktualne = dane_dla_miejsca(db, dane.lat, dane.lon)
    if len(pomiary) > 0:
        ocena, powody = oblicz_ocene(pomiary[0], uzytkownik.ustawienia, uzytkownik.alergie)

    wpis = WpisDziennika(
        uzytkownik_id=uzytkownik.id,
        aktywnosc=dane.aktywnosc,
        start=teraz_pl() - timedelta(minutes=dane.czas_min),  #user zapisuje po powrocie, wiec start byl wczesniej
        czas_min=dane.czas_min,
        ocena=ocena,
        lat=dane.lat,
        lon=dane.lon,
    )
    db.add(wpis)
    db.commit()
    db.refresh(wpis)
    return dane_wpisu(wpis)


#lista moich wyjsc od najnowszych - po 10, "pokaz wiecej" to kolejna strona
@router.get("")
def moje_wyjscia(
    strona: int = Query(1, ge=1),
    na_strone: int = Query(10, ge=1, le=50),
    uzytkownik: Uzytkownik = Depends(aktualny_uzytkownik),
    db: Session = Depends(get_db),
):
    moje = db.query(WpisDziennika).filter(WpisDziennika.uzytkownik_id == uzytkownik.id)
    wszystkich = moje.count()
    lista = moje.order_by(WpisDziennika.start.desc()).offset((strona - 1) * na_strone).limit(na_strone).all()

    wynik = []
    for w in lista:
        wynik.append(dane_wpisu(w))

    return {
        "wszystkich": wszystkich,
        "czy_wiecej": strona * na_strone < wszystkich,
        "wyjscia": wynik,
    }


#dni z wyjsciami w danym miesiacu - do kropek w kalendarzu
@router.get("/kalendarz")
def kalendarz(
    rok: int = Query(ge=2020, le=2100),
    miesiac: int = Query(ge=1, le=12),
    uzytkownik: Uzytkownik = Depends(aktualny_uzytkownik),
    db: Session = Depends(get_db),
):
    od = datetime(rok, miesiac, 1)
    if miesiac == 12:
        do = datetime(rok + 1, 1, 1)
    else:
        do = datetime(rok, miesiac + 1, 1)

    wpisy = db.query(WpisDziennika).filter(
        WpisDziennika.uzytkownik_id == uzytkownik.id,
        WpisDziennika.start >= od,
        WpisDziennika.start < do,
    ).order_by(WpisDziennika.start).all()

    wynik = []
    for w in wpisy:
        wynik.append({"dzien": w.start.day, "ocena": w.ocena})
    return wynik


#statystyki na ekran konta: wyjscia w tym miesiacu, srednia ocena i ulubiona pora
@router.get("/statystyki")
def statystyki(uzytkownik: Uzytkownik = Depends(aktualny_uzytkownik), db: Session = Depends(get_db)):
    teraz = teraz_pl()
    poczatek_miesiaca = datetime(teraz.year, teraz.month, 1)

    w_miesiacu = db.query(WpisDziennika).filter(
        WpisDziennika.uzytkownik_id == uzytkownik.id,
        WpisDziennika.start >= poczatek_miesiaca,
    ).all()

    #srednia tylko z wyjsc, ktore maja ocene
    suma = 0
    ile_ocen = 0
    for w in w_miesiacu:
        if w.ocena is not None:
            suma = suma + w.ocena
            ile_ocen = ile_ocen + 1
    srednia = None
    if ile_ocen > 0:
        srednia = round(suma / ile_ocen)

    #ulubiona pora - godzina, o ktorej user najczesciej wychodzi (ze wszystkich wyjsc)
    licznik = {}
    for w in db.query(WpisDziennika).filter(WpisDziennika.uzytkownik_id == uzytkownik.id).all():
        godzina = w.start.hour
        if godzina in licznik:
            licznik[godzina] = licznik[godzina] + 1
        else:
            licznik[godzina] = 1

    ulubiona = None
    najwiecej = 0
    for godzina in licznik:
        if licznik[godzina] > najwiecej:
            najwiecej = licznik[godzina]
            ulubiona = godzina

    ulubiona_pora = None
    if ulubiona is not None:
        ulubiona_pora = str(ulubiona).zfill(2) + ":00"  #np. 7 -> "07:00"

    return {
        "wyjscia_w_miesiacu": len(w_miesiacu),
        "srednia_ocena": srednia,          #null jak w tym miesiacu nie bylo wyjsc
        "ulubiona_pora": ulubiona_pora,    #null jak nie bylo zadnych wyjsc
    }


#usuniecie wyjscia - user moze usunac tylko swoje
@router.delete("/{id_wpisu}")
def usun_wyjscie(id_wpisu: int, uzytkownik: Uzytkownik = Depends(aktualny_uzytkownik), db: Session = Depends(get_db)):
    wpis = db.get(WpisDziennika, id_wpisu)
    if wpis is None or wpis.uzytkownik_id != uzytkownik.id:
        raise HTTPException(status_code=404, detail="Nie ma takiego wpisu")
    db.delete(wpis)
    db.commit()
    return {"komunikat": "Usunieto wpis"}