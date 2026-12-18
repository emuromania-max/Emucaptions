# tools/rea — pachet de lucru REA (clean-room)

Acest folder conține tot ce-ți trebuie pentru a studia comportamentul unei aplicații
(ex. Sacaptions) cu [REA](https://github.com/morluto/rea) și a reimplementa ideile
în Emucaptions, fără a copia cod sau asset-uri proprietare.

| Fișier | Rol |
|---|---|
| `rea-prompt.md` | Prompt gata de copiat pentru agentul tău (cu REA configurat) |
| `evidence-template.md` | Șablon de raport: comportament → dovezi → implementare |

## Instalare REA (o singură dată, pe mașina ta)

```bash
# Node.js 22+ instalat. Rulează din un folder de încredere, în AFARA acestui repo:
npx rea-agents setup
```

Alegi agenții, aprobi planul, repornești agentul. Detalii: `docs/REVERSE-ENGINEERING.md`.

## Analiză rapidă a unui pachet .ipa (one-off, fără MCP)

```bash
npx rea-agents@latest inspect-artifact /cale/absolute/catre/app.ipa --json > evidence.json
```

## Reguli

- Doar pe copia ta legală a aplicației, pentru interoperabilitate/cercetare.
- Nu adăuga în git fișiere extrase din .ipa (cod, fonturi, modele, imagini).
- Reimplementează comportamentul observat în cod original (vezi `app/shared/.../model/Templates.kt`).
