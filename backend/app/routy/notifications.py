from datetime import datetime

from fastapi import APIRouter, Depends, HTTPException
from pydantic import BaseModel
from sqlalchemy.orm import Session
from fastapi import Query
from app.models import Powiadomienie
from app.data.download_data import teraz_pl

from app.auth import aktualny_uzytkownik
from app.connection import get_db
from app.models import Uzytkownik, Urzadzenie
from app.push import wyslij_push

router = APIRouter(prefix="/powiadomienia", tags=["powiadomienia"])


class TokenUrzadzenia(BaseModel):
    fcm_token: str


#aplikacja wysyla tu swoj token fcm po zalogowaniu - nowy nadpisuje stary (1 urzadzenie na konto)
@router.post("/token")
def zapisz_token(
    dane: TokenUrzadzenia,
    uzytkownik: Uzytkownik = Depends(aktualny_uzytkownik),
    db: Session = Depends(get_db),
):
    token = dane.fcm_token.strip()
    if token == "":
        raise HTTPException(status_code=400, detail="Token nie moze byc pusty")

    urzadzenie = db.get(Urzadzenie, uzytkownik.id)
    if urzadzenie is None:
        urzadzenie = Urzadzenie(uzytkownik_id=uzytkownik.id)
        db.add(urzadzenie)
    urzadzenie.fcm_token = token
    urzadzenie.ostatnio_aktywne = datetime.now()
    db.commit()

    return {"komunikat": "Zapisano token urzadzenia"}


#wysyla testowe powiadomienie na telefon zalogowanego usera
@router.post("/test")
def test_powiadomienia(
    uzytkownik: Uzytkownik = Depends(aktualny_uzytkownik),
    db: Session = Depends(get_db),
):
    urzadzenie = db.get(Urzadzenie, uzytkownik.id)
    if urzadzenie is None:
        raise HTTPException(status_code=404, detail="Brak zapisanego urzadzenia")

    try:
        wyslij_push(urzadzenie.fcm_token, "AirMove", "Testowe powiadomienie dziala")
    except Exception as blad:
        raise HTTPException(status_code=400, detail="Nie udalo sie wyslac: " + str(blad))

    db.add(Powiadomienie(uzytkownik_id=uzytkownik.id, typ="test", tytul="AirMove", tresc="Testowe powiadomienie dziala", przeczytane=False, wyslano=teraz_pl()))
    db.commit()

    return {"komunikat": "Wyslano testowe powiadomienie"}

#lista moich powiadomien od najnowszych - na_strone=3, a "pokaz wiecej" to kolejna strona
@router.get("")
def moje_powiadomienia(
    strona: int = Query(1, ge=1),
    na_strone: int = Query(3, ge=1, le=50),
    uzytkownik: Uzytkownik = Depends(aktualny_uzytkownik),
    db: Session = Depends(get_db),
):
    moje = db.query(Powiadomienie).filter(Powiadomienie.uzytkownik_id == uzytkownik.id)
    wszystkich = moje.count()
    nieprzeczytane = moje.filter(Powiadomienie.przeczytane == False).count()

    lista = moje.order_by(Powiadomienie.wyslano.desc()).offset((strona - 1) * na_strone).limit(na_strone).all()
    wynik = []
    for p in lista:
        wynik.append({
            "id": p.id,
            "typ": p.typ,
            "tytul": p.tytul,
            "tresc": p.tresc,
            "przeczytane": p.przeczytane,
            "wyslano": p.wyslano,
        })

    return {
        "wszystkich": wszystkich,
        "nieprzeczytane": nieprzeczytane,  #wiecej niz 0 = kropka na dzwonku
        "czy_wiecej": strona * na_strone < wszystkich,  #true = pokaz przycisk "pokaz wiecej"
        "powiadomienia": wynik,
    }


#oznacza wszystkie powiadomienia jako przeczytane - wywolywane po otwarciu dzwonka
@router.post("/przeczytane")
def oznacz_przeczytane(
    uzytkownik: Uzytkownik = Depends(aktualny_uzytkownik),
    db: Session = Depends(get_db),
):
    db.query(Powiadomienie).filter(
        Powiadomienie.uzytkownik_id == uzytkownik.id,
        Powiadomienie.przeczytane == False,
    ).update({"przeczytane": True})
    db.commit()
    return {"komunikat": "Oznaczono jako przeczytane"}