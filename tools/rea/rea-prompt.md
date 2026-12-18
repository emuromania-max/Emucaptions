# Prompt REA — investigație clean-room a unei aplicații de subtitrări (ex. Sacaptions)

Copiază tot ce e mai jos și dă-l agentului tău de cod, cu REA configurat
(`npx rea-agents setup`, apoi repornește agentul). Înlocuiește `<CALE_IPA>` cu
calea absolută către copia ta legală a aplicației.

---

Investighează, cu REA, aplicația de la `<CALE_IPA>` (copia mea legală, pentru
interoperabilitate și învățare). Nu copia cod, fonturi, asset-uri sau texte din
aplicație — vreau doar să înțeleg **comportamentul** pentru a-l reimplementa
clean-room în proiectul meu Kotlin Multiplatform (Emucaptions).

Răspunde, cu dovezi pentru fiecare concluzie (fișier, offset, captură, pas de
reproducere), la întrebările:

1. **Anatomia pachetului**: ce conține bundle-ul (executabil, Info.plist, framework-uri,
   resurse, modele ML)? Ce permisiuni (microfon, galerie, rețea) declară?
2. **Fluxul de lucru**: care sunt ecranele/pasii de la import video la export?
   Ce opțiuni apar la fiecare pas?
3. **Template-uri de subtitrări**: ce stiluri de animație există (nume vizibile în UI)?
   Pentru fiecare: culori, font (doar ca descriere — grosime, stil), poziție pe ecran,
   animație (slide/bounce/glow/flicker/transparent/gradient), highlight pe cuvânt,
   max linii/caractere implicite?
4. **Cutout (subtitrări în spatele subiectului)**: cum e descris în UI? Există un
   toggle separat? Ce se întâmplă vizual când e activat vs. dezactivat?
5. **Transcriere**: ce limbi sunt oferite? Există opțiuni de model (rapid/precis)?
   Se poate importa/exporta SRT?
6. **Export**: ce formate/aspecte (9:16, 1:1, 16:9) sunt oferite? Se păstrează
   fps-ul original? Există opțiuni de calitate?
7. **B-roll și SFX**: ce controale există pentru overlay-uri și sunete?

La final, pentru fiecare comportament confirmat, propune o reimplementare în
Emucaptions (clasă/parametru concret din `app/shared/src/commonMain/kotlin/ro/emucaptions/`),
fără a folosi materiale din aplicația originală. Marchează ce e **confirmat de dovezi**
vs. **inferență** vs. **necunoscut**.

---

După ce primești raportul, completează `tools/rea/evidence-template.md` și
implementează constatările în `model/Templates.kt` / `engine/AssExporter.kt`.
