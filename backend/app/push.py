from datetime import timedelta
from firebase_admin import messaging

from app.data.download_data import dane_dla_miejsca, teraz_pl
from app.fuzzy.grade import oblicz_ocene
from app.models import Urzadzenie, UlubioneMiejsce, Powiadomienie

PROG_ZLYCH_WARUNKOW = 50  #ponizej tej oceny przychodzi ostrzezenie
PRZERWA_GODZIN = 6        #ten sam typ powiadomienia max raz na 6 godzin


#wysyla jedno powiadomienie na telefon przez firebase
def wyslij_push(token, tytul, tresc):
    wiadomosc = messaging.Message(
        notification=messaging.Notification(title=tytul, body=tresc),
        token=token,
    )
    messaging.send(wiadomosc)

#zapisuje powiadomienie w historii (dzwonek w aplikacji) i wysyla je na telefon, jak user ma zapisane urzadzenie
def zapisz_i_wyslij(db, uzytkownik_id, typ, tytul, tresc):
    db.add(Powiadomienie(
        uzytkownik_id=uzytkownik_id,
        typ=typ,
        tytul=tytul,
        tresc=tresc,
        przeczytane=False,
        wyslano=teraz_pl(),
    ))

    urzadzenie = db.get(Urzadzenie, uzytkownik_id)
    if urzadzenie is not None:
        try:
            wyslij_push(urzadzenie.fcm_token, tytul, tresc)
        except messaging.UnregisteredError:
            db.delete(urzadzenie)  #token wygasl - usuwa tylko zapisany token z bazy, konto zostaje
        except Exception as blad:
            print("push: nie udalo sie wyslac -", blad)

    db.commit()

#czy godzina wypada w ciszy nocnej usera
def w_ciszy(godzina, od, do):
    if od is None or do is None:
        return False
    if od <= do:
        return od <= godzina < do         #np. 13:00-15:00
    return godzina >= od or godzina < do  #przez polnoc, np. 22:00-07:00


#czy w ostatnich 6 godzinach user dostal juz powiadomienie tego typu
def niedawno_wyslane(db, uzytkownik_id, typ):
    granica = teraz_pl() - timedelta(hours=PRZERWA_GODZIN)
    ile = db.query(Powiadomienie).filter(
        Powiadomienie.uzytkownik_id == uzytkownik_id,
        Powiadomienie.typ == typ,
        Powiadomienie.wyslano >= granica,
    ).count()
    return ile > 0


#odpalane co godzine z harmonogramu - sprawdza ulubione miejsca kazdego usera z telefonem
def sprawdz_powiadomienia(db):
    wyslane = 0
    for urzadzenie in db.query(Urzadzenie).all():
        uzytkownik = urzadzenie.uzytkownik
        ustawienia = uzytkownik.ustawienia

        if w_ciszy(teraz_pl().time(), ustawienia.cisza_od, ustawienia.cisza_do):
            continue  #cisza nocna - nic nie wysyla

        miejsca = db.query(UlubioneMiejsce).filter(
            UlubioneMiejsce.uzytkownik_id == uzytkownik.id,
            UlubioneMiejsce.powiadomienia == True,  #tylko miejsca z wlaczonymi powiadomieniami
        ).all()

        for miejsce in miejsca:
            pomiary, aktualne = dane_dla_miejsca(db, miejsce.lat, miejsce.lon)
            if len(pomiary) == 0 or not aktualne:
                continue  #nie powiadamia na podstawie starych danych

            ocena, powody = oblicz_ocene(pomiary[0], ustawienia, uzytkownik.alergie)

            typ = None
            if ustawienia.dobra_pora and ocena >= ustawienia.prog_oceny:
                typ = "dobra_pora"
                tytul = "Dobra pora na " + ustawienia.aktywnosc + "!"
                tresc = miejsce.nazwa + ": ocena " + str(ocena) + "/100"
            elif ustawienia.zle_warunki and ocena < PROG_ZLYCH_WARUNKOW:
                typ = "zle_warunki"
                tytul = "Nie najlepsza pora na " + ustawienia.aktywnosc
                tresc = miejsce.nazwa + ": złe warunki, ocena " + str(ocena) + "/100"
                if len(powody) > 0:
                    tresc = tresc + ", najbardziej obniza: " + powody[0]["czynnik"]

            if typ is None or niedawno_wyslane(db, uzytkownik.id, typ):
                continue

            zapisz_i_wyslij(db, uzytkownik.id, typ, tytul, tresc)
            wyslane = wyslane + 1
            break  #jedno powiadomienie na usera na raz, nawet jak ma kilka miejsc

    return wyslane