from fastapi import FastAPI, Depends
from sqlalchemy import text
from sqlalchemy.orm import Session
from app.models import Alergia
from app.connection import get_db
from app.routy import account, dev, admin, data_routes, score, notifications, places, journal_activity
from contextlib import asynccontextmanager
from app.data.schedule import harmonogram

#harmonogram startuje razem z serwerem i zatrzymuje sie przy jego wylaczeniu
@asynccontextmanager
async def lifespan(app):
    harmonogram.start()
    yield
    harmonogram.shutdown()

#tworze aplikacje fast api - serwer
app = FastAPI(title="AirMove API", lifespan=lifespan)

#podpinam endpointy z routy/account.py do serwera - bez tego /konto/... nie dziala
app.include_router(account.router)

#rout do testow potem to usunac jak aplikacja bedzie dzialac - to jest podpinanie tokenu recznie by sprawdzic czy dziala
app.include_router(dev.router)

#podpiecie routow admina
app.include_router(admin.router)

#podpiecie endpointow z gios i open meteo
app.include_router(data_routes.router)

#ocena warunkow (fuzzy)
app.include_router(score.router)

#powiadomienia push
app.include_router(notifications.router)

#ulubione miejsca
app.include_router(places.router)

#dziennik aktywnosci
app.include_router(journal_activity.router)

#sprawdzenie czy serwer dziala
@app.get("/")
def start():
    return {"status": "ok"}


#test polaczenia serwera z baza
#Depends(get_db) = fastapi sam wywola get_db i da gotowa sesje do bazy
@app.get("/test-bazy")
def test_bazy(db: Session = Depends(get_db)):

    #zliczenie liczby alergi w bazie
    wynik = db.execute(text("SELECT count(*) FROM alergie")).scalar()
    return {"liczba_alergii": wynik}



#test modeli - pobranie alergii
@app.get("/test-modeli")
def test_modeli(db: Session = Depends(get_db)):
    alergie = db.query(Alergia).all()  #to samo co SELECT * FROM alergie
    wynik = []
    for a in alergie:
        wynik.append(a.nazwa)
    return {"alergie": wynik}