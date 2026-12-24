"""Qué servicios levantar para probar un ticket: los que cambian más los que sus pantallas necesitan."""
import re
import os
from pathlib import Path

RAIZ = Path(os.environ.get("SGO_DIR") or Path(__file__).resolve().parent.parent)
NEGOCIO = ["obras", "clientes", "proveedores", "transacciones", "reportes", "documentos", "agendas"]
# Controladores que juntan datos de todo: no arrastran dependencias salvo que se toque reportes.
AGREGADORES = {"ReportesBffController", "WhatsAppBffController", "NotificacionesBffController", "DashboardBffController"}
URL = re.compile(r"(?:services|servicios)\.([a-z]+)[a-z.-]*url")


def referencias(archivo: Path) -> set[str]:
    return {m for m in URL.findall(archivo.read_text(encoding="utf-8", errors="ignore")) if m in NEGOCIO}


def calcular(cambiados: list[str], plan: str = "") -> tuple[list[str], list[str]]:
    """Devuelve (nuevos, apoyo): los primeros usan la imagen :desa y el resto la de producción."""
    nuevos = {a.split("/")[1] for a in cambiados if a.startswith("backend1.0/") and a.count("/") >= 2}
    if "common" in nuevos:
        nuevos = (nuevos - {"common"}) | {f"{s}-service" for s in NEGOCIO + ["auth"]} | {"api-gateway"}
    if any(a.startswith("frontend/") for a in cambiados):
        nuevos.add("frontend")

    base = {s for s in NEGOCIO if f"{s}-service" in nuevos}
    declarados = re.findall(r"^MODULOS:(.*)$", plan, flags=re.M)
    if declarados:
        base |= {s for s in NEGOCIO if s in declarados[-1]}
    base = base or {"obras"}

    todos = set(base)
    for c in (RAIZ / "backend1.0/api-gateway/src/main/java").rglob("*BffController.java"):
        usa = referencias(c)
        if c.stem not in AGREGADORES and usa & base:
            todos |= usa
    if "reportes" in base:
        todos = set(NEGOCIO)
    for s in base:
        for f in (RAIZ / f"backend1.0/{s}-service/src/main/java").rglob("*.java"):
            todos |= referencias(f)
    apoyo = {f"{s}-service" for s in todos} - nuevos
    return sorted(nuevos), sorted(apoyo)
