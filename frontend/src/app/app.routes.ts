import { inject } from '@angular/core';
import { CanActivateFn, Router, Routes } from '@angular/router';
import { authGuard, publicOnlyGuard, roleGuard } from './core/auth/auth.guards';
import { AuthService } from './core/auth/auth.service';

const redirecionarInicioGuard: CanActivateFn = () => {
  const authService = inject(AuthService);
  const router = inject(Router);
  return router.createUrlTree([authService.rotaInicialPorPerfil()]);
};

export const routes: Routes = [
  {
    path: 'login',
    loadComponent: () =>
      import('./features/auth/login-page.component').then((m) => m.LoginPageComponent),
    canActivate: [publicOnlyGuard],
  },
  {
    path: 'cadastro',
    loadComponent: () =>
      import('./features/auth/cadastro-page.component').then((m) => m.CadastroPageComponent),
    canActivate: [publicOnlyGuard],
  },
  {
    path: '',
    loadComponent: () =>
      import('./layout/app-shell/app-shell.component').then((m) => m.AppShellComponent),
    canActivate: [authGuard],
    children: [
      {
        path: '',
        pathMatch: 'full',
        canActivate: [redirecionarInicioGuard],
        loadComponent: () =>
          import('./features/dashboard/dashboard-page.component').then((m) => m.DashboardPageComponent),
      },
      {
        path: 'dashboard',
        loadComponent: () =>
          import('./features/dashboard/dashboard-page.component').then((m) => m.DashboardPageComponent),
        canActivate: [roleGuard(['ROLE_ADMIN', 'ROLE_ATENDENTE'])],
      },
      {
        path: 'categorias',
        loadComponent: () =>
          import('./features/categorias/categorias-page.component').then(
            (m) => m.CategoriasPageComponent
          ),
        canActivate: [roleGuard(['ROLE_ADMIN', 'ROLE_ATENDENTE', 'ROLE_CLIENTE'])],
      },
      {
        path: 'veiculos',
        loadComponent: () =>
          import('./features/veiculos/veiculos-page.component').then(
            (m) => m.VeiculosPageComponent
          ),
        canActivate: [roleGuard(['ROLE_ADMIN', 'ROLE_ATENDENTE', 'ROLE_CLIENTE'])],
      },
      {
        path: 'clientes',
        loadComponent: () =>
          import('./features/clientes/clientes-page.component').then(
            (m) => m.ClientesPageComponent
          ),
        canActivate: [roleGuard(['ROLE_ADMIN', 'ROLE_ATENDENTE'])],
      },
      {
        path: 'reservas',
        loadComponent: () =>
          import('./features/reservas/reservas-page.component').then(
            (m) => m.ReservasPageComponent
          ),
        canActivate: [roleGuard(['ROLE_ADMIN', 'ROLE_ATENDENTE', 'ROLE_CLIENTE'])],
      },
      {
        path: 'reservas/nova',
        loadComponent: () =>
          import('./features/reservas/nova-reserva-page.component').then(
            (m) => m.NovaReservaPageComponent
          ),
        canActivate: [roleGuard(['ROLE_ADMIN', 'ROLE_ATENDENTE', 'ROLE_CLIENTE'])],
      },
      {
        path: 'reservas/:codigo',
        loadComponent: () =>
          import('./features/reservas/reserva-detalhe-page.component').then(
            (m) => m.ReservaDetalhePageComponent
          ),
        canActivate: [roleGuard(['ROLE_ADMIN', 'ROLE_ATENDENTE', 'ROLE_CLIENTE'])],
      },
      {
        path: 'usuarios',
        loadComponent: () =>
          import('./features/usuarios/usuarios-page.component').then(
            (m) => m.UsuariosPageComponent
          ),
        canActivate: [roleGuard(['ROLE_ADMIN'])],
      },
      {
        path: 'acesso-negado',
        loadComponent: () =>
          import('./features/acesso-negado/acesso-negado-page.component').then(
            (m) => m.AcessoNegadoPageComponent
          ),
      },
    ],
  },
  {
    path: '**',
    redirectTo: '',
  },
];
