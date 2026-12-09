# AirMove
To aplikacja służąca w głównej mierze do określenia jakości powietrza. Ma ona na celu m.in powiadomienie użytkownika o zapyleniu, wielkości opadów, upale oraz smogu, by użytkownik mógł zaplanować kiedy np. chciałby wyjść z domu lub zaplanować trening na zewnątrz. Aplikacja jest skierowana m.in do alergików, czy sympatyków aktywności fizycznych na świeżym powietrzu.
## Uruchomienie przez Dockera
1. Zainstaluj Docker Desktop i go włącz.
2. W folderze `AirMove` utwórz plik `.env` (klucze dostaniesz od lidera):
   DB_HASLO=dowolne_haslo
   FIREBASE_WEB_KEY=klucz_od_lidera
3. Wrzuć `firebase-key.json` (od lidera) do folderu `backend`.
4. W folderze `AirMove` wpisz: `docker compose up --build`
5. API: http://127.0.0.1:8000/docs, baza na porcie 5433.

Zatrzymanie: Ctrl+C. Wyczyszczenie bazy od zera: `docker compose down -v`.
Admina nadaje się ręcznie w bazie:
`docker compose exec baza psql -U postgres -d AirMove -c "update uzytkownicy set rola='admin' where email='MAIL';"`