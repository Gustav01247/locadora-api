import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import {
  CadastroClienteRequest,
  LoginRequest,
  RoleSistema,
  SessaoUsuario,
  TokenResponse,
} from '../models/api.models';

import { FavoritoService } from '../services/favorito.service';

const ROLES_CONHECIDAS: readonly RoleSistema[] = ['ROLE_ADMIN', 'ROLE_ATENDENTE', 'ROLE_CLIENTE'];

@Injectable({
  providedIn: 'root',
})
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  private readonly favoritoService = inject(FavoritoService);

  // Token e dados de sessão mantidos EXCLUSIVAMENTE em memória (recarregar exige novo login)
  private readonly sessaoSignal = signal<SessaoUsuario | null>(null);

  readonly sessao = this.sessaoSignal.asReadonly();
  readonly autenticado = computed(() => this.sessaoSignal() !== null);
  readonly email = computed(() => this.sessaoSignal()?.email ?? '');
  readonly roles = computed(() => this.sessaoSignal()?.roles ?? []);

  readonly perfilPrincipal = computed<RoleSistema | null>(() => {
    const rolesUsuario = this.roles();
    if (rolesUsuario.includes('ROLE_ADMIN')) return 'ROLE_ADMIN';
    if (rolesUsuario.includes('ROLE_ATENDENTE')) return 'ROLE_ATENDENTE';
    if (rolesUsuario.includes('ROLE_CLIENTE')) return 'ROLE_CLIENTE';
    return null;
  });

  readonly rotuloPerfil = computed(() => {
    switch (this.perfilPrincipal()) {
      case 'ROLE_ADMIN':
        return 'Admin';
      case 'ROLE_ATENDENTE':
        return 'Atendente';
      case 'ROLE_CLIENTE':
        return 'Cliente';
      default:
        return 'Usuário';
    }
  });

  readonly isAdmin = computed(() => this.possuiRole('ROLE_ADMIN'));
  readonly isAtendente = computed(() => this.possuiRole('ROLE_ATENDENTE'));
  readonly isCliente = computed(() => this.possuiRole('ROLE_CLIENTE'));
  readonly isOperacional = computed(() => this.possuiAlgumaRole(['ROLE_ADMIN', 'ROLE_ATENDENTE']));

  login(credenciais: LoginRequest): Observable<TokenResponse> {
    return this.http.post<TokenResponse>('/api/auth/token', credenciais).pipe(
      tap((resposta) => this.definirSessao(resposta))
    );
  }

  registrar(dados: CadastroClienteRequest): Observable<TokenResponse> {
    return this.http.post<TokenResponse>('/api/auth/registrar', dados).pipe(
      tap((resposta) => this.definirSessao(resposta))
    );
  }

  private definirSessao(resposta: TokenResponse): void {
    const rolesFiltradas = Array.isArray(resposta.roles) ? resposta.roles : [];
    this.sessaoSignal.set({
      tipo: resposta.tipo || 'Bearer',
      accessToken: resposta.accessToken,
      expiresInSeconds: resposta.expiresInSeconds,
      email: resposta.email,
      roles: rolesFiltradas,
      clienteCodigo: resposta.clienteCodigo ?? null,
    });
  }

  obterToken(): string | null {
    return this.sessaoSignal()?.accessToken ?? null;
  }

  possuiRole(role: RoleSistema): boolean {
    return this.roles().includes(role);
  }

  possuiAlgumaRole(rolesPermitidas: readonly RoleSistema[]): boolean {
    const rolesUsuario = this.roles();
    return rolesPermitidas.some((role) => rolesUsuario.includes(role));
  }

  obterRolesExibiveis(): RoleSistema[] {
    const rolesUsuario = this.roles();
    return ROLES_CONHECIDAS.filter((role) => rolesUsuario.includes(role));
  }

  rotaInicialPorPerfil(): string {
    if (this.isOperacional()) {
      return '/dashboard';
    }
    if (this.isCliente()) {
      return '/veiculos';
    }
    return '/login';
  }

  limparSessao(): void {
    this.sessaoSignal.set(null);
    this.favoritoService.limpar();
  }

  logout(motivo?: 'sessao-expirada'): void {
    this.limparSessao();
    const queryParams = motivo ? { motivo } : undefined;
    void this.router.navigate(['/login'], { queryParams });
  }
}
