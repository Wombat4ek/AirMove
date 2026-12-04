import os
import requests
from fastapi import APIRouter, HTTPException

#tylko do testow w /docs - normalnie token daje aplikacja po zalogowaniu
#przed oddaniem projektu mozna to usunac - to zostało wygenerowane  - to jest tylko do testów jak
#aplikacja sama będzie logowala uzytkownikow to trzeba usunac
router = APIRouter(prefix="/dev", tags=["tylko do testow"])


#loguje sie do firebase mailem i haslem i zwraca token (to samo co robi aplikacja na telefonie)
@router.post("/token")
def daj_token(email: str, haslo: str):
    klucz = os.getenv("FIREBASE_WEB_KEY")
    url = "https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key=" + klucz
    odpowiedz = requests.post(url, json={"email": email, "password": haslo, "returnSecureToken": True})

    # jak firebase odrzuci logowanie, to zly mail albo haslo
    if odpowiedz.status_code != 200:
        raise HTTPException(status_code=400, detail="Zly email albo haslo")

    return {"token": odpowiedz.json()["idToken"]}