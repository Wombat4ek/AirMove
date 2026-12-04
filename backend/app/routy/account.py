from datetime import datetime
from fastapi import APIRouter, Depends, HTTPException
from pydantic import BaseModel
from sqlalchemy.orm import Session
from app.auth import aktualny_uzytkownik
from app.connection import get_db
from app.models import Uzytkownik, Log

#router = grupa endpointow, wszystkie zaczynaja sie od /konto
router = APIRouter(prefix="/konto", tags=["konto"])


#wyslanie zmienionych danychn na adres serwera
#mozna zmienic samo imie, sam telefon albo oba naraz
class EdycjaKonta(BaseModel):
    imie: str | None = None
    telefon: str | None = None


#zamienia usera z bazy na slownik (fastapi zrobi z niego JSON dla aplikacji)
#osobna funkcja, bo uzywa jej GET i PUT /konto/ja - zeby nie pisac tego dwa razy
def dane_konta(uzytkownik: Uzytkownik):
    alergie = []
    for a in uzytkownik.alergie:
        alergie.append(a.nazwa)

    return {
        "id": uzytkownik.id,
        "imie": uzytkownik.imie,
        "email": uzytkownik.email,
        "telefon": uzytkownik.telefon,
        "rola": uzytkownik.rola,
        "alergie": alergie,
    }


#dane zalogowanego usera
@router.get("/ja")
def moje_konto(uzytkownik: Uzytkownik = Depends(aktualny_uzytkownik)):
    return dane_konta(uzytkownik)


#edycja imienia i telefonu zalogowanego usera
@router.put("/ja")
def edytuj_konto(
    dane: EdycjaKonta,
    uzytkownik: Uzytkownik = Depends(aktualny_uzytkownik),
    db: Session = Depends(get_db),
):
    #jak aplikacja wyslala imie - zapisujemy, ale puste imie odrzucamy
    if dane.imie is not None:
        imie = dane.imie.strip()  #strip = usuwa spacje z poczatku i konca
        if imie == "":
            raise HTTPException(status_code=400, detail="Imie nie moze byc puste")
        uzytkownik.imie = imie

    #jak aplikacja wyslala telefon - zapisujemy go, a pusty tekst = usuwamy numer
    if dane.telefon is not None:
        telefon = dane.telefon.strip()
        if telefon == "":
            uzytkownik.telefon = None
        else:
            uzytkownik.telefon = telefon

    #zapis w logach co sie stalo
    log = Log(
        uzytkownik_id=uzytkownik.id,
        email=uzytkownik.email,
        akcja="zmiana_danych",
        szczegoly="imie: " + str(uzytkownik.imie) + ", telefon: " + str(uzytkownik.telefon),
        czas=datetime.now(),
    )
    db.add(log)
    db.commit()  #commit zapisuje zmiany w bazie

    return dane_konta(uzytkownik)