from datetime import time
from sqlalchemy import Column, Integer, String, Float, Boolean, Time, Text, DateTime, ForeignKey, Table
from sqlalchemy.orm import declarative_base, relationship

#base to rodzic a dzieci dziedzicza po nim i tworza modele w bazie danej tabeli
Base = declarative_base()

#tabela posrednia - nic do niej nie dodaje bo program sam ja obsluzy
uzytkownicy_alergie = Table(
    "uzytkownicy_alergie",
    Base.metadata,
    Column("uzytkownik_id", Integer, ForeignKey("uzytkownicy.id", ondelete="CASCADE"), primary_key=True),
    Column("alergia_id", Integer, ForeignKey("alergie.id", ondelete="CASCADE"), primary_key=True),
)

#nazwa 1:1 z posgre bo inazej nie zadziala
class Uzytkownik(Base):
    __tablename__ = "uzytkownicy"

    id = Column(Integer, primary_key=True)
    firebase_uid = Column(String, unique=True, nullable=False)
    imie = Column(String, nullable=False)
    email = Column(String, unique=True, nullable=False)
    telefon = Column(String)
    rola = Column(String, nullable=False, default="user")
    ostatnio_aktywny = Column(DateTime)
    utworzono = Column(DateTime)

    #to daje od razu ustawienia danego uzytkownika bez ciaglego pisania zapytania - sqlalchemy
    #sam wykonuje zapytanie do bazy, kiedy odwoluje sie do uzytkownik.ustawienia
    ustawienia = relationship("Ustawienia", uselist=False, cascade="all, delete-orphan", passive_deletes=True)

    #sprawdzenie alergii uzytkownika
    alergie = relationship("Alergia", secondary=uzytkownicy_alergie, passive_deletes=True)


class Ustawienia(Base):
    __tablename__ = "ustawienia"

    #polaczenie ustawien z kluczem uzytkownika - rozpoznanie ustawien po id uzytkownika, 1 uzytkownik to 1 wiersz
    uzytkownik_id = Column(Integer, ForeignKey("uzytkownicy.id", ondelete="CASCADE"), primary_key=True)
    aktywnosc = Column(String, default="bieganie")
    wrazliwosc_zimno = Column(Integer, default=2)
    wrazliwosc_upal = Column(Integer, default=2)
    smog = Column(Float, default=1.0)
    pylki = Column(Float, default=1.0)
    temperatura = Column(Float, default=1.0)
    wiatr = Column(Float, default=1.0)
    deszcz = Column(Float, default=1.0)
    dobra_pora = Column(Boolean, default=True)
    zle_warunki = Column(Boolean, default=True)
    prog_oceny = Column(Integer, default=80)
    cisza_od = Column(Time, default=time(22, 0))  #bez tego ORM wpisuje NULL zamiast DEFAULT z AirMove.sql
    cisza_do = Column(Time, default=time(7, 0))


class Alergia(Base):
    __tablename__ = "alergie"

    id = Column(Integer, primary_key=True)
    nazwa = Column(String, unique=True, nullable=False)
    klucz_api = Column(String, nullable=False)


class Log(Base):
    __tablename__ = "logi"

    id = Column(Integer, primary_key=True)

    #SET NULL - po usunieciu usera log zostaje, tylko to pole robi sie puste
    uzytkownik_id = Column(Integer, ForeignKey("uzytkownicy.id", ondelete="SET NULL"))
    email = Column(String)
    akcja = Column(String)
    szczegoly = Column(Text)
    czas = Column(DateTime)


class StacjaPomiarowa(Base):
    __tablename__ = "stacje_pomiarowe"

    #id stacji z GIOS
    id = Column(Integer, primary_key=True, autoincrement=False)
    nazwa = Column(String)
    lat = Column(Float)
    lon = Column(Float)

class Pomiar(Base):
    __tablename__ = "pomiary"

    id = Column(Integer, primary_key=True)
    lat = Column(Float, nullable=False)  #zaokraglone do 0.1 (ok. 10 km)
    lon = Column(Float, nullable=False)
    stacja_id = Column(Integer, ForeignKey("stacje_pomiarowe.id", ondelete="SET NULL"))
    godzina = Column(DateTime, nullable=False)
    pm25 = Column(Float)
    pm10 = Column(Float)
    pylki_brzoza = Column(Float)
    pylki_olcha = Column(Float)
    pylki_trawy = Column(Float)
    pylki_bylica = Column(Float)
    pylki_ambrozja = Column(Float)
    pylki_oliwka = Column(Float)
    temp_odczuwalna = Column(Float)
    wiatr = Column(Float)
    szansa_deszczu = Column(Integer)
    pobrano = Column(DateTime)

class UlubioneMiejsce(Base):
    __tablename__ = "ulubione_miejsca"

    id = Column(Integer, primary_key=True)
    uzytkownik_id = Column(Integer, ForeignKey("uzytkownicy.id", ondelete="CASCADE"), nullable=False)
    nazwa = Column(String, nullable=False)  #np. Dom, Praca, Park
    lat = Column(Float, nullable=False)
    lon = Column(Float, nullable=False)
    powiadomienia = Column(Boolean, default=True)  #czy wysylac powiadomienia dla tego miejsca

#jedno urzadzenie na konto - token fcm, na ktory firebase wysyla powiadomienia
class Urzadzenie(Base):
    __tablename__ = "urzadzenia"

    uzytkownik_id = Column(Integer, ForeignKey("uzytkownicy.id", ondelete="CASCADE"), primary_key=True)
    fcm_token = Column(String, nullable=False)
    ostatnio_aktywne = Column(DateTime)

    #z urzadzenia od razu dostaje usera, a przez niego jego ustawienia i alergie - potrzebne do powiadomien kiedy ma wyjsc a kiedy nie
    uzytkownik = relationship("Uzytkownik")


#historia wyslanych powiadomien
class Powiadomienie(Base):
    __tablename__ = "powiadomienia"

    id = Column(Integer, primary_key=True)
    uzytkownik_id = Column(Integer, ForeignKey("uzytkownicy.id", ondelete="CASCADE"), nullable=False)
    typ = Column(String)  # dobra_pora, zle_warunki, konto albo test
    wyslano = Column(DateTime)
    tytul = Column(String)
    tresc = Column(String)
    przeczytane = Column(Boolean, default=False)  #false = kropka na dzwonku

#wyjscia usera - aktywnosc, kiedy, jak dlugo i jaka byla ocena
class WpisDziennika(Base):
    __tablename__ = "dziennik_aktywnosci"

    id = Column(Integer, primary_key=True)
    uzytkownik_id = Column(Integer, ForeignKey("uzytkownicy.id", ondelete="CASCADE"), nullable=False)
    aktywnosc = Column(String)
    start = Column(DateTime)
    czas_min = Column(Integer)
    ocena = Column(Integer)
    lat = Column(Float)
    lon = Column(Float)