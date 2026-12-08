from datetime import datetime

from fastapi import APIRouter, Depends, HTTPException
from firebase_admin import auth as firebase_auth
from sqlalchemy.orm import Session
from app.data.schedule import odswiez_wszystkie_miejsca

from app.auth import tylko_admin
from app.connection import get_db
from app.models import Uzytkownik, Log

#edpointy tylko dla admina (/admin)
router = APIRouter(prefix="/admin", tags=["admin"])


#lista wszystkich kont - najpierw ci, ktorzy byli aktywni najpozniej
@router.get("/uzytkownicy")
def lista_uzytkownikow(
    admin: Uzytkownik = Depends(tylko_admin),
    db: Session = Depends(get_db),
):
    uzytkownicy = db.query(Uzytkownik).order_by(Uzytkownik.ostatnio_aktywny.desc().nulls_last()).all()

    wynik = []
    for u in uzytkownicy:
        wynik.append({
            "id": u.id,
            "imie": u.imie,
            "email": u.email,
            "rola": u.rola,
            "utworzono": u.utworzono,
            "ostatnio_aktywny": u.ostatnio_aktywny,
        })
    return wynik


#ostatnie wpisy z logow  po 20 na strone
@router.get("/logi")
def lista_logow(
    strona: int = 1,
    na_strone: int = 20,

    admin: Uzytkownik = Depends(tylko_admin),
    db: Session = Depends(get_db),
):
    if strona < 1:
        raise HTTPException(status_code=400, detail="Strona musi byc od 1")
    if na_strone < 1 or na_strone > 100:
        raise HTTPException(status_code=400, detail="na_strone musi byc od 1 do 100")

    #ile jest wszystkich logow i ile z tego wychodzi stron (zaokragla w gore)
    wszystkich = db.query(Log).count()
    liczba_stron = (wszystkich + na_strone - 1) // na_strone

    #offset = ile wpisow pominac (te z poprzednich stron), limit = ile wziac
    pomin = (strona - 1) * na_strone
    logi = db.query(Log).order_by(Log.czas.desc()).offset(pomin).limit(na_strone).all()

    wynik = []
    for l in logi:
        wynik.append({
            "id": l.id,
            "uzytkownik_id": l.uzytkownik_id,
            "email": l.email,
            "akcja": l.akcja,
            "szczegoly": l.szczegoly,
            "czas": l.czas,
        })

    return {
        "strona": strona,
        "liczba_stron": liczba_stron,
        "wszystkich": wszystkich,
        "logi": wynik,
    }


#usuniecie konta przez admina - powod jest obowiazkowy i trafia do logow
@router.delete("/uzytkownicy/{id_uzytkownika}")
def usun_uzytkownika(
    id_uzytkownika: int,
    powod: str,
    admin: Uzytkownik = Depends(tylko_admin),
    db: Session = Depends(get_db),
):
    if powod.strip() == "":
        raise HTTPException(status_code=400, detail="Podaj powod usuniecia")

    #admin nie moze sam siebie usuanyc tem endpointem moze to zrobic przez zakladkę konta - /ja
    if id_uzytkownika == admin.id:
        raise HTTPException(status_code=400, detail="Nie mozesz usunac wlasnego konta jako admin")

    uzytkownik = db.query(Uzytkownik).filter(Uzytkownik.id == id_uzytkownika).first()
    if uzytkownik is None:
        raise HTTPException(status_code=404, detail="Nie ma uzytkownika o takim id")

    uid = uzytkownik.firebase_uid
    email = uzytkownik.email

    #log z usunieciem kto i powod
    log = Log(
        uzytkownik_id=None,
        email=email,
        akcja="usuniecie_przez_admina",
        szczegoly="admin: " + admin.email + ", powod: " + powod.strip(),
        czas=datetime.now(),
    )
    db.add(log)
    db.delete(uzytkownik)
    db.commit()

    #usuniecie z firebase- jak juz nie ma w firebase to nic sie nie dzieje
    try:
        firebase_auth.delete_user(uid)
    except firebase_auth.UserNotFoundError:
        pass

    return {"komunikat": "Usunieto konto " + email}

#recznie odpala to samo co harmonogram co godzine - do testow i jakby admin chcial odswiezyc dane od razu
@router.post("/odswiez-dane")
def odswiez_dane(admin: Uzytkownik = Depends(tylko_admin)):
    ile = odswiez_wszystkie_miejsca()
    return {"komunikat": "Odswiezono " + str(ile) + " miejsc"}