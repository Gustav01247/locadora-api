import { BreakpointObserver } from '@angular/cdk/layout';
import { Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatSidenavModule } from '@angular/material/sidenav';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { filter, map, startWith } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { RoleSistema } from '../../core/models/api.models';

interface ItemMenu {
  rotulo: string;
  icone: string;
  rota: string;
  roles: readonly RoleSistema[];
  apenasCliente?: boolean;
}

const ITENS_MENU: readonly ItemMenu[] = [
  { rotulo: 'Visão geral', icone: 'dashboard', rota: '/dashboard', roles: ['ROLE_ADMIN', 'ROLE_ATENDENTE'] },
  { rotulo: 'Reservas', icone: 'event_note', rota: '/reservas', roles: ['ROLE_ADMIN', 'ROLE_ATENDENTE'] },
  { rotulo: 'Veículos', icone: 'directions_car', rota: '/veiculos', roles: ['ROLE_ADMIN', 'ROLE_ATENDENTE'] },
  { rotulo: 'Categorias', icone: 'category', rota: '/categorias', roles: ['ROLE_ADMIN', 'ROLE_ATENDENTE'] },
  { rotulo: 'Clientes', icone: 'groups', rota: '/clientes', roles: ['ROLE_ADMIN', 'ROLE_ATENDENTE'] },
  { rotulo: 'Usuários e permissões', icone: 'admin_panel_settings', rota: '/usuarios', roles: ['ROLE_ADMIN'] },
  {
    rotulo: 'Veículos disponíveis',
    icone: 'directions_car',
    rota: '/veiculos',
    roles: ['ROLE_CLIENTE'],
    apenasCliente: true,
  },
  {
    rotulo: 'Minhas reservas',
    icone: 'event_note',
    rota: '/reservas',
    roles: ['ROLE_CLIENTE'],
    apenasCliente: true,
  },
];

@Component({
  selector: 'app-shell',
  standalone: true,
  imports: [
    RouterOutlet,
    RouterLink,
    RouterLinkActive,
    MatButtonModule,
    MatIconModule,
    MatSidenavModule,
  ],
  templateUrl: './app-shell.component.html',
  styleUrl: './app-shell.component.scss',
})
export class AppShellComponent {
  readonly authService = inject(AuthService);
  private readonly router = inject(Router);
  private readonly breakpointObserver = inject(BreakpointObserver);

  readonly mobile = toSignal(
    this.breakpointObserver.observe('(max-width: 960px)').pipe(map((r) => r.matches)),
    { initialValue: false }
  );

  readonly drawerAberto = signal(false);

  readonly rotaAtual = toSignal(
    this.router.events.pipe(
      filter((e): e is NavigationEnd => e instanceof NavigationEnd),
      map((e) => e.urlAfterRedirects),
      startWith(this.router.url)
    ),
    { initialValue: this.router.url }
  );

  readonly secaoMenu = computed(() => (this.authService.isOperacional() ? 'ÁREA DE GESTÃO' : 'SUA VIAGEM'));

  readonly itensVisiveis = computed(() => {
    const operacional = this.authService.isOperacional();
    return ITENS_MENU.filter((item) => {
      if (item.apenasCliente && operacional) {
        return false;
      }
      return this.authService.possuiAlgumaRole(item.roles);
    });
  });

  readonly contextoAtual = computed(() => {
    const url = this.rotaAtual();
    if (url.startsWith('/dashboard')) return 'Visão geral';
    if (url.startsWith('/reservas')) return this.authService.isOperacional() ? 'Reservas' : 'Minhas reservas';
    if (url.startsWith('/veiculos')) return this.authService.isOperacional() ? 'Veículos' : 'Veículos disponíveis';
    if (url.startsWith('/categorias')) return 'Categorias';
    if (url.startsWith('/clientes')) return 'Clientes';
    if (url.startsWith('/usuarios')) return 'Usuários e permissões';
    if (url.startsWith('/acesso-negado')) return 'Acesso negado';
    return 'Via Locadora';
  });

  alternarMenuMobile(): void {
    this.drawerAberto.update((v) => !v);
  }

  fecharMenuMobile(): void {
    if (this.mobile()) {
      this.drawerAberto.set(false);
    }
  }

  sair(): void {
    this.authService.logout();
  }
}
