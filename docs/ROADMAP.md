# Roadmap Emucaptions

## ✅ Livrat în MVP (sursa actuală)

- [x] Gradle multi-module: `shared`, `androidApp`, `desktopApp`; wrapper Gradle inclus
- [x] Compose UI comun + host Android și Windows/JVM
- [x] Modele `Word`, `Caption`, `CaptionStyle`, template-uri și aspecte de export
- [x] `CaptionChunker` cu limite, pauze, split și merge
- [x] Import/export SRT și VTT
- [x] Export ASS cu karaoke, typewriter, word-pop și efecte ASS de bază
- [x] 13 preseturi originale și controale de stil/poziție
- [x] Import clip și fișiere subtitrare prin pickerele platformelor
- [x] Export MP4 desktop prin FFmpeg CLI instalat separat
- [x] Adaptor Windows pentru `whisper-cli` + model ggml local (SRT la nivel de segment)
- [x] Teste unitare pentru chunker, SRT/VTT și ASS
- [x] Documentație clean-room și workflow REA

## 🚧 Prioritate — funcții cerute, încă neintegrate

- [ ] Player video în preview, cu scrubber și sincronizarea cu subtitrarea selectată
- [ ] Whisper.cpp/JNI pe Android, selectarea modelului, progres, segmentare cu timestamp-uri
  la nivel de cuvânt; download model cu consimțământ și licență clară
- [ ] Segmentare selfie per cadru (ML Kit Android + ONNX/MediaPipe Windows)
- [ ] Pipeline complet cutout → pistă video cu alfa → compositing peste subtitrări în MP4
- [ ] Export MP4 Android printr-o distribuție FFmpegKit compatibilă și licențiată
- [ ] Progres/anulare la export, detectarea și păstrarea FPS-ului sursei
- [ ] Validare vizuală între preview și ASS pentru fiecare preset

## 🔮 Ulterior

- [ ] B-roll: import overlay, poziție/dimensiune/opacitate și export
- [ ] SFX sincronizate la cuvinte, mix audio și controale de volum
- [ ] Preseturi de brand JSON, batch edit și fonturi instalate local
- [ ] Export separat SRT/VTT și opțiuni de calitate/aspect mai avansate
- [ ] Evidențe REA suplimentare, numai din copia legală a aplicației; rafinare clean-room
  (`tools/rea/evidence-template.md`)
