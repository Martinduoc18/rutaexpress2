import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { finalize } from 'rxjs';
import { describeError } from '../../core/http-error';
import { Shipment } from '../../core/models';
import { NextStep, nextStop, stopIndex, ROUTE_STOPS } from '../../core/route-stops';
import { ShipmentsService } from '../../core/shipments.service';
import { RouteLineComponent } from '../../shared/route-line.component';

type FormField = 'senderEmail' | 'recipientAddress' | 'weightKg';

@Component({
  selector: 'app-shipments',
  standalone: true,
  imports: [ReactiveFormsModule, DatePipe, DecimalPipe, RouteLineComponent],
  templateUrl: './shipments.component.html',
  styleUrl: './shipments.component.css',
})
export class ShipmentsComponent implements OnInit {
  private readonly api = inject(ShipmentsService);
  private readonly fb = inject(NonNullableFormBuilder);

  protected readonly shipments = signal<Shipment[]>([]);
  protected readonly loading = signal(true);
  protected readonly loadError = signal<string | null>(null);

  protected readonly saving = signal(false);
  protected readonly formError = signal<string | null>(null);
  protected readonly created = signal<Shipment | null>(null);

  protected readonly advancing = signal<number | null>(null);
  protected readonly rowError = signal<{ id: number; message: string } | null>(null);

  /** Los más recientes primero. */
  protected readonly sorted = computed(() => [...this.shipments()].sort((a, b) => b.id - a.id));

  protected readonly form = this.fb.group({
    senderEmail: ['', [Validators.required, Validators.email]],
    recipientAddress: ['', [Validators.required, Validators.minLength(5)]],
    weightKg: [1, [Validators.required, Validators.min(0.1)]],
  });

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.loading.set(true);
    this.loadError.set(null);
    this.api
      .list()
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe({
        next: (list) => this.shipments.set(list),
        error: (err) =>
          this.loadError.set(describeError(err, 'No se pudieron cargar los envíos.')),
      });
  }

  protected invalid(field: FormField): boolean {
    const control = this.form.controls[field];
    return control.invalid && (control.touched || control.dirty);
  }

  protected create(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.saving.set(true);
    this.formError.set(null);
    this.created.set(null);

    this.api
      .create(this.form.getRawValue())
      .pipe(finalize(() => this.saving.set(false)))
      .subscribe({
        next: (shipment) => {
          this.shipments.update((list) => [shipment, ...list]);
          this.created.set(shipment);
          this.form.reset({ senderEmail: '', recipientAddress: '', weightKg: 1 });
        },
        error: (err) =>
          this.formError.set(describeError(err, 'No se pudo crear el envío. Intenta de nuevo.')),
      });
  }

  protected nextStep(shipment: Shipment): NextStep | null {
    return nextStop(shipment.status);
  }

  protected isDelivered(shipment: Shipment): boolean {
    return stopIndex(shipment.status) === ROUTE_STOPS.length - 1;
  }

  protected advance(shipment: Shipment): void {
    const step = nextStop(shipment.status);
    if (!step) {
      return;
    }
    this.advancing.set(shipment.id);
    this.rowError.set(null);

    this.api
      .updateStatus(shipment.id, step.next.code)
      .pipe(finalize(() => this.advancing.set(null)))
      .subscribe({
        next: (updated) =>
          this.shipments.update((list) => list.map((s) => (s.id === updated.id ? updated : s))),
        error: (err) =>
          this.rowError.set({
            id: shipment.id,
            message: describeError(err, 'No se pudo cambiar el estado del envío.'),
          }),
      });
  }
}
