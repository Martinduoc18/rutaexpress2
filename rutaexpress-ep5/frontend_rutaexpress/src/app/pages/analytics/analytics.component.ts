import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { EMPTY, Subject, catchError, merge, switchMap, timer } from 'rxjs';
import { AnalyticsService } from '../../core/analytics.service';
import { describeError } from '../../core/http-error';
import { AnalyticsSummary } from '../../core/models';
import { stopIndex, stopLabel } from '../../core/route-stops';

interface StatusBar {
  code: string;
  label: string;
  count: number;
  pct: number;
}

const REFRESH_MS = 5000;

@Component({
  selector: 'app-analytics',
  standalone: true,
  imports: [CurrencyPipe, DatePipe],
  templateUrl: './analytics.component.html',
  styleUrl: './analytics.component.css',
})
export class AnalyticsComponent {
  private readonly api = inject(AnalyticsService);
  private readonly manualRefresh = new Subject<void>();

  protected readonly summary = signal<AnalyticsSummary | null>(null);
  protected readonly loading = signal(true);
  protected readonly error = signal<string | null>(null);
  protected readonly updatedAt = signal<Date | null>(null);

  /** Barras de cambios de estado, en el orden de la ruta del envío. */
  protected readonly bars = computed<StatusBar[]>(() => {
    const data = this.summary();
    if (!data) {
      return [];
    }
    const changes: Record<string, number> = data.statusChangesByStatus ?? {};
    const entries: Array<[string, number]> = Object.entries(changes);
    const max = Math.max(1, ...entries.map(([, count]) => count));
    const position = (code: string): number => {
      const index = stopIndex(code);
      return index < 0 ? Number.MAX_SAFE_INTEGER : index;
    };
    return entries
      .sort((a, b) => position(a[0]) - position(b[0]) || a[0].localeCompare(b[0]))
      .map(([code, count]) => ({
        code,
        label: stopLabel(code),
        count,
        pct: Math.round((count / max) * 100),
      }));
  });

  constructor() {
    // Consulta al abrir la página, cada 5 segundos y cuando se pulsa "Actualizar ahora".
    merge(timer(0, REFRESH_MS), this.manualRefresh)
      .pipe(
        switchMap(() =>
          this.api.summary().pipe(
            catchError((err) => {
              this.error.set(describeError(err, 'No se pudo obtener la analítica.'));
              this.loading.set(false);
              return EMPTY;
            }),
          ),
        ),
        takeUntilDestroyed(),
      )
      .subscribe((data) => {
        this.summary.set(data);
        this.error.set(null);
        this.loading.set(false);
        this.updatedAt.set(new Date());
      });
  }

  protected refresh(): void {
    this.manualRefresh.next();
  }
}
