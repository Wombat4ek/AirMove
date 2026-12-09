from fastapi import APIRouter, Depends, HTTPException
from pydantic import BaseModel, Field
from sqlalchemy.orm import Session

from app.auth import aktualny_uzytkownik
from app.connection import get_db
from app.models import Uzytkownik, UlubioneMiejsce

router = APIRouter(prefix="/miejsca", tags=["ulubione miejsca"])

MAKS_MIEJSC = 10  #limit, zeby harmonogram nie odswiezal setek miejsc jednego usera


class NoweMiejsce(BaseModel):
    nazwa: str
    lat: float = Field(ge=-90, le=90)
    lon: float = Field(ge=-180, le=180)
    powiadomienia: bool = True


class EdycjaMiejsca(BaseModel):
    nazwa: str | None = None
    powiadomienia: bool | None = None


#zamienia miejsce z bazy na slownik do odpowiedzi
def dane_miejsca(m):
    return {"id": m.id, "nazwa": m.nazwa, "lat": m.lat, "lon": m.lon, "powiadomienia": m.powiadomienia}


#user ma dostep tylko do swoich ulubionych miejsc - cudzych nie widzi i nie moze ich edytowac ani usuwac
def moje_miejsce(db, uzytkownik, id_miejsca):
    miejsce = db.get(UlubioneMiejsce, id_miejsca)
    if miejsce is None or miejsce.uzytkownik_id != uzytkownik.id:
        raise HTTPException(status_code=404, detail="Nie ma takiego miejsca")
    return miejsce


#lista moich ulubionych miejsc - uzytkownika
@router.get("")
def lista_miejsc(uzytkownik: Uzytkownik = Depends(aktualny_uzytkownik), db: Session = Depends(get_db)):
    miejsca = db.query(UlubioneMiejsce).filter(UlubioneMiejsce.uzytkownik_id == uzytkownik.id).order_by(UlubioneMiejsce.id).all()
    wynik = []
    for m in miejsca:
        wynik.append(dane_miejsca(m))
    return wynik


#dodanie miejsca (np. przycisk "Dodaj" na mapie)
@router.post("")
def dodaj_miejsce(dane: NoweMiejsce, uzytkownik: Uzytkownik = Depends(aktualny_uzytkownik), db: Session = Depends(get_db)):
    if dane.nazwa.strip() == "":
        raise HTTPException(status_code=400, detail="Nazwa nie moze byc pusta")
    if len(dane.nazwa.strip()) > 30:
        raise HTTPException(status_code=400, detail="Nazwa moze miec maksymalnie 30 znakow")

    ile = db.query(UlubioneMiejsce).filter(UlubioneMiejsce.uzytkownik_id == uzytkownik.id).count()
    if ile >= MAKS_MIEJSC:
        raise HTTPException(status_code=400, detail="Mozna miec maksymalnie " + str(MAKS_MIEJSC) + " miejsc")

    miejsce = UlubioneMiejsce(
        uzytkownik_id=uzytkownik.id,
        nazwa=dane.nazwa.strip(),
        lat=dane.lat,
        lon=dane.lon,
        powiadomienia=dane.powiadomienia,
    )
    db.add(miejsce)
    db.commit()
    db.refresh(miejsce)  #zeby dostac id nadane przez baze
    return dane_miejsca(miejsce)


#zmiana nazwy albo wlaczenie/wylaczenie powiadomien dla miejsca
@router.put("/{id_miejsca}")
def edytuj_miejsce(id_miejsca: int, dane: EdycjaMiejsca, uzytkownik: Uzytkownik = Depends(aktualny_uzytkownik), db: Session = Depends(get_db)):
    miejsce = moje_miejsce(db, uzytkownik, id_miejsca)

    if dane.nazwa is not None:
        if dane.nazwa.strip() == "":
            raise HTTPException(status_code=400, detail="Nazwa nie moze byc pusta")
        if len(dane.nazwa.strip()) > 30:
            raise HTTPException(status_code=400, detail="Nazwa moze miec maksymalnie 30 znakow")
        miejsce.nazwa = dane.nazwa.strip()
    if dane.powiadomienia is not None:
        miejsce.powiadomienia = dane.powiadomienia

    db.commit()
    return dane_miejsca(miejsce)


#usuniecie miejsca
@router.delete("/{id_miejsca}")
def usun_miejsce(id_miejsca: int, uzytkownik: Uzytkownik = Depends(aktualny_uzytkownik), db: Session = Depends(get_db)):
    miejsce = moje_miejsce(db, uzytkownik, id_miejsca)
    db.delete(miejsce)
    db.commit()
    return {"komunikat": "Usunieto miejsce " + miejsce.nazwa}