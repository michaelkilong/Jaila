# Jaila.Ai (Android)

Remove vocals from any song, fully on-device. No accounts, no analytics, audio is never uploaded.

## Structure

```
Jaila/
├── settings.gradle.kts, build.gradle.kts, gradle.properties
├── .github/workflows/android.yml      CI: fetch model -> build APK -> artifact (+ release on tags)
├── tools/inspect_model.py             print ONNX input/output shapes
└── app/
    ├── build.gradle.kts
    └── src/main/
        ├── AndroidManifest.xml
        ├── assets/models/model.json   model contract (n_fft, hop, dim_f, dim_t ...)
        ├── res/                       theme, adaptive icon, notification icon
        └── java/com/eimemes/jaila/
            ├── MainActivity.kt, JailaApp.kt
            ├── audio/       AudioDecoder (MediaCodec + resample), Fft, Stft, PcmFile, WavWriter
            ├── separation/  ModelConfig/ModelStore, OnnxSeparator (NNAPI->CPU), SeparationPipeline
            ├── service/     SeparationService (foreground), JobState/JobRepository
            ├── data/        Settings (SharedPreferences), Library (JSON file)
            ├── export/      StemExporter (MediaStore -> Music/Jaila)
            └── ui/          Home, Result, Stems, About, Settings, components, ViewModel
```

## Pipeline

pick file -> MediaCodec decode -> 44.1 kHz stereo PCM temp file -> windows of `hop*(dim_t-1)` samples
-> STFT -> ONNX model -> iSTFT -> trim `n_fft/2` each side -> write vocals.wav + instrumental.wav
(instrumental = mix - vocals). Memory stays flat; progress, cancel and a wake lock run in a foreground service.

## Model (required, not in git)

The app needs an MDX-Net style 2-stem ONNX model: input and output `[1, 4, dim_f, dim_t]`
(L real, L imag, R real, R imag). Put its numbers in `app/src/main/assets/models/model.json`
(`python tools/inspect_model.py vocals.onnx` prints dim_f / dim_t; n_fft and hop come from the model's
source parameters). If the model outputs the instrumental, set `"target": "instrumental"`.

Check the licence of the weights allows redistribution inside an app before you ship.

Give CI the model in ONE of two ways (repo Settings -> Secrets and variables -> Actions -> Variables):

- `MODEL_RELEASE_TAG`: upload `vocals.onnx` as an asset of a GitHub Release in this repo, set the tag name. Works for private repos and big files from a phone browser.
- `MODEL_URL`: a direct https link to the file (optional `MODEL_SHA256`).

## Build on GitHub

Push to `main` (or Actions -> Android CI -> Run workflow). Download the APK from the run's
**Artifacts**. Tag `v0.1.0` to publish it as a Release.

## Not in v1 (shown in the mockups)

Format picker (WAV only), sample-rate picker (44.1 kHz), Quality tiers, Auto-delete source,
Theme switch, MP3/FLAC export, overlap-add for higher quality. Saving goes to Music/Jaila
(visible in the Files app) instead of a folder picker.

## v0.2

- **Theme**: System / Dark / Light (Settings → Appearance).
- **Output format**: WAV, M4A (AAC, built in), MP3 (optional, LAME).
  MP3 is off by default. Set repo variable `ENABLE_MP3` = `true` (Settings → Variables → Actions) to build it in.
  LAME is LGPL-3.0; the in-app licence screen lists it automatically when enabled.
- **Open source licences**: About → Open source licenses.
- **Low-RAM devices (2 GB)**: if loading the model crashes, turn off Neural Engine, or use the smaller
  `UVR_MDXNET_9482.onnx` model (set `MODEL_URL` and edit `model.json`: n_fft 4096, hop 1024, dim_f 2048, dim_t 256).

## v0.3

- Compact native-style UI: bare icons (no coloured tiles), smaller type, 14 dp cards, ChatGPT-style grouped settings.
- Animated splash (logo + Jaila.Ai slide up). Launcher icon has no background colour.
- Crash guard: if a separation run is killed, the next launch shows why (Android exit reason, RAM, stage),
  with a Copy button, and turns Neural Engine off.
- Low-RAM devices (< 3.5 GB): ONNX Runtime uses 2 threads, no graph optimisation, no memory arena.
- Default model is now UVR_MDXNET_9482 (30 MB). CI downloads it when the `MODEL_URL` variable is unset.
  **Delete the old `MODEL_URL` / `MODEL_SHA256` variables** to use it.

## v0.4.0

- Quality: optional large model (Voc_FT, downloaded in-app) and smooth blending (50% overlap).
- Report a bug / Send feedback. New internet permission, used only for these and the model download.
- New launcher icon and splash; APK is `jaila-ai.apk`.
- Versioning: features bump the middle number, bug fixes the last one.

### One-tap reports (optional; without it the app opens the user's email app)

1. Sign up at resend.com with the email that should receive reports, and create an API key.
2. In Vercel, import this repo as a new project with Root Directory `report-server`.
3. Add environment variables `RESEND_API_KEY` and `REPORT_TO`, then deploy (redeploy if added later).
4. In GitHub repo variables add `REPORT_URL` = `https://<your-project>.vercel.app/api/report`, then rebuild.

## License

Jaila.Ai is licensed under the **GNU Affero General Public License v3.0** (AGPL-3.0-only). See [LICENSE](LICENSE).

Copyright (C) 2026 michaelkilong

This program is distributed without any warranty; without even the implied warranty of merchantability
or fitness for a particular purpose.

Third-party libraries and model weights keep their own licenses (see About -> Open source licenses in the app).
The license covers this project's code, not the songs you process.

## v0.5.0

- Seek in separated songs: tap or slide the waveform, or skip 10 seconds.
- Animated status text while separating.
- "Large" model is now called "Advanced"; clearer message when there is no internet.
- Settings rows have one height.

## v0.6.0 (replaced by v0.5.1)

- Quality drop-down on Home: Fast, Better, Best.
- Simpler settings: format, save folder (default Music/Jaila), clear cache. Theme follows the system.
- Removed haptics, theme and hardware-acceleration switches (acceleration is automatic).

## v0.5.1

- Full settings screen is back, with shorter descriptions.
- Quality selector (Standard, Good, Advanced) sits next to the app name.
- Keeps from 0.6.0: save folder, automatic theme, no haptics.

## v1.5.2

Version numbers now start at 1.x (0.5.1 counts as 1.5.1). Features bump the middle number, fixes the last one.

- "Quality" button next to the app name.
- Shorter song cards; 10-second skip buttons removed (tap or slide the waveform).
- About explains how the machine learning works.

## v1.5.3

- Quality button without a border, with larger text.
- "Neural Engine" is now called "Speed boost".

## v1.6.0

- Terms of Use and Privacy Policy must be accepted on first launch (raise `TERMS_VERSION` in `data/Settings.kt` to ask again).
- Links to both on the About screen and in Settings.

## v1.6.1

- The waveform on the welcome screen is animated.

## v1.6.2

- Slowly moving copper glow on the welcome screen.
