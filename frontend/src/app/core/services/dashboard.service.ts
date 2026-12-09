import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { DashboardMetricasResponse } from '../models/reservas.models';

@Injectable({
  providedIn: 'root',
})
export class DashboardService {
  private readonly http = inject(HttpClient);

  obterMetricas(): Observable<DashboardMetricasResponse> {
    return this.http.get<DashboardMetricasResponse>('/api/dashboard/metricas');
  }
}
