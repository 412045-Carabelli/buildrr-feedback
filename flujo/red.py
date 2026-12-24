"""Pedidos HTTP a la VPS con reintentos: la conexión desde GitHub a veces falla."""
import time
import urllib.error
import urllib.request

ESPERAS = (5, 15, 30)


def abrir(req: urllib.request.Request, timeout: float = 20, esperas: tuple = ESPERAS):
    """urlopen que reintenta solo si el pedido no llegó a enviarse (URLError sin respuesta).

    Una respuesta de error del servidor o un corte esperando la respuesta no se reintentan,
    para no duplicar comentarios ni cambios de estado.
    """
    for espera in esperas:
        try:
            return urllib.request.urlopen(req, timeout=timeout)
        except urllib.error.HTTPError:
            raise
        except urllib.error.URLError:
            time.sleep(espera)
    return urllib.request.urlopen(req, timeout=timeout)
