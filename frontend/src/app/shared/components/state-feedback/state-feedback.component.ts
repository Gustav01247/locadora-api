import { Component, input, output } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';

@Component({
  selector: 'app-state-feedback',
  standalone: true,
  imports: [MatButtonModule, MatIconModule, MatProgressSpinnerModule],
  template: `
    @if (estado() === 'carregando') {
      <div class="state-box" role="status">
        <mat-spinner diameter="36"></mat-spinner>
        <p>{{ titulo() || 'Carregando dados...' }}</p>
      </div>
    } @else if (estado() === 'erro') {
      <div class="state-box state-box--erro" role="alert">
        <mat-icon>error_outline</mat-icon>
        <h3>{{ titulo() || 'Não foi possível carregar os dados' }}</h3>
        @if (mensagem()) {
          <p>{{ mensagem() }}</p>
        }
        @if (mostrarTentarNovamente()) {
          <button mat-stroked-button type="button" class="via-pill-btn retry-btn" (click)="tentarNovamente.emit()">
            <mat-icon>refresh</mat-icon>
            <span>Tentar novamente</span>
          </button>
        }
      </div>
    } @else if (estado() === 'vazio') {
      <div class="state-box">
        <mat-icon class="empty-icon">{{ iconeVazio() }}</mat-icon>
        <h3>{{ titulo() || 'Nenhum registro encontrado' }}</h3>
        @if (mensagem()) {
          <p>{{ mensagem() }}</p>
        }
      </div>
    }
  `,
  styles: `
    .state-box {
      padding: 44px 24px;
      text-align: center;
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 10px;

      h3 {
        margin: 0;
        font-size: 16px;
        font-weight: 700;
        color: var(--via-text-primary);
      }

      p {
        margin: 0;
        font-size: 14px;
        color: var(--via-text-secondary);
        max-width: 460px;
      }

      &--erro mat-icon {
        color: var(--via-error-text);
        font-size: 36px;
        width: 36px;
        height: 36px;
      }
    }

    .empty-icon {
      font-size: 38px;
      width: 38px;
      height: 38px;
      color: var(--via-text-secondary);
      opacity: 0.7;
    }

    .retry-btn {
      margin-top: 8px;
      border-color: var(--via-border-strong) !important;
      color: var(--via-primary) !important;
    }
  `,
})
export class StateFeedbackComponent {
  readonly estado = input.required<'carregando' | 'vazio' | 'erro'>();
  readonly titulo = input<string>('');
  readonly mensagem = input<string>('');
  readonly iconeVazio = input<string>('inbox');
  readonly mostrarTentarNovamente = input<boolean>(true);
  readonly tentarNovamente = output<void>();
}
