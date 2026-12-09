import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { PagamentoRequest, PagamentoResponse } from '../models/reservas.models';

@Injectable({
  providedIn: 'root',
})
export class PagamentoService {
  private readonly http = inject(HttpClient);

  registrarPagamentoReserva(reservaCodigo: number, payload: PagamentoRequest): Observable<PagamentoResponse> {
    return this.http.post<PagamentoResponse>(`/api/reservas/${reservaCodigo}/pagamentos`, payload);
  }

  listarPorReserva(reservaCodigo: number): Observable<PagamentoResponse[]> {
    return this.http.get<PagamentoResponse[]>(`/api/pagamentos/reserva/${reservaCodigo}`);
  }
}
