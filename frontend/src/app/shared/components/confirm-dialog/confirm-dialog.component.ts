import { Component, inject } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';

export interface ConfirmDialogData {
  titulo: string;
  mensagem: string;
  aviso?: string;
  rotuloConfirmar?: string;
  rotuloCancelar?: string;
  destrutivo?: boolean;
}

@Component({
  selector: 'app-confirm-dialog',
  standalone: true,
  imports: [MatDialogModule, MatButtonModule, MatIconModule],
  template: `
    <div class="dialog-shell">
      <div class="dialog-header">
        <h2>{{ data.titulo }}</h2>
        <button mat-icon-button type="button" (click)="fechar(false)" aria-label="Fechar diálogo">
          <mat-icon>close</mat-icon>
        </button>
      </div>

      <p class="dialog-message">{{ data.mensagem }}</p>

      @if (data.aviso) {
        <p class="dialog-warning">{{ data.aviso }}</p>
      }

      <div class="dialog-actions">
        <button mat-stroked-button type="button" class="via-pill-btn cancel-btn" (click)="fechar(false)">
          {{ data.rotuloCancelar || 'Voltar' }}
        </button>
        <button
          mat-flat-button
          type="button"
          class="via-pill-btn"
          [class.danger-btn]="data.destrutivo !== false"
          [class.primary-btn]="data.destrutivo === false"
          (click)="fechar(true)"
        >
          {{ data.rotuloConfirmar || 'Confirmar' }}
        </button>
      </div>
    </div>
  `,
  styles: `
    .dialog-shell {
      padding: 28px 32px;
      display: flex;
      flex-direction: column;
      gap: 16px;
    }

    .dialog-header {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 12px;

      h2 {
        margin: 0;
        font-size: 22px;
        font-weight: 500;
        color: var(--via-text-primary);
      }

      button {
        color: var(--via-primary);
      }
    }

    .dialog-message {
      margin: 0;
      font-size: 14px;
      line-height: 1.5;
      color: var(--via-text-secondary);
    }

    .dialog-warning {
      margin: 0;
      font-size: 12px;
      line-height: 1.45;
      color: var(--via-text-secondary);
      background: var(--via-bg-page);
      padding: 10px 14px;
      border-radius: 8px;
    }

    .dialog-actions {
      display: flex;
      justify-content: flex-end;
      gap: 12px;
      margin-top: 4px;
    }

    .cancel-btn {
      border-color: var(--via-border-strong) !important;
      color: var(--via-primary) !important;
    }

    .danger-btn {
      background-color: #a33c44 !important;
      color: #ffffff !important;
    }

    .primary-btn {
      background-color: var(--via-primary) !important;
      color: #ffffff !important;
    }
  `,
})
export class ConfirmDialogComponent {
  readonly data = inject<ConfirmDialogData>(MAT_DIALOG_DATA);
  private readonly dialogRef = inject(MatDialogRef<ConfirmDialogComponent, boolean>);

  fechar(confirmado: boolean): void {
    this.dialogRef.close(confirmado);
  }
}
