from datetime import datetime

from fastapi import APIRouter, Depends, HTTPException
from pydantic import BaseModel
from sqlalchemy.orm import Session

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

    return {"komunikat": "Wyslano testowe powiadomienie"}