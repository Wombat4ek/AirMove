from datetime import datetime, time
from typing import Literal
from fastapi import APIRouter, Depends, HTTPException
from pydantic import BaseModel, Field
from sqlalchemy.orm import Session
from app.auth import aktualny_uzytkownik
from app.connection import get_db
from app.models import Uzytkownik, Log, Ustawienia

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

#dane ktore aplikacja wysyla przy zmianie ustawien, ge = wieksze lub rowne, le = mniejsze lub rowne
class EdycjaUstawien(BaseModel):
    aktywnosc: Literal["bieganie", "rower", "spacer"] | None = None # narazie tylko 3 aktuwnosci zdefioniowane
    wrazliwosc_zimno: int | None = Field(default=None, ge=1, le=3)
    wrazliwosc_upal: int | None = Field(default=None, ge=1, le=3)
    # patryk dokłada mapowanie do częsci rozmuytej do aktywnosci !!!!

    #wagi - 0 nie wazne, 1 srednie/normalne, 2 - bardzo wazne
    smog: float | None = Field(default=None, ge=0, le=2)
    pylki: float | None = Field(default=None, ge=0, le=2)
    temperatura: float | None = Field(default=None, ge=0, le=2)
    wiatr: float | None = Field(default=None, ge=0, le=2)
    deszcz: float | None = Field(default=None, ge=0, le=2)
    dobra_pora: bool | None = None
    zle_warunki: bool | None = None
    prog_oceny: int | None = Field(default=None, ge=0, le=100)
    cisza_od: time | None = None  #godzina powiadomien
    cisza_do: time | None = None


#zamienia ustawienia z bazy na slownik dla aplikacji
def dane_ustawien(ustawienia: Ustawienia):
    return {
        "aktywnosc": ustawienia.aktywnosc,
        "wrazliwosc_zimno": ustawienia.wrazliwosc_zimno,
        "wrazliwosc_upal": ustawienia.wrazliwosc_upal,
        "smog": ustawienia.smog,
        "pylki": ustawienia.pylki,
        "temperatura": ustawienia.temperatura,
        "wiatr": ustawienia.wiatr,
        "deszcz": ustawienia.deszcz,
        "dobra_pora": ustawienia.dobra_pora,
        "zle_warunki": ustawienia.zle_warunki,
        "prog_oceny": ustawienia.prog_oceny,
        "cisza_od": ustawienia.cisza_od,
        "cisza_do": ustawienia.cisza_do,
    }


#ustawienia zalogowanego usera
@router.get("/ustawienia")
def moje_ustawienia(uzytkownik: Uzytkownik = Depends(aktualny_uzytkownik)):
    return dane_ustawien(uzytkownik.ustawienia)


#zapis ustawien - wrazie zmiany
@router.put("/ustawienia")
def edytuj_ustawienia(
    dane: EdycjaUstawien,
    uzytkownik: Uzytkownik = Depends(aktualny_uzytkownik),
    db: Session = Depends(get_db),
):
    ustawienia = uzytkownik.ustawienia

    # model_dump(exclude_unset=True) = slownik tylko z polami, ktore aplikacja wyslala
    # np. {"pylki": 2.0, "aktywnosc": "rower"} - nie rusza pozostalych ustawien
    zmiany = dane.model_dump(exclude_unset=True)

    # wpisujemy do ustawien kazde pole, ktore przyslala aplikacja (setattr = ustawienia.<nazwa> = wartosc)
    for nazwa in zmiany:
        wartosc = zmiany[nazwa]
        if wartosc is None:
            continue  # null = bez zmian
        setattr(ustawienia, nazwa, wartosc)

    #wpis do logow - w szczegolach co dokladnie zmieniono
    log = Log(
        uzytkownik_id=uzytkownik.id,
        email=uzytkownik.email,
        akcja="zmiana_ustawien",
        szczegoly=str(zmiany),
        czas=datetime.now(),
    )
    db.add(log)
    db.commit()

    return dane_ustawien(ustawienia)