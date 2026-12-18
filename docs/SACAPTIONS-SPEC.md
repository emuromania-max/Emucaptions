# Specificație clean-room — flux de lucru tip „AI captions" (ex. Sacaptions)

> Această specificație a fost construită **doar din surse publice**: pagina App Store,
> site-ul oficial al aplicației și recenzii publice. Nu conține cod, fonturi, asset-uri
> sau texte proprietare din aplicația originală. Scopul: să describem *comportamentul*
> pe care îl reimplementăm în Emucaptions, în cod original.

Surse consultate (decembrie 2026):

- App Store — „SACaptions: AI Video Captions" (Shehbaz Afzal): descriere, note de versiune, recenzii.
- Site oficial: app.shehbazafzal.com — prezentare funcționalități.
- Recenzii publice pe App Store (probleme raportate: acuratețe transcriere non-engleză,
  export „choppy" la 24fps — remediat în 2.0.7, lipsă export SRT la început).

## 1. Fluxul de lucru în 3 pași (observat public)

1. **Import** — selectezi un video talking-head (vorbești la cameră).
2. **Generate** — AI transcrie vorbirea în subtitrări sincronizate.
3. **Style** — alegi un preset de animație, aplici Cutout, adaugi B-roll/SFX, exporți.

Emucaptions folosește ca țintă același flux (`Import → Subtitrări → Editor → Export`), dar MVP-ul actual nu redă încă video-ul în preview și nu include segmentarea ML/B-roll/SFX. Vezi stadiul real în `docs/ROADMAP.md`.

## 2. Transcriere

| Aspect | Comportament public descris | Emucaptions |
|---|---|---|
| Motor | AI transcription, „98% acuratețe" pe engleză, ~98 de limbi în beta | Import SRT/VTT și text manual acum; whisper-cli extern pe Windows; Whisper on-device Android este în roadmap |
| Modele | „Fast" vs „Max Accuracy" (zgomot, accente) | fără selector de model în UI; CLI Windows folosește calea `EMUCAPTIONS_WHISPER_MODEL` |
| Sincronizare | subtitrări sincronizate cu vocea | whisper-cli returnează cue-uri SRT la nivel de segment; timing-ul poate fi ajustat manual |
| Editare | Batch Edit: editare, split, merge din listă | editor cu listă + split/merge + nudges de ±0,1 s |
| Format | SRT import/export pe roadmap (cerut de utilizatori) | SRT/VTT import + export din prima versiune |

## 3. Template-uri / animații kinetice (din descrierea publică)

Aplicația publică menționează explicit stilurile: **sliding, glowing, flickering,
transparent, bouncy** (inclusiv „Glowing Bouncy" cu gradient 4 culori, „Bouncy" cu
blending transparent de culori), plus categorii **Trending / All / Custom**.

Emucaptions definește 13 template-uri originale (`app/shared/.../model/Templates.kt`), fiecare cu
parametri proprii (culori, stroke, umbră, animație, highlight). UI-ul preview și exporter-ul ASS
acoperă în prezent doar un subset consistent al efectelor:

| # | Template Emucaptions | Animație | Observație |
|---|---|---|---|
| 1 | Karaoke Neon | highlight cuvânt curent | stilul „viral" clasic |
| 2 | Bouncy Pop | scale-in pe replică | menționat public („Bouncing") |
| 3 | Sliding Left | slide-in orizontal | menționat public („sliding") |
| 4 | Sliding Right | slide-in orizontal din direcția opusă | variație originală |
| 5 | Glow Wave | blur colorat la intrare | stil de tip „glowing" |
| 6 | Flickering | flicker de opacitate la intrare | menționat public („flickering") |
| 7 | Glass | umplere semi-transparentă + outline | stil original apropiat de „transparent" |
| 8 | Prism Gradient | accente alternative din paletă de 4 culori | preview/export simplificat, nu gradient per-pixel |
| 9 | Boxed | fundal pill per linie | stil „boxed" uzual |
| 10 | Typewriter | revelare caracter cu caracter | — |
| 11 | Word Pop | fiecare cuvânt apare cu pop secvențial | — |
| 12 | Center Stack | stivă centrată multi-linie | stil „Hormozi" |
| 13 | Minimal Clean | fără animație, curat | fallback lizibil |

Modelul comun are parametri pentru max linii/caractere, spațiere, contur, umbră și viteză.
UI-ul MVP expune doar o parte dintre ei (mărime, greutate, contur, poziție); preseturi de brand
și controlul complet al tipografiei sunt în roadmap.

## 4. Cutout — subtitrări în spatele subiectului

Din descrierea publică: „Choose your viral animation preset, apply Cutout, add SFX,
overlay custom B-Roll, and export" — adică subtitrările trec **în spatele persoanei**
din cadru, subiectul rămânând deasupra textului.

Pipeline-ul țintă (încă neintegrat) este compoziția standard în trei straturi:

```
video ──┬─► strat fundal ──► subtitrări ASS ───────────────────────────┐
        └─► segmentare per cadru ─► foreground cu alfa ────────────────┴─► overlay ─► export
```

În MVP, `FfmpegCommandBuilder` poate primi o pistă foreground deja segmentată (`subjectLayerPath`) și o suprapune deasupra subtitrărilor. Nu există încă producerea măștii ML pe Android sau Windows, nici preview video real; toggle-ul Cutout din UI este doar pregătitor.

## 5. B-roll, SFX, export

- **B-roll**: funcționalitate public descrisă; overlay-urile cu poziție, dimensiune, colțuri și rotație sunt în roadmap Emucaptions.
- **SFX**: funcționalitate public descrisă; mixarea sunetelor pe începutul cuvintelor este în roadmap Emucaptions.
- **Export**: Emucaptions implementează argumentele FFmpeg pentru aspect 9:16 / 1:1 / 4:5 / 16:9 și H.264/AAC pe Windows (FFmpeg extern). Exportul MP4 Android cere un runtime FFmpegKit opt-in. Builder-ul păstrează FPS-ul original dacă nu se transmite un FPS explicit.

## 6. Ce NU am copiat (și nu vom copia)

- Niciun fișier din pachetul .ipa, niciun font, nicio imagine, niciun text din UI.
- Niciun nume intern de clasă/funcție — toate denumirile din Emucaptions sunt originale.
- Orice cheie API, endpoint sau logică de plată — nu sunt relevante pentru reimplementare.

Dacă vrei să verifici comportamentul original pe dispozitivul tău, folosește fluxul
REA din `docs/REVERSE-ENGINEERING.md` — doar pe copia ta legală a aplicației.
