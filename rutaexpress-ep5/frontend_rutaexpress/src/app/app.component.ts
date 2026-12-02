import { Component, OnInit, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { MsalService } from '@azure/msal-angular';
import { AuthService } from './auth/auth.service';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './app.component.html',
  styleUrl: './app.component.css',
})
export class AppComponent implements OnInit {
  protected readonly auth = inject(AuthService);
  private readonly msal = inject(MsalService);

  ngOnInit(): void {
    // Completa el login cuando Microsoft redirige de vuelta a la aplicación.
    this.msal.handleRedirectObservable().subscribe({
      error: (err) => console.error('Error al completar el inicio de sesión', err),
    });
  }
}
