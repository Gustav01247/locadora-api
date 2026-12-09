import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { AgenciaResponse } from '../models/reservas.models';

@Injectable({
  providedIn: 'root',
})
export class AgenciaService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/agencias';

  listar(incluirInativas = false): Observable<AgenciaResponse[]> {
    const params = new HttpParams().set('incluirInativas', String(incluirInativas));
    return this.http.get<AgenciaResponse[]>(this.baseUrl, { params });
  }
}
