import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { finalize } from 'rxjs';
import { CatalogService } from '../../core/catalog.service';
import { describeError } from '../../core/http-error';
import { CatalogItem } from '../../core/models';

type FormField = 'serviceName' | 'basePrice' | 'availableCapacity';

@Component({
  selector: 'app-catalog',
  standalone: true,
  imports: [ReactiveFormsModule, CurrencyPipe],
  templateUrl: './catalog.component.html',
  styleUrl: './catalog.component.css',
})
export class CatalogComponent implements OnInit {
  private readonly api = inject(CatalogService);
  private readonly fb = inject(NonNullableFormBuilder);

  protected readonly items = signal<CatalogItem[]>([]);
  protected readonly loading = signal(true);
  protected readonly loadError = signal<string | null>(null);

  protected readonly saving = signal(false);
  protected readonly formError = signal<string | null>(null);
  protected readonly created = signal<CatalogItem | null>(null);

  protected readonly form = this.fb.group({
    serviceName: ['', [Validators.required, Validators.minLength(3)]],
    description: [''],
    basePrice: [0, [Validators.required, Validators.min(0)]],
    availableCapacity: [0, [Validators.required, Validators.min(0), Validators.pattern(/^\d+$/)]],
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
        next: (list) => this.items.set(list),
        error: (err) =>
          this.loadError.set(describeError(err, 'No se pudo cargar el catálogo.')),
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
        next: (item) => {
          this.items.update((list) => [...list, item]);
          this.created.set(item);
          this.form.reset({ serviceName: '', description: '', basePrice: 0, availableCapacity: 0 });
        },
        error: (err) =>
          this.formError.set(describeError(err, 'No se pudo crear el servicio. Intenta de nuevo.')),
      });
  }
}
