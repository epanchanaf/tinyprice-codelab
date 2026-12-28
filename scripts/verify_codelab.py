"""Comprueba los ejemplos que se copian desde el codelab sin ejecutarlos."""
from html.parser import HTMLParser
from pathlib import Path
import subprocess

ROOT = Path(__file__).resolve().parents[1]


class Codelab(HTMLParser):
    def __init__(self):
        super().__init__()
        self.steps = []
        self.links = []
        self.files = 0
        self.commands = 0
        self.block = None

    def handle_starttag(self, tag, attrs):
        attrs = dict(attrs)
        if tag == "article":
            self.steps.append(attrs["id"])
        elif "step-link" in attrs.get("class", "").split():
            self.links.append(attrs["href"].removeprefix("#"))
        elif tag == "pre":
            self.line = self.getpos()[0]
            self.file = attrs.get("data-file")
            self.block = []
            self.shell = False
        elif tag == "code" and self.block is not None:
            self.shell = attrs.get("class") == "language-shell"

    def handle_data(self, data):
        if self.block is not None:
            self.block.append(data)

    def handle_endtag(self, tag):
        if tag != "pre":
            return
        code = "".join(self.block)
        self.block = None
        if self.file:
            path = ROOT / "reference" / self.file
            if path.read_text(encoding="utf-8").rstrip("\n") != code.rstrip("\n"):
                raise SystemExit(f"index.html:{self.line} difiere de {self.file}")
            self.files += 1
        if self.shell:
            check = subprocess.run(["bash", "-n"], input=code, text=True)
            if check.returncode:
                raise SystemExit(f"Revisa el bloque Bash en index.html:{self.line}")
            self.commands += 1


if __name__ == "__main__":
    page = Codelab()
    page.feed((ROOT / "index.html").read_text(encoding="utf-8"))
    page.close()
    if page.steps != [f"step-{i}" for i in range(16)] or page.links != page.steps:
        raise SystemExit("El temario debe enlazar los 16 pasos en orden.")
    if not page.files or not page.commands:
        raise SystemExit("Faltan ejemplos de archivos o comandos.")
    print(f"{len(page.steps)} pasos, {page.files} archivos de ejemplo y {page.commands} bloques Bash correctos.")
