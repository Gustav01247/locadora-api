import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { finalize } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { extrairErroApi } from '../../core/utils/problem-detail.util';

@Component({
  selector: 'app-cadastro-page',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    RouterLink,
    MatButtonModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatProgressSpinnerModule,
  ],
  template: `
    <div class="login-layout">
      <section class="brand-panel" aria-label="Apresentação Via Locadora">
        <div class="brand-header">
          <mat-icon class="brand-icon" aria-hidden="true">directions_car</mat-icon>
          <span class="brand-name">via</span>
        </div>

        <div class="brand-body">
          <h1>Alugue sem complicação.</h1>
          <p class="brand-subtitle">
            Crie sua conta de cliente para consultar veículos disponíveis e gerenciar suas próprias reservas.
          </p>

          <ul class="benefits-list">
            <li>
              <mat-icon aria-hidden="true">directions_car</mat-icon>
              <span>Catálogo atualizado de veículos disponíveis</span>
            </li>
            <li>
              <mat-icon aria-hidden="true">event</mat-icon>
              <span>Reservas rápidas com cálculo transparente</span>
            </li>
            <li>
              <mat-icon aria-hidden="true">verified_user</mat-icon>
              <span>Conta exclusiva de Cliente com seus próprios dados</span>
            </li>
          </ul>
        </div>

        <p class="brand-footer">VIA LOCADORA / AUTO-CADASTRO DE CLIENTE</p>
      </section>

      <section class="auth-panel" aria-label="Criar conta de cliente">
        <div class="auth-container auth-container--wide">
          <p class="auth-eyebrow">NOVO CLIENTE</p>
          <h2>Criar sua conta</h2>
          <p class="auth-subtitle">Preencha seus dados pessoais, CNH e endereço para começar.</p>

          @if (erroMensagem(); as erro) {
            <div class="via-error-banner login-error" role="alert">
              <mat-icon aria-hidden="true">error_outline</mat-icon>
              <span>{{ erro }}</span>
            </div>
          }

          <form [formGroup]="formulario" (ngSubmit)="registrar()" class="login-form" novalidate>
            <p class="section-label">ACESSO E DADOS PESSOAIS</p>

            <mat-form-field appearance="outline" class="full-width">
              <mat-label>Nome completo</mat-label>
              <input matInput formControlName="nome" maxlength="150" placeholder="Seu nome completo" />
              @if (formulario.controls.nome.hasError('required') && formulario.controls.nome.touched) {
                <mat-error>O nome é obrigatório.</mat-error>
              }
            </mat-form-field>

            <div class="via-form-row">
              <mat-form-field appearance="outline">
                <mat-label>E-mail</mat-label>
                <input
                  matInput
                  type="email"
                  formControlName="email"
                  maxlength="150"
                  autocomplete="email"
                  placeholder="voce@email.com"
                />
                @if (formulario.controls.email.hasError('required') && formulario.controls.email.touched) {
                  <mat-error>O e-mail é obrigatório.</mat-error>
                } @else if (formulario.controls.email.hasError('email') && formulario.controls.email.touched) {
                  <mat-error>Informe um e-mail válido.</mat-error>
                }
              </mat-form-field>

              <mat-form-field appearance="outline">
                <mat-label>Senha (mín. 6 caracteres)</mat-label>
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
                  [attr.aria-label]="ocultarSenha() ? 'Mostrar senha' : 'Ocultar senha'"
                >
                  <mat-icon>{{ ocultarSenha() ? 'visibility' : 'visibility_off' }}</mat-icon>
                </button>
                @if (formulario.controls.senha.hasError('required') && formulario.controls.senha.touched) {
                  <mat-error>A senha é obrigatória.</mat-error>
                } @else if (formulario.controls.senha.hasError('minlength') && formulario.controls.senha.touched) {
                  <mat-error>A senha deve ter no mínimo 6 caracteres.</mat-error>
                }
              </mat-form-field>
            </div>

            <div class="via-form-row">
              <mat-form-field appearance="outline">
                <mat-label>CNH</mat-label>
                <input matInput formControlName="cnh" maxlength="20" placeholder="12345678901" />
                @if (formulario.controls.cnh.hasError('required') && formulario.controls.cnh.touched) {
                  <mat-error>A CNH é obrigatória.</mat-error>
                }
              </mat-form-field>

              <mat-form-field appearance="outline">
                <mat-label>Telefone</mat-label>
                <input matInput formControlName="telefone" maxlength="20" placeholder="(92) 99999-0000" />
                @if (formulario.controls.telefone.hasError('required') && formulario.controls.telefone.touched) {
                  <mat-error>O telefone é obrigatório.</mat-error>
                }
              </mat-form-field>
            </div>

            <p class="section-label">ENDEREÇO RESIDENCIAL</p>

            <div formGroupName="endereco" class="login-form">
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
                  <mat-label>UF</mat-label>
                  <input matInput formControlName="estado" maxlength="2" placeholder="AM" />
                  @if (enderecoGroup.controls.estado.hasError('required') && enderecoGroup.controls.estado.touched) {
                    <mat-error>UF obrigatória.</mat-error>
                  }
                </mat-form-field>
              </div>
            </div>

            <button mat-flat-button type="submit" class="submit-btn" [disabled]="carregando()">
              @if (carregando()) {
                <mat-spinner diameter="20" class="btn-spinner"></mat-spinner>
                <span>Criando conta...</span>
              } @else {
                <span>Criar minha conta</span>
              }
            </button>
          </form>

          <div class="switch-auth">
            <span>Já possui cadastro?</span>
            <a routerLink="/login" class="switch-link">Entrar na minha conta</a>
          </div>
        </div>
      </section>
    </div>
  `,
  styleUrl: './login-page.component.scss',
  styles: `
    .auth-container--wide {
      max-width: 580px;
    }

    .section-label {
      margin: 6px 0 2px;
      font-size: 11px;
      font-weight: 700;
      letter-spacing: 0.08em;
      color: var(--via-primary);
    }

    .switch-auth {
      margin-top: 20px;
      display: flex;
      align-items: center;
      justify-content: center;
      gap: 6px;
      font-size: 13px;
      color: var(--via-text-secondary);
    }

    .switch-link {
      color: var(--via-primary);
      font-weight: 600;
      text-decoration: none;

      &:hover {
        text-decoration: underline;
      }
    }
  `,
})
export class CadastroPageComponent {
  private readonly fb = inject(FormBuilder);
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);

  readonly carregando = signal(false);
  readonly ocultarSenha = signal(true);
  readonly erroMensagem = signal<string | null>(null);

  readonly formulario = this.fb.nonNullable.group({
    nome: ['', [Validators.required, Validators.maxLength(150)]],
    email: ['', [Validators.required, Validators.email, Validators.maxLength(150)]],
    senha: ['', [Validators.required, Validators.minLength(6)]],
    cnh: ['', [Validators.required, Validators.maxLength(20)]],
    telefone: ['', [Validators.required, Validators.maxLength(20)]],
    endereco: this.fb.nonNullable.group({
      logradouro: ['', [Validators.required]],
      numero: ['', [Validators.required]],
      complemento: [''],
      bairro: ['', [Validators.required]],
      cep: ['', [Validators.required]],
      cidade: ['', [Validators.required]],
      estado: ['', [Validators.required]],
    }),
  });

  get enderecoGroup() {
    return this.formulario.controls.endereco;
  }

  registrar(): void {
    this.erroMensagem.set(null);
    if (this.formulario.invalid) {
      this.formulario.markAllAsTouched();
      return;
    }

    const raw = this.formulario.getRawValue();
    this.carregando.set(true);

    this.authService
      .registrar({
        nome: raw.nome.trim(),
        email: raw.email.trim(),
        senha: raw.senha,
        cnh: raw.cnh.trim(),
        telefone: raw.telefone.trim(),
        endereco: {
          logradouro: raw.endereco.logradouro.trim(),
          numero: raw.endereco.numero.trim(),
          complemento: raw.endereco.complemento.trim() || null,
          bairro: raw.endereco.bairro.trim(),
          cep: raw.endereco.cep.trim(),
          cidade: raw.endereco.cidade.trim(),
          estado: raw.endereco.estado.trim().toUpperCase(),
        },
      })
      .pipe(finalize(() => this.carregando.set(false)))
      .subscribe({
        next: () => {
          void this.router.navigateByUrl(this.authService.rotaInicialPorPerfil());
        },
        error: (erro) => {
          const detalhe = extrairErroApi(erro, 'Não foi possível concluir o cadastro. Verifique os dados informados.');
          this.erroMensagem.set(detalhe.mensagem);
        },
      });
  }
}
