import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { authInterceptor } from './auth.interceptor';
import { AuthService } from './auth.service';

describe('AuthService e authInterceptor', () => {
  let authService: AuthService;
  let httpClient: HttpClient;
  let httpMock: HttpTestingController;
  let router: Router;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
      ],
    });

    authService = TestBed.inject(AuthService);
    httpClient = TestBed.inject(HttpClient);
    httpMock = TestBed.inject(HttpTestingController);
    router = TestBed.inject(Router);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('deve autenticar via /api/auth/token, manter token apenas em memória e definir rota por perfil', () => {
    authService.login({ email: 'admin@gmail.com', senha: 'admin123' }).subscribe();

    const req = httpMock.expectOne('/api/auth/token');
    expect(req.request.method).toBe('POST');
    expect(req.request.headers.has('Authorization')).toBe(false);

    req.flush({
      tipo: 'Bearer',
      accessToken: 'jwt-token-memoria',
      expiresInSeconds: 900,
      email: 'admin@gmail.com',
      roles: ['ROLE_ADMIN', 'FACTOR_PASSWORD'],
    });

    expect(authService.autenticado()).toBe(true);
    expect(authService.obterToken()).toBe('jwt-token-memoria');
    expect(authService.isAdmin()).toBe(true);
    expect(authService.rotuloPerfil()).toBe('Admin');
    expect(authService.rotaInicialPorPerfil()).toBe('/dashboard');
    expect(localStorage.length).toBe(0);
    expect(sessionStorage.length).toBe(0);
  });

  it('deve anexar Bearer apenas em chamadas /api e limpar sessão ao receber 401', () => {
    const navigateSpy = vi.spyOn(router, 'navigate').mockResolvedValue(true);

    authService.login({ email: 'cliente@gmail.com', senha: 'cliente123' }).subscribe();
    httpMock.expectOne('/api/auth/token').flush({
      tipo: 'Bearer',
      accessToken: 'token-cliente',
      expiresInSeconds: 900,
      email: 'cliente@gmail.com',
      roles: ['ROLE_CLIENTE'],
    });

    expect(authService.rotaInicialPorPerfil()).toBe('/veiculos');

    httpClient.get('/api/veiculos').subscribe({ error: () => undefined });
    const apiReq = httpMock.expectOne('/api/veiculos');
    expect(apiReq.request.headers.get('Authorization')).toBe('Bearer token-cliente');

    apiReq.flush({ status: 401, detail: 'Token expirado' }, { status: 401, statusText: 'Unauthorized' });

    expect(authService.autenticado()).toBe(false);
    expect(authService.obterToken()).toBeNull();
    expect(navigateSpy).toHaveBeenCalledWith(['/login'], { queryParams: { motivo: 'sessao-expirada' } });
  });

  it('não deve anexar Bearer em URLs externas fora de /api', () => {
    authService.login({ email: 'admin@gmail.com', senha: 'admin123' }).subscribe();
    httpMock.expectOne('/api/auth/token').flush({
      tipo: 'Bearer',
      accessToken: 'token-admin',
      expiresInSeconds: 900,
      email: 'admin@gmail.com',
      roles: ['ROLE_ADMIN'],
    });

    httpClient.get('https://externo.exemplo.com/dados').subscribe();
    const extReq = httpMock.expectOne('https://externo.exemplo.com/dados');
    expect(extReq.request.headers.has('Authorization')).toBe(false);
    extReq.flush({});
  });
});
