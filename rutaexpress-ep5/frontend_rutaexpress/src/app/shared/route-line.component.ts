import { Component, Input, computed, signal } from '@angular/core';
import { ROUTE_STOPS, stopIndex, stopLabel } from '../core/route-stops';

/**
 * Línea de ruta de un envío: cuatro paradas (recibido → aceptado → en ruta → entregado).
 * Las paradas ya recorridas van en verde, la actual en amarillo y las pendientes vacías.
 */
@Component({
  selector: 'app-route-line',
  standalone: true,
  template: `
    <ol class="line" [class.large]="size === 'large'" role="img" [attr.aria-label]="ariaLabel()">
      @for (stop of stops; track stop.code; let i = $index) {
        <li class="stop" [class.done]="i < current()" [class.current]="i === current()">
          <span class="dot"></span>
          <span class="name">{{ stop.label }}</span>
        </li>
      }
    </ol>
  `,
  styles: [
    `
      :host { display: block; }
      .line { --dot: 18px; display: flex; margin: 0; padding: 0; list-style: none; }
      .line.large { --dot: 30px; }
      .stop {
        position: relative;
        flex: 1 1 0;
        display: flex;
        flex-direction: column;
        align-items: center;
        gap: 0.375rem;
        text-align: center;
      }
      .stop + .stop::before {
        content: '';
        position: absolute;
        top: calc(var(--dot) / 2 - 1.5px);
        right: 50%;
        width: 100%;
        height: 3px;
        background: var(--rule);
      }
      .stop.done::before,
      .stop.current::before { background: var(--sign-green); }
      .dot {
        position: relative;
        z-index: 1;
        width: var(--dot);
        height: var(--dot);
        border-radius: 50%;
        border: 3px solid var(--rule);
        background: var(--surface);
      }
      .stop.done .dot { background: var(--sign-green); border-color: var(--sign-green); }
      .stop.current .dot {
        background: var(--line-yellow);
        border-color: var(--sign-green);
        box-shadow: 0 0 0 4px rgba(244, 196, 48, 0.35);
      }
      .name { font-size: 0.875rem; color: var(--asphalt-soft); }
      .large .name { font-size: 1rem; }
      .stop.done .name { color: var(--asphalt); }
      .stop.current .name { color: var(--asphalt); font-weight: 700; }
    `,
  ],
})
export class RouteLineComponent {
  protected readonly stops = ROUTE_STOPS;
  private readonly statusSignal = signal<string | null>(null);

  @Input() size: 'normal' | 'large' = 'normal';

  @Input() set status(value: string | null | undefined) {
    this.statusSignal.set(value ?? null);
  }

  /** Índice de la parada actual (-1 si el estado no pertenece a la ruta). */
  protected readonly current = computed(() => stopIndex(this.statusSignal()));

  protected readonly ariaLabel = computed(() => {
    const index = this.current();
    const label = stopLabel(this.statusSignal());
    return index >= 0
      ? `Estado del envío: ${label}, etapa ${index + 1} de ${ROUTE_STOPS.length}`
      : `Estado del envío: ${label}`;
  });
}
