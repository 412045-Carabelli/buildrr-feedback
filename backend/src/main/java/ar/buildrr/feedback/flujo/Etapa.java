package ar.buildrr.feedback.flujo;

/** En qué punto está el trabajo de los agentes sobre un ticket. */
public enum Etapa {
  /** Lo resuelve una persona: los agentes no hacen nada. */
  MANUAL,
  ANALIZANDO,
  /** El analista dejó preguntas en los comentarios. */
  PREGUNTAS,
  PLAN_LISTO,
  DESARROLLANDO,
  /** Hay un pull request esperando que lo aprueben o rechacen. */
  REVISAR,
  CERRANDO,
  APROBADO,
  FALLO
}
