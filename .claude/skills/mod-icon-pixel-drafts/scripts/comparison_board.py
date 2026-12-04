"""Build one HTML comparison board from 32 px icon candidates.

    uv run comparison_board.py out.html candidate-32.png [more.png ...]

Each candidate is shown at 128, 64, 32 and 16 px on a dark and a light store card.
The PNGs are embedded in the page, so the one file can be published as it is.
"""
import base64
import sys
from pathlib import Path

CARDS = {"dark": "#14171d", "light": "#e9ecf1"}
SIZES = (128, 64, 32, 16)

STYLE = """
body { font-family: system-ui, sans-serif; margin: 24px; background: #ffffff; color: #111111; }
section { margin-bottom: 28px; }
.card { display: inline-flex; align-items: flex-end; gap: 16px; padding: 16px; margin-right: 12px; border-radius: 8px; }
img { image-rendering: pixelated; }
"""


def data_uri(path: Path) -> str:
    return "data:image/png;base64," + base64.b64encode(path.read_bytes()).decode("ascii")


def card(src: str, label: str, ground: str) -> str:
    images = "".join(f'<img src="{src}" width="{size}" height="{size}" alt="{label}, {size} px">'
                     for size in SIZES)
    return f'<div class="card" style="background:{ground}">{images}</div>'


def main() -> None:
    if len(sys.argv) < 3:
        sys.exit("usage: comparison_board.py out.html candidate-32.png [more.png ...]")
    out, candidates = Path(sys.argv[1]), [Path(p) for p in sys.argv[2:]]
    sections = []
    for path in candidates:
        src = data_uri(path)
        cards = "".join(card(src, path.stem, ground) for ground in CARDS.values())
        sections.append(f"<section><h2>{path.stem}</h2>{cards}</section>")
    page = ("<!DOCTYPE html>\n<html lang=\"en\">\n<head>\n<meta charset=\"utf-8\">\n"
            f"<title>Icon candidates</title>\n<style>{STYLE}</style>\n</head>\n<body>\n"
            + "\n".join(sections) + "\n</body>\n</html>\n")
    out.write_text(page, encoding="utf-8")
    print(f"wrote {out} with {len(candidates)} candidate(s)")


if __name__ == "__main__":
    main()
