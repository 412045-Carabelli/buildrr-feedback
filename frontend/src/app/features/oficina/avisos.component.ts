import { Component, OnInit, inject } from '@angular/core';
import { ButtonModule } from 'primeng/button';
import { PushService } from '../../services/push/push.service';

/** Activa en este equipo los avisos de fin de desarrollo. */
@Component({
  selector: 'app-avisos',
  standalone: true,
  imports: [ButtonModule],
  template: `
    @if (!push.disponible) {
      <p class="text-xs text-gray-500">Para recibir avisos en iPhone, agregá la app a la pantalla de inicio y abrila desde ahí.</p>
    } @else if (push.bloqueado) {
      <p class="text-xs text-gray-500">Las notificaciones están bloqueadas: habilitalas en los ajustes del equipo.</p>
    } @else if (activados) {
      <p class="text-xs text-gray-600"><i class="pi pi-bell mr-1"></i>Te aviso en este equipo cuando termine un desarrollo.</p>
    } @else {
      <p-button label="Activar notificaciones" icon="pi pi-bell" size="small" [outlined]="true"
        [loading]="activando" [disabled]="!clave" (onClick)="activar()"></p-button>
    }
    @if (error) {
      <p class="text-xs text-red-600 mt-1" role="alert">{{ error }}</p>
    }
  `
})
export class AvisosComponent implements OnInit {
  readonly push = inject(PushService);

  clave = '';
  activados = false;
  activando = false;
  error = '';

  async ngOnInit(): Promise<void> {
    if (!this.push.disponible) return;
    try {
      // La clave se pide antes: entre el toque y el pedido de permiso no tiene que haber esperas.
      this.clave = await this.push.clave();
      const actual = await this.push.suscripcionActual();
      if (actual) {
        await this.push.guardar(actual);
        this.activados = true;
      }
    } catch {
      this.error = 'No se pudo consultar el estado de las notificaciones.';
    }
  }

  async activar(): Promise<void> {
    this.activando = true;
    this.error = '';
    try {
      await this.push.activar(this.clave);
      this.activados = true;
    } catch {
      this.error = 'No se pudieron activar.';
    } finally {
      this.activando = false;
    }
  }
}
