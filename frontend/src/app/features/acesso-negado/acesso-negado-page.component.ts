import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { AuthService } from '../../core/auth/auth.service';
import { PageHeaderComponent } from '../../shared/components/page-header/page-header.component';

@Component({
  selector: 'app-acesso-negado-page',
  standalone: true,
  imports: [RouterLink, MatButtonModule, MatIconModule, PageHeaderComponent],
  template: `
    <p class="via-breadcrumb">GESTÃO / ACESSO NEGADO</p>
    <app-page-header titulo="Acesso negado" />

    <div class="via-card denied-card" role="alert">
      <div class="denied-icon">
        <mat-icon aria-hidden="true">lock</mat-icon>
      </div>
      <h2>Você não tem acesso a esta área</h2>
      <p class="denied-detail">
        Seu perfil atual (<strong>{{ authService.rotuloPerfil() }}</strong>) não possui autorização
        para esta funcionalidade. A restrição também é validada diretamente pela API.
      </p>
      <div class="denied-actions">
        <a mat-flat-button [routerLink]="authService.rotaInicialPorPerfil()" class="via-pill-btn via-btn-primary">
          <mat-icon>arrow_back</mat-icon>
          <span>Voltar à minha área</span>
        </a>
        <button mat-stroked-button type="button" class="via-pill-btn via-btn-secondary" (click)="trocarConta()">
          <mat-icon>login</mat-icon>
          <span>Trocar de conta</span>
        </button>
      </div>
    </div>
  `,
  styles: `
    .denied-card {
      text-align: center;
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 14px;
      padding: 48px 32px;
    }

    .denied-icon {
      width: 56px;
      height: 56px;
      border-radius: 14px;
      background: var(--via-bg-soft);
      color: var(--via-primary);
      display: inline-flex;
      align-items: center;
      justify-content: center;

      mat-icon {
        font-size: 30px;
        width: 30px;
        height: 30px;
      }
    }

    h2 {
      margin: 0;
      font-size: 22px;
      font-weight: 700;
      color: var(--via-text-primary);
    }

    .denied-detail {
      margin: 0;
      max-width: 520px;
      font-size: 14px;
      line-height: 1.5;
      color: var(--via-text-secondary);
    }

    .denied-actions {
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 10px;
      margin-top: 8px;
    }
  `,
})
export class AcessoNegadoPageComponent {
  readonly authService = inject(AuthService);

  trocarConta(): void {
    this.authService.logout();
  }
}
