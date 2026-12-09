import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { AuthService } from './auth.service';

function isRequisicaoApi(url: string): boolean {
  return url.startsWith('/api/') || url === '/api';
}

function isEndpointAutenticacao(url: string): boolean {
  return url.startsWith('/api/auth/');
}

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const authService = inject(AuthService);

  let requisicao = req;

  if (isRequisicaoApi(req.url) && !isEndpointAutenticacao(req.url)) {
    const token = authService.obterToken();
    if (token) {
      requisicao = req.clone({
        setHeaders: {
          Authorization: `Bearer ${token}`,
        },
      });
    }
  }

  return next(requisicao).pipe(
    catchError((erro: unknown) => {
      if (erro instanceof HttpErrorResponse && erro.status === 401 && !isEndpointAutenticacao(req.url)) {
        authService.logout('sessao-expirada');
      }
      return throwError(() => erro);
    })
  );
};
