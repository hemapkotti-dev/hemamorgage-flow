import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [ReactiveFormsModule],
  template: `
    <section class="auth-card">
      <h2>HemaMorgageFlow Officer Sign-In</h2>
      <p class="subtitle">Authenticate to ingest loan applications and upload supporting documents.</p>

      <form [formGroup]="loginForm" (ngSubmit)="onSubmit()">
        <label>
          Username
          <input type="text" formControlName="username" autocomplete="username" />
        </label>

        <label>
          Password
          <input type="password" formControlName="password" autocomplete="current-password" />
        </label>

        @if (errorMessage()) {
          <div class="error-banner">{{ errorMessage() }}</div>
        }

        <button type="submit" [disabled]="loginForm.invalid || loading()">
          {{ loading() ? 'Signing in...' : 'Sign In' }}
        </button>
      </form>
    </section>
  `,
  styles: [`
    .auth-card { max-width: 400px; margin: 3rem auto; padding: 1.5rem; border: 1px solid #d0d7de; border-radius: 8px; }
    .subtitle { color: #57606a; font-size: 0.9rem; margin-bottom: 1.25rem; }
    form { display: flex; flex-direction: column; gap: 1rem; }
    label { display: flex; flex-direction: column; gap: 0.35rem; font-weight: 600; font-size: 0.9rem; }
    input { padding: 0.55rem 0.7rem; border: 1px solid #8c959f; border-radius: 6px; font-size: 1rem; }
    button { padding: 0.65rem 1rem; background: #0969da; color: #fff; border: 0; border-radius: 6px; font-weight: 600; cursor: pointer; }
    button:disabled { opacity: 0.6; cursor: not-allowed; }
    .error-banner { color: #cf222e; background: #ffebe9; padding: 0.6rem; border-radius: 6px; font-size: 0.875rem; }
  `]
})
export class LoginComponent {
  private readonly fb = inject(FormBuilder);
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);

  readonly loading = signal(false);
  readonly errorMessage = signal<string | null>(null);

  readonly loginForm = this.fb.nonNullable.group({
    username: ['loanofficer', Validators.required],
    password: ['Mortgage@2026', Validators.required]
  });

  onSubmit(): void {
    if (this.loginForm.invalid || this.loading()) {
      return;
    }
    this.loading.set(true);
    this.errorMessage.set(null);

    this.authService.login(this.loginForm.getRawValue()).subscribe({
      next: () => {
        this.loading.set(false);
        this.router.navigate(['/workspace']);
      },
      error: () => {
        this.loading.set(false);
        this.errorMessage.set('Invalid credentials or ingestion service unreachable on port 8081.');
      }
    });
  }
}