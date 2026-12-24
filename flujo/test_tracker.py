import unittest

import tracker


class VariablesTest(unittest.TestCase):
    ticket = {"titulo": "Botón", "tipo": "BUG", "modulo": "Obras", "descripcion": "<p>No anda</p>"}

    def test_toma_el_motivo_del_rechazo(self):
        v = tracker.variables(self.ticket, {"modo": "AGENTES", "nota": "Sigue igual"}, [], [])
        self.assertEqual("Sigue igual", v["PRUEBA_ANTERIOR"])
        self.assertIn("No anda", v["TICKET_CUERPO"])

    def test_si_volvio_de_testing_usa_la_nota_del_historial(self):
        historial = [{"estadoAnterior": "TESTING", "estadoNuevo": "EN_PROGRESO", "nota": "<p>Falla</p>"}]
        v = tracker.variables(self.ticket, {"modo": "AGENTES"}, historial, [])
        self.assertEqual("Falla", v["PRUEBA_ANTERIOR"])

    def test_separa_preguntas_y_respuestas(self):
        comentarios = [{"contenido": "<p>nota previa</p>", "interno": True},
                       {"contenido": "<pre>Necesito estos datos para seguir:\n¿Cuál botón?</pre>", "interno": True},
                       {"contenido": "<p>Comentario del cliente</p>", "interno": False},
                       {"contenido": "<p>El de guardar</p>", "interno": True},
                       {"contenido": "<pre>**Complejidad:** simple</pre>", "interno": True}]
        texto, rondas = tracker.conversacion(comentarios)
        self.assertEqual(1, rondas)
        self.assertIn("RESPONSABLE: El de guardar", texto)
        self.assertNotIn("Complejidad", texto)
        self.assertNotIn("nota previa", texto)
        self.assertNotIn("cliente", texto)


if __name__ == "__main__":
    unittest.main()
