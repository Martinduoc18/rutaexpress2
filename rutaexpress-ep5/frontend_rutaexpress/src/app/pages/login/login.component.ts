import { Component, effect, inject, untracked } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from '../../auth/auth.service';
import { isMsalConfigured } from '../../auth/msal.config';
import { RouteLineComponent } from '../../shared/route-line.component';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [RouteLineComponent],
  templateUrl: './login.component.html',
  styleUrl: './login.component.css',
})
export class LoginComponent {
  protected readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  protected readonly configured = isMsalConfigured;

  constructor() {
    // Con sesión iniciada no tiene sentido ver esta pantalla: se va directo a los envíos.
    effect(() => {
      if (this.auth.account()) {
        untracked(() => void this.router.navigate(['/envios']));
      }
    });
  }
}
