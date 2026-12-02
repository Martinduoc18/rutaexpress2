import { Injectable, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { MsalBroadcastService, MsalService } from '@azure/msal-angular';
import { AccountInfo, InteractionStatus } from '@azure/msal-browser';
import { filter } from 'rxjs';
import { environment } from '../../environments/environment';

/** Estado de sesión del usuario y acciones de login/logout contra el IDaaS. */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly msal = inject(MsalService);
  private readonly broadcast = inject(MsalBroadcastService);

  /** Cuenta activa, o null si no hay sesión. */
  readonly account = signal<AccountInfo | null>(null);
  readonly displayName = computed(() => this.account()?.name || this.account()?.username || '');

  constructor() {
    this.broadcast.inProgress$
      .pipe(
        filter((status) => status === InteractionStatus.None),
        takeUntilDestroyed(),
      )
      .subscribe(() => this.syncAccount());
  }

  login(): void {
    this.msal.loginRedirect({ scopes: [environment.msal.apiScope] }).subscribe();
  }

  logout(): void {
    this.msal
      .logoutRedirect({ account: this.msal.instance.getActiveAccount() ?? undefined })
      .subscribe();
  }

  private syncAccount(): void {
    const instance = this.msal.instance;
    const accounts = instance.getAllAccounts();
    if (!instance.getActiveAccount() && accounts.length > 0) {
      instance.setActiveAccount(accounts[0]);
    }
    this.account.set(instance.getActiveAccount());
  }
}
