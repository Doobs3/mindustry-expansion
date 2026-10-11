"""Test di fumo iniziale per verificare l'esecuzione della suite pytest."""

import sys


def test_ambiente_python_versione_supportata():
    # Prepara
    versione_minima = (3, 11)

    # Esegui
    versione_corrente = sys.version_info[:2]

    # Verifica
    assert versione_corrente >= versione_minima
