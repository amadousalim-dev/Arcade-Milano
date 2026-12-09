#!/usr/bin/env python3
"""
Simulatore dei varchi ARCADE Milano (issue #32).

Scrive in arcade.ingresso letture INVENTATE per l'edizione 2026, così il cruscotto staff
può mostrare l'affluenza "in tempo reale" prima della fiera.

Sicurezza:
  - ogni lettura simulata ha codice_letto che inizia con 'SIM-' e id_biglietto vuoto:
    si distingue sempre dai dati veri e si cancella con --pulisci;
  - si rifiuta di partire se per l'edizione ci sono già ingressi veri (non SIM-);
  - non tocca nessun'altra tabella.

Uso (DATABASE_URL = stringa di connessione in scrittura, mai nel repository):
    pip install "psycopg[binary]"
    python simulatore_varchi.py --passato 120      # riempie le ultime 120 minuti
    python simulatore_varchi.py --continuo         # una nuova tornata ogni minuto
    python simulatore_varchi.py --passato 60 --continuo
    python simulatore_varchi.py --pulisci          # cancella tutte le letture SIM-
"""
import argparse
import math
import os
import random
import sys
import time
from datetime import datetime, timedelta, timezone
from zoneinfo import ZoneInfo

import psycopg

ROMA = ZoneInfo("Europe/Rome")
# Ingressi medi al minuto per padiglione nelle ore centrali (numeri inventati).
INTENSITA = {"P1": 9.0, "P2": 3.0, "P3": 2.0}
QUOTA_RIFIUTATI = 0.03


def media_minuto(codice_padiglione, istante):
    """Curva a campana tra le 9 e le 18, con un minimo di attività fuori orario."""
    ora = istante.astimezone(ROMA)
    x = ora.hour + ora.minute / 60
    forma = max(0.05, math.sin(math.pi * (x - 9) / 9)) if 9 <= x <= 18 else 0.02
    return INTENSITA.get(codice_padiglione, 2.0) * forma


def letture_minuto(varchi, istante, rng, contatore):
    """Una lista di (id_varco, codice_letto, momento, esito) per il minuto indicato."""
    righe = []
    for id_varco, padiglione in varchi:
        # più varchi nello stesso padiglione si dividono il flusso
        n_varchi = sum(1 for _, p in varchi if p == padiglione)
        media = media_minuto(padiglione, istante) / n_varchi
        n = max(0, round(rng.gauss(media, math.sqrt(max(media, 0.01)))))
        for _ in range(n):
            contatore[0] += 1
            momento = istante.replace(second=rng.randrange(60), microsecond=0)
            esito = "rifiutato" if rng.random() < QUOTA_RIFIUTATI else "valido"
            righe.append((id_varco, f"SIM-{contatore[0]:08d}", momento, esito))
    return righe


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--edizione", type=int, default=2026)
    ap.add_argument("--passato", type=int, default=0, metavar="MINUTI", help="riempie gli ultimi N minuti")
    ap.add_argument("--continuo", action="store_true", help="aggiunge un minuto ogni 60 secondi")
    ap.add_argument("--pulisci", action="store_true", help="cancella le letture simulate e termina")
    ap.add_argument("--seme", type=int, default=None, help="seme casuale, per risultati ripetibili")
    a = ap.parse_args()

    url = os.getenv("DATABASE_URL")
    if not url:
        sys.exit("Imposta la variabile DATABASE_URL (stringa di connessione, non va nel repository).")
    rng = random.Random(a.seme)

    with psycopg.connect(url, autocommit=True) as conn, conn.cursor() as cur:
        if a.pulisci:
            cur.execute("DELETE FROM arcade.ingresso WHERE id_edizione = %s AND codice_letto LIKE 'SIM-%%'",
                        (a.edizione,))
            print(f"Cancellate {cur.rowcount} letture simulate.")
            return
        if not a.passato and not a.continuo:
            sys.exit("Indica --passato N e/o --continuo (oppure --pulisci).")

        cur.execute("SELECT count(*) FROM arcade.ingresso WHERE id_edizione = %s AND codice_letto NOT LIKE 'SIM-%%'",
                    (a.edizione,))
        veri = cur.fetchone()[0]
        if veri:
            sys.exit(f"L'edizione {a.edizione} ha già {veri} ingressi veri: mi fermo, non si mescolano.")

        cur.execute("SELECT id_varco, codice_padiglione FROM arcade.varco ORDER BY id_varco")
        varchi = cur.fetchall()
        if not varchi:
            sys.exit("Nessun varco in arcade.varco: caricare prima i 4 varchi.")

        # numerazione che prosegue dopo eventuali letture SIM- già presenti
        cur.execute("SELECT coalesce(max(substr(codice_letto, 5)::bigint), 0) FROM arcade.ingresso "
                    "WHERE id_edizione = %s AND codice_letto LIKE 'SIM-%%'", (a.edizione,))
        contatore = [cur.fetchone()[0]]

        def scrivi(righe):
            if righe:
                with cur.copy("COPY arcade.ingresso (id_edizione, id_varco, codice_letto, momento, esito) FROM STDIN") as cp:
                    for id_varco, codice, momento, esito in righe:
                        cp.write_row((a.edizione, id_varco, codice, momento, esito))

        adesso = datetime.now(timezone.utc).replace(second=0, microsecond=0)
        totale = 0
        for k in range(a.passato, 0, -1):
            righe = letture_minuto(varchi, adesso - timedelta(minutes=k), rng, contatore)
            scrivi(righe)
            totale += len(righe)
        if a.passato:
            print(f"Scritte {totale} letture simulate per gli ultimi {a.passato} minuti.")

        while a.continuo:
            adesso = datetime.now(timezone.utc).replace(second=0, microsecond=0)
            righe = letture_minuto(varchi, adesso, rng, contatore)
            scrivi(righe)
            print(f"{adesso.astimezone(ROMA):%H:%M} +{len(righe)} letture")
            time.sleep(max(1, 60 - datetime.now(timezone.utc).second))


if __name__ == "__main__":
    main()
