import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { PageResponse } from '../models/api.models';
import { VeiculoFiltro, VeiculoRequest, VeiculoResponse } from '../models/cadastros.models';

@Injectable({
  providedIn: 'root',
})
export class VeiculoService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/veiculos';

  listar(filtro: VeiculoFiltro = {}): Observable<PageResponse<VeiculoResponse>> {
    let params = new HttpParams()
      .set('page', filtro.page ?? 0)
      .set('size', filtro.size ?? 10);

    if (filtro.categoriaCodigo != null) {
      params = params.set('categoriaCodigo', filtro.categoriaCodigo);
    }
    if (filtro.status) {
      params = params.set('status', filtro.status);
    }
    if (filtro.modelo && filtro.modelo.trim()) {
      params = params.set('modelo', filtro.modelo.trim());
    }
    if (filtro.apenasFavoritos) {
      params = params.set('apenasFavoritos', 'true');
    }
    if (filtro.dataRetirada && filtro.dataDevolucao) {
      params = params.set('dataRetirada', filtro.dataRetirada);
      params = params.set('dataDevolucao', filtro.dataDevolucao);
    }

    return this.http.get<PageResponse<VeiculoResponse>>(this.baseUrl, { params });
  }

  buscarPorCodigo(codigo: number): Observable<VeiculoResponse> {
    return this.http.get<VeiculoResponse>(`${this.baseUrl}/${codigo}`);
  }

  criar(payload: VeiculoRequest): Observable<VeiculoResponse> {
    return this.http.post<VeiculoResponse>(this.baseUrl, payload);
  }

  atualizar(codigo: number, payload: VeiculoRequest): Observable<VeiculoResponse> {
    return this.http.put<VeiculoResponse>(`${this.baseUrl}/${codigo}`, payload);
  }

  excluir(codigo: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${codigo}`);
  }
}
