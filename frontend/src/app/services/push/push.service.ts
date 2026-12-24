import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { SwPush } from '@angular/service-worker';
import { firstValueFrom } from 'rxjs';
import { environment } from '../../../environments/environment';

/** Avisos al teléfono (Web Push) cuando los agentes terminan un desarrollo. */
@Injectable({ providedIn: 'root' })
export class PushService {
  private readonly http = inject(HttpClient);
  private readonly swPush = inject(SwPush);
  private readonly apiUrl = `${environment.apiUrl}/api/tickets/push`;

  /** En iPhone solo hay push con la app agregada a la pantalla de inicio. */
  get disponible(): boolean {
    return this.swPush.isEnabled && 'PushManager' in window && 'Notification' in window;
  }

  get bloqueado(): boolean {
    return 'Notification' in window && Notification.permission === 'denied';
  }

  async clave(): Promise<string> {
    return (await firstValueFrom(this.http.get<{ clave: string }>(`${this.apiUrl}/clave`))).clave;
  }

  suscripcionActual(): Promise<PushSubscription | null> {
    return firstValueFrom(this.swPush.subscription);
  }

  /** Hay que llamarlo desde un toque del usuario: ahí el navegador pide el permiso. */
  async activar(clave: string): Promise<void> {
    await this.guardar(await this.swPush.requestSubscription({ serverPublicKey: clave }));
  }

  /** El backend la reconoce por el endpoint, así que repetirlo no duplica. */
  async guardar(suscripcion: PushSubscription): Promise<void> {
    const { endpoint, keys } = suscripcion.toJSON();
    await firstValueFrom(this.http.post<void>(`${this.apiUrl}/suscripciones`,
      { endpoint, p256dh: keys!['p256dh'], auth: keys!['auth'] }));
  }
}
