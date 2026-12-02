import http.client
import json
import tempfile
import threading
import unittest
from pathlib import Path
from http.server import ThreadingHTTPServer
from serveur_cv import ReceptionCV


class ServeurCVTest(unittest.TestCase):
    def setUp(self):
        self.temporaire = tempfile.TemporaryDirectory()
        self.gestionnaire = type("ReceptionTest", (ReceptionCV,), {"dossier": Path(self.temporaire.name)})
        self.serveur = ThreadingHTTPServer(("127.0.0.1", 0), self.gestionnaire)
        self.thread = threading.Thread(target=self.serveur.serve_forever, daemon=True)
        self.thread.start()

    def tearDown(self):
        self.serveur.shutdown()
        self.serveur.server_close()
        self.thread.join()
        self.temporaire.cleanup()

    def envoyer(self, contenu, type_contenu="application/pdf", chemin="/cv"):
        connexion = http.client.HTTPConnection("127.0.0.1", self.serveur.server_port)
        connexion.request("POST", chemin, contenu, {"Content-Type": type_contenu})
        reponse = connexion.getresponse()
        code, donnees = reponse.status, json.loads(reponse.read())
        connexion.close()
        return code, donnees

    def test_pdf_reellement_recu(self):
        contenu = b"%PDF-1.4\nDocument entierement fictif\n%%EOF"
        code, donnees = self.envoyer(contenu)
        self.assertEqual(201, code)
        self.assertTrue(donnees["recu"])
        self.assertEqual(contenu, (Path(self.temporaire.name) / donnees["nomFichier"]).read_bytes())

    def test_rejet_document_invalide(self):
        self.assertEqual(400, self.envoyer(b"ceci n'est pas un PDF")[0])
        self.assertEqual(415, self.envoyer(b"%PDF-test", "text/plain")[0])
        self.assertEqual(404, self.envoyer(b"%PDF-test", chemin="/autre")[0])


if __name__ == "__main__":
    unittest.main()
