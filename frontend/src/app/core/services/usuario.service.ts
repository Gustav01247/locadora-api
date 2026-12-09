import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { PageResponse } from '../models/api.models';
import {
  UsuarioAtualizacaoRequest,
  UsuarioCriacaoRequest,
  UsuarioResponse,
} from '../models/usuarios.models';

@Injectable({
  providedIn: 'root',
})
export class UsuarioService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/usuarios';

  listar(page = 0, size = 20): Observable<PageResponse<UsuarioResponse>> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.get<PageResponse<UsuarioResponse>>(this.baseUrl, { params });
  }

  buscarPorCodigo(codigo: number): Observable<UsuarioResponse> {
    return this.http.get<UsuarioResponse>(`${this.baseUrl}/${codigo}`);
  }

  criar(payload: UsuarioCriacaoRequest): Observable<UsuarioResponse> {
    return this.http.post<UsuarioResponse>(this.baseUrl, payload);
  }

  atualizar(codigo: number, payload: UsuarioAtualizacaoRequest): Observable<UsuarioResponse> {
    return this.http.put<UsuarioResponse>(`${this.baseUrl}/${codigo}`, payload);
  }

  excluir(codigo: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${codigo}`);
  }
}
