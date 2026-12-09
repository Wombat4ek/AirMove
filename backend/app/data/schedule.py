from datetime import timedelta

from apscheduler.schedulers.background import BackgroundScheduler

from app.connection import SessionLocal
from app.data.download_data import dane_dla_miejsca, teraz_pl, zaokraglij
from app.models import Pomiar, UlubioneMiejsce
from app.push import sprawdz_powiadomienia


#co godzine odswieza dane dla wszystkich miejsc, z ktorych ktos korzysta
#harmonogram dziala w tle, poza zapytaniem z aplikacji - dlatego sam otwiera i zamyka sesje do bazy
def odswiez_wszystkie_miejsca():
    db = SessionLocal()
    try:
        miejsca = []

        #miejsca, o ktore ktos pytal w ostatniej dobie
        dobe_temu = teraz_pl() - timedelta(hours=24)
        uzywane = db.query(Pomiar.lat, Pomiar.lon).filter(Pomiar.pobrano >= dobe_temu).distinct().all()
        for lat, lon in uzywane:
            if (lat, lon) not in miejsca:
                miejsca.append((lat, lon))

        #ulubione miejsca userow
        for miejsce in db.query(UlubioneMiejsce).all():
            punkt = (zaokraglij(miejsce.lat), zaokraglij(miejsce.lon))
            if punkt not in miejsca:
                miejsca.append(punkt)

        #odswiezamy kazde miejsce - dane_dla_miejsca sama nie pyta API, jak dane z tej godziny juz sa
        for lat, lon in miejsca:
            try:
                dane_dla_miejsca(db, lat, lon)
            except Exception as blad:
                db.rollback()  #jedno miejsce sie nie udalo - nie blokuje reszty i przechodzi dalej
                print("harmonogram: nie udalo sie odswiezyc", lat, lon, "-", blad)

        #sprzatanie - pomiary starsze niz 2 dni nie sa juz potrzebne
        dwa_dni_temu = teraz_pl() - timedelta(days=2)
        db.query(Pomiar).filter(Pomiar.godzina < dwa_dni_temu).delete()
        db.commit()

        print("harmonogram: odswiezono", len(miejsca), "miejsc")

        #po odswiezeniu danych - sprawdzamy, czy komus wyslac powiadomienie
        try:
            ile = sprawdz_powiadomienia(db)
            print("harmonogram: wyslano", ile, "powiadomien")
        except Exception as blad:
            db.rollback()
            print("harmonogram: blad przy powiadomieniach -", blad)

        return len(miejsca)
    finally:
        db.close()


#harmonogram dziala w tle obok serwera; 10 minut po pelnej godzinie, bo GIOS wystawia pomiary z malym opoznieniem
harmonogram = BackgroundScheduler(timezone="Europe/Warsaw")
harmonogram.add_job(odswiez_wszystkie_miejsca, "cron", minute=10)