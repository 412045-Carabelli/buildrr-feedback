import { CommonModule } from '@angular/common';
import { Component, EventEmitter, Input, OnChanges, OnDestroy, OnInit, Output, SimpleChanges } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ButtonModule } from 'primeng/button';
import { DialogModule } from 'primeng/dialog';
import { AccionFlujo, EtapaFlujo, FlujoResponse } from '../../../../core/models/models';
import { TicketsService } from '../../../../services/tickets/tickets.service';

const ETAPAS: Record<EtapaFlujo, string> = {
  MANUAL: 'Lo resolvés vos',
  ANALIZANDO: 'Los agentes están analizando',
  PREGUNTAS: 'El analista dejó preguntas (están en los comentarios)',
  PLAN_LISTO: 'El plan está listo para que lo apruebes',
  DESARROLLANDO: 'Los agentes están desarrollando',
  REVISAR: 'El desarrollo está listo para que lo revises',
  CERRANDO: 'Pasando el cambio a la versión principal',
  APROBADO: 'Aprobado: ya está en la versión principal',
  FALLO: 'Falló la última corrida'
};

const EN_CURSO: EtapaFlujo[] = ['ANALIZANDO', 'DESARROLLANDO', 'CERRANDO'];
const CADA_MS = 15_000;

/** Lo que un admin decide sobre los agentes en un ticket. */
@Component({
  selector: 'app-flujo-panel',
  standalone: true,
  imports: [CommonModule, FormsModule, ButtonModule, DialogModule],
  templateUrl: './flujo-panel.component.html'
})
export class FlujoPanelComponent implements OnInit, OnChanges, OnDestroy {
  @Input({ required: true }) ticketId!: number;
  @Input() estadoTicket?: string;
  /** Para que el ticket recargue estado y comentarios. */
  @Output() cambio = new EventEmitter<void>();

  flujo: FlujoResponse | null = null;
  enviando = false;
  error = '';
  mostrarRechazo = false;
  nota = '';
  respuesta = '';
  private temporizador?: ReturnType<typeof setTimeout>;

  constructor(private ticketsService: TicketsService) {}

  ngOnInit(): void {
    this.consultar();
  }

  /** Al cambiar el estado del ticket, el de los agentes puede haber cambiado con él. */
  ngOnChanges(cambios: SimpleChanges): void {
    if (cambios['estadoTicket'] && !cambios['estadoTicket'].firstChange) {
      this.consultar();
    }
  }

  ngOnDestroy(): void {
    clearTimeout(this.temporizador);
  }

  get titulo(): string {
    if (!this.flujo) return 'Todavía no decidiste quién lo resuelve';
    if (this.enCurso && this.flujo.enEspera) return `En cola: ${this.flujo.enEspera} antes que este`;
    return ETAPAS[this.flujo.etapa];
  }

  get enCurso(): boolean {
    return !!this.flujo && EN_CURSO.includes(this.flujo.etapa);
  }

  /** Un envío por vez: de cero solo lo que está en manual o lo aprobado que volvió de testing. */
  get puedeAsignar(): boolean {
    return !this.flujo || this.flujo.etapa === 'MANUAL'
      || (this.flujo.etapa === 'APROBADO' && this.estadoTicket === 'EN_PROGRESO');
  }

  get puedeDecidir(): boolean {
    return ['PLAN_LISTO', 'REVISAR', 'FALLO'].includes(this.flujo?.etapa ?? '');
  }

  decidir(accion: AccionFlujo, nota?: string): void {
    this.enviando = true;
    this.error = '';
    this.ticketsService.decidirFlujo(this.ticketId, accion, nota).subscribe({
      next: (flujo) => {
        this.enviando = false;
        this.mostrarRechazo = false;
        this.nota = '';
        this.respuesta = '';
        this.flujo = flujo;
        this.programar();
        this.cambio.emit();
      },
      error: (err) => {
        this.enviando = false;
        this.error = err?.error?.message ?? 'No se pudo completar';
      }
    });
  }

  private consultar(): void {
    this.ticketsService.flujo(this.ticketId).subscribe({
      next: (flujo) => {
        const avanzo = !!this.flujo && this.flujo.etapa !== flujo?.etapa;
        this.flujo = flujo;
        this.programar();
        if (avanzo) this.cambio.emit();
      },
      error: () => this.programar()
    });
  }

  /** Mientras hay una corrida (o preguntas sin responder) se vuelve a consultar. */
  private programar(): void {
    clearTimeout(this.temporizador);
    if (this.enCurso) {
      this.temporizador = setTimeout(() => this.consultar(), CADA_MS);
    }
  }
}
