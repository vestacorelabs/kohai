# Sources

What comes with Kohai from other people, where it comes from, and under which license. The full notices are in [NOTICE](../NOTICE).

## The credits page

The same list is in the product itself. On the site, the About page has a "Credits and licenses" button. In the app, "Credits and licenses" is the last row of About. Both name each work, its author and its license, and the trademarks below, and point to NOTICE for the full texts.

## In the repository

| Part | Where | Source | License |
|---|---|---|---|
| IBM Plex Sans Hebrew, IBM Plex Mono | `web/fonts/` | IBM, through the fontsource packages | SIL Open Font License 1.1 |
| Heebo | `web/fonts/` | Oded Ezer and Meir Sadan, through fontsource | SIL Open Font License 1.1 |
| Doto | `web/fonts/` | Oliver Lalan, through fontsource | SIL Open Font License 1.1 |
| Material Symbols Rounded | `web/fonts/ms-rounded.woff2` | Google | Apache License 2.0 |
| The Android robot, among the category icons | `web/fonts/ms-rounded.woff2` (the "android" symbol) | Google | Creative Commons Attribution 3.0 |
| PDF.js 6.5.438 (legacy build) | `web/pdfjs/` | Mozilla, the `pdfjs-dist` package | Apache License 2.0. The scripting engine is left out |
| The list of common passwords | `app/data/common-passwords.txt.gz` | The NCSC list in SecLists, passwords of 8 characters and longer | MIT |
| The list of 156 jobs | `web/jobs.json` | Written for Kohai, in Hebrew and English | AGPL-3.0, as Kohai |
| Content packs | `web/packs/` | Written for Kohai. Each guide follows the vendor's or the standard's own documentation, listed at its end | AGPL-3.0, as Kohai |

The icon file that is served holds only the icons Kohai shows (66 KB in place of 532 KB). `tools/subset_icons.py` makes it from the full file, `tools/fonts/ms-rounded-full.woff2`, and `tests/test_icons.py` fails when the code names an icon the served file lacks.

The fonts and icons are served by the Kohai server itself. The pages load nothing from Google or any other outside address.

## Trademarks

Android is a trademark of Google LLC. Linux is the registered trademark of Linus Torvalds. Windows is a trademark of the Microsoft group of companies. Kohai is not affiliated with or endorsed by them. Their names and the category icons for them (the Android robot, a terminal for Linux, a window for Windows) only say what a category is about.

## Downloaded by the installer

The language model for search by meaning is downloaded during the install, checked against a fixed SHA-256, and kept in the data folder. It is not part of the repository.

| Model | When | Source | License |
|---|---|---|---|
| bge-m3, quantized ONNX | Machines with 3 GB of memory or more | BAAI, the ONNX export by Xenova on Hugging Face | MIT |
| paraphrase-multilingual-MiniLM-L12-v2, quantized ONNX | Machines with less memory | sentence-transformers on Hugging Face | Apache License 2.0 |

`KOHAI_MODEL=off` before the install downloads neither. Search and written answers then work by words.

## Python packages

The server's packages are pinned with their hashes in `requirements.txt` and installed with `--require-hashes`. The image build runs `pip-audit`, and the installer shows what it found. Each package keeps its own license, listed in its metadata inside the image.

## Docker images

| Image | When | License |
|---|---|---|
| `python:3.13-slim` | Always, as the base of the server's image | The Python Software Foundation License, and the licenses of the Debian packages in it |
| `axllent/mailpit:v1.34` | Only with `--demo`, as a test inbox | MIT |
