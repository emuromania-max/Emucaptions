# Reverse-engineering cu REA — flux clean-room pentru Emucaptions

Acest document explică cum folosești [REA (Reverse Engineer Anything)](https://github.com/morluto/rea)
pentru a studia comportamentul unei aplicații (ex. Sacaptions pe iOS) și a reimplementa ideile
**legal, în cod original**. REA este un server MCP + CLI care conectează agentul tău de cod
la instrumente de analiză (Hopper, Ghidra, IDA, JADX pentru Android etc.).

> **Reguli de aur (clean-room):**
> 1. Analizează **doar** software pe care ai dreptul să-l analizezi: copia ta legală a
>    aplicației, pentru interoperabilitate / cercetare / învățare.
> 2. REA îți arată **cum funcționează** un comportament (dovezi, fluxuri, parametri) —
>    nu copia cod, fonturi, asset-uri sau texte din aplicația originală.
> 3. Reimplementează comportamentul în codul tău propriu (exact ce face Emucaptions).
> 4. Nu ocoli DRM, licențe, plăți sau protecții tehnice. REA însuși refuză aceste utilizări.

## Pasul 0 — Ce poți analiza la o aplicație iOS

Un pachet `.ipa` este un arhivă ZIP care conține bundle-ul aplicației (executabil nativ,
`Info.plist`, resurse, eventual framework-uri). Cu REA poți obține:

- **Anatomia bundle-ului**: ce fișiere există, ce permisiuni declară (`Info.plist`),
  ce framework-uri leagă executabilul, ce resurse (modele ML, fonturi — doar ca inventar,
  nu pentru copiere).
- **Comportament nativ** (cu Hopper/Ghidra/IDA pe macOS): fluxuri de export, parametri
  de animație, pipeline de segmentare — ca *idei de implementare*, nu ca cod copiat.
- **Comportament observabil** (fără decompilare): înregistrezi ecranul, notezi
  template-urile, curbele de animație, culorile, pozițiile — și le reimplementezi.

Pentru Emucaptions, cea mai mare valoare o are **analiza comportamentală** (ce face
aplicația, în ce ordine, cu ce parametri vizibili), nu decompilarea binarului.

## Pasul 1 — Instalează REA (pe mașina ta, NU în acest repo)

Cerințe: Node.js 22+ (sau 24/26), npm. Rulează din un **folder de încredere, în afara
proiectului** pe care îl analizezi:

```bash
npx rea-agents setup
```

Alegi agenții de configurat, verifici planul propus (căi, backup-uri, instalări opționale
precum Hopper) și aprobi. Apoi **repornești agentul**. Ghid complet: [rea.tools/get-started](https://rea.tools/get-started/).

Actualizare ulterioară: `npx rea-agents@latest setup`.

## Pasul 2 — Analiză one-off (fără înregistrare MCP)

Pentru o inspecție rapidă a pachetului, direct din terminal:

```bash
npx rea-agents@latest inspect-artifact /cale/absolute/Sacaptions.ipa --json
```

Salvează rezultatul ca dovadă (evidence) în afara repo-ului sau în `tools/rea/evidence/`
(ignorată de git dacă conține detalii sensibile — verifică înainte de commit).

## Pasul 3 — Investigație cu agentul (prompt gata de folosit)

Copiază promptul din [`tools/rea/rea-prompt.md`](../tools/rea/rea-prompt.md) și dă-l
agentului tău (cu REA configurat). El va produce un raport structurat: comportament
observat → dovezi → cum îl reimplementăm în Emucaptions. Completează constatările în
[`tools/rea/evidence-template.md`](../tools/rea/evidence-template.md).

## Pasul 4 — Reimplementare clean-room

Pentru fiecare comportament confirmat:

1. Notează **ce** face (ex.: „cuvântul curent crește cu ~15% și schimbă culoarea în galben").
2. Scrie implementarea **ta** (ex.: `CaptionStyle` + animație Compose + tag ASS echivalent).
3. Verifică vizual: compară preview-ul Emucaptions cu comportamentul observat.
4. Nu include niciodată fișiere extrase din .ipa în repo.

## Ce NU face REA (limite cunoscute)

- Nu decompilează aplicații iOS criptate (FairPlay) — ai nevoie de o copie **decriptată
  legal** (ex. aplicația ta, sau dump obținut pe dispozitivul tău jailbroken, pentru
  cercetare). Pe un iPhone standard, analiza rămâne la nivel de bundle + comportament.
- Nu înlocuiește licențele instrumentelor comerciale (IDA Pro, Hopper, JEB) — le folosești
  pe ale tale, cu licență validă.
- Rezultatele pot fi incomplete/incorecte — verifică întotdeauna dovezile.

## Legături

- Repo REA: https://github.com/morluto/rea
- Ghid de pornire: https://rea.tools/get-started/
- Specificația noastră clean-room (din surse publice): `docs/SACAPTIONS-SPEC.md`
