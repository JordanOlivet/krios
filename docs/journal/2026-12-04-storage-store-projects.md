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

- Krios's code is written with Claude, and so are the store descriptions. The disclosure applies to the three projects: Core and Industry, which are public, and Storage & Logistics.
- The icons of Core and Industry on Modrinth are the 32×32 drafts Claude drew by script from the user's idea (2026-11-25). Their polish by the user is in R-5 and is not done. As rule 6.2 is written, these drafts are not allowed as Modrinth icons.
- Whether Modrinth counts Krios as "AI-assisted" or as "primarily a product of AI output" is its moderators' call. The user designs the mods, decides, tests in play and draws the textures; Claude writes most of the code.

CurseForge's only rule on AI, in its moderation policies (modified 2026-10-22), is a disclaimer on showcase pictures modified by AI that may misrepresent the mod.

## Done

- Roadmap: R-8 and R-8.1 in progress.
- Drafted, not validated by the user yet, not sent anywhere: `docs/listing/storage/summary.txt` and `description.md`. The page says the mod is in development, with no version, and lists what is planned in the vision's order: the transport cable, digital storage, autocrafting.

## Waits for the user

- The validation of the two texts.
- The Modrinth disclosure on Core and Industry, and what to do with their icons.
- The icon of Storage & Logistics: its contour around the K is the mod's own (`ART-DIRECTION.md`, "Mod icons").
- The creation of the two projects. CurseForge is by hand. Modrinth is by hand too: one project per mod does not earn a subcommand in `modrinth.py`.

## Not verified

- That CurseForge approves a project with no file.
- The disclosure state of Core and Industry on Modrinth: only the user sees it.
