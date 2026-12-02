"""Réception locale de PDF fictifs pour la démonstration du Service Android."""

import argparse
import json
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from uuid import uuid4

TAILLE_MAX = 20 * 1024 * 1024


class ReceptionCV(BaseHTTPRequestHandler):
    dossier = Path(__file__).parent / "receptions"

    def repondre(self, code, donnees):
        contenu = json.dumps(donnees, ensure_ascii=False).encode("utf-8")
        self.send_response(code)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(contenu)))
        self.end_headers()
        self.wfile.write(contenu)

    def do_POST(self):
        if self.path != "/cv":
            self.repondre(404, {"erreur": "Endpoint inconnu"})
            return
        try:
            taille = int(self.headers.get("Content-Length", "0"))
        except ValueError:
            taille = 0
        if taille < 5 or taille > TAILLE_MAX:
            self.repondre(413, {"erreur": "PDF attendu, au maximum 20 Mo"})
            return
        if self.headers.get_content_type() != "application/pdf":
            self.repondre(415, {"erreur": "Le type attendu est application/pdf"})
            return
        self.connection.settimeout(30)
        contenu = self.rfile.read(taille)
        if len(contenu) != taille or not contenu.startswith(b"%PDF-"):
            self.repondre(400, {"erreur": "Document incomplet ou non PDF"})
            return
        self.dossier.mkdir(parents=True, exist_ok=True)
        nom = f"cv_fictif_{uuid4().hex}.pdf"
        (self.dossier / nom).write_bytes(contenu)
        self.repondre(201, {"recu": True, "taille": taille, "nomFichier": nom})


def main():
    options = argparse.ArgumentParser(description=__doc__)
    options.add_argument("--port", type=int, default=8080)
    args = options.parse_args()
    serveur = ThreadingHTTPServer(("127.0.0.1", args.port), ReceptionCV)
    print(f"Serveur local prêt : http://127.0.0.1:{args.port}/cv", flush=True)
    print("Depuis l'émulateur Android : utiliser 10.0.2.2 à la place de 127.0.0.1.", flush=True)
    try:
        serveur.serve_forever()
    except KeyboardInterrupt:
        pass
    finally:
        serveur.server_close()


if __name__ == "__main__":
    main()
