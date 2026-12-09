#TYMCZASOWA ocena 0-100 - osoba od fuzzy podmieni srodek oblicz_ocene na prawdziwe reguly rozmyte
#nazwa funkcji, to co dostaje i to co zwraca ma zostac takie samo - wtedy endpointy dalej dzialaja


#jak bardzo "zle" jest w skali 0-1: do wartosci od = 0 (ok), od wartosci do = 1 (bardzo zle), pomiedzy rosnie rowno
def rampa(x, od, do):
    if x is None:
        return 0  #brak danych (np. pylki zima) = nie obnizamy oceny
    if x <= od:
        return 0
    if x >= do:
        return 1
    return (x - od) / (do - od)


#jak bardzo kazdy czynnik przeszkadza przy danej aktywnosci (1 = normalnie, wiecej = bardziej)
WPLYW_AKTYWNOSCI = {
    "bieganie": {"smog": 1.5, "pylki": 1.3, "temperatura": 1.2, "wiatr": 0.8, "deszcz": 1.0},  #szybki oddech - smog i pylki gorsze
    "rower":    {"smog": 1.2, "pylki": 1.0, "temperatura": 1.0, "wiatr": 1.5, "deszcz": 1.3},  #wiatr i deszcz najbardziej
    "spacer":   {"smog": 1.0, "pylki": 1.0, "temperatura": 0.8, "wiatr": 0.7, "deszcz": 1.0},  #najmniej wymagajacy
}

#pomiar = jedna godzina z tabeli pomiary, ustawienia = wagi usera, alergie = lista alergii usera
#zwraca: ocena 0-100 i lista powodow, co ja obnizylo
def oblicz_ocene(pomiar, ustawienia, alergie):
    kary = {}

    #smog - pm2.5: do 10 ok, od 50 bardzo zle
    kary["smog"] = rampa(pomiar.pm25, 10, 50) * ustawienia.smog

    #pylki - tylko te, na ktore user jest uczulony, liczy sie najgorszy
    najgorsze = 0
    for alergia in alergie:
        wartosc = getattr(pomiar, "pylki_" + alergia.nazwa.lower())  #np. "Brzoza" -> pomiar.pylki_brzoza
        if rampa(wartosc, 10, 100) > najgorsze:
            najgorsze = rampa(wartosc, 10, 100)
    kary["pylki"] = najgorsze * ustawienia.pylki

    #temperatura - zimno ponizej 5 st., upal powyzej 25 st.; wrazliwosc 1-3 (2 = normalnie)
    zimno = 0
    upal = 0
    t = pomiar.temp_odczuwalna
    if t is not None:
        zimno = rampa(5 - t, 0, 20) * ustawienia.wrazliwosc_zimno / 2  #przy -15 st. juz bardzo zle
        upal = rampa(t, 25, 35) * ustawienia.wrazliwosc_upal / 2
    kary["temperatura"] = max(zimno, upal) * ustawienia.temperatura

    #wiatr w km/h i szansa deszczu w %
    kary["wiatr"] = rampa(pomiar.wiatr, 15, 50) * ustawienia.wiatr
    kary["deszcz"] = rampa(pomiar.szansa_deszczu, 20, 80) * ustawienia.deszcz

    #uwzglednienie aktywnosci, ktora user wybral
    wplyw = WPLYW_AKTYWNOSCI.get(ustawienia.aktywnosc, WPLYW_AKTYWNOSCI["spacer"])
    for nazwa in kary:
        kary[nazwa] = kary[nazwa] * wplyw[nazwa]

    #kazda kara (0-1 razy waga) zabiera do 25 pkt ze 100
    suma = 0
    for nazwa in kary:
        suma = suma + kary[nazwa]
    wynik = round(100 - suma * 25)
    if wynik < 0:
        wynik = 0

    #powody - tylko czynniki, ktore cos zabraly
    powody = []
    for nazwa in kary:
        obnizenie = round(kary[nazwa] * 25)
        if obnizenie > 0:  # pomijamy czynniki, ktore zabraly mniej niz 1 pkt
            powody.append({"czynnik": nazwa, "obnizenie": obnizenie})
    #sortowanie od tego, co zabralo najwiecej
    powody.sort(key=lambda p: p["obnizenie"], reverse=True)

    return wynik, powody

