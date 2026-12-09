import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatSelectModule } from '@angular/material/select';
import { MatTableModule } from '@angular/material/table';
import { RouterLink } from '@angular/router';
import { finalize } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { ClienteResponse, VeiculoResponse } from '../../core/models/cadastros.models';
import {
  ReservaFiltro,
  ReservaResponse,
  STATUS_RESERVA_OPCOES,
  StatusReserva,
} from '../../core/models/reservas.models';
import { ClienteService } from '../../core/services/cliente.service';
import { ReservaService } from '../../core/services/reserva.service';
import { VeiculoService } from '../../core/services/veiculo.service';
import { formatarDataBR, formatarDataCivil } from '../../core/utils/date.util';
import { extrairErroApi } from '../../core/utils/problem-detail.util';
import { PageHeaderComponent } from '../../shared/components/page-header/page-header.component';
import { StateFeedbackComponent } from '../../shared/components/state-feedback/state-feedback.component';
import { StatusChipComponent } from '../../shared/components/status-chip/status-chip.component';

@Component({
  selector: 'app-reservas-page',
  standalone: true,
  imports: [
    CurrencyPipe,
    ReactiveFormsModule,
    RouterLink,
    MatButtonModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatPaginatorModule,
    MatSelectModule,
    MatTableModule,
    PageHeaderComponent,
    StateFeedbackComponent,
    StatusChipComponent,
  ],
  template: `
    <app-page-header
      [titulo]="ehCliente() ? 'Minhas reservas' : 'Reservas'"
      [subtitulo]="
        ehCliente()
          ? 'Acompanhe suas locações, registre pagamentos ou cancele antes da retirada.'
          : 'Filtre reservas por período de retirada, cliente, veículo e status combinados por AND.'
      "
    >
      <a mat-flat-button routerLink="/reservas/nova" class="via-pill-btn via-btn-primary">
        <mat-icon>add</mat-icon>
        <span>Nova reserva</span>
      </a>
    </app-page-header>

    <section class="via-card via-filter-card">
      <form
        [formGroup]="filtroForm"
        (ngSubmit)="aplicarFiltros()"
        class="reservas-filter-grid"
        [class.reservas-filter-grid--cliente]="ehCliente()"
      >
        <mat-form-field appearance="outline" subscriptSizing="dynamic">
          <mat-label>Retirada inicial</mat-label>
          <input matInput type="date" formControlName="dataInicio" />
        </mat-form-field>

        <mat-form-field appearance="outline" subscriptSizing="dynamic">
          <mat-label>Retirada final</mat-label>
          <input matInput type="date" formControlName="dataFim" />
        </mat-form-field>

        @if (!ehCliente()) {
          <mat-form-field appearance="outline" subscriptSizing="dynamic">
            <mat-label>Cliente</mat-label>
            <mat-select formControlName="clienteCodigo" panelWidth="">
              <mat-option [value]="null">Todos</mat-option>
              @for (cli of clientes(); track cli.codigo) {
                <mat-option [value]="cli.codigo">{{ cli.nome }} ({{ cli.cnh }})</mat-option>
              }
            </mat-select>
          </mat-form-field>
        }

        <mat-form-field appearance="outline" subscriptSizing="dynamic">
          <mat-label>Veículo</mat-label>
          <mat-select formControlName="veiculoCodigo" panelWidth="">
            <mat-option [value]="null">Todos</mat-option>
            @for (vei of veiculos(); track vei.codigo) {
              <mat-option [value]="vei.codigo">{{ vei.modelo }} · {{ vei.placa }}</mat-option>
            }
          </mat-select>
        </mat-form-field>

        <mat-form-field appearance="outline" subscriptSizing="dynamic">
          <mat-label>Status</mat-label>
          <mat-select formControlName="status" panelWidth="">
            <mat-option [value]="null">Todos</mat-option>
            @for (opt of statusOpcoes; track opt.valor) {
              <mat-option [value]="opt.valor">{{ opt.valor }}</mat-option>
            }
          </mat-select>
        </mat-form-field>

        <div class="via-filter-actions">
          <button mat-flat-button type="submit" class="via-pill-btn via-btn-primary">
            <mat-icon>search</mat-icon>
            <span>Filtrar</span>
          </button>
          <button mat-stroked-button type="button" class="via-pill-btn via-btn-secondary" (click)="limparFiltros()">
            Limpar
          </button>
        </div>
      </form>
    </section>

    <section class="via-card via-table-card">
      @if (carregando()) {
        <app-state-feedback estado="carregando" titulo="Carregando reservas..." />
      } @else if (erroCarregamento(); as erro) {
        <app-state-feedback estado="erro" titulo="Falha ao carregar reservas" [mensagem]="erro" (tentarNovamente)="carregar()" />
      } @else if (reservas().length === 0) {
        <app-state-feedback
          estado="vazio"
          iconeVazio="event_note"
          titulo="Nenhuma reserva encontrada"
          mensagem="Nenhuma reserva corresponde aos filtros ou página selecionada."
        />
      } @else {
        <div class="via-table-scroll">
          <table mat-table [dataSource]="reservas()" class="via-table">
            <ng-container matColumnDef="codigo">
              <th mat-header-cell *matHeaderCellDef>Reserva</th>
              <td mat-cell *matCellDef="let item">
                <strong>#{{ item.codigo }}</strong>
                <span class="sub-cell">Criada em {{ formatarBR(item.dataReserva) }}</span>
              </td>
            </ng-container>

            <ng-container matColumnDef="cliente">
              <th mat-header-cell *matHeaderCellDef>Cliente</th>
              <td mat-cell *matCellDef="let item">
                <strong>{{ item.cliente.nome }}</strong>
                <span class="sub-cell">CNH {{ item.cliente.cnh }}</span>
              </td>
            </ng-container>

            <ng-container matColumnDef="veiculo">
              <th mat-header-cell *matHeaderCellDef>Veículo</th>
              <td mat-cell *matCellDef="let item">
                <strong>{{ item.veiculo.marca }} {{ item.veiculo.modelo }}</strong>
                <span class="sub-cell">Placa {{ item.veiculo.placa }}</span>
              </td>
            </ng-container>

            <ng-container matColumnDef="periodo">
              <th mat-header-cell *matHeaderCellDef>Período</th>
              <td mat-cell *matCellDef="let item">
                {{ formatarBR(item.dataRetirada) }} → {{ formatarBR(item.dataDevolucao) }}
              </td>
            </ng-container>

            <ng-container matColumnDef="valorTotal">
              <th mat-header-cell *matHeaderCellDef>Valor total</th>
              <td mat-cell *matCellDef="let item">
                <strong>{{ item.valorTotal | currency:'BRL':'symbol':'1.2-2' }}</strong>
              </td>
            </ng-container>

            <ng-container matColumnDef="status">
              <th mat-header-cell *matHeaderCellDef>Status</th>
              <td mat-cell *matCellDef="let item">
                <app-status-chip [status]="item.status" />
              </td>
            </ng-container>

            <ng-container matColumnDef="acoes">
              <th mat-header-cell *matHeaderCellDef class="col-acoes">Detalhes</th>
              <td mat-cell *matCellDef="let item" class="col-acoes">
                <a
                  mat-stroked-button
                  [routerLink]="['/reservas', item.codigo]"
                  class="via-pill-btn via-btn-secondary detail-btn"
                >
                  <mat-icon>visibility</mat-icon>
                  <span>Abrir</span>
                </a>
              </td>
            </ng-container>

            <tr mat-header-row *matHeaderRowDef="colunas()"></tr>
            <tr mat-row *matRowDef="let row; columns: colunas();"></tr>
          </table>
        </div>

        <mat-paginator
          [length]="totalElementos()"
          [pageIndex]="paginaAtual()"
          [pageSize]="tamanhoPagina()"
          [pageSizeOptions]="[5, 10, 20]"
          (page)="aoPaginar($event)"
        />
      }
    </section>
  `,
  styles: `
    .reservas-filter-grid {
      display: grid;
      grid-template-columns: repeat(5, minmax(140px, 1fr)) auto;
      gap: 12px;
      align-items: center;

      &--cliente {
        grid-template-columns: repeat(4, minmax(150px, 1fr)) auto;
      }

      @media (max-width: 1120px) {
        grid-template-columns: repeat(2, 1fr);
      }

      @media (max-width: 640px) {
        grid-template-columns: 1fr;
      }
    }

    .sub-cell {
      display: block;
      font-size: 12px;
      color: var(--via-text-secondary);
    }

    .col-acoes {
      text-align: right;
      white-space: nowrap;
    }

    .detail-btn {
      height: 36px !important;
      padding: 0 14px !important;
    }
  `,
})
export class ReservasPageComponent implements OnInit {
  private readonly authService = inject(AuthService);
  private readonly reservaService = inject(ReservaService);
  private readonly clienteService = inject(ClienteService);
  private readonly veiculoService = inject(VeiculoService);
  private readonly fb = inject(FormBuilder);

  readonly statusOpcoes = STATUS_RESERVA_OPCOES;
  readonly ehCliente = computed(() => !this.authService.isOperacional());
  readonly colunas = computed(() =>
    this.ehCliente()
      ? ['codigo', 'veiculo', 'periodo', 'valorTotal', 'status', 'acoes']
      : ['codigo', 'cliente', 'veiculo', 'periodo', 'valorTotal', 'status', 'acoes']
  );

  readonly reservas = signal<ReservaResponse[]>([]);
  readonly clientes = signal<ClienteResponse[]>([]);
  readonly veiculos = signal<VeiculoResponse[]>([]);
  readonly carregando = signal(false);
  readonly erroCarregamento = signal<string | null>(null);
  readonly paginaAtual = signal(0);
  readonly tamanhoPagina = signal(10);
  readonly totalElementos = signal(0);

  // Mantém filtros aplicados independentes da digitação até clicar em Filtrar/Limpar,
  // garantindo preservação exata ao trocar de página.
  private filtrosAtivos: ReservaFiltro = {};

  readonly filtroForm = this.fb.group({
    dataInicio: [''],
    dataFim: [''],
    clienteCodigo: [null as number | null],
    veiculoCodigo: [null as number | null],
    status: [null as StatusReserva | null],
  });

  ngOnInit(): void {
    this.carregarOpcoesFiltro();
    this.carregar();
  }

  formatarBR(dataCivil: string): string {
    return formatarDataBR(dataCivil);
  }

  private carregarOpcoesFiltro(): void {
    this.veiculoService.listar({ page: 0, size: 100 }).subscribe({
      next: (res) => this.veiculos.set(res.conteudo),
      error: () => undefined,
    });

    if (!this.ehCliente()) {
      this.clienteService.listar({ page: 0, size: 100 }).subscribe({
        next: (res) => this.clientes.set(res.conteudo),
        error: () => undefined,
      });
    }
  }

  carregar(): void {
    this.carregando.set(true);
    this.erroCarregamento.set(null);

    this.reservaService
      .listar({
        ...this.filtrosAtivos,
        page: this.paginaAtual(),
        size: this.tamanhoPagina(),
      })
      .pipe(finalize(() => this.carregando.set(false)))
      .subscribe({
        next: (res) => {
          this.reservas.set(res.conteudo);
          this.totalElementos.set(res.totalElementos);
        },
        error: (erro) => {
          this.erroCarregamento.set(extrairErroApi(erro).mensagem);
        },
      });
  }

  aplicarFiltros(): void {
    const raw = this.filtroForm.getRawValue();
    this.filtrosAtivos = {
      dataInicio: formatarDataCivil(raw.dataInicio),
      dataFim: formatarDataCivil(raw.dataFim),
      clienteCodigo: this.ehCliente() ? null : raw.clienteCodigo,
      veiculoCodigo: raw.veiculoCodigo,
      status: raw.status,
    };
    this.paginaAtual.set(0);
    this.carregar();
  }

  limparFiltros(): void {
    this.filtroForm.reset({
      dataInicio: '',
      dataFim: '',
      clienteCodigo: null,
      veiculoCodigo: null,
      status: null,
    });
    this.filtrosAtivos = {};
    this.paginaAtual.set(0);
    this.carregar();
  }

  aoPaginar(event: PageEvent): void {
    this.paginaAtual.set(event.pageIndex);
    this.tamanhoPagina.set(event.pageSize);
    this.carregar();
  }
}
