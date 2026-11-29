# FoodScan AI: Smart Food & Gluten Scanner

FoodScan AI is a native Android app (Kotlin · Jetpack Compose · Material 3). You scan a food barcode and it tells you, with reasons:

- **Gluten status**: 🟢 Gluten free · 🔴 Contains gluten · 🟠 Possibly contains gluten · ⚪ Not verified
- **Health score** from 0 to 100, with positive and negative points explained
- **Allergens** (the 14 EU allergens), with "contains" and "may contain" kept separate
- **Ingredient intelligence**: what each ingredient is, why it is there, safety, gluten and allergens
- **Personal profile warnings**: gluten-free, lactose, milk, peanut, tree nut, soy, egg, custom allergies, vegan/vegetarian, low sugar/salt, no palm oil
- **Better alternatives** from the same category, re-checked with the same rules

Product data comes from **Open Food Facts** (ODbL). All analysis runs on the device.

---

## Build the APK

### Option A: GitHub Actions (no local setup)
1. Push this folder to a GitHub repository.
2. The workflow `.github/workflows/build.yml` runs the unit tests and builds `app-debug.apk`.
3. Download the APK from **Actions → latest run → Artifacts → FoodScanAI-apk**.

For a signed release APK, add these repository secrets: `FOODSCAN_KEYSTORE_B64` (your keystore, base64-encoded), `FOODSCAN_KEYSTORE_PASSWORD`, `FOODSCAN_KEY_ALIAS` and `FOODSCAN_KEY_PASSWORD`.

### Option B: Android Studio
1. Install Android Studio (Ladybug or newer) with JDK 17 and Android SDK 35.
2. Use **File → Open** and select this folder. Let Gradle sync.
3. Run on a device, or use **Build → Build APK(s)**.

### Option C: command line
```bash
export ANDROID_HOME=/path/to/android-sdk     # SDK 35 + build-tools installed
./gradlew testDebugUnitTest                  # gluten / health / allergen / barcode tests
./gradlew assembleDebug                      # → app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease                    # needs FOODSCAN_KEYSTORE* env vars for signing
```

Requirements: Android 8.0 (API 26) or newer, with a camera.

---

## Architecture (MVVM)

```
app/src/main/java/com/foodscan/ai/
├── domain/                  Pure Kotlin, no Android: unit-tested
│   ├── model/               Product, Nutriments, analysis results
│   └── analysis/
│       ├── GlutenAnalyzer   ← safety-critical classifier
│       ├── HealthScorer     0–100 score (Nutri-Score point tables + transparent mapping)
│       ├── AllergenAnalyzer 14 EU allergens + profile conflicts
│       ├── IngredientKnowledgeBase  80 ingredients/additives, EFSA/JECFA/IARC-based wording
│       ├── ProductAnalyzer  builds the full ProductReport
│       ├── TextTools        multilingual normalisation, "may contain" splitting
│       └── BarcodeTools     GS1 check digits, UPC-E expansion, QR/GS1 Digital Link
├── data/
│   ├── remote/              Retrofit Open Food Facts API + defensive JSON parser
│   ├── local/               Room: product cache, history, favorites, shopping list
│   ├── prefs/               DataStore: profile & settings (private, excluded from backup)
│   └── ProductRepository    cache-first (24 h), offline fallback, search rate-limit cache
├── ocr/OcrService           ML Kit (EN/FR/ES) + Tesseract (Arabic)
└── ui/                      Compose screens, ViewModels, navigation, theme
```

## Gluten rules (GlutenAnalyzer)

| Result | When |
|---|---|
| 🔴 Contains gluten | Wheat, barley, rye, malt, spelt, triticale, kamut, semolina, bulgur, couscous, seitan, brewer's yeast… are found in the ingredients (EN/FR/ES/AR plus common DE/IT terms), or gluten is declared as an allergen |
| 🟠 Possibly | "May contain / traces / made in a factory…" statements, or oats not stated to be gluten-free, or an ingredient of unknown source (modified starch, flour, dextrin, HVP, soy sauce, yeast extract), or a gluten-free label that contradicts the ingredients |
| 🟢 Gluten free | **Only** with a gluten-free label or certification (crossed grain, AOECS, GFCO…) **and** nothing contradicting it |
| ⚪ Not verified | No gluten ingredient found but no label, or no ingredient data at all |

Special cases handled:
- *buckwheat / blé noir / trigo sarraceno*, *maltodextrin*, *corn semolina* are **not** treated as gluten.
- Codex gluten-free wheat starch is accepted **only** in products labelled gluten-free.
- Wheat glucose syrup, dextrose and maltodextrin are noted as EU-exempt (Reg. 1169/2011 Annex II).
- An OCR photo **can never** return 🟢, because a label claim has to be checked on the pack.

## Health score (HealthScorer)
1. Nutri-Score (2017) point tables per 100 g/ml: unfavourable points (energy, sugars, saturated fat, sodium) minus favourable points (fibre, protein).
2. Piecewise mapping to 0–100: A ≈ Excellent, B ≈ Good, C ≈ Good/Moderate, D ≈ Moderate/Poor, E ≈ Poor/Very poor.
3. Explained deductions: NOVA 4 −5; −3 per additive under regulatory action (E171, E249–E252, Southampton colours, E320), capped at −9.
4. **No score is shown** if energy, sugars, saturated fat or salt is missing.

The traffic-light chips use UK FSA front-of-pack thresholds. Fibre and protein claims follow the EU nutrition-claim thresholds.

## OCR
- **English, French, Spanish**: Google ML Kit on-device Latin text recognition.
- **Arabic**: ML Kit does not support Arabic script, so the app uses **Tesseract4Android** with the `tessdata_fast` Arabic model (~1.4 MB). The model downloads from `github.com/tesseract-ocr/tessdata_fast` the first time Arabic is used, then works offline.
- The user can correct the recognised text before analysis.

## Open Food Facts usage
- Product: `GET /api/v2/product/{barcode}`. Text search: `/cgi/search.pl`. Category/label search: `/api/v2/search`.
- The app sends the User-Agent `FoodScanAI/<version> (Android; <applicationId>)`. **Before publishing**, register your app with Open Food Facts and add a contact email to that User-Agent in `FoodScanApp.kt`, as their API policy asks.
- Rate limits are respected: products are cached for 24 h and searches for 10 min.

## Testing with real barcodes
- `3017620422003` is the example product used in the Open Food Facts documentation. Expect ⚪ *Not verified*: it has no gluten ingredient and no gluten-free label. Its health score should be *Very poor* (high sugar and saturated fat).
- Scan products from your own kitchen. The most useful checks:
  - a wheat bread or biscuit → 🔴
  - plain rolled oats → 🟠
  - a product carrying the crossed-grain symbol → 🟢
  - chocolate with "may contain wheat" → 🟠
- Data quality depends on Open Food Facts. Use **Fix on Open Food Facts** on the product screen to correct entries.

## Known limitations
- The ingredient explanations in the knowledge base are written in English. All interface text, gluten reasons and warnings are fully translated into French and Arabic.
- Keyword detection cannot read meaning the way a person does. Unusual wording falls back to 🟠 or ⚪, never 🟢.
- This is an information tool, not medical advice.

## License notes
Product data © Open Food Facts contributors, ODbL. Tesseract and tessdata: Apache 2.0. ML Kit: Google APIs Terms.
