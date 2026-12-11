"""
Genera docs/INFORME_TECNICO.pdf a partir de docs/INFORME_TECNICO.md
Requiere: pip install markdown  (y Microsoft Edge o Google Chrome para imprimir)
Uso: python docs/generar-pdf.py
"""
import os
import subprocess
import sys

try:
    import markdown
except ImportError:
    sys.exit("Falta el paquete markdown. Instala con: pip install markdown")

BASE = os.path.dirname(os.path.abspath(__file__))
MD = os.path.join(BASE, "INFORME_TECNICO.md")
HTML = os.path.join(BASE, "INFORME_TECNICO.html")
PDF = os.path.join(BASE, "INFORME_TECNICO.pdf")

with open(MD, encoding="utf-8") as f:
    contenido = f.read()

cuerpo = markdown.markdown(
    contenido,
    extensions=["tables", "fenced_code", "toc", "attr_list", "sane_lists"],
)

CSS = """
@page { size: A4; margin: 16mm 15mm 18mm 15mm; }
* { box-sizing: border-box; }
body {
  font-family: "Segoe UI", "Calibri", system-ui, sans-serif;
  font-size: 10.5pt; line-height: 1.55; color: #0f172a; margin: 0;
  -webkit-print-color-adjust: exact; print-color-adjust: exact;
}
h1 { font-size: 22pt; color: #0e7490; margin: 0 0 10px; line-height: 1.2; }
h2 { font-size: 14pt; color: #0f766e; margin: 0 0 10px; padding-bottom: 5px;
     border-bottom: 2px solid #14b8a6; page-break-before: always; }
h2:first-of-type { page-break-before: avoid; }
h3 { font-size: 11.5pt; color: #155e75; margin: 16px 0 8px; }
p { margin: 0 0 8px; text-align: justify; }
ul, ol { margin: 0 0 10px 0; padding-left: 22px; }
li { margin-bottom: 3px; }
table { width: 100%; border-collapse: collapse; margin: 8px 0 14px; font-size: 8.8pt;
        page-break-inside: avoid; }
th { background: #0e7490; color: #ffffff; text-align: left; padding: 5px 6px; font-weight: 600; }
td { border: 1px solid #d1d5db; padding: 4px 6px; vertical-align: top; }
tr:nth-child(even) td { background: #f0fdfa; }
code { font-family: "Cascadia Mono", Consolas, monospace; font-size: 8.8pt;
       background: #f1f5f9; padding: 1px 4px; border-radius: 3px; }
pre { background: #0f172a; color: #e2e8f0; padding: 10px 12px; border-radius: 6px;
      font-size: 8.4pt; line-height: 1.4; overflow-x: auto; page-break-inside: avoid; }
pre code { background: transparent; color: inherit; padding: 0; }
img { max-width: 100%; height: auto; border: 1px solid #cbd5e1; border-radius: 4px;
      margin: 6px 0 10px; page-break-inside: avoid; display: block; }
blockquote { margin: 8px 0 12px; padding: 8px 12px; border-left: 4px solid #14b8a6;
             background: #f0fdfa; color: #334155; }
hr { border: none; border-top: 1px solid #e2e8f0; margin: 14px 0; }
em { color: #475569; }
"""

html = f"""<!DOCTYPE html>
<html lang="es">
<head>
<meta charset="utf-8">
<title>Informe Técnico - API Biblioteca IDAT</title>
<style>{CSS}</style>
</head>
<body>
{cuerpo}
</body>
</html>"""

with open(HTML, "w", encoding="utf-8") as f:
    f.write(html)

navegadores = [
    r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe",
    r"C:\Program Files\Microsoft\Edge\Application\msedge.exe",
    r"C:\Program Files\Google\Chrome\Application\chrome.exe",
    r"C:\Program Files (x86)\Google\Chrome\Application\chrome.exe",
]

navegador = next((n for n in navegadores if os.path.exists(n)), None)
if not navegador:
    sys.exit("No se encontro Edge ni Chrome para imprimir el PDF.")

cmd = [
    navegador,
    "--headless=new",
    "--disable-gpu",
    "--no-pdf-header-footer",
    "--allow-file-access-from-files",
    f"--print-to-pdf={PDF}",
    "file:///" + HTML.replace("\\", "/"),
]

resultado = subprocess.run(cmd, capture_output=True, text=True)
if os.path.exists(PDF):
    print(f"PDF generado: {PDF} ({os.path.getsize(PDF) / 1024:.0f} KB)")
else:
    print(resultado.stdout, resultado.stderr)
    sys.exit("No se pudo generar el PDF.")
