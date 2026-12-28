# Biblia Pura (Android)

Aplicación nativa de Android (Kotlin + Jetpack Compose + Material 3) con los **66 libros completos de la Biblia** (Génesis a Apocalipsis) fieles a los manuscritos más antiguos en hebreo y griego, excluyendo las adiciones tardías de copistas.

## Características principales

- **Texto Crítico sin añadidos de copistas**: basada en la **Versión Biblia Libre (VBL)** (licencia CC BY-SA 4.0, traducida del Texto Masorético Hebreo y del Texto Crítico Griego Nestle-Aland), con **66 libros**, **1,189 capítulos**, **31,062 versículos** y **21 notas de manuscritos** documentando las interpolaciones omitidas (16 versículos individuales, Marcos 16:9–20, Juan 7:53–8:11 y la Coma Juanina en 1 Juan 5:7–8).
- **Búsqueda rápida sin conexión (`FTS4`)**: búsqueda por cita directa (`Jn 3:16`, `Sal 23`, `1 Cor 13:4-8`) o por palabras clave en toda la Biblia en milisegundos.
- **Modo de voz "En Vivo"**: escucha continua en español (`SpeechRecognizer`) que entiende citas habladas, rangos, temas y comandos (*«búscame primera de Corintios trece del cuatro al ocho»*, *«siguiente capítulo»*, *«léelo en voz alta»*) con lectura por voz (`TextToSpeech`).
- **Base de datos local offline-first y sincronización en la nube**:
  - `assets/biblia_pura.db`: base bíblica inmutable y compacta.
  - `user_study.db` (SQLite WAL): cuentas, favoritos, 5 colores de subrayado, notas personales y respaldo portátil JSON.
  - `CloudSyncEngine` + `firestore.rules`: sincronización bidireccional (*Outbox + Tombstones + Last-Write-Wins*) lista para Firebase Auth y Cloud Firestore.

## Descargar APK

Descarga la última versión compilada (`BibliaPura.apk`, ~4.5 MB) desde la sección **[Releases](../../releases)** de este repositorio.

## Compilar localmente

```bash
./gradlew testDebugUnitTest assembleRelease
```

El APK firmado y optimizado con R8 se genera en `app/build/outputs/apk/release/app-release.apk`.

## Activar sincronización en la nube (opcional)

1. Registra la app `com.bibliapura.app` en Firebase y coloca `google-services.json` en `app/google-services.json`.
2. Despliega `firestore.rules` en tu base de Cloud Firestore y activa Firebase Authentication.
