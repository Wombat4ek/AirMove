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
    cisza_od = Column(Time)
    cisza_do = Column(Time)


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