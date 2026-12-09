import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Observable, catchError, map, tap, throwError } from 'rxjs';
import { FavoritoStatusResponse, VeiculoResponse } from '../models/cadastros.models';

@Injectable({
  providedIn: 'root',
})
export class FavoritoService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/favoritos';

  private readonly codigosState = signal<Set<number>>(new Set());
  readonly codigosFavoritos = this.codigosState.asReadonly();
  readonly quantidadeFavoritos = computed(() => this.codigosState().size);

  carregarCodigos(): Observable<number[]> {
    return this.http.get<number[]>(`${this.baseUrl}/codigos`).pipe(
      tap((codigos) => {
        this.codigosState.set(new Set(codigos));
      })
    );
  }

  listarFavoritos(): Observable<VeiculoResponse[]> {
    return this.http.get<VeiculoResponse[]>(this.baseUrl);
  }

  ehFavorito(veiculoCodigo: number): boolean {
    return this.codigosState().has(veiculoCodigo);
  }

  /**
   * Alterna o estado de favorito de forma otimista com rollback automático em caso de falha na API.
   */
  alternar(veiculoCodigo: number): Observable<boolean> {
    const estavaFavorito = this.ehFavorito(veiculoCodigo);
    const novoEstado = !estavaFavorito;
    this.definirLocal(veiculoCodigo, novoEstado);

    const requisicao$ = novoEstado
      ? this.favoritar(veiculoCodigo).pipe(map(() => true))
      : this.desfavoritar(veiculoCodigo).pipe(map(() => false));

    return requisicao$.pipe(
      catchError((erro) => {
        this.definirLocal(veiculoCodigo, estavaFavorito);
        return throwError(() => erro);
      })
    );
  }

  favoritar(veiculoCodigo: number): Observable<FavoritoStatusResponse> {
    return this.http.post<FavoritoStatusResponse>(`${this.baseUrl}/${veiculoCodigo}`, {}).pipe(
      tap(() => this.definirLocal(veiculoCodigo, true))
    );
  }

  desfavoritar(veiculoCodigo: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${veiculoCodigo}`).pipe(
      tap(() => this.definirLocal(veiculoCodigo, false))
    );
  }

  limpar(): void {
    this.codigosState.set(new Set());
  }

  private definirLocal(veiculoCodigo: number, favorito: boolean): void {
    const next = new Set(this.codigosState());
    if (favorito) {
      next.add(veiculoCodigo);
    } else {
      next.delete(veiculoCodigo);
    }
    this.codigosState.set(next);
  }
}
