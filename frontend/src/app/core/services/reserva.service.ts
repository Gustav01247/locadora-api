import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { PageResponse } from '../models/api.models';
import {
  CancelamentoReservaRequest,
  ReservaFiltro,
  ReservaRequest,
  ReservaResponse,
  VistoriaRequest,
} from '../models/reservas.models';

@Injectable({
  providedIn: 'root',
})
export class ReservaService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/reservas';

  listar(filtro: ReservaFiltro = {}): Observable<PageResponse<ReservaResponse>> {
    let params = new HttpParams()
      .set('page', filtro.page ?? 0)
      .set('size', filtro.size ?? 10);

    if (filtro.dataInicio) {
      params = params.set('dataInicio', filtro.dataInicio);
    }
    if (filtro.dataFim) {
      params = params.set('dataFim', filtro.dataFim);
    }
    if (filtro.clienteCodigo != null) {
      params = params.set('clienteCodigo', filtro.clienteCodigo);
    }
    if (filtro.veiculoCodigo != null) {
      params = params.set('veiculoCodigo', filtro.veiculoCodigo);
    }
    if (filtro.status) {
      params = params.set('status', filtro.status);
    }

    return this.http.get<PageResponse<ReservaResponse>>(this.baseUrl, { params });
  }

  buscarPorCodigo(codigo: number): Observable<ReservaResponse> {
    return this.http.get<ReservaResponse>(`${this.baseUrl}/${codigo}`);
  }

  criar(payload: ReservaRequest): Observable<ReservaResponse> {
    return this.http.post<ReservaResponse>(this.baseUrl, payload);
  }

  registrarRetirada(codigo: number, vistoria?: VistoriaRequest): Observable<ReservaResponse> {
    return this.http.post<ReservaResponse>(`${this.baseUrl}/${codigo}/retirada`, vistoria ?? {});
  }

  registrarDevolucao(codigo: number, vistoria?: VistoriaRequest): Observable<ReservaResponse> {
    return this.http.post<ReservaResponse>(`${this.baseUrl}/${codigo}/devolucao`, vistoria ?? {});
  }

  cancelar(codigo: number, motivo: string): Observable<ReservaResponse> {
    const body: CancelamentoReservaRequest = { motivo };
    return this.http.put<ReservaResponse>(`${this.baseUrl}/${codigo}/cancelar`, body);
  }
}
