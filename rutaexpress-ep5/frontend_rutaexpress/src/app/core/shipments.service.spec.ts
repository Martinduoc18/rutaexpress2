import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ShipmentsService } from './shipments.service';

describe('ShipmentsService', () => {
  let service: ShipmentsService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(ShipmentsService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('lista los envíos del BFF', () => {
    service.list().subscribe((list) => expect(list.length).toBe(1));
    const req = http.expectOne((r) => r.method === 'GET' && r.url.endsWith('/api/v1/bff/shipments'));
    req.flush([{ id: 1, trackingNumber: 'TRK-1', status: 'PENDING' }]);
  });

  it('crea un envío con POST', () => {
    service.create({ senderEmail: 'a@b.cl', recipientAddress: 'Calle 1 123', weightKg: 2 }).subscribe();
    const req = http.expectOne((r) => r.method === 'POST' && r.url.endsWith('/api/v1/bff/shipments'));
    expect(req.request.body.weightKg).toBe(2);
    req.flush({ id: 2, trackingNumber: 'TRK-2', status: 'PENDING' });
  });

  it('cambia el estado con PUT y el estado como parámetro', () => {
    service.updateStatus(7, 'EN_RUTA').subscribe();
    const req = http.expectOne(
      (r) => r.method === 'PUT' && r.url.endsWith('/api/v1/bff/shipments/7/status'),
    );
    expect(req.request.params.get('status')).toBe('EN_RUTA');
    req.flush({ id: 7, trackingNumber: 'TRK-7', status: 'EN_RUTA' });
  });
});
