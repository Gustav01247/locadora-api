import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSlideToggleModule } from '@angular/material/slide-toggle';
import { finalize, switchMap, of } from 'rxjs';
import { ClienteRequest, ClienteResponse } from '../../core/models/cadastros.models';
import { ClienteService } from '../../core/services/cliente.service';
import { extrairErroApi } from '../../core/utils/problem-detail.util';

@Component({
  selector: 'app-cliente-form-dialog',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    MatDialogModule,
    MatButtonModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatProgressSpinnerModule,
    MatSlideToggleModule,
  ],
  template: `
    <div class="via-dialog via-dialog--scrollable">
      <div class="via-dialog-header">
        <div>
          <h2>{{ edicao ? 'Editar cliente' : 'Novo cliente' }}</h2>
          <p class="via-dialog-sub">Preencha os dados cadastrais e o endereço residencial. A CNH deve ser única.</p>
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
        <p class="section-label">DADOS DO CLIENTE</p>

        <mat-form-field appearance="outline" class="full-width">
          <mat-label>Nome completo</mat-label>
          <input matInput formControlName="nome" placeholder="Ex.: Maria Oliveira" />
          @if (formulario.controls.nome.hasError('required') && formulario.controls.nome.touched) {
            <mat-error>O nome é obrigatório.</mat-error>
          }
        </mat-form-field>

        <div class="via-form-row">
          <mat-form-field appearance="outline">
            <mat-label>CNH</mat-label>
            <input matInput formControlName="cnh" placeholder="12345678901" />
            @if (formulario.controls.cnh.hasError('required') && formulario.controls.cnh.touched) {
              <mat-error>A CNH é obrigatória.</mat-error>
            }
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>Telefone</mat-label>
            <input matInput formControlName="telefone" placeholder="(92) 99999-0000" />
            @if (formulario.controls.telefone.hasError('required') && formulario.controls.telefone.touched) {
              <mat-error>O telefone é obrigatório.</mat-error>
            }
          </mat-form-field>
        </div>

        <div class="toggle-row">
          <mat-slide-toggle formControlName="ativo" color="primary">
            Cliente ativo (habilitado para realizar novas reservas)
          </mat-slide-toggle>
        </div>

        <p class="section-label">ENDEREÇO RESIDENCIAL</p>

        <div formGroupName="endereco" class="via-dialog-form">
          <div class="via-form-row via-form-row--3-1">
            <mat-form-field appearance="outline">
              <mat-label>Logradouro</mat-label>
              <input matInput formControlName="logradouro" placeholder="Av. Darcy Vargas" />
              @if (enderecoGroup.controls.logradouro.hasError('required') && enderecoGroup.controls.logradouro.touched) {
                <mat-error>O logradouro é obrigatório.</mat-error>
              }
            </mat-form-field>

            <mat-form-field appearance="outline">
              <mat-label>Número</mat-label>
              <input matInput formControlName="numero" placeholder="1200" />
              @if (enderecoGroup.controls.numero.hasError('required') && enderecoGroup.controls.numero.touched) {
                <mat-error>O número é obrigatório.</mat-error>
              }
            </mat-form-field>
          </div>

          <div class="via-form-row">
            <mat-form-field appearance="outline">
              <mat-label>Complemento (opcional)</mat-label>
              <input matInput formControlName="complemento" placeholder="Apto 302" />
            </mat-form-field>

            <mat-form-field appearance="outline">
              <mat-label>Bairro</mat-label>
              <input matInput formControlName="bairro" placeholder="Parque 10" />
              @if (enderecoGroup.controls.bairro.hasError('required') && enderecoGroup.controls.bairro.touched) {
                <mat-error>O bairro é obrigatório.</mat-error>
              }
            </mat-form-field>
          </div>

          <div class="via-form-row via-form-row--3">
            <mat-form-field appearance="outline">
              <mat-label>CEP</mat-label>
              <input matInput formControlName="cep" placeholder="69050-020" />
              @if (enderecoGroup.controls.cep.hasError('required') && enderecoGroup.controls.cep.touched) {
                <mat-error>O CEP é obrigatório.</mat-error>
              }
            </mat-form-field>

            <mat-form-field appearance="outline">
              <mat-label>Cidade</mat-label>
              <input matInput formControlName="cidade" placeholder="Manaus" />
              @if (enderecoGroup.controls.cidade.hasError('required') && enderecoGroup.controls.cidade.touched) {
                <mat-error>A cidade é obrigatória.</mat-error>
              }
            </mat-form-field>

            <mat-form-field appearance="outline">
              <mat-label>Estado (UF)</mat-label>
              <input matInput formControlName="estado" maxlength="2" placeholder="AM" />
              @if (enderecoGroup.controls.estado.hasError('required') && enderecoGroup.controls.estado.touched) {
                <mat-error>O estado é obrigatório.</mat-error>
              }
            </mat-form-field>
          </div>
        </div>

        <div class="via-dialog-actions">
          <button mat-stroked-button type="button" class="via-pill-btn via-btn-secondary" (click)="fechar()" [disabled]="salvando()">
            Voltar
          </button>
          <button mat-flat-button type="submit" class="via-pill-btn via-btn-primary" [disabled]="salvando()">
            @if (salvando()) {
              <mat-spinner diameter="18"></mat-spinner>
            } @else {
              <span>{{ edicao ? 'Salvar alterações' : 'Cadastrar cliente' }}</span>
            }
          </button>
        </div>
      </form>
    </div>
  `,
  styles: `
    .section-label {
      margin: 4px 0 0;
      font-size: 11px;
      font-weight: 700;
      letter-spacing: 0.08em;
      color: var(--via-primary);
    }

    .toggle-row {
      margin: 2px 0 8px;
    }
  `,
})
export class ClienteFormDialogComponent {
  readonly data = inject<ClienteResponse | null>(MAT_DIALOG_DATA, { optional: true });
  private readonly dialogRef = inject(MatDialogRef<ClienteFormDialogComponent, ClienteResponse | null>);
  private readonly fb = inject(FormBuilder);
  private readonly clienteService = inject(ClienteService);

  readonly edicao = Boolean(this.data?.codigo);
  readonly salvando = signal(false);
  readonly erroMensagem = signal<string | null>(null);

  readonly enderecoGroup = this.fb.nonNullable.group({
    logradouro: [this.data?.endereco?.logradouro ?? '', [Validators.required]],
    numero: [this.data?.endereco?.numero ?? '', [Validators.required]],
    complemento: [this.data?.endereco?.complemento ?? ''],
    bairro: [this.data?.endereco?.bairro ?? '', [Validators.required]],
    cep: [this.data?.endereco?.cep ?? '', [Validators.required]],
    cidade: [this.data?.endereco?.cidade ?? '', [Validators.required]],
    estado: [this.data?.endereco?.estado ?? '', [Validators.required]],
  });

  readonly formulario = this.fb.nonNullable.group({
    nome: [this.data?.nome ?? '', [Validators.required]],
    cnh: [this.data?.cnh ?? '', [Validators.required]],
    telefone: [this.data?.telefone ?? '', [Validators.required]],
    ativo: [this.data?.ativo ?? true],
    endereco: this.enderecoGroup,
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
    const payload: ClienteRequest = {
      nome: raw.nome.trim(),
      cnh: raw.cnh.trim(),
      telefone: raw.telefone.trim(),
      ativo: raw.ativo,
      endereco: {
        logradouro: raw.endereco.logradouro.trim(),
        numero: raw.endereco.numero.trim(),
        complemento: raw.endereco.complemento.trim() || null,
        bairro: raw.endereco.bairro.trim(),
        cep: raw.endereco.cep.trim(),
        cidade: raw.endereco.cidade.trim(),
        estado: raw.endereco.estado.trim().toUpperCase(),
      },
    };

    this.salvando.set(true);

    const operacao$ = this.edicao && this.data
      ? this.clienteService.atualizar(this.data.codigo, payload).pipe(
          switchMap((atualizado) => {
            // ClienteService.atualizar no backend não altera `ativo`; encadeia PATCH quando alterado
            if (atualizado.ativo !== raw.ativo) {
              return this.clienteService.alterarStatusAtivo(atualizado.codigo, raw.ativo);
            }
            return of(atualizado);
          })
        )
      : this.clienteService.criar(payload);

    operacao$.pipe(finalize(() => this.salvando.set(false))).subscribe({
      next: (salvo) => this.dialogRef.close(salvo),
      error: (erro) => {
        const detalhe = extrairErroApi(erro, 'Não foi possível salvar o cliente.');
        const campos = Object.values(detalhe.errosCampos);
        this.erroMensagem.set(campos.length ? `${detalhe.mensagem} (${campos.join(' · ')})` : detalhe.mensagem);
      },
    });
  }
}
