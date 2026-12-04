from fastapi import APIRouter, Depends
from app.auth import aktualny_uzytkownik
from app.models import Uzytkownik

# router = grupa endpointow zaczynajacych sie od /konto
router = APIRouter(prefix="/konto", tags=["konto"])


#dane zalogowanego usera
@router.get("/ja")
def moje_konto(uzytkownik: Uzytkownik = Depends(aktualny_uzytkownik)):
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