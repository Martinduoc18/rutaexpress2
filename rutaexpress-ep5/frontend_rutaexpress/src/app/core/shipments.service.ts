import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { CreateShipment, Shipment } from './models';

/** Envíos vía BFF. El JWT lo agrega MsalInterceptor a cada petición. */
@Injectable({ providedIn: 'root' })
export class ShipmentsService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiBaseUrl}/api/v1/bff/shipments`;

  list(): Observable<Shipment[]> {
    return this.http.get<Shipment[]>(this.url);
  }

  create(body: CreateShipment): Observable<Shipment> {
    return this.http.post<Shipment>(this.url, body);
  }

  updateStatus(id: number, status: string): Observable<Shipment> {
    return this.http.put<Shipment>(`${this.url}/${id}/status`, null, { params: { status } });
  }
}
