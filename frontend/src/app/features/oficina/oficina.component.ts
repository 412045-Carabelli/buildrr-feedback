import { CommonModule } from '@angular/common';
import { AfterViewInit, Component, ElementRef, NgZone, OnDestroy, ViewChild, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ButtonModule } from 'primeng/button';
import { DialogModule } from 'primeng/dialog';
import { AccionFlujo, EtapaFlujo, OficinaResponse, OficinaTicket } from '../../core/models/models';
import { TicketsService } from '../../services/tickets/tickets.service';
import { AvisosComponent } from './avisos.component';
import { AGENTES, AgenteId, Escena, crearEscena } from './escena';

const NOMBRES: Record<AgenteId, string> = {
  analista: 'Analista',
  experto: 'Experto en obra',
  desarrollo: 'Desarrollo',
  tester: 'Tester',
  devops: 'DevOps',
  comercial: 'Comercial'
};

const ETAPAS: Record<EtapaFlujo, string> = {
  MANUAL: 'Lo resolvés vos',
  ANALIZANDO: 'Analizando',
  PREGUNTAS: 'Te dejaron preguntas',
  PLAN_LISTO: 'Plan listo',
  DESARROLLANDO: 'Desarrollando',
  REVISAR: 'Para revisar',
  CERRANDO: 'Pasando a la versión principal',
  APROBADO: 'Aprobado',
  FALLO: 'Falló'
};

const CADA_MS = 15_000;

/** La oficina de los agentes: quién trabaja, qué hay en la cola y cuánto se gastó. Solo admin. */
@Component({
  selector: 'app-oficina',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink, ButtonModule, DialogModule, AvisosComponent],
  templateUrl: './oficina.component.html',
  styleUrls: ['./oficina.component.css']
})
export class OficinaComponent implements AfterViewInit, OnDestroy {
  @ViewChild('lienzo', { static: true }) lienzo!: ElementRef<HTMLDivElement>;

  private readonly tickets = inject(TicketsService);
  private readonly zona = inject(NgZone);

  readonly agentes = AGENTES;
  readonly nombres = NOMBRES;
  datos: OficinaResponse | null = null;
  error = '';
  sin3d = false;
  enviando: number | null = null;
  rechazando: OficinaTicket | null = null;
  nota = '';

  private escena?: Escena;
  private temporizador?: ReturnType<typeof setTimeout>;
  private cerrada = false;
  private etiquetas = new Map<AgenteId, HTMLElement>();

  ngAfterViewInit(): void {
    this.lienzo.nativeElement.parentElement!
      .querySelectorAll<HTMLElement>('[data-agente]')
      .forEach((el) => this.etiquetas.set(el.dataset['agente'] as AgenteId, el));
    // El dibujo corre en cada cuadro: fuera de Angular para no revisar la pantalla 60 veces por segundo.
    this.zona.runOutsideAngular(() => {
      try {
        this.escena = crearEscena(this.lienzo.nativeElement);
      } catch {
        setTimeout(() => this.zona.run(() => (this.sin3d = true)));
        return;
      }
      this.escena.alDibujar((posiciones) => {
        for (const [id, el] of this.etiquetas) {
          el.style.transform = `translate(${posiciones[id].x}px, ${posiciones[id].y}px) translate(-50%, -100%)`;
          el.style.visibility = 'visible';
        }
      });
    });
    this.consultar();
  }

  ngOnDestroy(): void {
    this.cerrada = true;
    clearTimeout(this.temporizador);
    this.escena?.cerrar();
  }

  consultar(): void {
    clearTimeout(this.temporizador);
    this.tickets.oficina().subscribe({
      next: (datos) => {
        this.datos = datos;
        this.error = '';
        this.escena?.ocupar(new Set(datos.agentes.map((a) => a.id as AgenteId)));
        this.programar();
      },
      error: () => {
        this.error = 'No se pudo actualizar la oficina.';
        this.programar();
      }
    });
  }

  private programar(): void {
    clearTimeout(this.temporizador);
    if (!this.cerrada) {
      this.temporizador = setTimeout(() => this.consultar(), CADA_MS);
    }
  }

  haciendo(id: AgenteId): string {
    const agente = this.datos?.agentes.find((a) => a.id === id);
    if (!agente) return '';
    return agente.ticketId ? `ticket #${agente.ticketId}` : agente.tarea || 'trabajando';
  }

  estado(t: OficinaTicket): string {
    if (!t.etapa) return 'Sin asignar';
    if (t.enEspera) return `En cola: ${t.enEspera} antes`;
    return ETAPAS[t.etapa];
  }

  ocupado(t: OficinaTicket): boolean {
    return t.etapa === 'ANALIZANDO' || t.etapa === 'DESARROLLANDO' || t.etapa === 'CERRANDO';
  }

  puedeDecidir(t: OficinaTicket): boolean {
    return t.etapa === 'PLAN_LISTO' || t.etapa === 'REVISAR' || t.etapa === 'FALLO';
  }

  puedeAsignar(t: OficinaTicket): boolean {
    // Las aprobadas que se listan son las que volvieron de testing.
    return !t.etapa || t.etapa === 'MANUAL' || t.etapa === 'APROBADO';
  }

  decidir(t: OficinaTicket, accion: AccionFlujo, nota?: string): void {
    this.enviando = t.id;
    this.error = '';
    this.tickets.decidirFlujo(t.id, accion, nota).subscribe({
      next: () => {
        this.enviando = null;
        this.rechazando = null;
        this.nota = '';
        this.consultar();
      },
      error: (e) => {
        this.enviando = null;
        this.rechazando = null;
        this.error = e?.error?.message || e?.error?.mensaje || 'No se pudo guardar la decisión.';
      }
    });
  }

  get tokensHoy(): number {
    return this.datos?.consumo.dias.at(-1)?.tokens ?? 0;
  }

  get tokensSemana(): number {
    return this.datos?.consumo.dias.reduce((total, d) => total + d.tokens, 0) ?? 0;
  }

  altura(tokens: number): number {
    const maximo = Math.max(1, ...(this.datos?.consumo.dias.map((d) => d.tokens) ?? []));
    return Math.max(3, (tokens / maximo) * 100);
  }
}
