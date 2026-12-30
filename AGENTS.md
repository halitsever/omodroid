# AGENTS.md

omodroid is a planned Android launcher and overlay for the Omoda 5 (2023) infotainment head unit, for owners who want to customize it. The repo holds docs, head unit research notes, prototype apps from that research in `apps/`, license and CI. The launcher itself has no code yet.

## Verify a change

- CI (`.github/workflows/ci.yml`) runs two checks: `npx -y prettier@3.6.2 --check .` and `bash scripts/check-private-data.sh`.
- Prettier reads `.prettierrc` (`printWidth: 180`) and covers Markdown and YAML too. Run `npx -y prettier@3.6.2 --write <file>` on every file you add or edit before pushing.

## Docs site

- The project website is a VitePress site in `docs/`, published to https://projects.halit.org/omodroid/ by `.github/workflows/docs.yml`.
- Build it with `cd docs && npm ci && npm run build`. `npm run dev` starts a local server.
- The site and the README describe what the repo contains: the planned launcher, with no feature list or release date, and the prototype apps with their install guide (`docs/install.md`, in Turkish `docs/tr/install.md`). Neither carries private details from the research.
- The site looks like the head unit: the Chery launcher's navy screen, left bar, gradient tiles and cyan accent, all drawn by the project with no image taken from Chery. The home screen's 3D car is DR1KING100K's Sketchfab model under CC BY 4.0, simplified into `docs/public/models/omoda-c5.glb` (credit and changes in `omoda-c5.LICENSE.txt` beside it) and staged in `docs/.vitepress/theme/car/scene.ts`. Keep its credit in the car card and the footer.

## Head unit research

- `research/` holds notes from inspecting the head unit over ADB: `head-unit.md` for what is known, `runs/` for one file per session. It is not part of the docs site, so the site rule above still holds.
- The repo is public. Never write a serial number, VIN, licence plate, MAC address, IMEI, Android ID, display unique ID, IP address, owner-set name or account data into it, in notes, output, screenshots or commit messages. `research/README.md` has the full list.
- `scripts/check-private-data.sh` catches the common identifier shapes. It cannot recognise a serial number, so read every pasted output before committing.
- Inspection is read-only unless the owner asks for a change, and each run file states what changed on the unit.

## Gotchas

- Describe only what the repo contains. The launcher has no code yet, so README and docs list no launcher features, and they present the prototype apps as unofficial and say which of them has run on a unit.
- `apps/` builds with each app's `build.sh`, not Gradle, and CI does not build it. Recordings for the exhaust app stay out of the repo (`.gitignore`).

## Conventions

- Commit subjects in conventional-commit style, in English, subject line only: no body, no trailer.
- Work on a branch and open a PR against `main`. The owner merges.
- Write new text without emoji. Keep code comments short, one line where possible, and say why.
- The README follows the owner's template. Keep every image served from `halitsever-api.vercel.app` byte-for-byte; only the issue wrapper link may be corrected. `assets/readme-banner.webp` replaces the template's icon and `api/repo-title` image, so don't add them back.
- Leave version bumps and releases to the owner.
