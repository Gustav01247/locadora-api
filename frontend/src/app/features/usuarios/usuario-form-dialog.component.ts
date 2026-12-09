import { Component, inject, signal } from '@angular/core';
import {
  AbstractControl,
  FormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  Validators,
} from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSelectModule } from '@angular/material/select';
import { finalize } from 'rxjs';
import { OPCOES_PERMISSAO, UsuarioResponse } from '../../core/models/usuarios.models';
import { UsuarioService } from '../../core/services/usuario.service';
import { extrairErroApi } from '../../core/utils/problem-detail.util';

function senhaOpcionalValidator(control: AbstractControl<string>): ValidationErrors | null {
  const valor = control.value ?? '';
  if (valor.length === 0) {
    return null;
  }
  if (valor.trim().length < 6 || valor.length < 6) {
    return { minlength: { requiredLength: 6, actualLength: valor.trim().length } };
  }
  return null;
}

@Component({
  selector: 'app-usuario-form-dialog',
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
    <div class="via-dialog via-dialog--scrollable">
      <div class="via-dialog-header">
        <div>
          <h2>{{ edicao ? 'Editar usuário' : 'Novo usuário' }}</h2>
          <p class="via-dialog-sub">
            @if (edicao) {
              Usuário {{ data?.nome }} · Código #{{ data?.codigo }}
            } @else {
              Defina nome, e-mail, senha e permissões de acesso.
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
          <input matInput formControlName="nome" maxlength="150" placeholder="Ex.: Marina Oliveira" />
          @if (formulario.controls.nome.hasError('required') && formulario.controls.nome.touched) {
            <mat-error>O nome é obrigatório.</mat-error>
          } @else if (formulario.controls.nome.hasError('maxlength')) {
            <mat-error>Máximo de 150 caracteres.</mat-error>
          }
        </mat-form-field>

        <mat-form-field appearance="outline" class="full-width">
          <mat-label>E-mail</mat-label>
          <input
            matInput
            type="email"
            formControlName="email"
            maxlength="150"
            placeholder="nome@locadora.uea.edu.br"
          />
          @if (formulario.controls.email.hasError('required') && formulario.controls.email.touched) {
            <mat-error>O e-mail é obrigatório.</mat-error>
          } @else if (formulario.controls.email.hasError('email') && formulario.controls.email.touched) {
            <mat-error>Informe um e-mail válido.</mat-error>
          } @else if (formulario.controls.email.hasError('maxlength')) {
            <mat-error>Máximo de 150 caracteres.</mat-error>
          }
        </mat-form-field>

        <mat-form-field appearance="outline" class="full-width">
          <mat-label>{{ edicao ? 'Nova senha (opcional)' : 'Senha' }}</mat-label>
          <input
            matInput
            [type]="ocultarSenha() ? 'password' : 'text'"
            formControlName="senha"
            autocomplete="new-password"
          />
          <button
            mat-icon-button
            matSuffix
            type="button"
            (click)="ocultarSenha.set(!ocultarSenha())"
            [attr.aria-label]="ocultarSenha() ? 'Exibir senha' : 'Ocultar senha'"
          >
            <mat-icon>{{ ocultarSenha() ? 'visibility_off' : 'visibility' }}</mat-icon>
          </button>
          <mat-hint>
            @if (edicao) {
              Deixe em branco para manter a senha atual (mínimo 6 caracteres se alterada).
            } @else {
              Mínimo de 6 caracteres.
            }
          </mat-hint>
          @if (formulario.controls.senha.hasError('required') && formulario.controls.senha.touched) {
            <mat-error>A senha é obrigatória na criação.</mat-error>
          } @else if (formulario.controls.senha.hasError('minlength') && formulario.controls.senha.touched) {
            <mat-error>A senha deve ter no mínimo 6 caracteres.</mat-error>
          }
        </mat-form-field>

        <mat-form-field appearance="outline" class="full-width">
          <mat-label>Permissões</mat-label>
          <mat-select formControlName="permissoes" multiple>
            @for (opcao of opcoesPermissao; track opcao.valor) {
              <mat-option [value]="opcao.valor">
                {{ opcao.rotulo }} ({{ opcao.valor }})
              </mat-option>
            }
          </mat-select>
          @if (formulario.controls.permissoes.hasError('required') && formulario.controls.permissoes.touched) {
            <mat-error>Selecione pelo menos uma permissão.</mat-error>
          }
        </mat-form-field>

        <div class="via-dialog-actions">
          <button
            mat-stroked-button
            type="button"
            class="via-pill-btn via-btn-secondary"
            (click)="fechar()"
            [disabled]="salvando()"
          >
            Voltar
          </button>
          <button
            mat-flat-button
            type="submit"
            class="via-pill-btn via-btn-primary"
            [disabled]="salvando()"
          >
            @if (salvando()) {
              <mat-spinner diameter="18"></mat-spinner>
            } @else {
              <span>{{ edicao ? 'Salvar alterações' : 'Criar usuário' }}</span>
            }
          </button>
        </div>
      </form>
    </div>
  `,
})
export class UsuarioFormDialogComponent {
  readonly data = inject<UsuarioResponse | null>(MAT_DIALOG_DATA, { optional: true });
  private readonly dialogRef = inject(
    MatDialogRef<UsuarioFormDialogComponent, UsuarioResponse | null>
  );
  private readonly fb = inject(FormBuilder);
  private readonly usuarioService = inject(UsuarioService);

  readonly edicao = Boolean(this.data?.codigo);
  readonly salvando = signal(false);
  readonly ocultarSenha = signal(true);
  readonly erroMensagem = signal<string | null>(null);
  readonly opcoesPermissao = OPCOES_PERMISSAO;

  readonly formulario = this.fb.nonNullable.group({
    nome: [this.data?.nome ?? '', [Validators.required, Validators.maxLength(150)]],
    email: [this.data?.email ?? '', [Validators.required, Validators.email, Validators.maxLength(150)]],
    senha: [
      '',
      this.edicao ? [senhaOpcionalValidator] : [Validators.required, Validators.minLength(6)],
    ],
    permissoes: [this.data?.permissoes ?? ['ROLE_ATENDENTE'], [Validators.required]],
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
    this.salvando.set(true);

    const req$ =
      this.edicao && this.data
        ? this.usuarioService.atualizar(this.data.codigo, {
            nome: raw.nome.trim(),
            email: raw.email.trim(),
            senha: raw.senha ? raw.senha : undefined,
            permissoes: raw.permissoes,
          })
        : this.usuarioService.criar({
            nome: raw.nome.trim(),
            email: raw.email.trim(),
            senha: raw.senha,
            permissoes: raw.permissoes,
          });

    req$.pipe(finalize(() => this.salvando.set(false))).subscribe({
      next: (salvo) => this.dialogRef.close(salvo),
      error: (erro) => {
        const detalhe = extrairErroApi(erro, 'Não foi possível salvar os dados do usuário.');
        this.erroMensagem.set(detalhe.mensagem);
      },
    });
  }
}
