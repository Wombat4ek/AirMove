#testy oceny rozmytej z app/fuzzy/grade.py - nie potrzebuja bazy, dockera ani internetu
#uruchomienie z folderu backend: python -m unittest discover tests

import random
import unittest
from types import SimpleNamespace

from app.fuzzy.grade import oblicz_ocene

CZYNNIKI = {"smog", "pylki", "temperatura", "wiatr", "deszcz"}
AKTYWNOSCI = ("bieganie", "rower", "spacer")


#idealne warunki - kazdy test zmienia tylko to, co sprawdza
def pomiar(**zmiany):
    dane = {
        "pm25": 5, "pm10": 10,
        "pylki_brzoza": 0, "pylki_olcha": 0, "pylki_trawy": 0,
        "pylki_bylica": 0, "pylki_ambrozja": 0, "pylki_oliwka": 0,
        "temp_odczuwalna": 15, "wiatr": 5, "szansa_deszczu": 0,
    }
    dane.update(zmiany)
    return SimpleNamespace(**dane)


#domyslne ustawienia jak w models.py, tylko aktywnosc spacer
def ustawienia(**zmiany):
    dane = {
        "aktywnosc": "spacer", "wrazliwosc_zimno": 2, "wrazliwosc_upal": 2,
        "smog": 1.0, "pylki": 1.0, "temperatura": 1.0, "wiatr": 1.0, "deszcz": 1.0,
    }
    dane.update(zmiany)
    return SimpleNamespace(**dane)


def alergie(*nazwy):
    return [SimpleNamespace(nazwa=nazwa) for nazwa in nazwy]


def ocena(p=None, u=None, a=None):
    return oblicz_ocene(p or pomiar(), u or ustawienia(), a or [])


class TestOcenyRozmytej(unittest.TestCase):

    def test_idealne_warunki_daja_100_bez_powodow(self):
        for aktywnosc in AKTYWNOSCI:
            self.assertEqual(ocena(u=ustawienia(aktywnosc=aktywnosc)), (100, []))

    def test_format_wyniku_jak_w_wersji_tymczasowej(self):
        wynik, powody = ocena(pomiar(pm25=60, wiatr=40, szansa_deszczu=70, temp_odczuwalna=-8))
        self.assertIsInstance(wynik, int)
        self.assertTrue(0 <= wynik <= 100)
        for powod in powody:
            self.assertEqual(set(powod), {"czynnik", "obnizenie"})
            self.assertIn(powod["czynnik"], CZYNNIKI)
            self.assertIsInstance(powod["obnizenie"], int)
            self.assertGreater(powod["obnizenie"], 0)
        obnizenia = [powod["obnizenie"] for powod in powody]
        self.assertEqual(obnizenia, sorted(obnizenia, reverse=True))

    def test_suma_obnizen_rowna_sie_stracie_oceny(self):
        losowe = random.Random(1)

        #polowa czynnikow idealna, reszta losowa - wtedy oceny wychodza z calego zakresu 0-100
        def czasem(idealna, od, do):
            return idealna if losowe.random() < 0.5 else losowe.uniform(od, do)

        for _ in range(1000):
            p = pomiar(
                pm25=czasem(5, 0, 150), pm10=czasem(10, 0, 200),
                pylki_brzoza=czasem(0, 0, 150), temp_odczuwalna=czasem(15, -25, 40),
                wiatr=czasem(5, 0, 70), szansa_deszczu=round(czasem(0, 0, 100)),
            )
            u = ustawienia(aktywnosc=losowe.choice(AKTYWNOSCI), smog=losowe.uniform(0, 2))
            wynik, powody = ocena(p, u, alergie("Brzoza"))
            self.assertEqual(sum(powod["obnizenie"] for powod in powody), 100 - wynik)

    def test_gorsze_warunki_nigdy_nie_podnosza_oceny(self):
        #kazdy czynnik pogarszamy krok po kroku - ocena moze tylko spadac albo stac w miejscu
        pogarszanie = {
            "pm25": range(0, 301, 2),
            "pm10": range(0, 301, 2),
            "pylki_brzoza": range(0, 301, 2),
            "wiatr": range(0, 101),
            "szansa_deszczu": range(0, 101),
            "temp_odczuwalna": range(15, 46),  #coraz cieplej
        }
        tla = [{}, {"pm25": 45, "wiatr": 25, "szansa_deszczu": 35, "temp_odczuwalna": 2}]
        for aktywnosc in AKTYWNOSCI:
            for tlo in tla:
                for pole, wartosci in pogarszanie.items():
                    self.sprawdz_spadek(pole, wartosci, tlo, aktywnosc)
                self.sprawdz_spadek("temp_odczuwalna", range(15, -31, -1), tlo, aktywnosc)  #coraz zimniej

    def sprawdz_spadek(self, pole, wartosci, tlo, aktywnosc):
        poprzednia = 100
        for wartosc in wartosci:
            p = pomiar(**{**tlo, pole: wartosc})
            wynik, _ = ocena(p, ustawienia(aktywnosc=aktywnosc), alergie("Brzoza"))
            self.assertLessEqual(wynik, poprzednia, f"{pole}={wartosc}, tlo={tlo}, {aktywnosc}")
            poprzednia = wynik

    def test_jeden_bardzo_zly_czynnik_wystarczy_na_zle_warunki(self):
        wynik, powody = ocena(pomiar(pm25=150))
        self.assertLess(wynik, 50)  #ponizej 50 przychodzi powiadomienie o zlych warunkach
        self.assertEqual(powody[0]["czynnik"], "smog")

    def test_kilka_srednich_czynnikow_obniza_bardziej_niz_jeden(self):
        jeden, _ = ocena(pomiar(pm25=55))
        dwa, _ = ocena(pomiar(pm25=55, szansa_deszczu=50))
        trzy, _ = ocena(pomiar(pm25=55, szansa_deszczu=50, wiatr=30))
        self.assertGreater(jeden, dwa)
        self.assertGreater(dwa, trzy)

    def test_waga_0_wylacza_czynnik(self):
        self.assertEqual(ocena(pomiar(pm25=300), ustawienia(smog=0)), (100, []))

    def test_wieksza_waga_mocniej_obniza(self):
        normalnie, _ = ocena(pomiar(szansa_deszczu=50))
        bardzo_wazne, _ = ocena(pomiar(szansa_deszczu=50), ustawienia(deszcz=2))
        self.assertLess(bardzo_wazne, normalnie)

    def test_brak_danych_nie_obniza_oceny(self):
        puste = pomiar(pm25=None, pm10=None, pylki_brzoza=None, temp_odczuwalna=None, wiatr=None, szansa_deszczu=None)
        self.assertEqual(ocena(puste, a=alergie("Brzoza")), (100, []))

    def test_pylki_licza_sie_tylko_dla_uczulonych(self):
        duzo_brzozy = pomiar(pylki_brzoza=150)
        self.assertEqual(ocena(duzo_brzozy)[0], 100)                      #bez alergii
        self.assertEqual(ocena(duzo_brzozy, a=alergie("Trawy"))[0], 100)  #uczulony na cos innego
        wynik, powody = ocena(duzo_brzozy, a=alergie("Brzoza"))
        self.assertLess(wynik, 50)
        self.assertEqual(powody[0]["czynnik"], "pylki")

    def test_alergia_bez_kolumny_w_pomiarach_nie_wywala_bledu(self):
        self.assertEqual(ocena(a=alergie("Leszczyna"))[0], 100)

    def test_chlod_3_do_5_stopni_obniza_ocene(self):
        #zgloszenie z zespolu: przy 3-5 st. wychodzilo 100 - chlod ma obnizac ocene, ale nie za mocno
        for temperatura in (3, 4, 5):
            for aktywnosc in AKTYWNOSCI:
                wynik, powody = ocena(pomiar(temp_odczuwalna=temperatura), ustawienia(aktywnosc=aktywnosc))
                self.assertLess(wynik, 100)
                self.assertGreaterEqual(wynik, 60)
                self.assertEqual(powody[0]["czynnik"], "temperatura")

    def test_zakresy_ocen_uzgodnione_z_zespolem(self):
        #bieganie, domyslne wagi; podajemy tylko to, co w zgloszeniu (pm10 = brak danych, reszta idealna)
        przypadki = [
            ("15 st., wiatr 10, deszcz 0%, PM2.5 8",
             dict(temp_odczuwalna=15, wiatr=10, szansa_deszczu=0, pm25=8), [], 85, 100),
            ("2 st., wiatr 2, deszcz 88%, PM2.5 24 (Krakow)",
             dict(temp_odczuwalna=2, wiatr=2, szansa_deszczu=88, pm25=24), [], 30, 50),
            ("2 st., wiatr 5, deszcz 0%, PM2.5 10",
             dict(temp_odczuwalna=2, wiatr=5, szansa_deszczu=0, pm25=10), [], 60, 75),
            ("20 st., wiatr 5, deszcz 0%, PM2.5 60",
             dict(temp_odczuwalna=20, wiatr=5, szansa_deszczu=0, pm25=60), [], 30, 50),
            ("-10 st., wiatr 40, deszcz 80%, PM2.5 30",
             dict(temp_odczuwalna=-10, wiatr=40, szansa_deszczu=80, pm25=30), [], 0, 20),
            ("18 st., deszcz 0%, PM2.5 10, trawy 150, alergia na trawy",
             dict(temp_odczuwalna=18, szansa_deszczu=0, pm25=10, pylki_trawy=150), ["Trawy"], 20, 40),
            ("18 st., deszcz 0%, PM2.5 10, trawy 150, bez alergii",
             dict(temp_odczuwalna=18, szansa_deszczu=0, pm25=10, pylki_trawy=150), [], 80, 100),
        ]
        for opis, dane, uczulenia, od, do in przypadki:
            with self.subTest(opis):
                wynik, _ = ocena(pomiar(pm10=None, **dane), ustawienia(aktywnosc="bieganie"), alergie(*uczulenia))
                self.assertTrue(od <= wynik <= do, f"{opis}: wyszlo {wynik}, a ma byc {od}-{do}")

    def test_sama_szansa_deszczu_nie_zeruje_oceny(self):
        #szansa deszczu to prawdopodobienstwo, a nie ulewa - obniza, ale nigdy do zera
        for aktywnosc in AKTYWNOSCI:
            wynik, _ = ocena(pomiar(szansa_deszczu=100), ustawienia(aktywnosc=aktywnosc))
            self.assertGreaterEqual(wynik, 25, aktywnosc)

    def test_do_zera_tylko_gdy_kilka_zlych_czynnikow(self):
        #jeden nawet ekstremalny czynnik mocno obniza ocene, ale jej nie zeruje
        for pole, wartosc in (("pm25", 300), ("wiatr", 100), ("temp_odczuwalna", -30), ("temp_odczuwalna", 45)):
            wynik, _ = ocena(pomiar(**{pole: wartosc}), ustawienia(aktywnosc="bieganie"))
            self.assertTrue(20 <= wynik < 50, f"{pole}={wartosc}: wyszlo {wynik}")
        #kilka zlych naraz - ocena schodzi prawie do zera
        wynik, _ = ocena(pomiar(pm25=150, szansa_deszczu=90, wiatr=60, temp_odczuwalna=-20), ustawienia(aktywnosc="bieganie"))
        self.assertLessEqual(wynik, 5)

    def test_wrazliwosc_na_zimno_przesuwa_zbiory(self):
        p = pomiar(temp_odczuwalna=2)
        malo_wrazliwy, _ = ocena(p, ustawienia(wrazliwosc_zimno=1))
        bardzo_wrazliwy, _ = ocena(p, ustawienia(wrazliwosc_zimno=3))
        self.assertGreater(malo_wrazliwy, bardzo_wrazliwy)

    def test_wrazliwosc_na_upal_przesuwa_zbiory(self):
        p = pomiar(temp_odczuwalna=26)
        malo_wrazliwy, _ = ocena(p, ustawienia(wrazliwosc_upal=1))
        bardzo_wrazliwy, _ = ocena(p, ustawienia(wrazliwosc_upal=3))
        self.assertGreater(malo_wrazliwy, bardzo_wrazliwy)

    def test_aktywnosc_zmienia_wplyw_czynnikow(self):
        smog = pomiar(pm25=50)
        self.assertLess(ocena(smog, ustawienia(aktywnosc="bieganie"))[0], ocena(smog, ustawienia(aktywnosc="spacer"))[0])
        wiatr = pomiar(wiatr=35)
        self.assertLess(ocena(wiatr, ustawienia(aktywnosc="rower"))[0], ocena(wiatr, ustawienia(aktywnosc="spacer"))[0])

    def test_nieznana_aktywnosc_liczona_jak_spacer(self):
        p = pomiar(pm25=50, wiatr=35)
        self.assertEqual(ocena(p, ustawienia(aktywnosc="joga")), ocena(p, ustawienia(aktywnosc="spacer")))


if __name__ == "__main__":
    unittest.main()
