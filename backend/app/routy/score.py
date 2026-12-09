from fastapi import APIRouter, Depends, Query, HTTPException
from sqlalchemy.orm import Session

from app.auth import aktualny_uzytkownik
from app.connection import get_db
from app.models import Uzytkownik
from app.data.download_data import dane_dla_miejsca
from app.fuzzy.grade import oblicz_ocene

router = APIRouter(prefix="/ocena", tags=["ocena"])


#ocena warunkow na teraz - liczona pod ustawienia i alergie zalogowanego usera
@router.get("/teraz")
def ocena_teraz(
    lat: float = Query(ge=-90, le=90),
    lon: float = Query(ge=-180, le=180),
    uzytkownik: Uzytkownik = Depends(aktualny_uzytkownik),
    db: Session = Depends(get_db),
):
    pomiary, aktualne = dane_dla_miejsca(db, lat, lon)
    if len(pomiary) == 0:
        raise HTTPException(status_code=503, detail="Brak danych - zewnetrzne API nie odpowiada")

    teraz = pomiary[0]  #pierwsza godzina = obecna
    wynik, powody = oblicz_ocene(teraz, uzytkownik.ustawienia, uzytkownik.alergie)

    return {
        "ocena": wynik,
        "godzina": teraz.godzina,
        "aktualne": aktualne,
        "powody": powody,
    }

#ocena na 24 godziny do przodu + najlepsza godzina na wyjscie
@router.get("/prognoza")
def ocena_prognoza(
    lat: float = Query(ge=-90, le=90),
    lon: float = Query(ge=-180, le=180),
    uzytkownik: Uzytkownik = Depends(aktualny_uzytkownik),
    db: Session = Depends(get_db),
):
    pomiary, aktualne = dane_dla_miejsca(db, lat, lon)
    if len(pomiary) == 0:
        raise HTTPException(status_code=503, detail="Brak danych - zewnetrzne API nie odpowiada")

    godziny = []
    najlepsza = None
    for p in pomiary:
        wynik, powody = oblicz_ocene(p, uzytkownik.ustawienia, uzytkownik.alergie)
        godzina = {"godzina": p.godzina, "ocena": wynik, "powody": powody}
        godziny.append(godzina)

        #najlepsza godzina tylko miedzy 6 a 22 - nie polecamy biegania o 3 w nocy
        if 6 <= p.godzina.hour <= 22:
            if najlepsza is None or wynik > najlepsza["ocena"]:
                najlepsza = godzina

    return {
        "aktualne": aktualne,
        "najlepsza": najlepsza,  #moze byc null, jak w 24h nie ma godziny 6-22 (raczej sie nie zdarzy)
        "godziny": godziny,
    }