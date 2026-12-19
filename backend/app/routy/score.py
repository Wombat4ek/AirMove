import requests
from fastapi import APIRouter, Depends, Query, HTTPException
from sqlalchemy.orm import Session

from app.auth import aktualny_uzytkownik
from app.connection import get_db
from app.models import Uzytkownik, Pomiar
from app.data.download_data import dane_dla_miejsca, aktualna_godzina
from app.data.forecast_days import pobierz_prognoze_dni, nazwa_dnia, opis_pogody, albo_zero, PYLKI
from app.fuzzy.grade import oblicz_ocene

router = APIRouter(prefix="/ocena", tags=["ocena"])

#ponizej tej oceny dzien jest slaby i nie polecamy zadnej godziny
PROG_SLABEGO_DNIA = 50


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


#prognoza na 5 dni - ocena dnia to ocena najlepszej godziny miedzy 6 a 22
@router.get("/dni")
def ocena_dni(
    lat: float = Query(ge=-90, le=90),
    lon: float = Query(ge=-180, le=180),
    uzytkownik: Uzytkownik = Depends(aktualny_uzytkownik),
):
    try:
        godziny, dni = pobierz_prognoze_dni(lat, lon)
    except requests.RequestException:
        raise HTTPException(status_code=503, detail="Brak danych - zewnetrzne API nie odpowiada")

    teraz = aktualna_godzina()
    dzis = teraz.date()
    wynik_dni = []

    for dzien in dni:
        #godziny tego dnia od 6 do 22, z dzisiaj tylko te ktore jeszcze nie minely
        godziny_dnia = []
        for g in godziny:
            if g["godzina"].date() == dzien["data"] and 6 <= g["godzina"].hour <= 22 and g["godzina"] >= teraz:
                godziny_dnia.append(g)
        if len(godziny_dnia) == 0:
            continue  #np. dzisiaj po 22 nie ma juz czego pokazac

        najlepsza = None
        oceny_godzin = []
        pm25_max = None
        for g in godziny_dnia:
            #pomiar tylko do policzenia oceny, nie zapisujemy go w bazie
            dane = dict(g)
            dane["pm25"] = albo_zero(g["pm25"])
            dane["pm10"] = albo_zero(g["pm10"])
            pomiar = Pomiar(**dane)
            wynik, powody = oblicz_ocene(pomiar, uzytkownik.ustawienia, uzytkownik.alergie)

            oceny_godzin.append({"godzina": g["godzina"].strftime("%H:00"), "ocena": wynik})
            if najlepsza is None or wynik > najlepsza["ocena"]:
                najlepsza = {"godzina": g["godzina"].strftime("%H:00"), "ocena": wynik, "powody": powody}

            if g["pm25"] is not None and (pm25_max is None or g["pm25"] > pm25_max):
                pm25_max = g["pm25"]

        #najgorszy pylek tylko sposrod alergii usera
        najgorszy_pylek = None
        najwiecej = 0
        for alergia in uzytkownik.alergie:
            kolumna = PYLKI.get(alergia.klucz_api)
            if kolumna is None:
                continue
            for g in godziny_dnia:
                if g[kolumna] > najwiecej:
                    najwiecej = g[kolumna]
                    najgorszy_pylek = alergia.nazwa

        #slaby dzien - nie polecamy zadnej godziny
        najlepsza_godzina = None
        if najlepsza["ocena"] >= PROG_SLABEGO_DNIA:
            najlepsza_godzina = najlepsza["godzina"]

        pm25 = None
        if pm25_max is not None:
            pm25 = round(pm25_max)

        opis, ikona = opis_pogody(dzien["kod"])
        wynik_dni.append({
            "data": dzien["data"],
            "dzien": nazwa_dnia(dzien["data"], dzis),
            "opis": opis,
            "ikona": ikona,
            "temp_max": round(dzien["temp_max"]),
            "temp_min": round(dzien["temp_min"]),
            "ocena": najlepsza["ocena"],
            "najlepsza_godzina": najlepsza_godzina,
            "szansa_deszczu": round(dzien["szansa_deszczu"]),
            "wiatr_max": round(dzien["wiatr_max"]),
            "pm25": pm25,
            "najgorszy_pylek": najgorszy_pylek,
            "powody": najlepsza["powody"],
            "godziny": oceny_godzin,
        })

    return {"dni": wynik_dni}