import os
from app.data.download_data import teraz_pl
import firebase_admin
from firebase_admin import auth, credentials
from dotenv import load_dotenv
from fastapi import Depends, HTTPException
from fastapi.security import HTTPBearer, HTTPAuthorizationCredentials
from sqlalchemy.orm import Session
from app.connection import get_db
from app.models import Uzytkownik, Ustawienia

#odpalanie firebase przez .env
load_dotenv()
klucz = credentials.Certificate(os.getenv("FIREBASE_KEY"))
firebase_admin.initialize_app(klucz)

#kiedy uzytkownik zaloguje sie do aplikacji to firebase daje mu token
#HTTPBearer - wyciaga token z naglowka zapytania, bez tokenu nie wpuszcza (blad 403)
#dzieki temu w /docs pojawi sie przycisk Authorize do wklejenia tokenu
bearer = HTTPBearer()


# kazdy endpoint ktory ma Depends(aktualny_uzytkownik) jest tylko dla zalogowanych
def aktualny_uzytkownik(
    dane_tokenu: HTTPAuthorizationCredentials = Depends(bearer),
    db: Session = Depends(get_db),
):
    #firebase sprawdza czy token jest prawdziwy i nie wygasl
    try:
        dane = auth.verify_id_token(dane_tokenu.credentials)
    except Exception:
        raise HTTPException(status_code=401, detail="Nieprawidlowy albo wygasly token")

    uid = dane["uid"]
    email = dane.get("email")

    #szukanie uzytkownika po id w firebase
    uzytkownik = db.query(Uzytkownik).filter(Uzytkownik.firebase_uid == uid).first()

    #pierwsze logowanie - domyslne ustawienia
    if uzytkownik is None:
        imie = dane.get("name")
        if imie is None:
            imie = email.split("@")[0]  #jak nie ma imienia, bierze poczatek imienia
        uzytkownik = Uzytkownik(firebase_uid=uid, imie=imie, email=email, utworzono=teraz_pl())
        uzytkownik.ustawienia = Ustawienia()  #domyslne ustawienia z models.py
        db.add(uzytkownik)

    #zapisywanie aktywnosci usera (kiedy byl zalogowany)
    uzytkownik.ostatnio_aktywny = teraz_pl()
    db.commit()
    db.refresh(uzytkownik)
    return uzytkownik


#sprawdzenie czy zalogowany uzytkownik to admin
def tylko_admin(uzytkownik: Uzytkownik = Depends(aktualny_uzytkownik)):
    if uzytkownik.rola != "admin":
        raise HTTPException(status_code=403, detail="Brak uprawnien administratora")
    return uzytkownik