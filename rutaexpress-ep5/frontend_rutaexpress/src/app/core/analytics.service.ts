import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { AnalyticsSummary } from './models';

/** Resumen de analítica (consumidor Kafka) vía BFF. */
@Injectable({ providedIn: 'root' })
export class AnalyticsService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiBaseUrl}/api/v1/bff/analytics/summary`;

  summary(): Observable<AnalyticsSummary> {
    return this.http.get<AnalyticsSummary>(this.url);
  }
}
