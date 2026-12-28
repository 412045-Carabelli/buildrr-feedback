#!/usr/bin/env python3
"""Puente entre las corridas y el sistema de tickets (todo se habla por acá, no hay issues).

  tracker.py leer                 -> deja ticket, plan y rechazo en $GITHUB_ENV
  tracker.py reportar ETAPA [archivo_de_comentario]
                                  -> informa la etapa, los tokens y publica el comentario
  tracker.py terminar TRABAJO     -> libera el lugar en la cola

Usa TICKET, INTENTO, FEEDBACK_API_URL, FEEDBACK_EMAIL y FEEDBACK_PASSWORD.
Los reportes toman además PR_URL, RAMA y MERGE_DEVELOP si están.
"""
import html
import json
import os
import re
import secrets
import sys
import time
import urllib.error
import urllib.request
from pathlib import Path

from red import abrir

SALIDA = Path(os.environ.get("FLUJO_SALIDA", "/tmp/flujo"))


def pedir(ruta: str, datos: dict | None = None, token: str = "", metodo: str | None = None):
    cabeceras = {"Content-Type": "application/json", "X-Flujo-Agente": "1"}  # para que no se relance
    if token:
        cabeceras["Authorization"] = f"Bearer {token}"
    cuerpo = None if datos is None else json.dumps(datos).encode()
    req = urllib.request.Request(os.environ["FEEDBACK_API_URL"].rstrip("/") + ruta,
                                 data=cuerpo, headers=cabeceras, method=metodo)
    texto = abrir(req).read()
    return json.loads(texto) if texto else None


# La conexión desde GitHub a veces falla, y en un despliegue el gateway está caído unos minutos.
ESPERAS_LOGIN = (15, 30, 60, 60, 120)


def entrar() -> str:
    """Insiste: sin sesión no se puede informar nada, y repetir el login no duplica nada."""
    datos = {"email": os.environ["FEEDBACK_EMAIL"], "password": os.environ["FEEDBACK_PASSWORD"]}
    for espera in ESPERAS_LOGIN:
        try:
            return pedir("/auth/login", datos)["access_token"]
        except urllib.error.HTTPError as e:
            if e.code < 500:
                raise
        except (urllib.error.URLError, TimeoutError, ConnectionError):
            pass
        print(f"El sistema de tickets no responde; reintento en {espera} s", file=sys.stderr)
        time.sleep(espera)
    return pedir("/auth/login", datos)["access_token"]


def texto_plano(contenido: str) -> str:
    """El editor manda HTML; las capturas van en base64 y los agentes no las pueden ver."""
    t = re.sub(r"(?i)<img[^>]*>", " [captura que los agentes no pueden ver] ", contenido or "")
    t = re.sub(r"(?i)<br\s*/?>|</p>|</li>", "\n", t)
    return html.unescape(re.sub(r"<[^>]*>", "", t)).strip()


def conversacion(comentarios: list[dict]) -> tuple[str, int]:
    """Preguntas de los agentes y lo que contestaron las personas, y cuántas veces preguntaron."""
    partes, rondas, preguntado = [], 0, False
    for c in comentarios:
        if not c.get("interno"):  # solo lo de los agentes y las respuestas para ellos
            continue
        texto = texto_plano(c["contenido"])
        if texto.startswith("Necesito estos datos para seguir:"):
            partes.append("AGENTE: " + texto)
            rondas, preguntado = rondas + 1, True
        elif preguntado and not texto.startswith(("**", "## ")):
            partes.append("RESPONSABLE: " + texto)
    return "\n".join(partes), rondas


def variables(ticket: dict, flujo: dict, historial: list[dict], comentarios: list[dict]) -> dict:
    devuelto = [h for h in historial if h.get("estadoAnterior") == "TESTING" and h.get("estadoNuevo") == "EN_PROGRESO"]
    rechazo = flujo.get("nota") or (texto_plano(devuelto[-1].get("nota") or "") if devuelto else "")
    charla, rondas = conversacion(comentarios)
    return {
        "TICKET_TITULO": ticket["titulo"],
        "TICKET_CUERPO": f"{ticket.get('tipo', '')} · {ticket.get('modulo') or ''}\n\n"
                         + texto_plano(ticket.get("descripcion") or ""),
        "PLAN": flujo.get("plan") or "",
        "PRUEBA_ANTERIOR": rechazo,
        "CONVERSACION": charla,
        "RONDAS": str(rondas),
        "MODO": flujo["modo"],
        "PR_URL": flujo.get("prUrl") or "",
        "RAMA": flujo.get("rama") or "",
        "MERGE_DEVELOP": flujo.get("mergeDevelop") or "",
    }


def leer(ticket_id: str, token: str) -> None:
    ruta = f"/api/tickets/{ticket_id}"
    flujo = pedir(f"{ruta}/flujo", token=token)
    if not flujo or str(flujo["intento"]) != os.environ["INTENTO"]:
        sys.exit("Esta corrida quedó vieja: en el ticket se decidió otra cosa.")
    datos = variables(pedir(ruta, token=token), flujo, pedir(f"{ruta}/historial", token=token),
                      pedir(f"{ruta}/comentarios", token=token))
    with open(os.environ["GITHUB_ENV"], "a", encoding="utf-8") as f:
        for nombre, valor in datos.items():
            fin = "FIN_" + secrets.token_hex(8)
            f.write(f"{nombre}<<{fin}\n{valor}\n{fin}\n")


def consumo() -> tuple[int, int]:
    archivo = SALIDA / "consumo.jsonl"
    if not archivo.exists():
        return 0, 0
    usos = [json.loads(linea) for linea in archivo.read_text(encoding="utf-8").splitlines() if linea]
    return sum(u["entrada"] for u in usos), sum(u["salida"] for u in usos)


def ultimos_limites() -> dict:
    """El % usado del plan según el último agente que corrió."""
    archivo = SALIDA / "consumo.jsonl"
    lineas = archivo.read_text(encoding="utf-8").splitlines() if archivo.exists() else []
    limites = json.loads(lineas[-1]).get("limites", {}) if lineas else {}
    return {campo: limites[nombre]["uso"]
            for campo, nombre in (("uso5h", "five_hour"), ("uso7d", "seven_day")) if nombre in limites}


def anotar_consumo(entrada: int, salida: int, token: str) -> None:
    """Para los totales por día de la oficina."""
    if not entrada + salida:
        return
    try:
        pedir("/api/tickets/oficina/eventos",
              {"agente": "flujo", "evento": "consumo", "tokensEntrada": entrada, "tokensSalida": salida,
               **ultimos_limites()}, token)
    except Exception as e:  # noqa: BLE001 - es informativo, nunca frena el reporte
        print(f"oficina: {e}", file=sys.stderr)


def reportar(ticket_id: str, token: str, etapa: str, archivo: str = "") -> None:
    ruta = f"/api/tickets/{ticket_id}"
    if archivo and Path(archivo).is_file():
        texto = re.sub(r"<!--.*?-->\n?", "", Path(archivo).read_text(encoding="utf-8"))
        pedir(f"{ruta}/comentarios",
              {"contenido": f"<pre style=\"white-space:pre-wrap\">{html.escape(texto)}</pre>"}, token)
    entrada, salida = consumo()
    datos = {"intento": int(os.environ["INTENTO"]), "etapa": etapa,
             "tokensEntrada": entrada, "tokensSalida": salida,
             "prUrl": os.environ.get("PR_URL") or None, "rama": os.environ.get("RAMA") or None,
             "mergeDevelop": os.environ.get("MERGE_DEVELOP") or None}
    plan = SALIDA / "plan.md"
    if etapa == "PLAN_LISTO" and plan.is_file():
        datos["plan"] = plan.read_text(encoding="utf-8")
    pedir(f"{ruta}/flujo", datos, token, "PUT")
    anotar_consumo(entrada, salida, token)


def main() -> None:
    ticket_id = str(int(os.environ["TICKET"]))
    if sys.argv[1] == "leer":
        leer(ticket_id, entrar())
    elif sys.argv[1] == "terminar":
        pedir(f"/api/tickets/{ticket_id}/flujo/trabajos/{int(sys.argv[2])}", token=entrar(), metodo="DELETE")
    else:
        reportar(ticket_id, entrar(), *sys.argv[2:4])


if __name__ == "__main__":
    main()
