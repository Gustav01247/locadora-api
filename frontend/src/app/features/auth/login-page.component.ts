import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { finalize } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { extrairErroApi } from '../../core/utils/problem-detail.util';

@Component({
  selector: 'app-login-page',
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
  templateUrl: './login-page.component.html',
  styleUrl: './login-page.component.scss',
})
export class LoginPageComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);

  readonly carregando = signal(false);
  readonly ocultarSenha = signal(true);
  readonly erroMensagem = signal<string | null>(null);
  readonly avisoSessao = signal<string | null>(null);

  readonly formulario = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    senha: ['', [Validators.required]],
  });

  ngOnInit(): void {
    const motivo = this.route.snapshot.queryParamMap.get('motivo');
    if (motivo === 'sessao-expirada') {
      this.avisoSessao.set('Sua sessão expirou ou foi encerrada. Faça login novamente para continuar.');
    }
  }

  alternarVisibilidadeSenha(): void {
    this.ocultarSenha.update((atual) => !atual);
  }

  entrar(): void {
    this.erroMensagem.set(null);
    this.avisoSessao.set(null);

    if (this.formulario.invalid) {
      this.formulario.markAllAsTouched();
      return;
    }

    const { email, senha } = this.formulario.getRawValue();
    this.carregando.set(true);

    this.authService
      .login({ email: email.trim(), senha })
      .pipe(finalize(() => this.carregando.set(false)))
      .subscribe({
        next: () => {
          void this.router.navigateByUrl(this.authService.rotaInicialPorPerfil());
        },
        error: (erro) => {
          const detalhe = extrairErroApi(erro, 'Não foi possível autenticar. Verifique suas credenciais.');
          this.erroMensagem.set(detalhe.mensagem);
        },
      });
  }
}
