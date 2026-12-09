## Uruchomienie aplikacji z backendem
1. backend: uvicorn app.main:app --reload
2. po wlaczeniu emulatora (w drugim terminalu):
   & "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" reverse tcp:8000 tcp:8000
3. Run w Android Studio