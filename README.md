# JHunt — Job Application Tracker

A local-first Java Swing desktop application by Nathan Addo, designed to organise job applications and tailor application materials.

![Application dashboard with synthetic records](docs/dashboard.png)

## Features
- Create, edit, search and filter application records by status.
- Track contacts, salary information and follow-up notes.
- Store CV text locally, compare job-description keywords and draft rule-based cover letters.
- Track application milestones through a changing visual theme.
- Save records as JSON, with temporary-file replacement, corrupt-file backups and rollback on reported save failures.

## Run locally
Requires JDK 17 or newer and a graphical desktop. No external Java libraries are required.

- Windows: run `run.bat` (requires PowerShell).
- Linux/macOS: run `sh run.sh` from a terminal.
- Headless smoke test: `sh run.sh --check` or `run.bat --check` on a Windows desktop.

The application stores personal information locally in `data/`, which is excluded by `.gitignore`. It is not encrypted. Do not commit your real records or CV. Cover letters are templates, not AI-generated; review them before sending.

## Architecture
| Package | Responsibility |
|---|---|
| `jhunt.model` | Application records and status |
| `jhunt.store` | JSON parsing, persistence and profile storage |
| `jhunt.ui` | Swing views, navigation and theme |
| `jhunt.words` | Keyword matching |
| `jhunt.letter` | Rule-based letter generation |

## Screenshots
All screenshots use synthetic application records and the asset-free theme.

[Listing](docs/listing.png) · [CV](docs/cv.png) · [Cover letter](docs/cover.png) · [Word bank](docs/words.png)

## Development and scope
The themed application was independently developed by Nathan Addo, as confirmed by the author. Original retained archive timestamps span 30 September–6 October 2026; these are file metadata, not verified commit dates. The December 2026 portfolio review included assistant-prepared persistence and validation fixes, documentation and release packaging.

This edition omits unverified third-party artwork and custom fonts. The bundled Cinzel, Cinzel Decorative and EB Garamond fonts retain their SIL Open Font License notices. The application uses local files, not live job-board APIs, and does not submit applications automatically.

## Licence
No open-source licence has been selected for the application source. Third-party font licences are in `fonts/`. Public visibility does not itself grant permission to redistribute or modify the application.
