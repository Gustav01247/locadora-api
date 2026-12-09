import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCheckboxModule } from '@angular/material/checkbox';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSelectModule } from '@angular/material/select';
import { finalize } from 'rxjs';
import {
  CategoriaResponse,
  STATUS_VEICULO_OPCOES,
  StatusVeiculo,
  TIPO_CAMBIO_OPCOES,
  TipoCambio,
  VeiculoResponse,
} from '../../core/models/cadastros.models';
import { VeiculoService } from '../../core/services/veiculo.service';
import { extrairErroApi } from '../../core/utils/problem-detail.util';

export interface VeiculoFormDialogData {
  veiculo?: VeiculoResponse | null;
  categorias: CategoriaResponse[];
}

@Component({
  selector: 'app-veiculo-form-dialog',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    MatDialogModule,
    MatButtonModule,
    MatCheckboxModule,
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
          <h2>{{ edicao ? 'Editar veículo' : 'Novo veículo' }}</h2>
          <p class="via-dialog-sub">Informe os dados do veículo e sua ficha técnica. A placa deve ser única.</p>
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
        <div class="via-form-row">
          <mat-form-field appearance="outline">
            <mat-label>Placa</mat-label>
            <input matInput formControlName="placa" placeholder="ABC1D23" />
            @if (formulario.controls.placa.hasError('required') && formulario.controls.placa.touched) {
              <mat-error>A placa é obrigatória.</mat-error>
            }
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>Ano</mat-label>
            <input matInput type="number" min="1900" formControlName="ano" placeholder="2026" />
            @if (formulario.controls.ano.hasError('required') && formulario.controls.ano.touched) {
              <mat-error>O ano é obrigatório.</mat-error>
            } @else if (formulario.controls.ano.hasError('min') && formulario.controls.ano.touched) {
              <mat-error>O ano deve ser igual ou superior a 1900.</mat-error>
            }
          </mat-form-field>
        </div>

        <div class="via-form-row">
          <mat-form-field appearance="outline">
            <mat-label>Modelo</mat-label>
            <input matInput formControlName="modelo" placeholder="Argo" />
            @if (formulario.controls.modelo.hasError('required') && formulario.controls.modelo.touched) {
              <mat-error>O modelo é obrigatório.</mat-error>
            }
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>Marca</mat-label>
            <input matInput formControlName="marca" placeholder="Fiat" />
            @if (formulario.controls.marca.hasError('required') && formulario.controls.marca.touched) {
              <mat-error>A marca é obrigatória.</mat-error>
            }
          </mat-form-field>
        </div>

        <div class="via-form-row">
          <mat-form-field appearance="outline">
            <mat-label>Categoria</mat-label>
            <mat-select formControlName="categoriaCodigo">
              @for (cat of data.categorias; track cat.codigo) {
                <mat-option [value]="cat.codigo">{{ cat.nome }}</mat-option>
              }
            </mat-select>
            @if (formulario.controls.categoriaCodigo.hasError('required') && formulario.controls.categoriaCodigo.touched) {
              <mat-error>Selecione uma categoria.</mat-error>
            }
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>Status</mat-label>
            <mat-select formControlName="status">
              @for (opt of statusOpcoes; track opt.valor) {
                <mat-option [value]="opt.valor">{{ opt.valor }} — {{ opt.rotulo }}</mat-option>
              }
            </mat-select>
          </mat-form-field>
        </div>

        <div class="via-form-row">
          <mat-form-field appearance="outline">
            <mat-label>Câmbio</mat-label>
            <mat-select formControlName="cambio">
              @for (opt of cambioOpcoes; track opt.valor) {
                <mat-option [value]="opt.valor">{{ opt.rotulo }}</mat-option>
              }
            </mat-select>
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>Combustível</mat-label>
            <input matInput formControlName="combustivel" placeholder="Flex / Híbrido / Gasolina" />
          </mat-form-field>
        </div>

        <div class="via-form-row specs-3">
          <mat-form-field appearance="outline">
            <mat-label>Lugares</mat-label>
            <input matInput type="number" min="2" max="15" formControlName="lugares" />
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>Portas</mat-label>
            <input matInput type="number" min="2" max="5" formControlName="portas" />
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>Malas</mat-label>
            <input matInput type="number" min="0" max="10" formControlName="capacidadeMalas" />
          </mat-form-field>
        </div>

        <mat-form-field appearance="outline" class="full-width">
          <mat-label>URL da foto do veículo</mat-label>
          <input
            matInput
            formControlName="imagemUrl"
            placeholder="/cars/hatch-economico.jpg (ou deixe vazio para padrão da categoria)"
          />
        </mat-form-field>

        <mat-checkbox formControlName="arCondicionado" color="primary">
          Possui ar-condicionado
        </mat-checkbox>

        <div class="via-dialog-actions">
          <button mat-stroked-button type="button" class="via-pill-btn via-btn-secondary" (click)="fechar()" [disabled]="salvando()">
            Voltar
          </button>
          <button mat-flat-button type="submit" class="via-pill-btn via-btn-primary" [disabled]="salvando()">
            @if (salvando()) {
              <mat-spinner diameter="18"></mat-spinner>
            } @else {
              <span>{{ edicao ? 'Salvar alterações' : 'Cadastrar veículo' }}</span>
            }
          </button>
        </div>
      </form>
    </div>
  `,
  styles: `
    .specs-3 {
      grid-template-columns: repeat(3, minmax(0, 1fr)) !important;
    }
  `,
})
export class VeiculoFormDialogComponent {
  readonly data = inject<VeiculoFormDialogData>(MAT_DIALOG_DATA);
  private readonly dialogRef = inject(MatDialogRef<VeiculoFormDialogComponent, VeiculoResponse | null>);
  private readonly fb = inject(FormBuilder);
  private readonly veiculoService = inject(VeiculoService);

  readonly statusOpcoes = STATUS_VEICULO_OPCOES;
  readonly cambioOpcoes = TIPO_CAMBIO_OPCOES;
  readonly edicao = Boolean(this.data.veiculo?.codigo);
  readonly salvando = signal(false);
  readonly erroMensagem = signal<string | null>(null);

  readonly formulario = this.fb.nonNullable.group({
    placa: [this.data.veiculo?.placa ?? '', [Validators.required]],
    modelo: [this.data.veiculo?.modelo ?? '', [Validators.required]],
    marca: [this.data.veiculo?.marca ?? '', [Validators.required]],
    ano: [this.data.veiculo?.ano ?? new Date().getFullYear(), [Validators.required, Validators.min(1900)]],
    categoriaCodigo: [
      this.data.veiculo?.categoria?.codigo ?? (null as unknown as number),
      [Validators.required],
    ],
    status: [(this.data.veiculo?.status ?? 'DISPONIVEL') as StatusVeiculo, [Validators.required]],
    cambio: [(this.data.veiculo?.cambio ?? 'AUTOMATICO') as TipoCambio, [Validators.required]],
    combustivel: [this.data.veiculo?.combustivel ?? 'Flex'],
    lugares: [this.data.veiculo?.lugares ?? 5, [Validators.min(2), Validators.max(15)]],
    portas: [this.data.veiculo?.portas ?? 4, [Validators.min(2), Validators.max(5)]],
    capacidadeMalas: [this.data.veiculo?.capacidadeMalas ?? 2, [Validators.min(0), Validators.max(10)]],
    imagemUrl: [this.data.veiculo?.imagemUrl ?? ''],
    arCondicionado: [this.data.veiculo?.arCondicionado ?? true],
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
      placa: raw.placa.trim().toUpperCase(),
      modelo: raw.modelo.trim(),
      marca: raw.marca.trim(),
      ano: Number(raw.ano),
      categoriaCodigo: Number(raw.categoriaCodigo),
      status: raw.status,
      cambio: raw.cambio,
      combustivel: raw.combustivel.trim() || 'Flex',
      lugares: Number(raw.lugares),
      portas: Number(raw.portas),
      capacidadeMalas: Number(raw.capacidadeMalas),
      imagemUrl: raw.imagemUrl.trim() || null,
      arCondicionado: raw.arCondicionado,
    };

    this.salvando.set(true);
    const req$ = this.edicao && this.data.veiculo
      ? this.veiculoService.atualizar(this.data.veiculo.codigo, payload)
      : this.veiculoService.criar(payload);

    req$.pipe(finalize(() => this.salvando.set(false))).subscribe({
      next: (salvo) => this.dialogRef.close(salvo),
      error: (erro) => {
        const detalhe = extrairErroApi(erro, 'Não foi possível salvar o veículo.');
        const campos = Object.values(detalhe.errosCampos);
        this.erroMensagem.set(campos.length ? `${detalhe.mensagem} (${campos.join(' · ')})` : detalhe.mensagem);
      },
    });
  }
}
