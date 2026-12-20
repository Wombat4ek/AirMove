from datetime import time
from app.data.download_data import teraz_pl
from typing import Literal
from fastapi import APIRouter, Depends, HTTPException
from pydantic import BaseModel, Field
from sqlalchemy.orm import Session
from app.auth import aktualny_uzytkownik
from app.connection import get_db
from app.models import Uzytkownik, Log, Ustawienia, Alergia
from firebase_admin import auth as firebase_auth
from app.push import zapisz_i_wyslij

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
    # imie - nie moze byc puste ani dluzsze niz 50 znakow
    if dane.imie is not None:
        imie = dane.imie.strip()  # strip = usuwa spacje z poczatku i konca
        if imie == "":
            raise HTTPException(status_code=400, detail="Imie nie moze byc puste")
        if len(imie) > 50:
            raise HTTPException(status_code=400, detail="Imie moze miec maksymalnie 50 znakow")
        uzytkownik.imie = imie

    # telefon - pusty tekst usuwa numer, inaczej 9-15 cyfr, moze byc + na poczatku
    if dane.telefon is not None:
        numer = dane.telefon.replace(" ", "").replace("-", "")  # "500 200-100" -> "500200100"
        if numer == "":
            uzytkownik.telefon = None
        else:
            cyfry = numer
            if numer.startswith("+"):
                cyfry = numer[1:]
            if not cyfry.isdigit() or len(cyfry) < 9 or len(cyfry) > 15:
                raise HTTPException(status_code=400, detail="Nieprawidlowy numer telefonu")
            uzytkownik.telefon = numer

    #zapis w logach co sie stalo
    log = Log(
        uzytkownik_id=uzytkownik.id,
        email=uzytkownik.email,
        akcja="zmiana_danych",
        szczegoly="imie: " + str(uzytkownik.imie) + ", telefon: " + str(uzytkownik.telefon),
        czas=teraz_pl(),
    )
    db.add(log)
    db.commit()  # commit zapisuje zmiany w bazie

    # powiadomienie w aplikacji i na telefonie o zmianie danych
    zapisz_i_wyslij(db, uzytkownik.id, "konto", "Zmiana danych konta", "Twoje dane konta zostaly zmienione")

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
        czas=teraz_pl(),
    )
    db.add(log)
    db.commit()

    return dane_ustawien(ustawienia)


#aplikacja wysyla liste zaznaczonych alergii
class EdycjaAlergii(BaseModel):
    alergie: list[int]


#informacje o alergiach uzytkownika
@router.get("/alergie")
def moje_alergie(
    uzytkownik: Uzytkownik = Depends(aktualny_uzytkownik),
    db: Session = Depends(get_db),
):
    #zbiera alergie
    moje_id = []
    for a in uzytkownik.alergie:
        moje_id.append(a.id)

    #sprawdza jaka alergie ma uzytkownik
    wynik = []
    for a in db.query(Alergia).all():
        wynik.append({"id": a.id, "nazwa": a.nazwa, "wybrana": a.id in moje_id})
    return wynik


#zapis alergii usera po wypelnieniu w aplikacji
@router.put("/alergie")
def edytuj_alergie(
    dane: EdycjaAlergii,
    uzytkownik: Uzytkownik = Depends(aktualny_uzytkownik),
    db: Session = Depends(get_db),
):
    nowe = []
    for id_alergii in dane.alergie:
        alergia = db.query(Alergia).filter(Alergia.id == id_alergii).first()
        #zabezpieczenie przed nieprawidlowym id alergii
        if alergia is None:
            raise HTTPException(status_code=404, detail="Nie ma alergii o id " + str(id_alergii))
        #dodawanie alergii tylko raz w przypadku gdyby wyslala nawet przypadkiem 2 razy
        if alergia not in nowe:
            nowe.append(alergia)

    #usuwa stare i dodaje nowe wiersze do tabeli
    uzytkownik.alergie = nowe

    nazwy = []
    for a in nowe:
        nazwy.append(a.nazwa)
    log = Log(
        uzytkownik_id=uzytkownik.id,
        email=uzytkownik.email,
        akcja="zmiana_alergii",
        szczegoly=", ".join(nazwy),  #np. "Brzoza, Trawy"
        czas=teraz_pl(),
    )
    db.add(log)
    db.commit()

    return moje_alergie(uzytkownik, db)

#apka wola to po zmianie hasla w firebase
@router.post("/haslo")
def haslo_zmienione(
    uzytkownik: Uzytkownik = Depends(aktualny_uzytkownik),
    db: Session = Depends(get_db),
):
    log = Log(
        uzytkownik_id=uzytkownik.id,
        email=uzytkownik.email,
        akcja="zmiana_hasla",
        szczegoly="haslo zmienione w aplikacji",
        czas=teraz_pl(),
    )
    db.add(log)
    db.commit()

    zapisz_i_wyslij(db, uzytkownik.id, "konto", "Zmiana hasła", "Hasło do Twojego konta zostało zmienione")

    return {"komunikat": "Zapisano zmiane hasla"}


#usuniecie konta z bazy i firebase
@router.delete("/ja")
def usun_konto(
    uzytkownik: Uzytkownik = Depends(aktualny_uzytkownik),
    db: Session = Depends(get_db),
):
    #zapamietanie uid, po usuniuciu aplikacja zapomni
    uid = uzytkownik.firebase_uid

    #log bez uzytkownik_id tylko z emailem
    log = Log(
        uzytkownik_id=None,
        email=uzytkownik.email,
        akcja="usuniecie_konta",
        szczegoly="konto usuniete przez uzytkownika",
        czas=teraz_pl(),
    )
    db.add(log)

    #usuniecue uzytkownika
    db.delete(uzytkownik)
    db.commit()

    #usuwanie z firebase
    firebase_auth.delete_user(uid)

    return {"komunikat": "Konto zostalo usuniete"}