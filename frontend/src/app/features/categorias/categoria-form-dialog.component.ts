import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { finalize } from 'rxjs';
import { CategoriaResponse } from '../../core/models/cadastros.models';
import { CategoriaService } from '../../core/services/categoria.service';
import { extrairErroApi } from '../../core/utils/problem-detail.util';

@Component({
  selector: 'app-categoria-form-dialog',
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
          <h2>{{ edicao ? 'Editar categoria' : 'Nova categoria' }}</h2>
          <p class="via-dialog-sub">
            @if (edicao) {
              Categoria {{ data?.nome }} · Código {{ data?.codigo }}
            } @else {
              Defina o nome e o valor cobrado por diária.
            }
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

      <form [formGroup]="formulario" (ngSubmit)="salvar()" class="via-dialog-form" novalidate>
        <mat-form-field appearance="outline" class="full-width">
          <mat-label>Nome</mat-label>
          <input matInput formControlName="nome" placeholder="Ex.: Econômico, SUV, Executivo" />
          @if (formulario.controls.nome.hasError('required') && formulario.controls.nome.touched) {
            <mat-error>O nome da categoria é obrigatório.</mat-error>
          }
        </mat-form-field>

        <mat-form-field appearance="outline" class="full-width">
          <mat-label>Valor da diária (R$)</mat-label>
          <input matInput type="number" step="0.01" min="0.01" formControlName="valorDiaria" placeholder="149.90" />
          @if (formulario.controls.valorDiaria.hasError('required') && formulario.controls.valorDiaria.touched) {
            <mat-error>O valor da diária é obrigatório.</mat-error>
          } @else if (formulario.controls.valorDiaria.hasError('min') && formulario.controls.valorDiaria.touched) {
            <mat-error>O valor da diária deve ser no mínimo R$ 0,01.</mat-error>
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
              <span>{{ edicao ? 'Salvar alterações' : 'Criar categoria' }}</span>
            }
          </button>
        </div>
      </form>
    </div>
  `,
})
export class CategoriaFormDialogComponent {
  readonly data = inject<CategoriaResponse | null>(MAT_DIALOG_DATA, { optional: true });
  private readonly dialogRef = inject(MatDialogRef<CategoriaFormDialogComponent, CategoriaResponse | null>);
  private readonly fb = inject(FormBuilder);
  private readonly categoriaService = inject(CategoriaService);

  readonly edicao = Boolean(this.data?.codigo);
  readonly salvando = signal(false);
  readonly erroMensagem = signal<string | null>(null);

  readonly formulario = this.fb.nonNullable.group({
    nome: [this.data?.nome ?? '', [Validators.required]],
    valorDiaria: [this.data?.valorDiaria ?? (null as unknown as number), [Validators.required, Validators.min(0.01)]],
  });

  fechar(): void {
    this.dialogRef.close(null);
  }

  salvar(): void {
    this.erroMensagem.set(null);
    if (this.formulario.invalid) {
      this.formulario.markAllAsTouched();
      return;
    }

    const raw = this.formulario.getRawValue();
    const payload = {
      nome: raw.nome.trim(),
      valorDiaria: Number(raw.valorDiaria),
    };

    this.salvando.set(true);
    const req$ = this.edicao && this.data
      ? this.categoriaService.atualizar(this.data.codigo, payload)
      : this.categoriaService.criar(payload);

    req$.pipe(finalize(() => this.salvando.set(false))).subscribe({
      next: (salva) => this.dialogRef.close(salva),
      error: (erro) => {
        const detalhe = extrairErroApi(erro, 'Não foi possível salvar a categoria.');
        const campos = Object.values(detalhe.errosCampos);
        this.erroMensagem.set(campos.length ? `${detalhe.mensagem} (${campos.join(' · ')})` : detalhe.mensagem);
      },
    });
  }
}
