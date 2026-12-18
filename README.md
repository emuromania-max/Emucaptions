# Emucaptions

Studio open-source pentru subtitrări kinetice pe **Android și Windows**. Proiectul folosește Kotlin Multiplatform + Compose Multiplatform și reimplementează un flux de lucru de tip „AI captions” în cod original. Nu este afiliat cu Sacaptions și nu conține cod, fonturi sau asset-uri din aplicația respectivă.

> **Stadiu: MVP sursă.** Android/Windows au UI, editare SRT/VTT, preseturi și export de subtitrări. Exportul MP4 pe Windows și transcrierea Whisper prin CLI sunt conectate la programe externe. Playerul video în aplicație, Whisper nativ pe Android și segmentarea reală a subiectului sunt încă în lucru — vezi mai jos.

## Ce funcționează acum

- Import de clip prin picker-ul platformei și import de fișiere `.srt` / `.vtt`.
- Editor pentru text și ordinea subtitrărilor; adăugare manuală, split, merge și ajustări de timing.
- 13 preseturi originale: Karaoke Neon, Bouncy Pop, Slide Left/Right, Glow Wave, Flicker, Glass, Prism Gradient, Boxed, Typewriter, Word Pop, Center Stack și Minimal Clean.
- Controale pentru mărime, greutate, contur și poziția în grila 3×3; preview-ul stilului este live.
- Export de `.srt`, `.vtt` și `.ass`.
- **Windows:** export MP4 real prin FFmpeg CLI și transcriere opțională prin `whisper-cli` + model Whisper local.
- **Android:** proiectul APK se construiește fără binare ML incluse; importul/editarea și exportul formatelor de subtitrări sunt disponibile.
- REA: pași, prompt clean-room și șablon de evidență în `docs/REVERSE-ENGINEERING.md` și `tools/rea/`.

## Limite cunoscute ale MVP-ului

- Preview-ul actual este o scenă de stil, nu redă încă video-ul importat.
- **Cutout real** (mască ML per cadru și text în spatele subiectului) nu este încă integrat. Pipeline-ul FFmpeg acceptă opțional o pistă cu subiect transparent preprocesată, dar aplicația nu generează acea pistă.
- Whisper pe Windows cere instalarea separată a `whisper-cli` și a unui model. Pe Android, integrarea whisper.cpp/JNI nu este livrată încă.
- Exportul MP4 pe Android cere un fork FFmpegKit compatibil ales de utilizator. FFmpegKit upstream a fost retras; dependența este opt-in și nu este inclusă în buildul Android implicit.
- B-roll și SFX nu sunt implementate încă.

## Tehnologii și layout

```text
app/
├── shared/       # modele, chunker, SRT/VTT, exporter ASS, Compose UI, teste
├── androidApp/   # host Android, media pickers, save dialogs, export hooks
└── desktopApp/   # host Windows/JVM, file pickers, FFmpeg și Whisper CLI

docs/             # arhitectură, specificație clean-room, REA, roadmap
tools/rea/        # prompt și template pentru analiza REA
```

- UI comun: Kotlin Multiplatform + Compose Multiplatform.
- Subtitrări: SRT/VTT + ASS/libass pentru arderea textului și animații.
- Export Windows: FFmpeg instalat local (`ffmpeg.exe` în `PATH` sau `EMUCAPTIONS_FFMPEG`).
- Transcriere Windows: whisper.cpp CLI și model local (opțional).
- Modelele ML și binarele externe nu sunt versionate în repository.

## Build

Cerințe: **JDK 17**, Windows (pentru desktop) și, pentru APK, **Android Studio + Android SDK 35**. Wrapper Gradle 8.11.1 este inclus (`app/gradlew`, `app/gradlew.bat`).

În PowerShell:

```powershell
cd app
.\gradlew.bat :desktopApp:run
.\gradlew.bat :shared:jvmTest
.\gradlew.bat :androidApp:assembleDebug
```

APK-ul debug rezultat este în `app/androidApp/build/outputs/apk/debug/`. Pentru un instalator Windows poți încerca `:desktopApp:packageReleaseMsi` pe un Windows cu cerințele Compose Desktop instalate.

În macOS/Linux (pentru teste și JVM desktop; Android SDK rămâne necesar pentru APK):

```bash
cd app
./gradlew :desktopApp:run
./gradlew :shared:jvmTest
./gradlew :androidApp:assembleDebug
```

### FFmpeg pe Windows

Instalează FFmpeg și verifică `ffmpeg -version`, sau setează `EMUCAPTIONS_FFMPEG` către executabilul local. Exportul păstrează FPS-ul sursei dacă nu este cerut explicit altul.

### Whisper pe Windows (opțional)

Instalează `whisper-cli` din whisper.cpp și descarcă un model ggml separat. Setează variabilele de mediu înainte să pornești aplicația:

```powershell
$env:EMUCAPTIONS_WHISPER_CLI = "C:\tools\whisper-cli.exe"
$env:EMUCAPTIONS_WHISPER_MODEL = "C:\models\ggml-base.bin"
```

Butonul **Whisper** generează subtitrări SRT la nivel de segment; timing-ul de cuvânt nu este furnizat de acest adaptor.

### Export MP4 pe Android (opțional)

Buildul implicit compilează fără FFmpegKit și butonul MP4 va explica dependența lipsă. Dacă alegi o distribuție/fork compatibil care păstrează API-ul `com.arthenica.ffmpegkit.FFmpegKit`, pasează coordonatele Maven cu `-PffmpegKitCoordinate=grup:artefact:versiune` și activează dependența cu `-PwithFfmpegKit=true`. Verifică licența, repository-ul și disponibilitatea fork-ului înainte de includere.

## REA — reverse engineering clean-room

Vezi [`docs/REVERSE-ENGINEERING.md`](docs/REVERSE-ENGINEERING.md) pentru instalare și utilizare. Analizează numai o copie legală, documentează comportamentul vizibil și reimplementează în cod propriu. Nu copia cod, fonturi, asset-uri sau texte din aplicația examinată.

## Documentație

- [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) — structura și fluxurile implementate/planificate.
- [`docs/SACAPTIONS-SPEC.md`](docs/SACAPTIONS-SPEC.md) — specificație derivată din surse publice.
- [`docs/ROADMAP.md`](docs/ROADMAP.md) — stadiu și priorități.

## Licență

Codul proiectului este oferit sub licența MIT (vezi `LICENSE`). Numele „Sacaptions” aparține deținătorilor săi; Emucaptions este un proiect independent.
