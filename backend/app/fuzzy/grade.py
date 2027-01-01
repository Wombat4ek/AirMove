#ocena warunkow 0-100 liczona logika rozmyta (fuzzy)
#nazwa oblicz_ocene, argumenty i to, co zwraca, sa takie same jak w wersji tymczasowej,
#wiec /ocena/teraz, /ocena/prognoza, dziennik i powiadomienia dzialaja bez zmian
#
#system ma dwa poziomy (system hierarchiczny) - pelna baza regul dla 5 czynnikow po 4 zbiory
#to 4^5 = 1024 reguly, a tak wystarczy jedna tabela z 12 regulami
#
#1. poziom - kazdy czynnik osobno (smog, pylki, temperatura, wiatr, deszcz):
#   fuzyfikacja - wartosc z pomiaru -> stopnie przynaleznosci do zbiorow: dobry, umiarkowany, zly, bardzo_zly
#   reguly - JESLI czynnik jest dobry TO uciazliwosc 0, umiarkowany -> 1/3, zly -> 2/3, bardzo_zly -> 1
#   defuzyfikacja (srednia wazona) -> uciazliwosc czynnika 0-1, potem waga usera i wplyw aktywnosci
#
#2. poziom - laczenie czynnikow:
#   wejscia - najgorszy czynnik (najwieksza uciazliwosc) i suma uciazliwosci pozostalych czynnikow
#   reguly z tabeli REGULY, np. JESLI najgorszy czynnik jest zly I pozostale sa male TO ocena 40
#   I (AND) = iloczyn, defuzyfikacja = srednia wazona -> ocena 0-100
#
#efekt: jeden bardzo zly czynnik sam mocno obniza ocene (np. duzy smog przy idealnej pogodzie), ale nie nizej
#niz 25 - do zera ocena schodzi tylko wtedy, gdy kilka czynnikow jest zlych naraz;
#kilka srednio zlych czynnikow naraz obniza ocene bardziej niz jeden

INF = float("inf")

#zbiory (terminy lingwistyczne) kazdego czynnika i uciazliwosc, jaka daje kazdy z nich
POZIOMY = {"dobry": 0, "umiarkowany": 1 / 3, "zly": 2 / 3, "bardzo_zly": 1}

#progi funkcji przynaleznosci (p0, p1, p2, p3): do p0 w pelni "dobry", w p1 szczyt "umiarkowany",
#w p2 szczyt "zly", od p3 w pelni "bardzo_zly", a pomiedzy zbiory zachodza na siebie liniowo
#smog wg indeksu jakosci powietrza GIOS: p0 = koniec "bardzo dobry", p1 = koniec "umiarkowany",
#p2 = koniec "dostateczny", p3 = koniec "zly"
PROGI_PM25 = (13, 55, 75, 110)    #ug/m3
PROGI_PM10 = (20, 80, 110, 150)   #ug/m3
PROGI_PYLKI = (10, 30, 60, 100)   #ziarna/m3 - przyblizone, wspolne dla wszystkich pylkow
PROGI_WIATR = (15, 30, 45, 60)    #km/h
PROGI_DESZCZ = (20, 50, 100, 150) #% szansy na deszcz - p3 poza skala, bo szansa deszczu to prawdopodobienstwo,
                                  #a nie ulewa: nawet 100% jest najwyzej "zle", nigdy "bardzo_zle"
PROGI_ZIMNO = (12, 2, -8, -18)    #st. C odczuwalnej - malejaco, bo im zimniej, tym gorzej (komfort 12-24 st.)
PROGI_UPAL = (24, 28, 32, 36)     #st. C odczuwalnej

#wrazliwosc 1-3 (2 = normalnie) przesuwa zbiory temperatury o tyle stopni na kazdy poziom,
#np. ktos bardzo wrazliwy na zimno (3) ma szczyt "umiarkowanego" zimna przy 6 st. zamiast 2 st.
PRZESUNIECIE_ZIMNO = 4
PRZESUNIECIE_UPAL = 3

#jak bardzo kazdy czynnik przeszkadza przy danej aktywnosci (1 = normalnie, wiecej = bardziej)
WPLYW_AKTYWNOSCI = {
    "bieganie": {"smog": 1.5, "pylki": 1.3, "temperatura": 1.2, "wiatr": 0.8, "deszcz": 1.0},  #szybki oddech - smog i pylki gorsze
    "rower":    {"smog": 1.2, "pylki": 1.0, "temperatura": 1.0, "wiatr": 1.5, "deszcz": 1.3},  #wiatr i deszcz najbardziej
    "spacer":   {"smog": 1.0, "pylki": 1.0, "temperatura": 0.8, "wiatr": 0.7, "deszcz": 1.0},  #najmniej wymagajacy
}

#baza regul 2. poziomu: JESLI najgorszy czynnik jest <wiersz> I pozostale czynniki sa <kolumna> TO ocena = liczba
#pozostale czynniki = suma ich uciazliwosci: male (0), srednie (0.5), duze (1 i wiecej)
#oceny maleja w dol i w prawo, dlatego gorsze warunki nigdy nie podnosza oceny
REGULY = {
    #najgorszy:     pozostale: male  srednie  duze
    "dobry":       {"male": 100, "srednie": 85, "duze": 70},
    "umiarkowany": {"male": 75,  "srednie": 60, "duze": 45},
    "zly":         {"male": 40,  "srednie": 30, "duze": 15},
    "bardzo_zly":  {"male": 25,  "srednie": 10, "duze": 0},
}


#funkcja przynaleznosci w ksztalcie trapezu: rosnie od a do b, 1 miedzy b i c, maleje od c do d
#trojkat to trapez z b == c, a INF (nieskonczonosc) daje zbior otwarty z jednej strony
def trapez(x, a, b, c, d):
    if x < a or x > d:
        return 0.0
    if b <= x <= c:
        return 1.0
    if x < b:
        return (x - a) / (b - a)
    return (d - x) / (d - c)


#fuzyfikacja - stopnie przynaleznosci x do 4 zbiorow, zawsze sumuja sie do 1
def fuzyfikacja(x, progi):
    p0, p1, p2, p3 = progi
    if p0 > p3:  #skala malejaca (zimno) - odwracamy znaki i liczymy tak samo
        x, p0, p1, p2, p3 = -x, -p0, -p1, -p2, -p3
    return {
        "dobry": trapez(x, -INF, -INF, p0, p1),
        "umiarkowany": trapez(x, p0, p1, p1, p2),
        "zly": trapez(x, p1, p2, p2, p3),
        "bardzo_zly": trapez(x, p2, p3, INF, INF),
    }


#1. poziom dla jednego czynnika: fuzyfikacja, reguly i defuzyfikacja (srednia wazona)
#zwraca uciazliwosc od 0 (dobry) do 1 (bardzo zly)
def uciazliwosc(x, progi):
    if x is None:
        return 0.0  #brak danych (np. pylki zima) = nie obnizamy oceny
    stopnie = fuzyfikacja(x, progi)
    licznik = 0.0
    mianownik = 0.0
    for zbior in stopnie:
        licznik += stopnie[zbior] * POZIOMY[zbior]
        mianownik += stopnie[zbior]
    return licznik / mianownik


#uciazliwosc kazdego z 5 czynnikow (0-1) juz po uwzglednieniu wag usera i aktywnosci
def uciazliwosci_czynnikow(pomiar, ustawienia, alergie):
    #smog - gorsze z pm2.5 i pm10 (LUB = max)
    smog = max(uciazliwosc(pomiar.pm25, PROGI_PM25), uciazliwosc(pomiar.pm10, PROGI_PM10))

    #pylki - tylko te, na ktore user jest uczulony, liczy sie najgorszy
    pylki = 0.0
    for alergia in alergie:
        wartosc = getattr(pomiar, "pylki_" + alergia.nazwa.lower(), None)  #np. "Brzoza" -> pomiar.pylki_brzoza
        pylki = max(pylki, uciazliwosc(wartosc, PROGI_PYLKI))

    #temperatura - wrazliwosc przesuwa zbiory, liczy sie zimno albo upal
    zmiana_zimno = (ustawienia.wrazliwosc_zimno - 2) * PRZESUNIECIE_ZIMNO
    zmiana_upal = (ustawienia.wrazliwosc_upal - 2) * PRZESUNIECIE_UPAL
    progi_zimno = [p + zmiana_zimno for p in PROGI_ZIMNO]
    progi_upal = [p - zmiana_upal for p in PROGI_UPAL]
    t = pomiar.temp_odczuwalna
    temperatura = max(uciazliwosc(t, progi_zimno), uciazliwosc(t, progi_upal))

    czynniki = {
        "smog": smog,
        "pylki": pylki,
        "temperatura": temperatura,
        "wiatr": uciazliwosc(pomiar.wiatr, PROGI_WIATR),
        "deszcz": uciazliwosc(pomiar.szansa_deszczu, PROGI_DESZCZ),
    }

    #waga usera (0 = niewazne, 1 = normalnie, 2 = bardzo wazne) i wplyw aktywnosci wzmacniaja albo oslabiaja czynnik
    wplyw = WPLYW_AKTYWNOSCI.get(ustawienia.aktywnosc, WPLYW_AKTYWNOSCI["spacer"])
    for nazwa in czynniki:
        waga = getattr(ustawienia, nazwa)  #np. ustawienia.smog
        czynniki[nazwa] = min(1.0, czynniki[nazwa] * waga * wplyw[nazwa])
    return czynniki


#zbiory 2. poziomu dla sumy uciazliwosci pozostalych czynnikow
def fuzyfikacja_pozostalych(suma):
    return {
        "male": trapez(suma, -INF, -INF, 0, 0.5),
        "srednie": trapez(suma, 0, 0.5, 0.5, 1),
        "duze": trapez(suma, 0.5, 1, INF, INF),
    }


#2. poziom: wnioskowanie z tabeli REGULY, zwraca ocene 0-100 (jeszcze niezaokraglona)
def wnioskowanie(czynniki):
    uciazliwosci = sorted(czynniki.values(), reverse=True)
    najgorszy = fuzyfikacja(uciazliwosci[0], (0, 1 / 3, 2 / 3, 1))  #te same 4 zbiory co w 1. poziomie
    pozostale = fuzyfikacja_pozostalych(sum(uciazliwosci[1:]))

    licznik = 0.0
    mianownik = 0.0
    for zbior_n in najgorszy:
        for zbior_p in pozostale:
            aktywacja = najgorszy[zbior_n] * pozostale[zbior_p]  #stopien spelnienia reguly, I = iloczyn
            licznik += aktywacja * REGULY[zbior_n][zbior_p]
            mianownik += aktywacja
    return licznik / mianownik


#punkty, ktore stracila ocena, dzielimy miedzy czynniki proporcjonalnie do ich uciazliwosci
#zaokraglamy metoda najwiekszych reszt, zeby suma obnizen byla rowna 100 - ocena
def rozdziel_obnizenie(strata, czynniki):
    suma = sum(czynniki.values())
    if strata <= 0 or suma == 0:
        return []

    udzialy = {}
    obnizenia = {}
    for nazwa in czynniki:
        udzialy[nazwa] = strata * czynniki[nazwa] / suma
        obnizenia[nazwa] = int(udzialy[nazwa])  #czesc calkowita

    #punkty brakujace po zaokragleniu w dol dostaja czynniki z najwieksza reszta
    brakuje = strata - sum(obnizenia.values())
    po_reszcie = sorted(czynniki, key=lambda nazwa: udzialy[nazwa] - obnizenia[nazwa], reverse=True)
    for nazwa in po_reszcie[:brakuje]:
        obnizenia[nazwa] += 1

    #powody - tylko czynniki, ktore cos zabraly, od tego, co zabralo najwiecej
    powody = []
    for nazwa in obnizenia:
        if obnizenia[nazwa] > 0:
            powody.append({"czynnik": nazwa, "obnizenie": obnizenia[nazwa]})
    powody.sort(key=lambda p: p["obnizenie"], reverse=True)
    return powody


#pomiar = jedna godzina z tabeli pomiary, ustawienia = ustawienia usera, alergie = lista alergii usera
#zwraca: ocena 0-100 i lista powodow, co ja obnizylo, np. [{"czynnik": "smog", "obnizenie": 30}]
def oblicz_ocene(pomiar, ustawienia, alergie):
    czynniki = uciazliwosci_czynnikow(pomiar, ustawienia, alergie)
    wynik = round(wnioskowanie(czynniki))
    wynik = max(0, min(100, wynik))
    powody = rozdziel_obnizenie(100 - wynik, czynniki)
    return wynik, powody
