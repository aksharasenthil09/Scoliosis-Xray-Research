# Scoliosis X-ray Research

**A student educational research and source-code archive exploring Google Gemini interpretations of scoliosis-related X-ray images from a Kaggle dataset.**

This is **not a standalone application, medical device, diagnostic system, or clinically validated tool**. The experimental X-ray code was separated from the main Posture Assessment Android application. This repository preserves that code for inspection and future controlled research; it does not modify or distribute the separate Posture Assessment application.

## Overview and current status

The archive contains seven Kotlin source files from an Android-based prototype. They describe an image-selection, consent, remote Gemini request, explanation-display, and PDF-export workflow. There is no Gradle project, Android manifest, generated `BuildConfig`, launcher configuration, test suite, or standalone dataset in this folder. Four exported PDF reports are present under `reports/`.

The source was inspected statically. **No Android application was built or run, no Gemini API was invoked, and no model output or performance result was verified during this review.** Existing UI strings such as "screening," "Severity," and "MedGemma" are inherited prototype labels, not evidence of diagnostic capability or a different model implementation.

## Motivation

This student project explores how a general multimodal model describes visible spinal features in research X-ray images, how prompts shape those descriptions, and how uncertainty should be communicated. It also provides a source-level case study of the privacy and reproducibility problems involved in sending medical images to a remote AI service.

## Research questions - proposed, not answered here

- How consistently does the configured Gemini model describe the same approved image across repeated requests?
- How do image quality, framing, annotations, and prompt wording affect its descriptions and uncertainty?
- Does the response formatter preserve uncertainty, or can its default labels create false reassurance?
- How should explanations be reviewed against documented reference annotations without treating model-generated text as a diagnosis?

No answers, evaluated sample counts, benchmark comparisons, or quantitative findings are claimed in this archive.

## Dataset

This exploratory project used the [Scoliosis X-ray Dataset](https://www.kaggle.com/datasets/salmankey/scoliosis-x-ray-dataset-yolov5-format-disks), published by **salmankey** on Kaggle and listed there under the **MIT License**, to investigate how a multimodal AI model interprets spinal images. The experiments were conducted for personal learning and educational research purposes.

No standalone dataset images are included in this repository. The four sample PDF reports under `reports/` contain embedded X-ray images from this dataset. The underlying image provenance and the publisher's rights to license those images have not been independently verified; the Kaggle license listing does not establish their provenance.

## Gemini model and implemented methodology

The implementation is in [GeminiService.kt](src/main/kotlin/com/example/postureappclean/GeminiService.kt).

| Detail | What the source implements |
| --- | --- |
| Model constant | `gemini-3.1-pro-preview` |
| API workflow | Synchronous OkHttp POST on a manually started background `Thread` to `https://generativelanguage.googleapis.com/v1beta/models/{MODEL_NAME}:generateContent` |
| Authentication | `BuildConfig.GEMINI_API_KEY`, passed in the URL query string; the archive contains no generated `BuildConfig` or configuration loader |
| Image input | Selected URI, provider MIME type or `image/jpeg` fallback, entire byte stream read into memory, Base64 with `NO_WRAP`, supplied through `inline_data` alongside the prompt |
| Generation settings | `temperature = 0.0`, `topP = 0.8`, `maxOutputTokens = 2000` |
| Timeouts | Connect 60 seconds; read/write 180 seconds; entire call 240 seconds |
| Response handling | Reads the first candidate, concatenates its text parts, checks for missing/empty content, and formats a report using case-insensitive substring matching |
| Connection helper | Sends `Reply with exactly: OK`; its Home screen button is disabled by default |

Model availability, account access, cost, server-side behavior, and the validity of these request settings have **not** been checked online. A model-name constant is not evidence that a request succeeded. The connection helper passes `200` to `sendTextPrompt`, but that function's `maxTokens` parameter is unused: its request also sets `maxOutputTokens` to `2000`.

### Existing prompt and output interpretation

The image prompt asks for exactly four labelled lines:

- **Impression:** one of four options, from "Scoliosis not clearly visible" to "Unable to assess."
- **Severity:** "No obvious scoliosis," "Mild," "Moderate," "Severe," or "Not assessable."
- **Region:** thoracic, lumbar, thoracolumbar, double curve, or not clearly identifiable.
- **Reason:** one short visible image observation.

It instructs the model to avoid diagnosis, Cobb angles, treatment, and a model-written disclaimer, and to ignore image overlays and markings. The formatter then appends a fixed educational/non-diagnostic disclaimer. These instructions do not validate the output or remove overlays from the transmitted image.

Two important limitations are preserved in the code: the prompt's uncertainty fallback uses reassuring labels, and the formatter assigns "Scoliosis not clearly visible" / "No obvious scoliosis" when expected phrases are absent. Substring matches can also be affected by negation or wording elsewhere in a response. These labels are **not measured findings or evidence of disease absence**. There is no structured schema enforcement, clinical severity rubric, Cobb-angle measurement algorithm, or demonstrated accuracy assessment.

## Existing source-code architecture

All seven source files remain under the inherited package `com.example.postureappclean`.

| Source file | Actual role |
| --- | --- |
| [HomeActivity.kt](src/main/kotlin/com/example/postureappclean/HomeActivity.kt) | Programmatic entry screen; opens consent; retains the hidden-by-default Gemini text connection-test button. |
| [ConsentActivity.kt](src/main/kotlin/com/example/postureappclean/ConsentActivity.kt) | Requires an acknowledgement checkbox, clears the previous in-memory X-ray session, and opens image selection. |
| [XrayUploadActivity.kt](src/main/kotlin/com/example/postureappclean/XrayUploadActivity.kt) | Uses Android `GetContent` with `image/*`; previews a selected image; asks separately about remote Gemini processing; reads its bytes and starts the request. Updates the UI and stores the formatted response before opening results. |
| [GeminiService.kt](src/main/kotlin/com/example/postureappclean/GeminiService.kt) | Builds image/text requests, handles HTTP and JSON responses, logs responses/errors, and converts free text into a fixed report format. |
| [XraySessionStore.kt](src/main/kotlin/com/example/postureappclean/XraySessionStore.kt) | Holds the image URI and summary in a process-memory singleton. The `medGemmaXraySummary` name is legacy; the implemented service is Gemini. |
| [XrayResultsActivity.kt](src/main/kotlin/com/example/postureappclean/XrayResultsActivity.kt) | Displays the selected image and formatted explanation; offers a button calling the PDF exporter. |
| [PdfGenerator.kt](src/main/kotlin/com/example/postureappclean/PdfGenerator.kt) | Creates an Android PDF containing the image and formatted explanation, saves it to public Documents storage, and opens an Android sharing chooser. |

### PDF behavior preserved in the source

The exporter uses Android `PdfDocument` with 595 by 842 point pages and adds pages as needed. It draws the image into a fixed 300 by 360 point rectangle, which can distort its aspect ratio. Text is split into 80-character chunks rather than wrapped by words or measured width; the line helper limits text to 90 characters.

The filename is `xray_scoliosis_report_<timestamp>.pdf`. Android 10/API 29 and later use MediaStore; earlier versions use a public filesystem path. Both retain the inherited `Documents/PostureAnalyzer` destination. Sharing uses `ACTION_SEND`; the legacy branch returns a `file://` URI, whose permissions and compatibility require testing in a future host. Four exported PDFs are included under `reports/`; they are prototype outputs, not independently validated research results.

## Research workflow

**Implemented in the archived source:** Home -> acknowledgement -> select/preview an image -> separate remote-processing consent -> Gemini request -> formatted explanation -> optional PDF export.

**Proposed research process:**

1. Identify the exact Kaggle dataset and version; document its license and permission for remote processing.
2. Select and de-identify an approved sample set; document exclusions, sample counts, and reference-annotation provenance.
3. Establish an appropriate private host and credential-handling design before any authorized execution.
4. Record the actual model identifier, prompt, request settings, date, sample reference, errors, and model response for each experiment, without publishing identifiers or credentials.
5. Review uncertainty and formatting failures; use documented reference labels only where legitimately available.
6. Write an educational research report explaining the method, observations, failures, and limitations. Manually add only publication-reviewed PDFs to [reports/](reports/).

Completion of these proposed steps is not documented, and they are not automated by the surviving source. There is no Kaggle ingestion, batch evaluation, experiment runner, ground-truth comparison, or statistical analysis pipeline here.

## How to review or reproduce

### Feasible now: source review

Read the architecture table, follow the call from `XrayUploadActivity` to `GeminiService`, inspect the exact prompt and formatter, and trace the PDF save/share branches. No build, API key, dataset download, or network call is needed for that review.

### Not reproducible from this folder alone: live execution

This is not an installable project. No working build command, dependency lock, generated key class, manifest, or runnable test configuration is supplied. Dependency versions asserted by an earlier host cannot be confirmed from these files alone.

A future, separately reviewed Android host would require Kotlin/Android tooling, AndroidX Activity and AppCompat, OkHttp, compatible activity/theme/permission configuration, and a generated `com.example.postureappclean.BuildConfig.GEMINI_API_KEY`. Android provides the JSON, Base64, URI, graphics, PDF, and MediaStore APIs used here. The example configuration file is a template only; **nothing in this archive reads it automatically**.

Do not commit real credentials. Do not distribute a client containing a usable API key: generated client configuration is recoverable. A controlled credentialed service and removal of sensitive logging are proposed safeguards, not implemented features. This documentation does not instruct you to rebuild the main Posture Assessment application.

## Research Reports

The PDF reports included in this repository are sample outputs generated by the experimental scoliosis X-ray analysis module developed as part of this student research project. The module uses Google Gemini to analyse scoliosis-related X-ray images sourced from Kaggle and generate explanatory reports.

These reports are provided solely to demonstrate the experimental workflow and the model's generated responses. They have not been independently validated by medical professionals and must not be used for diagnosis, treatment planning, or clinical decision-making.

- [xray_scoliosis_report_1781959153985 - no scoliosis keggle.pdf](reports/xray_scoliosis_report_1781959153985%20-%20no%20scoliosis%20keggle.pdf)
- [xray_scoliosis_report_1782141640829 - moderate keggle.pdf](reports/xray_scoliosis_report_1782141640829%20-%20moderate%20keggle.pdf)
- [xray_scoliosis_report_1782209484961 mild thoraic.pdf](reports/xray_scoliosis_report_1782209484961%20mild%20thoraic.pdf)
- [xray_scoliosis_report_1782210323203 - keggle.pdf](reports/xray_scoliosis_report_1782210323203%20-%20keggle.pdf)

**Publication checks:** Visual inspection of all four reports found no visible patient names, dates of birth, medical record numbers, hospital identifiers, or other identifying information. PDF metadata inspection found no identifying metadata. These checks do not establish complete de-identification. The source is the salmankey dataset linked in the Dataset section, listed under MIT on Kaggle. The underlying image provenance and the publisher's authority to license the images have not been independently verified, so the listing alone does not resolve those questions. No original dataset copyright notice or dataset-specific license file was available in existing project materials or the readable Kaggle page content; any applicable original copyright and license notices must be retained when redistributing third-party materials.

X-ray images used in the sample research reports were sourced from the Scoliosis X-ray Dataset published by salmankey on Kaggle, listed under the MIT License. Google Gemini, developed by Google, was used for experimental image interpretation. The reports are educational demonstrations and are not intended for medical diagnosis.

No measured accuracy, clinical validation, or systematic evaluation is claimed. The inherited UI estimate of "1-3 minutes" is a message in the source, not a benchmark.

## Limitations

- Android host integration, dependency versions, permissions, model availability, and live execution remain unverified.
- Images are not checked for spinal anatomy, format correctness, size, orientation, or diagnostic suitability. No resizing, compression, DICOM decoding, or de-identification is implemented before transmission.
- Reading an entire image can consume substantial memory and occurs before the service's background request thread starts.
- Consent is an acknowledgement, not proof of image ownership, de-identification, or authorization for cloud processing.
- A temperature of zero does not establish repeatability or truth. No model fine-tuning or training is implemented.
- The formatter is heuristic and can assign reassuring defaults to unrecognized or uncertain text.
- Session state is process-local; URI access and state may be lost after process death. Requests are not lifecycle-aware or explicitly cancellable.
- PDF scaling, character-based wrapping, public storage, and legacy sharing can affect presentation, privacy, or compatibility.

## Privacy, security, and ethics

The selected image bytes are sent to Google's remote Gemini service. The consent dialog's claim that names and other identifiers will not be sent is **not enforced by the code**: names burned into pixels, image metadata, or other identifying content may travel with the unchanged bytes. An instruction to ignore overlays does not redact them. Do not use identifiable patient data or assume the app processes images only on-device.

The service logs the raw HTTP response, returned text, usage metadata, and exceptions. HTTP error bodies can reach the UI. Credentials are placed in query-string URLs. Logs, traces, outputs, selected images, and exported PDFs therefore need careful handling before any execution or publication.

Keep datasets, medical images, identifiers, API keys, logs, and private reports out of Git. The ignore rules are preventive defaults, not a privacy guarantee, and do not remove already-tracked data. Only reviewed, authorized, de-identified research report PDFs belong directly in `reports/`.

`gemini.properties.example` contains a placeholder only. No hardcoded credentials or standalone image files were identified in the source and configuration review. Visual review of all four PDF reports found embedded X-ray images and no visible patient identifiers; PDF metadata inspection found no identifying metadata. Although the dataset is listed under MIT on Kaggle, underlying image provenance, the publisher's licensing authority, and complete de-identification remain unverified; these checks do not certify suitability for publication. There is no `.git` metadata in this folder, so tracked files and commit history cannot be audited.

## Repository structure

```text
Scoliosis-Xray-Research/
|-- README.md
|-- LICENSE
|-- .gitignore
|-- gemini.properties.example
|-- reports/
|   `-- (four exported PDF reports)
`-- src/main/kotlin/com/example/postureappclean/
    |-- HomeActivity.kt
    |-- ConsentActivity.kt
    |-- XrayUploadActivity.kt
    |-- GeminiService.kt
    |-- XraySessionStore.kt
    |-- XrayResultsActivity.kt
    `-- PdfGenerator.kt
```

## Before publication

The dataset source and listed MIT license are documented above. Record the dataset version, samples actually used, and applicable processing permissions; retain any original dataset copyright and license notices when available. If reporting experiments, supply their actual configuration and observations, evaluation method, limitations, and publication-reviewed PDFs. Confirm source-code reuse rights and permission to redistribute any images embedded in the reports. Respect Google Gemini, Android/AndroidX, OkHttp, and dataset terms separately. No third-party model weights or training dataset are bundled.

## Acknowledgements

- Google Gemini, developed by Google, was used for experimental multimodal X-ray interpretation.
- **salmankey** published the Scoliosis X-ray Dataset on Kaggle, which hosted the images used for educational experimentation. The source link, listed MIT license, and provenance caveat are documented in the [Dataset section](#dataset).
- This is an independent student project and is not affiliated with or endorsed by Google or Kaggle.

## MIT License

Original code and documentation that Akshara Senthil has the right to license are available under the [MIT License](LICENSE), copyright (c) 2026 Akshara Senthil. The MIT License covers only original project code and documentation that the author has the right to license. It does not grant rights to third-party X-ray images (including those embedded in reports), datasets, third-party libraries, or Google Gemini and its services; their respective licensing terms and permissions apply, including the dataset's listed MIT terms. This project's copyright notice does not replace any original third-party copyright or license notices.

## Educational and non-diagnostic disclaimer

This student research/source-code archive is not a standalone application, medical device, or clinically validated tool. AI-generated image descriptions and inherited severity labels must not be used to diagnose scoliosis, determine Cobb angles, select treatment, or replace professional clinical assessment. No model execution or clinical result is claimed by the static review.
