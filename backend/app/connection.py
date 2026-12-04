import os
from dotenv import load_dotenv
from sqlalchemy import create_engine
from sqlalchemy.orm import sessionmaker

#wczytanie pliku .env by haslo do bazy nie bylo w kodzie
load_dotenv()
DATABASE_URL = os.getenv("DATABASE_URL")

#polaczenie z posgre - jest uzywane przez wszystkie ednpointy
engine = create_engine(DATABASE_URL)

#tworzenie sesji
SessionLocal = sessionmaker(bind=engine)


#funkcja - ednpointy dostaja sesje, ktora ta funkcja tworzy, a po zapytaniu sesja sama sie zamyka
def get_db():
    db = SessionLocal()
    try:
        yield db  # yield da sesja dla endpointu i poczeka az skonczy
    finally:
        db.close() #zamkniecie polaczenia