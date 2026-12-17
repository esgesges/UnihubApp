# UnihubApp

App Android (Kotlin + Jetpack Compose) per il sito di studio **UniHub** (`esgesges/univr-hub`): lezioni di oggi, menu della mensa, planner, Pomodoro, registrazioni Panopto e biblioteca materiali — il tutto in un'unica app.

L'app è un guscio Compose con `WebView`: carica il sito dal server locale e gestisce l'esperienza mobile.

## Funzionalità

- Carica il sito UniHub dal server configurato (default `http://192.168.1.39:8765/`)
- **Impostazioni** (icona ingranaggio): cambia l'URL del server, salvato in `SharedPreferences`
- **Aggiorna** (icona ⟳): ricarica la pagina
- Link esterni (es. Panopto) e PDF si aprono nel browser/visor di sistema, non nella WebView
- Pagina di errore con "Riprova" / "Cambia server" se il server non è raggiungibile
- Tasto Indietro: nav della WebView prima, poi uscita dall'app
- Tema follow del sistema (dark/light), edge-to-edge

## Build

### Con GitHub Actions (APK pronto)

Ogni push su `main` (o manualmente da *Actions → Build APK → Run workflow*) compila l'APK debug e lo pubblica come artifact **unihub-debug-apk**. Scaricalo dal run, installa sul telefono (consenti "origine sconosciuta" se richiesto).

### Con Android Studio

1. Apri il progetto in Android Studio (JDK 25 richiesto — il toolchain viene procurato da Gradle.foojay se manca)
2. Run ▶ su un dispositivo/emulatore, oppure `Build → Build APK(s)`

## Note

- Il telefono deve essere sulla **stessa rete** del server UniHub (o raggiungere l'URL configurato via VPN/port forwarding).
- Il server va avviato con il servizio systemd `univr-hub` (porta 8765).
- Le registrazioni Panopto richiedono il login GIA nel browser aperto dal link.
- Lo stato del sito (piano di studio, tema, checklist) è nel localStorage della WebView e sopravvie alle riaperture dell'app.