import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { RoleSistema } from '../models/api.models';
import { AuthService } from './auth.service';

export const authGuard: CanActivateFn = () => {
  const authService = inject(AuthService);
  const router = inject(Router);

  if (authService.autenticado()) {
    return true;
  }

  return router.createUrlTree(['/login']);
};

export const publicOnlyGuard: CanActivateFn = () => {
  const authService = inject(AuthService);
  const router = inject(Router);

  if (!authService.autenticado()) {
    return true;
  }

  return router.createUrlTree([authService.rotaInicialPorPerfil()]);
};

export function roleGuard(rolesPermitidas: readonly RoleSistema[]): CanActivateFn {
  return () => {
    const authService = inject(AuthService);
    const router = inject(Router);

    if (!authService.autenticado()) {
      return router.createUrlTree(['/login']);
    }

    if (authService.possuiAlgumaRole(rolesPermitidas)) {
      return true;
    }

    return router.createUrlTree(['/acesso-negado']);
  };
}
