from fastapi import FastAPI, Depends
from sqlalchemy import text
from sqlalchemy.orm import Session

from app.connection import get_db

#ttorze aplikacje ffast api - serwer
app = FastAPI(title="AirMove API")


#sprawczenie czy serwer dziala
@app.get("/")
def start():
    return {"status": "ok"}


#test polaczenia serwera z baza
# Depends(get_db) = fastapi sam wywola get_db i da gotowa sesje do bazy
@app.get("/test-bazy")
def test_bazy(db: Session = Depends(get_db)):

    #zliczenie liczby alergi w bazie
    wynik = db.execute(text("SELECT count(*) FROM alergie")).scalar()
    return {"liczba_alergii": wynik}