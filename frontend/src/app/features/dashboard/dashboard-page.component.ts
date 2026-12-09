import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatTableModule } from '@angular/material/table';
import { finalize, forkJoin } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import {
  DashboardMetricasResponse,
  ReservaResponse,
  StatusReserva,
} from '../../core/models/reservas.models';
import { ClienteService } from '../../core/services/cliente.service';
import { DashboardService } from '../../core/services/dashboard.service';
import { ReservaService } from '../../core/services/reserva.service';
import { VeiculoService } from '../../core/services/veiculo.service';
import { formatarDataBR } from '../../core/utils/date.util';
import { extrairErroApi } from '../../core/utils/problem-detail.util';
import { StateFeedbackComponent } from '../../shared/components/state-feedback/state-feedback.component';
import { HasRoleDirective } from '../../shared/directives/has-role.directive';

@Component({
  selector: 'app-dashboard-page',
  standalone: true,
  imports: [
    CurrencyPipe,
    RouterLink,
    MatButtonModule,
    MatIconModule,
    MatTableModule,
    StateFeedbackComponent,
    HasRoleDirective,
  ],
  template: `
    <p class="via-breadcrumb">GESTÃO / VISÃO GERAL</p>
    <div class="via-page-header">
      <div>
        <h1>Visão geral</h1>
        <p>{{ dataHojeTexto }} · Perfil ativo: <strong>{{ authService.rotuloPerfil() }}</strong></p>
      </div>
      <a mat-flat-button routerLink="/reservas/nova" class="via-pill-btn via-btn-primary">
        <mat-icon>add</mat-icon>
        <span>Nova reserva</span>
      </a>
    </div>

    @if (erroCarregamento(); as erro) {
      <div class="via-mb-20">
        <app-state-feedback
          estado="erro"
          titulo="Não foi possível carregar os indicadores"
          [mensagem]="erro"
          (tentarNovamente)="carregar()"
        />
      </div>
    } @else {
      <section class="kpi-grid" aria-label="Indicadores de operação">
        <a class="via-card kpi-card" routerLink="/veiculos">
          <div class="kpi-top">
            <span class="kpi-value">{{ carregando() ? '—' : veiculosDisponiveis() }}</span>
            <mat-icon aria-hidden="true">directions_car</mat-icon>
          </div>
          <p class="kpi-title">Veículos disponíveis</p>
          <p class="kpi-sub">de {{ carregando() ? '—' : totalVeiculos() }} veículos na frota</p>
        </a>

        <a class="via-card kpi-card" routerLink="/reservas" [queryParams]="{ status: 'PENDENTE' }">
          <div class="kpi-top">
            <span class="kpi-value">{{ carregando() ? '—' : reservasPendentes() }}</span>
            <mat-icon aria-hidden="true">event</mat-icon>
          </div>
          <p class="kpi-title">Reservas pendentes</p>
          <p class="kpi-sub">aguardando pagamento</p>
        </a>

        <a class="via-card kpi-card" routerLink="/reservas" [queryParams]="{ status: 'EM_ANDAMENTO' }">
          <div class="kpi-top">
            <span class="kpi-value">{{ carregando() ? '—' : reservasEmAndamento() }}</span>
            <mat-icon aria-hidden="true">route</mat-icon>
          </div>
          <p class="kpi-title">Em andamento</p>
          <p class="kpi-sub">locações ativas</p>
        </a>

        <a class="via-card kpi-card" routerLink="/clientes">
          <div class="kpi-top">
            <span class="kpi-value">{{ carregando() ? '—' : totalClientes() }}</span>
            <mat-icon aria-hidden="true">groups</mat-icon>
          </div>
          <p class="kpi-title">Clientes cadastrados</p>
          <p class="kpi-sub">base de locatários na API</p>
        </a>
      </section>

      <section class="kpi-grid finance-grid" aria-label="Métricas financeiras e devoluções">
        <div class="via-card kpi-card">
          <div class="kpi-top">
            <span class="kpi-value money-value">
              {{ carregando() ? '—' : (metricas()?.faturamentoConfirmado ?? 0 | currency: 'BRL' : 'symbol' : '1.2-2') }}
            </span>
            <mat-icon aria-hidden="true">payments</mat-icon>
          </div>
          <p class="kpi-title">Faturamento confirmado</p>
          <p class="kpi-sub">{{ metricas()?.pagamentosAprovados ?? 0 }} pagamento(s) aprovado(s)</p>
        </div>

        <div class="via-card kpi-card">
          <div class="kpi-top">
            <span class="kpi-value money-value">
              {{ carregando() ? '—' : (metricas()?.receitaPendente ?? 0 | currency: 'BRL' : 'symbol' : '1.2-2') }}
            </span>
            <mat-icon aria-hidden="true">hourglass_top</mat-icon>
          </div>
          <p class="kpi-title">Receita pendente</p>
          <p class="kpi-sub">reservas aguardando pagamento</p>
        </div>

        <div class="via-card kpi-card">
          <div class="kpi-top">
            <span class="kpi-value money-value">
              {{ carregando() ? '—' : (metricas()?.ticketMedio ?? 0 | currency: 'BRL' : 'symbol' : '1.2-2') }}
            </span>
            <mat-icon aria-hidden="true">analytics</mat-icon>
          </div>
          <p class="kpi-title">Ticket médio</p>
          <p class="kpi-sub">média por locação aprovada</p>
        </div>

        <a class="via-card kpi-card" routerLink="/reservas" [queryParams]="{ status: 'EM_ANDAMENTO' }">
          <div class="kpi-top">
            <span class="kpi-value" [class.alert-value]="(metricas()?.devolucoesAtrasadas ?? 0) > 0">
              {{ carregando() ? '—' : (metricas()?.devolucoesHoje ?? 0) }} / {{ carregando() ? '—' : (metricas()?.devolucoesAtrasadas ?? 0) }}
            </span>
            <mat-icon aria-hidden="true">notification_important</mat-icon>
          </div>
          <p class="kpi-title">Devoluções hoje / atrasadas</p>
          <p class="kpi-sub">locações em andamento no prazo</p>
        </a>
      </section>

      @if ((metricas()?.devolucoesEmAlerta?.length ?? 0) > 0) {
        <section class="via-card alert-returns-card" aria-label="Alertas de devolução">
          <div class="recent-header">
            <h2>Devoluções previstas para hoje ou em atraso</h2>
            <a routerLink="/reservas" [queryParams]="{ status: 'EM_ANDAMENTO' }" class="see-all-link">Gerenciar</a>
          </div>
          <div class="alerts-list">
            @for (alerta of metricas()!.devolucoesEmAlerta; track alerta.codigo) {
              <a class="alert-item" [routerLink]="['/reservas', alerta.codigo]">
                <div>
                  <strong>#{{ alerta.codigo }} · {{ alerta.veiculo.marca }} {{ alerta.veiculo.modelo }} ({{ alerta.veiculo.placa }})</strong>
                  <span>Cliente: {{ alerta.cliente.nome }} · Prevista para {{ formatarData(alerta.dataDevolucao) }}</span>
                </div>
                <mat-icon aria-hidden="true">chevron_right</mat-icon>
              </a>
            }
          </div>
        </section>
      }

      <section class="ops-banner">
        <div class="ops-banner-text">
          <h2>Sua operação, na direção certa.</h2>
          <p>Acompanhe reservas, pagamentos e a disponibilidade da sua frota em um só lugar.</p>
        </div>
        <a mat-flat-button routerLink="/reservas" class="via-pill-btn banner-cta">
          <mat-icon>arrow_forward</mat-icon>
          <span>Ver reservas</span>
        </a>
      </section>

      <section class="via-card via-table-card recent-card">
        <div class="recent-header">
          <h2>Últimas reservas</h2>
          <a routerLink="/reservas" class="see-all-link">Ver todas</a>
        </div>

        @if (carregando()) {
          <app-state-feedback estado="carregando" titulo="Carregando últimas reservas..." />
        } @else if (ultimasReservas().length === 0) {
          <app-state-feedback
            estado="vazio"
            iconeVazio="event_note"
            titulo="Nenhuma reserva registrada"
            mensagem="Crie uma nova reserva para acompanhar pagamentos, retiradas e devoluções aqui."
          />
        } @else {
          <div class="via-table-scroll">
            <table mat-table [dataSource]="ultimasReservas()" class="via-table">
              <ng-container matColumnDef="reservaCliente">
                <th mat-header-cell *matHeaderCellDef>Reserva / Cliente</th>
                <td mat-cell *matCellDef="let item">
                  <strong>#{{ item.codigo }}</strong> · {{ item.cliente.nome }}
                </td>
              </ng-container>

              <ng-container matColumnDef="veiculo">
                <th mat-header-cell *matHeaderCellDef>Veículo</th>
                <td mat-cell *matCellDef="let item">{{ item.veiculo.modelo }} · {{ item.veiculo.placa }}</td>
              </ng-container>

              <ng-container matColumnDef="periodo">
                <th mat-header-cell *matHeaderCellDef>Período</th>
                <td mat-cell *matCellDef="let item">
                  {{ formatarData(item.dataRetirada) }} → {{ formatarData(item.dataDevolucao) }}
                </td>
              </ng-container>

              <ng-container matColumnDef="total">
                <th mat-header-cell *matHeaderCellDef>Total</th>
                <td mat-cell *matCellDef="let item">
                  {{ item.valorTotal | currency: 'BRL' : 'symbol' : '1.2-2' }}
                </td>
              </ng-container>

              <ng-container matColumnDef="status">
                <th mat-header-cell *matHeaderCellDef>Status</th>
                <td mat-cell *matCellDef="let item">
                  <span class="via-status-chip" [class]="classeChipStatus(item.status)">
                    {{ item.status }}
                  </span>
                </td>
              </ng-container>

              <ng-container matColumnDef="acao">
                <th mat-header-cell *matHeaderCellDef class="col-acao"></th>
                <td mat-cell *matCellDef="let item" class="col-acao">
                  <a
                    mat-icon-button
                    [routerLink]="['/reservas', item.codigo]"
                    [attr.aria-label]="'Abrir detalhes da reserva ' + item.codigo"
                    title="Abrir detalhes"
                  >
                    <mat-icon>arrow_forward</mat-icon>
                  </a>
                </td>
              </ng-container>

              <tr mat-header-row *matHeaderRowDef="colunas"></tr>
              <tr mat-row *matRowDef="let row; columns: colunas"></tr>
            </table>
          </div>
        }
      </section>
    }

    <section class="cards-grid" aria-label="Atalhos rápidos">
      <a class="via-card shortcut-card" routerLink="/veiculos">
        <div class="icon-badge"><mat-icon aria-hidden="true">directions_car</mat-icon></div>
        <h3>Veículos</h3>
        <p>Gerenciar frota, disponibilidade e filtros combinados por categoria e status.</p>
      </a>

      <a class="via-card shortcut-card" routerLink="/categorias">
        <div class="icon-badge"><mat-icon aria-hidden="true">category</mat-icon></div>
        <h3>Categorias</h3>
        <p>
          @if (authService.isAdmin()) {
            Manter classes tarifárias e valores de diária da frota.
          } @else {
            Consultar classes tarifárias e diárias vigentes.
          }
        </p>
      </a>

      <a class="via-card shortcut-card" routerLink="/clientes">
        <div class="icon-badge"><mat-icon aria-hidden="true">groups</mat-icon></div>
        <h3>Clientes</h3>
        <p>Buscar por nome ou CNH, cadastrar endereços e controlar status ativo/inativo.</p>
      </a>

      <a class="via-card shortcut-card" routerLink="/usuarios" *appHasRole="'ROLE_ADMIN'">
        <div class="icon-badge"><mat-icon aria-hidden="true">admin_panel_settings</mat-icon></div>
        <h3>Usuários e permissões</h3>
        <p>Administrar operadores, clientes e papéis de acesso da plataforma.</p>
      </a>
    </section>
  `,
  styles: `
    .via-mb-20 {
      margin-bottom: 20px;
    }

    .kpi-grid {
      display: grid;
      grid-template-columns: repeat(4, minmax(0, 1fr));
      gap: 20px;
      margin-bottom: 24px;

      @media (max-width: 1100px) {
        grid-template-columns: repeat(2, minmax(0, 1fr));
      }

      @media (max-width: 600px) {
        grid-template-columns: 1fr;
      }
    }

    .kpi-card {
      text-decoration: none;
      color: inherit;
      padding: 20px;
      display: flex;
      flex-direction: column;
      gap: 6px;
      box-shadow: 0 3px 10px rgba(15, 41, 51, 0.04);
      transition: border-color 0.15s ease, transform 0.15s ease;

      &:hover {
        border-color: var(--via-primary);
        transform: translateY(-1px);
      }
    }

    .kpi-top {
      display: flex;
      align-items: center;
      justify-content: space-between;

      mat-icon {
        color: var(--via-primary);
        font-size: 22px;
        width: 22px;
        height: 22px;
      }
    }

    .kpi-value {
      font-size: 32px;
      font-weight: 700;
      line-height: 1.2;
      color: var(--via-text-primary);
    }

    .money-value {
      font-size: 24px;
    }

    .alert-value {
      color: var(--via-error-text);
    }

    .alert-returns-card {
      margin-bottom: 24px;
      border-color: var(--via-error-border);
    }

    .alerts-list {
      padding: 0 20px 16px;
      display: flex;
      flex-direction: column;
      gap: 8px;
    }

    .alert-item {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 12px;
      padding: 10px 14px;
      border-radius: 8px;
      background: #fff7f7;
      color: inherit;
      text-decoration: none;
      font-size: 13px;

      strong {
        display: block;
        color: var(--via-text-primary);
      }

      span {
        font-size: 12px;
        color: var(--via-text-secondary);
      }
    }

    .kpi-title {
      margin: 2px 0 0;
      font-size: 14px;
      font-weight: 500;
      color: var(--via-text-primary);
    }

    .kpi-sub {
      margin: 0;
      font-size: 11px;
      color: var(--via-text-secondary);
    }

    .ops-banner {
      background: var(--via-petrol-900);
      border-radius: var(--via-radius-md);
      padding: 22px 24px;
      margin-bottom: 24px;
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 16px;
      flex-wrap: wrap;
    }

    .ops-banner-text {
      h2 {
        margin: 0;
        font-size: 19px;
        font-weight: 500;
        color: #ffffff;
      }

      p {
        margin: 4px 0 0;
        font-size: 12px;
        color: #b8d0d9;
      }
    }

    .banner-cta {
      background-color: var(--via-accent) !important;
      color: var(--via-primary) !important;
    }

    .recent-card {
      margin-bottom: 24px;
      box-shadow: 0 3px 10px rgba(15, 41, 51, 0.04);
    }

    .recent-header {
      display: flex;
      align-items: center;
      justify-content: space-between;
      padding: 18px 20px 12px;

      h2 {
        margin: 0;
        font-size: 16px;
        font-weight: 500;
        color: var(--via-text-primary);
      }
    }

    .see-all-link {
      font-size: 13px;
      font-weight: 500;
      color: var(--via-primary);
      text-decoration: none;

      &:hover {
        text-decoration: underline;
      }
    }

    .col-acao {
      width: 56px;
      text-align: right;
    }

    .cards-grid {
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(240px, 1fr));
      gap: 20px;
    }

    .shortcut-card {
      text-decoration: none;
      color: inherit;
      display: flex;
      flex-direction: column;
      gap: 10px;
      transition: border-color 0.15s ease, transform 0.15s ease;

      &:hover {
        border-color: var(--via-primary);
        transform: translateY(-1px);
      }

      h3 {
        margin: 0;
        font-size: 16px;
        font-weight: 700;
        color: var(--via-text-primary);
      }

      p {
        margin: 0;
        font-size: 13px;
        line-height: 1.5;
        color: var(--via-text-secondary);
      }
    }

    .icon-badge {
      width: 40px;
      height: 40px;
      border-radius: 10px;
      background: var(--via-bg-soft);
      color: var(--via-primary);
      display: inline-flex;
      align-items: center;
      justify-content: center;
    }
  `,
})
export class DashboardPageComponent implements OnInit {
  readonly authService = inject(AuthService);
  private readonly veiculoService = inject(VeiculoService);
  private readonly reservaService = inject(ReservaService);
  private readonly clienteService = inject(ClienteService);
  private readonly dashboardService = inject(DashboardService);

  readonly colunas = ['reservaCliente', 'veiculo', 'periodo', 'total', 'status', 'acao'];
  readonly dataHojeTexto = new Intl.DateTimeFormat('pt-BR', {
    weekday: 'long',
    day: '2-digit',
    month: 'long',
    year: 'numeric',
  }).format(new Date());

  readonly carregando = signal(true);
  readonly erroCarregamento = signal<string | null>(null);
  readonly veiculosDisponiveis = signal(0);
  readonly totalVeiculos = signal(0);
  readonly reservasPendentes = signal(0);
  readonly reservasEmAndamento = signal(0);
  readonly totalClientes = signal(0);
  readonly metricas = signal<DashboardMetricasResponse | null>(null);
  readonly ultimasReservas = signal<ReservaResponse[]>([]);

  ngOnInit(): void {
    this.carregar();
  }

  carregar(): void {
    this.carregando.set(true);
    this.erroCarregamento.set(null);

    forkJoin({
      disponiveis: this.veiculoService.listar({ status: 'DISPONIVEL', page: 0, size: 1 }),
      frota: this.veiculoService.listar({ page: 0, size: 1 }),
      pendentes: this.reservaService.listar({ status: 'PENDENTE', page: 0, size: 1 }),
      emAndamento: this.reservaService.listar({ status: 'EM_ANDAMENTO', page: 0, size: 1 }),
      clientes: this.clienteService.listar({ page: 0, size: 1 }),
      metricas: this.dashboardService.obterMetricas(),
      recentes: this.reservaService.listar({ page: 0, size: 5 }),
    })
      .pipe(finalize(() => this.carregando.set(false)))
      .subscribe({
        next: (res) => {
          this.veiculosDisponiveis.set(res.disponiveis.totalElementos);
          this.totalVeiculos.set(res.frota.totalElementos);
          this.reservasPendentes.set(res.pendentes.totalElementos);
          this.reservasEmAndamento.set(res.emAndamento.totalElementos);
          this.totalClientes.set(res.clientes.totalElementos);
          this.metricas.set(res.metricas);
          this.ultimasReservas.set(res.recentes.conteudo);
        },
        error: (erro) => {
          const detalhe = extrairErroApi(erro, 'Falha ao consultar indicadores operacionais.');
          this.erroCarregamento.set(detalhe.mensagem);
        },
      });
  }

  formatarData(data: string): string {
    return formatarDataBR(data);
  }

  classeChipStatus(status: StatusReserva): string {
    switch (status) {
      case 'PENDENTE':
        return 'via-status-chip--pendente';
      case 'RESERVADA':
        return 'via-status-chip--reservada';
      case 'EM_ANDAMENTO':
        return 'via-status-chip--em-andamento';
      case 'CONCLUIDA':
        return 'via-status-chip--concluida';
      case 'CANCELADA':
        return 'via-status-chip--cancelada';
    }
  }
}
