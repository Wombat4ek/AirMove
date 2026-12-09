Jakbyscie potrzebowali hasla i emaila do admina to tomek123@terefere.com haslo okejka

1. Patryk Zajączkowski ma poprawic w folderze fuzzy score i grade 
W backend/app/fuzzy/grade.py jest funkcja oblicz_ocene(pomiar, ustawienia, alergie), która zwraca (ocena 0-100, lista powodów). Teraz liczy prowizorycznie. Podmień jej środek na reguły rozmyte. Nazwa, argumenty i to, co zwraca, muszą zostać takie same, wtedy /ocena/teraz i /ocena/prognoza zadziałają same.


2. patrzcie w data routes tam są rzeczy ktore wam się przydadza np do mapy

3. Igor Wulkowicz - Zostaje jedna rzecz, którą zrobi osoba od Konta: po zalogowaniu w aplikacji wysłać token FCM na POST /powiadomienia/token, zamiast wklejać go ręcznie w Swaggerze

W data/auth/Logowanie.kt masz gotowe: zaloguj(email, haslo), zarejestruj(email, haslo), wyloguj(), czyZalogowany() i komunikatBledu(e) (polski tekst błędu). Token sam dokleja się do zapytań, a powiadomienia podpinają się same po zalogowaniu. konto/kontoScreen.kt to mój testowy ekran, podmień go na swój z Figmy i wywołuj tylko te funkcje (przykład jest w moim pliku). Dane konta bierzesz przez ApiClient.api.mojeKonto().

4. Yevhenii Usik - jak robisz konto pogoda sprawdz integracje dzwonka z powiadomieniami w sensie uwzględnij dzwonek w wizualizacji a potem Igor jak zrobi powiadomienia to sprawdzi czy powiadomienia np zmiany hasla przychodza na telefon oraz do aplikacji w sekcji dzwonka