import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSelectModule } from '@angular/material/select';
import { finalize } from 'rxjs';
import {
  FORMAS_PAGAMENTO_OPCOES,
  FormaPagamento,
  PagamentoResponse,
  ReservaResponse,
  STATUS_PAGAMENTO_OPCOES,
  StatusPagamento,
} from '../../core/models/reservas.models';
import { PagamentoService } from '../../core/services/pagamento.service';
import { extrairErroApi } from '../../core/utils/problem-detail.util';

@Component({
  selector: 'app-pagamento-dialog',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    MatDialogModule,
    MatButtonModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatProgressSpinnerModule,
    MatSelectModule,
  ],
  template: `
    <div class="via-dialog">
      <div class="via-dialog-header">
        <div>
          <h2>Registrar pagamento</h2>
          <p class="via-dialog-sub">
            Reserva #{{ reserva.codigo }} · Pagamento APROVADO confirma a reserva como RESERVADA.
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
          <mat-label>Valor (R$)</mat-label>
          <input matInput type="number" step="0.01" min="0.01" formControlName="valor" />
          @if (formulario.controls.valor.hasError('required') && formulario.controls.valor.touched) {
            <mat-error>O valor do pagamento é obrigatório.</mat-error>
          } @else if (formulario.controls.valor.hasError('min') && formulario.controls.valor.touched) {
            <mat-error>O valor deve ser estritamente positivo (mínimo R$ 0,01).</mat-error>
          }
        </mat-form-field>

        <div class="via-form-row">
          <mat-form-field appearance="outline">
            <mat-label>Forma de pagamento</mat-label>
            <mat-select formControlName="formaPagamento">
              @for (forma of formas; track forma.valor) {
                <mat-option [value]="forma.valor">{{ forma.rotulo }} ({{ forma.valor }})</mat-option>
              }
            </mat-select>
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>Status do pagamento</mat-label>
            <mat-select formControlName="status">
              @for (st of statusOpcoes; track st.valor) {
                <mat-option [value]="st.valor">{{ st.valor }} — {{ st.rotulo }}</mat-option>
              }
            </mat-select>
          </mat-form-field>
        </div>

        <mat-form-field appearance="outline" class="full-width">
          <mat-label>Código da transação</mat-label>
          <input matInput formControlName="codigoTransacao" placeholder="TX-PIX-2026-001" />
          @if (formulario.controls.codigoTransacao.hasError('required') && formulario.controls.codigoTransacao.touched) {
            <mat-error>O código da transação é obrigatório.</mat-error>
          }
        </mat-form-field>

        <div class="via-dialog-actions">
          <button mat-stroked-button type="button" class="via-pill-btn via-btn-secondary" (click)="fechar()" [disabled]="salvando()">
            Voltar
          </button>
          <button mat-flat-button type="submit" class="via-pill-btn via-btn-primary" [disabled]="salvando()">
            @if (salvando()) {
              <mat-spinner diameter="18"></mat-spinner>
            } @else {
              <span>Registrar pagamento</span>
            }
          </button>
        </div>
      </form>
    </div>
  `,
})
export class PagamentoDialogComponent {
  readonly reserva = inject<ReservaResponse>(MAT_DIALOG_DATA);
  private readonly dialogRef = inject(MatDialogRef<PagamentoDialogComponent, PagamentoResponse | null>);
  private readonly fb = inject(FormBuilder);
  private readonly pagamentoService = inject(PagamentoService);

  readonly formas = FORMAS_PAGAMENTO_OPCOES;
  readonly statusOpcoes = STATUS_PAGAMENTO_OPCOES;
  readonly salvando = signal(false);
  readonly erroMensagem = signal<string | null>(null);

  readonly formulario = this.fb.nonNullable.group({
    valor: [this.reserva.valorTotal, [Validators.required, Validators.min(0.01)]],
    formaPagamento: ['PIX' as FormaPagamento, [Validators.required]],
    status: ['APROVADO' as StatusPagamento, [Validators.required]],
    codigoTransacao: [`TX-${this.reserva.codigo}-${Date.now().toString().slice(-4)}`, [Validators.required]],
  });

  fechar(): void {
    this.dialogRef.close(null);
  }

  confirmar(): void {
    this.erroMensagem.set(null);
    if (this.formulario.invalid) {
      this.formulario.markAllAsTouched();
      return;
    }

    const raw = this.formulario.getRawValue();
    this.salvando.set(true);

    this.pagamentoService
      .registrarPagamentoReserva(this.reserva.codigo, {
        reservaCodigo: this.reserva.codigo,
        valor: Number(raw.valor),
        formaPagamento: raw.formaPagamento,
        status: raw.status,
        codigoTransacao: raw.codigoTransacao.trim(),
      })
      .pipe(finalize(() => this.salvando.set(false)))
      .subscribe({
        next: (pagamento) => this.dialogRef.close(pagamento),
        error: (erro) => {
          const detalhe = extrairErroApi(erro, 'Não foi possível registrar o pagamento.');
          const campos = Object.values(detalhe.errosCampos);
          this.erroMensagem.set(campos.length ? `${detalhe.mensagem} (${campos.join(' · ')})` : detalhe.mensagem);
        },
      });
  }
}
