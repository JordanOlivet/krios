# The store projects of Krios: Storage & Logistics (R-8.1)

R-8.1 opens the CurseForge and Modrinth projects of Krios: Storage & Logistics early, because both stores review a new project before it is public. The user started it on 2026-12-04, after the 0.3.0 release.

## Found

What each store asks of a project with no file yet:

- **Modrinth does not review a project without a version.** A draft can be created with no file: it holds the slug and gives the project id. It goes to review only once a first version is uploaded. Krios met this on 2026-11-22: Core's project waited for the `core/v0.1.0` tag. So opening the Modrinth project early reserves the slug and nothing more. The review starts with the mod's first version.
- **Modrinth's review time** (its support article "Project review times", dated 2026-10-07): the aim is 24 to 48 hours, "with fluctuations averaging two to four weeks, sometimes longer". Core was approved within the day on 2026-11-25. A first version of Storage & Logistics may stay hidden on Modrinth for weeks after its tag.
- **A Modrinth project under review does not resolve by slug** (2026-11-25): the release workflow needs the project id, not the slug.
- **CurseForge**: the project is created by hand, with a name, a summary ("preferably no longer than 1 sentence"), a description that says what the project adds, and a logo of 400×400 pixels that is not a plain colour. Core's CurseForge project existed without a file from 2026-11-22 to the first upload on 2026-11-25. Not found in CurseForge's pages: whether a project is approved before its first file, and how long the review takes.

**Modrinth's rule on generative AI** (Content Rules, section 6, announced 2026-08-13, enforced since 2026-09-27). Read on `modrinth.com/legal/rules` and in the news article "AI policy and disclosures". Nothing in this repository mentioned it before today.

- 6.1: the "Contains AI-generated content" disclosure must be set when "a substantial portion of the project's code is a product of AI output", or when "any element of the project's page such as description or publishing relies on generative AI". It is set in the project's settings, tab "Disclosures". The public API does not show it, so it cannot be read back from here.
- 6.2: "No images uploaded to a gallery, icon, description, or any other part of a project page may be created or derived from generative AI output."
- 6.2: "Projects may not be published publicly if the contents are primarily or entirely a product of AI output." The article's summary: "AI-assisted projects, where the human creator contributed in a primary and significant way, are allowed but must disclose that AI assistance was used."

What it means for Krios, as Claude reads it:

- Krios's code is written with Claude, and so are the store descriptions. The disclosure applies to the three projects: Core, Industry and Storage & Logistics.
- The icons of Core and Industry on Modrinth are the 32×32 drafts Claude drew by script from the user's idea (2026-11-25). Their polish by the user is in R-5 and is not done. As rule 6.2 is written, these drafts are not allowed as Modrinth icons.
- Whether Modrinth counts Krios as "AI-assisted" or as "primarily a product of AI output" is its moderators' call. The user designs the mods, decides, tests in play and draws the textures; Claude writes most of the code.

CurseForge's only rule on AI, in its moderation policies (modified 2026-10-22), is a disclaimer on showcase pictures modified by AI that may misrepresent the mod.

## The user's answers (2026-12-04)

- **Modrinth's rule was known to him.** Core and Industry are held back by Modrinth's moderation because the code is written with Claude: the API gives `status: withheld` for both (they open by their link and are absent from the search), `approved: null`. The line "Core was approved on Modrinth" of 2026-11-25 does not hold today. The disclosure is set on both projects.
- **Decision**: Krios publishes on Modrinth as it is. The code written by Claude settles the verdict, so nothing is done about the icons or the rest to change it.
- **The first texts were refused.** They dwelt on having nothing to ship, and they tied the mod to Krios. The projects stay unlisted until the first release, so the page does not say the mod is in development.
- **A design fact for R-8.2**: the mod works with any block that holds items, beside the Krios network. Other mods' storage, machines and the rest can be managed with Storage & Logistics. `docs/VISION.md` follows.

## Done

- Roadmap: R-8 and R-8.1 in progress. `docs/STATUS.md` states Modrinth's verdict and the decision.
- `docs/listing/storage/summary.txt` and `description.md`: what the mod does (transport, digital storage, autocrafting), with any inventory block, and what it requires. The user accepted the second draft "for now": the texts will be reviewed as the mod takes shape, and nothing is sent to a store yet.
- Icon: four 32×32 drafts on a comparison board, drawn by script outside the repository. The user asked for the K of the other two icons inside a crate with a cable, the idea of 2026-11-25 (crate corners as Storage's contour). A: the four corners joined by a thin cable. B: the same with a thick cable. C: a whole copper crate, a cable plugged into each side. D: the same crate in steel with copper corners.
- The user chose draft D ("I like it a lot"). It is in `docs/art/icons/`: `krios_storage-draft-32.png`, and `krios_storage-512.png` for the stores, scaled without smoothing. `ART-DIRECTION.md` names the contour. The K is the Core draft's, pixel for pixel. The icon enters the jar with the mod's code.

## The projects exist (2026-12-05)

The user created both by hand.

- **Modrinth**: project id `r1apzH24`, slug `krios-storage-logistics`, status `draft`. Read with the listing token: the body and the summary match `docs/listing/storage/`, the license is LGPL-3.0-or-later, the source and issues links point to the repository, the icon is set. Claude pushed the categories (`modrinth.py storage push-categories`: technology, storage, transportation) and read them back. `modrinth.py` knows the project as `storage`.
- Modrinth's environment (client and server) cannot be set yet: a `PATCH` of `client_side` and `server_side` answers 204 and changes nothing. The newer API shows it as a list built from the versions (`client_and_server` for Core), so it comes with the first version.
- **CurseForge**: project id `1852255`, waiting for its moderation's review (the user, 2026-12-05: a few hours to a few days, as for the other two mods). Its page is not read back from here. The release workflow will need both ids when the mod has a build: `STORAGE_CURSEFORGE_ID` = `1852255`, `STORAGE_MODRINTH_ID` = `r1apzH24`.
- R-5 also holds the polish of this third icon (the user).

## Open for R-8.2

- Core's design gates the transport cable behind tier 2 of the core, and the core gains its data XP from Krios machines. A base with no Krios machine has no source of XP: the gate has to be thought again for a mod that serves any base. The user (2026-12-04): this goes to a grilling session when the mod's design starts, and the summary and the description may be reviewed after it.

## Not verified

- That CurseForge approves a project with no file.
- CurseForge's page: its texts, logo, categories and license were set by hand.
