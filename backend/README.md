Jakbyscie potrzebowali hasla i emaila do admina to tomek123@terefere.com haslo okejka

1. Patryk Zajączkowski ma poprawic w folderze fuzzy score i grade 
W backend/app/fuzzy/grade.py jest funkcja oblicz_ocene(pomiar, ustawienia, alergie), która zwraca (ocena 0-100, lista powodów). Teraz liczy prowizorycznie. Podmień jej środek na reguły rozmyte. Nazwa, argumenty i to, co zwraca, muszą zostać takie same, wtedy /ocena/teraz i /ocena/prognoza zadziałają same.


2. patrzcie w data routes tam są rzeczy ktore wam się przydadza np do mapy

3. Igor Wulkowicz - Zostaje jedna rzecz, którą zrobi osoba od Konta: po zalogowaniu w aplikacji wysłać token FCM na POST /powiadomienia/token, zamiast wklejać go ręcznie w Swaggerze

W data/auth/Logowanie.kt masz gotowe: zaloguj(email, haslo), zarejestruj(email, haslo), wyloguj(), czyZalogowany() i komunikatBledu(e) (polski tekst błędu). Token sam dokleja się do zapytań, a powiadomienia podpinają się same po zalogowaniu. konto/kontoScreen.kt to mój testowy ekran, podmień go na swój z Figmy i wywołuj tylko te funkcje (przykład jest w moim pliku). Dane konta bierzesz przez ApiClient.api.mojeKonto().

4. Yevhenii Usik - jak robisz konto pogoda sprawdz integracje dzwonka z powiadomieniami w sensie uwzględnij dzwonek w wizualizacji a potem Igor jak zrobi powiadomienia to sprawdzi czy powiadomienia np zmiany hasla przychodza na telefon oraz do aplikacji w sekcji dzwonka

W data/api/AirMoveApi.kt są wszystkie endpointy, a w data/model gotowe modele. Wywołujecie np. ApiClient.api.ocenaTeraz(lat, lon) w LaunchedEffect albo rememberCoroutineScope().launch { }, token dokleja się sam. Nie piszcie własnych modeli, tylko bierzcie te.

Dół jest wygenerowany nie chciałem tego przepisywac ale chcialem wam trochę ułatwić pracę

# AirMove API

Adres lokalny: http://127.0.0.1:8000 (emulator przez `adb reverse tcp:8000 tcp:8000`)
Dokumentacja na żywo: http://127.0.0.1:8000/docs

🔒 = wymaga logowania (nagłówek `Authorization: Bearer <token>` – w aplikacji dokleja się sam)
👑 = tylko admin (zwykły user dostanie 403)
W Androidzie wszystko jest w `data/api/AirMoveApi.kt` – wywołujesz np. `ApiClient.api.ocenaTeraz(lat, lon)`.

## Kody błędów
400 – złe dane (komunikat w `detail`) · 401 – brak/wygasły token · 403 – brak uprawnień · 404 – nie ma / nie twoje · 422 – zły format danych · 503 – zewnętrzne API nie odpowiada

## Konto 🔒
| Metoda | Adres | Body / parametry | Zwraca |
|---|---|---|---|
| GET | /konto/ja | – | id, imie, email, telefon, rola, alergie |
| PUT | /konto/ja | `{"imie"?, "telefon"?}` (imię max 50 zn., telefon 9–15 cyfr, może być +) | jak wyżej |
| DELETE | /konto/ja | – | komunikat (usuwa też z Firebase) |
| POST | /konto/haslo | – | komunikat (aplikacja woła po zmianie hasła w Firebase: log + powiadomienie) |
| GET | /konto/ustawienia | – | aktywnosc, wrazliwosc_zimno/upal (1–3), wagi smog/pylki/temperatura/wiatr/deszcz (0–2), dobra_pora, zle_warunki, prog_oceny, cisza_od, cisza_do |
| PUT | /konto/ustawienia | tylko pola do zmiany, np. `{"aktywnosc": "rower"}` | jak wyżej |
| GET | /konto/alergie | – | lista `{id, nazwa, wybrana}` |
| PUT | /konto/alergie | `{"alergie": [1, 3]}` | jak wyżej |

## Dane pogodowe
| Metoda | Adres | Parametry | Zwraca |
|---|---|---|---|
| GET | /dane/miejsce | lat, lon | 24 godziny: pm10, pm25, temp_odczuwalna, wiatr, szansa_deszczu, pyłki; `aktualne` = false gdy dane stare |
| GET | /dane/stacje | – | stacje GIOŚ `{id, nazwa, lat, lon}` (pinezki na mapie) |
| GET | /dane/szukaj | nazwa (min. 2 znaki) | miejscowości `{nazwa, wojewodztwo, lat, lon}` |

## Ocena 🔒 (pod ustawienia, alergie i aktywność usera)
| Metoda | Adres | Parametry | Zwraca |
|---|---|---|---|
| GET | /ocena/teraz | lat, lon | ocena 0–100, godzina, aktualne, powody `[{czynnik, obnizenie}]` |
| GET | /ocena/prognoza | lat, lon | 24 godziny z oceną + `najlepsza` (godzina 6–22 z najwyższą oceną) |

## Ulubione miejsca 🔒 (max 10)
| Metoda | Adres | Body | Zwraca |
|---|---|---|---|
| GET | /miejsca | – | lista `{id, nazwa, lat, lon, powiadomienia}` |
| POST | /miejsca | `{"nazwa", "lat", "lon", "powiadomienia"?}` (nazwa max 30 zn.) | dodane miejsce |
| PUT | /miejsca/{id} | `{"nazwa"?, "powiadomienia"?}` | zmienione miejsce |
| DELETE | /miejsca/{id} | – | komunikat |

## Powiadomienia 🔒
| Metoda | Adres | Body / parametry | Zwraca |
|---|---|---|---|
| POST | /powiadomienia/token | `{"fcm_token"}` (aplikacja wysyła sama po zalogowaniu) | komunikat |
| GET | /powiadomienia | strona, na_strone (domyślnie 3) | wszystkich, nieprzeczytane (kropka na dzwonku), czy_wiecej, lista |
| POST | /powiadomienia/przeczytane | – | komunikat (po otwarciu dzwonka) |
| POST | /powiadomienia/test | – | testowy push na telefon |

Powiadomienia automatyczne: co godzinę (10 min po pełnej) dla ulubionych miejsc z włączonymi powiadomieniami – „dobra pora” gdy ocena ≥ próg, „złe warunki” gdy < 50; nie w ciszy nocnej, ten sam typ max raz na 6 h.

## Dziennik aktywności 🔒
| Metoda | Adres | Body / parametry | Zwraca |
|---|---|---|---|
| POST | /dziennik | `{"aktywnosc", "czas_min" (1–600), "lat", "lon"}` | wpis z oceną warunków |
| GET | /dziennik | strona, na_strone (domyślnie 10) | wszystkich, czy_wiecej, wyjscia |
| GET | /dziennik/kalendarz | rok, miesiac | `[{dzien, ocena}]` |
| GET | /dziennik/statystyki | – | wyjscia_w_miesiacu, srednia_ocena, ulubiona_pora (mogą być null) |
| DELETE | /dziennik/{id} | – | komunikat |

## Admin 👑
| Metoda | Adres | Parametry | Zwraca |
|---|---|---|---|
| GET | /admin/statystyki | – | liczby do zakładki Statystyki |
| GET | /admin/uzytkownicy | szukaj (fragment maila) | lista kont |
| DELETE | /admin/uzytkownicy/{id} | powod (wymagany) | komunikat (log + usunięcie z Firebase) |
| GET | /admin/logi | strona, na_strone, akcja | logi od najnowszych |
| GET | /admin/logi/akcje | – | rodzaje akcji do filtra |
| POST | /admin/odswiez-dane | – | ręczne odświeżenie danych |