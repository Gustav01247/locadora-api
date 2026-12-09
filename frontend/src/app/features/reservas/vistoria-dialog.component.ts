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
  NIVEIS_COMBUSTIVEL_OPCOES,
  NivelCombustivel,
  ReservaResponse,
  VistoriaRequest,
} from '../../core/models/reservas.models';
import { ReservaService } from '../../core/services/reserva.service';
import { extrairErroApi } from '../../core/utils/problem-detail.util';

export interface VistoriaDialogData {
  tipo: 'RETIRADA' | 'DEVOLUCAO';
  reserva: ReservaResponse;
}

@Component({
  selector: 'app-vistoria-dialog',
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
          <h2>{{ ehDevolucao ? 'Vistoria de devolução' : 'Vistoria de retirada' }}</h2>
          <p class="via-dialog-sub">
            Reserva #{{ data.reserva.codigo }} · {{ data.reserva.veiculo.marca }} {{ data.reserva.veiculo.modelo }} ({{ data.reserva.veiculo.placa }})
          </p>
        </div>
        <button mat-icon-button type="button" (click)="fechar()" aria-label="Fechar diálogo">
          <mat-icon>close</mat-icon>
        </button>
      </div>

      @if (ehDevolucao && kmRetirada != null) {
        <div class="km-ref-banner">
          <mat-icon aria-hidden="true">speed</mat-icon>
          <span>Quilometragem registrada na retirada: <strong>{{ kmRetirada }} km</strong></span>
        </div>
      }

      @if (erroMensagem(); as erro) {
        <div class="via-error-banner" role="alert">
          <mat-icon aria-hidden="true">error_outline</mat-icon>
          <span>{{ erro }}</span>
        </div>
      }

      <form [formGroup]="formulario" (ngSubmit)="confirmar()" class="via-dialog-form" novalidate>
        <div class="via-form-row">
          <mat-form-field appearance="outline">
            <mat-label>Quilometragem (km)</mat-label>
            <input
              matInput
              type="number"
              [min]="minKm"
              formControlName="quilometragem"
              placeholder="Ex.: 15420"
            />
            @if (formulario.controls.quilometragem.hasError('required') && formulario.controls.quilometragem.touched) {
              <mat-error>Informe a quilometragem do hodômetro.</mat-error>
            } @else if (formulario.controls.quilometragem.hasError('min') && formulario.controls.quilometragem.touched) {
              <mat-error>Deve ser igual ou maior a {{ minKm }} km.</mat-error>
            }
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>Nível de combustível</mat-label>
            <mat-select formControlName="nivelCombustivel">
              @for (opt of combustivelOpcoes; track opt.valor) {
                <mat-option [value]="opt.valor">{{ opt.rotulo }}</mat-option>
              }
            </mat-select>
          </mat-form-field>
        </div>

        <mat-form-field appearance="outline" class="full-width">
          <mat-label>Observações da vistoria (avarias, estepe, limpeza)</mat-label>
          <textarea
            matInput
            rows="3"
            maxlength="500"
            formControlName="observacoes"
            placeholder="Ex.: Lataria íntegra, pneus calibrados, chave reserva e estepe conferidos."
          ></textarea>
        </mat-form-field>

        <div class="via-dialog-actions">
          <button mat-stroked-button type="button" class="via-pill-btn via-btn-secondary" (click)="fechar()" [disabled]="salvando()">
            Voltar
          </button>
          <button mat-flat-button type="submit" class="via-pill-btn via-btn-primary" [disabled]="salvando()">
            @if (salvando()) {
              <mat-spinner diameter="18"></mat-spinner>
            } @else {
              <span>{{ ehDevolucao ? 'Concluir devolução' : 'Confirmar retirada' }}</span>
            }
          </button>
        </div>
      </form>
    </div>
  `,
  styles: `
    .km-ref-banner {
      display: flex;
      align-items: center;
      gap: 8px;
      padding: 10px 14px;
      margin-bottom: 12px;
      border-radius: 8px;
      background: var(--via-bg-soft);
      font-size: 13px;
      color: var(--via-primary);
    }
  `,
})
export class VistoriaDialogComponent {
  readonly data = inject<VistoriaDialogData>(MAT_DIALOG_DATA);
  private readonly dialogRef = inject(MatDialogRef<VistoriaDialogComponent, ReservaResponse | null>);
  private readonly fb = inject(FormBuilder);
  private readonly reservaService = inject(ReservaService);

  readonly combustivelOpcoes = NIVEIS_COMBUSTIVEL_OPCOES;
  readonly ehDevolucao = this.data.tipo === 'DEVOLUCAO';
  readonly kmRetirada = this.data.reserva.vistoriaRetirada?.quilometragem ?? null;
  readonly minKm = this.ehDevolucao && this.kmRetirada != null ? this.kmRetirada : 0;

  readonly salvando = signal(false);
  readonly erroMensagem = signal<string | null>(null);

  readonly formulario = this.fb.group({
    quilometragem: [
      this.ehDevolucao && this.kmRetirada != null ? this.kmRetirada : (null as number | null),
      [Validators.required, Validators.min(this.minKm)],
    ],
    nivelCombustivel: ['CHEIO' as NivelCombustivel, [Validators.required]],
    observacoes: [''],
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
    const payload: VistoriaRequest = {
      quilometragem: raw.quilometragem != null ? Number(raw.quilometragem) : null,
      nivelCombustivel: raw.nivelCombustivel,
      observacoes: raw.observacoes?.trim() || null,
    };

    this.salvando.set(true);
    const req$ = this.ehDevolucao
      ? this.reservaService.registrarDevolucao(this.data.reserva.codigo, payload)
      : this.reservaService.registrarRetirada(this.data.reserva.codigo, payload);

    req$.pipe(finalize(() => this.salvando.set(false))).subscribe({
      next: (atualizada) => this.dialogRef.close(atualizada),
      error: (erro) => {
        this.erroMensagem.set(extrairErroApi(erro, 'Não foi possível registrar a vistoria.').mensagem);
      },
    });
  }
}
