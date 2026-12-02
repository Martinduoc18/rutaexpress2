import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { CatalogItem, CreateCatalogItem } from './models';

/** Catálogo de servicios vía BFF. */
@Injectable({ providedIn: 'root' })
export class CatalogService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiBaseUrl}/api/v1/bff/catalog`;

  list(): Observable<CatalogItem[]> {
    return this.http.get<CatalogItem[]>(this.url);
  }

  create(body: CreateCatalogItem): Observable<CatalogItem> {
    return this.http.post<CatalogItem>(this.url, body);
  }
}
