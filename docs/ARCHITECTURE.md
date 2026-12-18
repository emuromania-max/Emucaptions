# Arhitectura Emucaptions

## Module și platforme

Un codebase Kotlin, cu UI comun în Compose Multiplatform și două host-uri. Android folosește picker-ele Storage Access Framework; Windows folosește file chooser Swing/JVM.

```text
┌─────────────────────────────────────────────────────────────┐
│ shared (commonMain)                                        │
│  model/      Caption, Word, CaptionStyle, Template, Project │
│  engine/     CaptionChunker, SubtitleCodec, AssExporter,   │
│              FfmpegCommandBuilder                          │
│  platform/   AppActions + modele pentru callback-uri       │
│  ui/         EmucaptionsApp, preview, editor, export panel  │
├──────────────────────────┬──────────────────────────────────┤
│ androidApp                │ desktopApp (JVM / Windows)       │
│  Activity + SAF pickers   │  JFileChooser                   │
│  export hooks             │  FFmpeg CLI                     │
│  optional FFmpegKit       │  optional whisper-cli           │
└──────────────────────────┴──────────────────────────────────┘
```

### Separarea platformelor

`AppActions` este contractul comun. UI-ul nu cunoaște `Uri`, `File` sau procese native; host-ul oferă callback-uri pentru selectare, salvare, transcriere și export.

- `androidApp`: `PickVisualMedia`, `OpenDocument`, `CreateDocument`; mediile sunt citite prin `ContentResolver`.
- `desktopApp`: `JFileChooser`; operațiile FFmpeg/Whisper sunt rulate în thread-uri JVM, iar rezultatele se întorc pe UI thread.

## Fluxul implementat

```text
Alege clip / importă SRT sau VTT
        │
        ├─ Windows: whisper-cli opțional → SRT (timing la nivel de segment)
        ├─ Android: import SRT/VTT sau text manual
        ▼
SubtitleCodec → List<Caption>
        │
        ▼
Editor Compose → editare text, split/merge, timing, poziție, stil
        │
        ├─ Preview de stil (nu redă cadrele video)
        ├─ SubtitleCodec → SRT / VTT
        ├─ AssExporter → ASS, cu karaoke/transformări pentru template-urile suportate
        └─ FfmpegCommandBuilder → FFmpeg (export MP4 Windows; Android numai cu runtime optional)
```

## Modelul comun

- `Word`: cuvânt și interval în milisecunde.
- `Caption`: text, interval și opțional o listă de `Word`.
- `CaptionStyle`: font, culori, contur, dimensiune, poziție 3×3, animație și limite de grupare.
- `CaptionTemplate`: preset original editabil.
- `VideoProject`: model serializabil pentru clip, subtitrări, aspect și toggle-uri.

`TemplateCatalog` conține 13 preseturi. În această versiune unele animații sunt reprezentate mai complet în preview, iar exportul ASS folosește un subset al tag-urilor (nu este încă o potrivire pixel-perfect pentru fiecare stil).

## Motoare

### CaptionChunker

Grupează cuvintele după max caractere/linie, max linii/cuvinte, durată, pauze și punctuație. Include operațiile split/merge folosite de editor.

### SubtitleCodec

Parser/serializer pentru SRT și VTT, cu timestamp-uri `hh:mm:ss,mmm` / `hh:mm:ss.mmm`, cue IDs și setări VTT de bază.

### AssExporter

Generează ASS cu PlayRes, stil, culori, contur, poziție, karaoke/word-pop/typewriter și transformări de intrare pentru animațiile suportate. ASS rămâne editabil și poate fi folosit de FFmpeg/libass.

### FfmpegCommandBuilder

Produce argumente separate pentru `ProcessBuilder` (fără shell injection), filtrează/scalază/cropează la 9:16, 1:1, 4:5 sau 16:9, arde ASS și codifică H.264/AAC. Păstrează FPS-ul sursei implicit. Acceptă opțional o pistă video cu subiect transparent și o suprapune peste text.

## Integrarea runtime-urilor externe

### Windows

- MP4: FFmpeg trebuie instalat separat și să fie în `PATH` sau configurat prin `EMUCAPTIONS_FFMPEG`.
- Whisper: `whisper-cli` și un model ggml trebuie instalate separat. Configurează `EMUCAPTIONS_WHISPER_CLI` și `EMUCAPTIONS_WHISPER_MODEL`. Adaptorul actual citește SRT generat de CLI; acesta oferă timestamp-uri pe segment, nu pe fiecare cuvânt.

### Android

- APK-ul implicit nu include un runtime FFmpeg nativ. Exportul MP4 se activează numai dacă este aleasă o distribuție/fork FFmpegKit compatibilă cu reflectarea API-ului `com.arthenica.ffmpegkit.FFmpegKit`; configurare opt-in în `androidApp/build.gradle.kts`.
- Whisper.cpp/JNI și segmentarea ML nu sunt încă legate de ecrane sau de export.

## Cutout — stadiu real

Efectul urmărit cere trei straturi: video de bază → subtitrări → foreground-ul subiectului decupat cu alfa. Builder-ul poate compune peste text o pistă cu subiect transparent (`subjectLayerPath`), dar aplicația nu generează încă masca per cadru. Toggle-ul din UI este o setare pregătitoare, nu pretinde că segmentarea este funcțională.

Lucrări următoare: segmentare selfie per cadru (ML Kit pe Android, ONNX/MediaPipe pe Windows), scrierea pistei alfa, sincronizarea cu sursa și preview video real.

## Testare și limite

Testele `commonTest` acoperă gruparea de cuvinte, parse/serialize SRT/VTT și exportul ASS. Rulează `./gradlew :shared:jvmTest` din `app/`.

Limite deliberate ale MVP-ului: fără player video integrat, segmentare ML, B-roll, SFX sau whisper.cpp nativ Android; preseturi și preview-ul se rafinează iterativ. Vezi `docs/ROADMAP.md` pentru pașii următori.
