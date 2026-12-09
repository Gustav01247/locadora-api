import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { finalize } from 'rxjs';
import { ReservaResponse } from '../../core/models/reservas.models';
import { ReservaService } from '../../core/services/reserva.service';
import { extrairErroApi } from '../../core/utils/problem-detail.util';

@Component({
  selector: 'app-cancelamento-dialog',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    MatDialogModule,
    MatButtonModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatProgressSpinnerModule,
  ],
  template: `
    <div class="via-dialog">
      <div class="via-dialog-header">
        <div>
          <h2>Cancelar reserva #{{ reserva.codigo }}?</h2>
          <p class="via-dialog-sub">
            Esta ação libera o veículo. Disponível somente para reservas PENDENTE ou RESERVADA.
          </p>
        </div>
        <button mat-icon-button type="button" (click)="fechar()" aria-label="Fechar diálogo">
          <mat-icon>close</mat-icon>
        </button>
      </div>

      @if (erroMensagem(); as erro) {
        <div class="via-error-banner" role="alert">
          <mat-icon aria-hidden="true">error_outline</mat-icon>
          <span>{{ erro }}</span>
        </div>
      }

      <form [formGroup]="formulario" (ngSubmit)="confirmar()" class="via-dialog-form" novalidate>
        <mat-form-field appearance="outline" class="full-width">
          <mat-label>Justificativa obrigatória</mat-label>
          <textarea
            matInput
            rows="3"
            formControlName="motivo"
            placeholder="Informe o motivo do cancelamento"
          ></textarea>
          @if (formulario.controls.motivo.touched && !formulario.controls.motivo.value.trim()) {
            <mat-error>Informe uma justificativa para cancelar a reserva.</mat-error>
          }
        </mat-form-field>

        <div class="via-dialog-actions">
          <button mat-stroked-button type="button" class="via-pill-btn via-btn-secondary" (click)="fechar()" [disabled]="salvando()">
            Voltar
          </button>
          <button mat-flat-button type="submit" class="via-pill-btn danger-btn" [disabled]="salvando()">
            @if (salvando()) {
              <mat-spinner diameter="18"></mat-spinner>
            } @else {
              <span>Confirmar cancelamento</span>
            }
          </button>
        </div>
      </form>
    </div>
  `,
  styles: `
    .danger-btn {
      background-color: #a33c44 !important;
      color: #ffffff !important;
    }
  `,
})
export class CancelamentoDialogComponent {
  readonly reserva = inject<ReservaResponse>(MAT_DIALOG_DATA);
  private readonly dialogRef = inject(MatDialogRef<CancelamentoDialogComponent, ReservaResponse | null>);
  private readonly fb = inject(FormBuilder);
  private readonly reservaService = inject(ReservaService);

  readonly salvando = signal(false);
  readonly erroMensagem = signal<string | null>(null);

  readonly formulario = this.fb.nonNullable.group({
    motivo: ['', [Validators.required]],
  });

  fechar(): void {
    this.dialogRef.close(null);
  }

  confirmar(): void {
    this.erroMensagem.set(null);
    const motivo = this.formulario.controls.motivo.value.trim();

    if (!motivo) {
      this.formulario.controls.motivo.markAsTouched();
      this.erroMensagem.set('Informe uma justificativa para cancelar a reserva.');
      return;
    }

    this.salvando.set(true);
    this.reservaService
      .cancelar(this.reserva.codigo, motivo)
      .pipe(finalize(() => this.salvando.set(false)))
      .subscribe({
        next: (cancelada) => this.dialogRef.close(cancelada),
        error: (erro) => {
          const detalhe = extrairErroApi(erro, 'Não foi possível cancelar a reserva.');
          this.erroMensagem.set(detalhe.mensagem);
        },
      });
  }
}
