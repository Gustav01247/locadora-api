import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { FavoritoService } from './favorito.service';

describe('FavoritoService', () => {
  let service: FavoritoService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(FavoritoService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('deve carregar códigos favoritos e alternar entre favoritar e desfavoritar', () => {
    service.carregarCodigos().subscribe();
    httpMock.expectOne('/api/favoritos/codigos').flush([4, 8]);

    expect(service.ehFavorito(4)).toBe(true);
    expect(service.ehFavorito(5)).toBe(false);
    expect(service.quantidadeFavoritos()).toBe(2);

    service.alternar(5).subscribe();
    expect(service.ehFavorito(5)).toBe(true);
    const favReq = httpMock.expectOne('/api/favoritos/5');
    expect(favReq.request.method).toBe('POST');
    favReq.flush({ veiculoCodigo: 5, favorito: true });
    expect(service.quantidadeFavoritos()).toBe(3);

    service.alternar(4).subscribe();
    expect(service.ehFavorito(4)).toBe(false);
    const unfavReq = httpMock.expectOne('/api/favoritos/4');
    expect(unfavReq.request.method).toBe('DELETE');
    unfavReq.flush(null);
    expect(service.quantidadeFavoritos()).toBe(2);
  });

  it('deve reverter o estado otimista quando a API retornar erro', () => {
    service.carregarCodigos().subscribe();
    httpMock.expectOne('/api/favoritos/codigos').flush([4]);

    let erroCapturado = false;
    service.alternar(10).subscribe({
      error: () => {
        erroCapturado = true;
      },
    });

    expect(service.ehFavorito(10)).toBe(true);
    httpMock
      .expectOne('/api/favoritos/10')
      .flush({ detail: 'Erro simulado' }, { status: 500, statusText: 'Server Error' });

    expect(erroCapturado).toBe(true);
    expect(service.ehFavorito(10)).toBe(false);
    expect(service.quantidadeFavoritos()).toBe(1);

    service.limpar();
    expect(service.quantidadeFavoritos()).toBe(0);
  });
});
