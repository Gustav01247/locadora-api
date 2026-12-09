import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { PageResponse } from '../models/api.models';
import {
  ClienteAtivoRequest,
  ClienteFiltro,
  ClienteRequest,
  ClienteResponse,
} from '../models/cadastros.models';

@Injectable({
  providedIn: 'root',
})
export class ClienteService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/clientes';

  listar(filtro: ClienteFiltro = {}): Observable<PageResponse<ClienteResponse>> {
    let params = new HttpParams()
      .set('page', filtro.page ?? 0)
      .set('size', filtro.size ?? 10);

    if (filtro.nome && filtro.nome.trim()) {
      params = params.set('nome', filtro.nome.trim());
    }
    if (filtro.cnh && filtro.cnh.trim()) {
      params = params.set('cnh', filtro.cnh.trim());
    }

    return this.http.get<PageResponse<ClienteResponse>>(this.baseUrl, { params });
  }

  buscarPorCodigo(codigo: number): Observable<ClienteResponse> {
    return this.http.get<ClienteResponse>(`${this.baseUrl}/${codigo}`);
  }

  criar(payload: ClienteRequest): Observable<ClienteResponse> {
    return this.http.post<ClienteResponse>(this.baseUrl, payload);
  }

  atualizar(codigo: number, payload: ClienteRequest): Observable<ClienteResponse> {
    return this.http.put<ClienteResponse>(`${this.baseUrl}/${codigo}`, payload);
  }

  alterarStatusAtivo(codigo: number, ativo: boolean): Observable<ClienteResponse> {
    const body: ClienteAtivoRequest = { ativo };
    return this.http.patch<ClienteResponse>(`${this.baseUrl}/${codigo}/ativo`, body);
  }

  excluir(codigo: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${codigo}`);
  }
}
