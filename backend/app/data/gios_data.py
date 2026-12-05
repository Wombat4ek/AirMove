import math
import requests

from app.models import StacjaPomiarowa

ADRES_GIOS = "https://api.gios.gov.pl/pjp-api/v1/rest"


#pobiera liste wszystkich stacji GIOS i zapisuje/aktualizuje je w tabeli stacje_pomiarowe
#GIOS zwraca stacje po stronach!!
def pobierz_stacje(db):
    strona = 0
    while True:
        odpowiedz = requests.get(
            ADRES_GIOS + "/station/findAll",
            params={"page": strona, "size": 500},
            timeout=20,
        )
        odpowiedz.raise_for_status() #jak GIOS zwroci blad, to od razu wyjatek
        dane = odpowiedz.json()

        for s in dane["Lista stacji pomiarowych"]:
            id_stacji = int(s["Identyfikator stacji"])

            #jak stacja juz jest w bazie - aktualizuje, jak nie ma - dodaje
            stacja = db.get(StacjaPomiarowa, id_stacji)
            if stacja is None:
                stacja = StacjaPomiarowa(id=id_stacji)
                db.add(stacja)
            stacja.nazwa = s["Nazwa stacji"]
            stacja.lat = float(s["WGS84 φ N"])
            stacja.lon = float(s["WGS84 λ E"])

        strona = strona + 1
        if strona >= dane.get("totalPages", 1):
            break

    db.commit()


#odleglosc w km miedzy dwoma punktami na kuli ziemskiej (wzor haversine)
def odleglosc_km(lat1, lon1, lat2, lon2):
    r = 6371  #promien ziemi w km
    dlat = math.radians(lat2 - lat1)
    dlon = math.radians(lon2 - lon1)
    a = math.sin(dlat / 2) ** 2 + math.cos(math.radians(lat1)) * math.cos(math.radians(lat2)) * math.sin(dlon / 2) ** 2
    return 2 * r * math.asin(math.sqrt(a))


#szuka stacji GIOS najblizej podanego punktu
def najblizsza_stacja(db, lat, lon):
    najblizsza = None
    najmniejsza = None
    for stacja in db.query(StacjaPomiarowa).all():
        odl = odleglosc_km(lat, lon, stacja.lat, stacja.lon)
        if najmniejsza is None or odl < najmniejsza:
            najmniejsza = odl
            najblizsza = stacja
    return najblizsza, najmniejsza


#bierze najnowszy pomiar PM10 i PM2.5 ze stacji (None jak stacja tego nie mierzy)
def pm_ze_stacji(id_stacji):
    wynik = {"pm10": None, "pm25": None}

    #najpierw lista czujnikow (stanowisk) na stacji - kazdy mierzy jedna rzecz
    odpowiedz = requests.get(ADRES_GIOS + "/station/sensors/" + str(id_stacji), timeout=20)
    odpowiedz.raise_for_status()
    czujniki = odpowiedz.json()["Lista stanowisk pomiarowych dla podanej stacji"]

    for czujnik in czujniki:
        wzor = czujnik["Wskaźnik - wzór"] #np. "PM10", "PM2.5", "NO2"
        if wzor == "PM10":
            klucz = "pm10"
        elif wzor == "PM2.5":
            klucz = "pm25"
        else:
            continue  #pomija inne czujniki

        #dane z czujnika - lista od najnowszych, ostatnie godziny moga byc puste dlatego null
        dane = requests.get(ADRES_GIOS + "/data/getData/" + str(czujnik["Identyfikator stanowiska"]), timeout=20)
        dane.raise_for_status()
        for pomiar in dane.json()["Lista danych pomiarowych"]:
            if pomiar["Wartość"] is not None:
                wynik[klucz] = pomiar["Wartość"]
                break  #znalazno najnowszy nie pusty pomiar

    return wynik