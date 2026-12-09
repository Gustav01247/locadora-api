import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { finalize } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import {
  NIVEIS_COMBUSTIVEL_OPCOES,
  NivelCombustivel,
  PagamentoResponse,
  ReservaResponse,
} from '../../core/models/reservas.models';
import { PagamentoService } from '../../core/services/pagamento.service';
import { ReservaService } from '../../core/services/reserva.service';
import { formatarDataBR } from '../../core/utils/date.util';
import { extrairErroApi } from '../../core/utils/problem-detail.util';
import { PageHeaderComponent } from '../../shared/components/page-header/page-header.component';
import { ReservaTimelineComponent } from '../../shared/components/reserva-timeline/reserva-timeline.component';
import { StateFeedbackComponent } from '../../shared/components/state-feedback/state-feedback.component';
import { StatusChipComponent } from '../../shared/components/status-chip/status-chip.component';
import { HasRoleDirective } from '../../shared/directives/has-role.directive';
import { CancelamentoDialogComponent } from './cancelamento-dialog.component';
import { PagamentoDialogComponent } from './pagamento-dialog.component';
import { VistoriaDialogComponent } from './vistoria-dialog.component';

@Component({
  selector: 'app-reserva-detalhe-page',
  standalone: true,
  imports: [
    CurrencyPipe,
    RouterLink,
    MatButtonModule,
    MatIconModule,
    MatSnackBarModule,
    PageHeaderComponent,
    ReservaTimelineComponent,
    StateFeedbackComponent,
    StatusChipComponent,
    HasRoleDirective,
  ],
  template: `
    <app-page-header
      [titulo]="reserva() ? 'Reserva #' + reserva()!.codigo : 'Detalhe da reserva'"
      subtitulo="Acompanhe a evolução de status, pagamentos vinculados e ações disponíveis."
    >
      <a mat-stroked-button routerLink="/reservas" class="via-pill-btn via-btn-secondary">
        <mat-icon>arrow_back</mat-icon>
        <span>Voltar às reservas</span>
      </a>
    </app-page-header>

    @if (carregando()) {
      <div class="via-card"><app-state-feedback estado="carregando" titulo="Carregando detalhes da reserva..." /></div>
    } @else if (erroCarregamento(); as erro) {
      <div class="via-card">
        <app-state-feedback estado="erro" titulo="Não foi possível abrir a reserva" [mensagem]="erro" (tentarNovamente)="carregarTudo()" />
      </div>
    } @else if (reserva(); as res) {
      @if (erroOperacao(); as erroOp) {
        <div class="via-error-banner via-mb-16" role="alert">
          <mat-icon aria-hidden="true">error_outline</mat-icon>
          <span>{{ erroOp }}</span>
        </div>
      }

      <div class="detail-stack">
        <!-- Cabeçalho de situação, valor oficial e ações -->
        <section class="via-card status-summary-card">
          <div class="status-summary-left">
            <div class="status-top">
              <app-status-chip [status]="res.status" />
              <span class="created-date">Solicitada em {{ formatarBR(res.dataReserva) }}</span>
            </div>
            <div class="official-value">
              <span>Valor total oficial</span>
              <strong>{{ res.valorTotal | currency:'BRL':'symbol':'1.2-2' }}</strong>
            </div>
          </div>

          <div class="status-actions">
            @if (res.status === 'PENDENTE') {
              <button mat-flat-button type="button" class="via-pill-btn via-btn-primary" (click)="abrirPagamento(res)">
                <mat-icon>payments</mat-icon>
                <span>Registrar pagamento</span>
              </button>
            }

            @if (res.status === 'RESERVADA') {
              <button
                *appHasRole="['ROLE_ADMIN', 'ROLE_ATENDENTE']"
                mat-flat-button
                type="button"
                class="via-pill-btn via-btn-primary"
                (click)="confirmarRetirada(res)"
              >
                <mat-icon>key</mat-icon>
                <span>Confirmar retirada</span>
              </button>
            }

            @if (res.status === 'EM_ANDAMENTO') {
              <button
                *appHasRole="['ROLE_ADMIN', 'ROLE_ATENDENTE']"
                mat-flat-button
                type="button"
                class="via-pill-btn via-btn-primary"
                (click)="registrarDevolucao(res)"
              >
                <mat-icon>task_alt</mat-icon>
                <span>Registrar devolução</span>
              </button>
            }

            @if (podeCancelar()) {
              <button mat-stroked-button type="button" class="via-pill-btn cancel-outline-btn" (click)="abrirCancelamento(res)">
                <mat-icon>cancel</mat-icon>
                <span>Cancelar reserva</span>
              </button>
            }
          </div>
        </section>

        <!-- Linha do tempo -->
        <section class="via-card">
          <h2 class="card-title">Etapas da reserva</h2>
          <app-reserva-timeline [status]="res.status" [motivoCancelamento]="res.motivoCancelamento" />
        </section>

        <!-- Cliente e Veículo + Período -->
        <div class="info-columns">
          <section class="via-card">
            <h2 class="card-title">Cliente da reserva</h2>
            <dl class="detail-list">
              <div><dt>Nome</dt><dd>{{ res.cliente.nome }}</dd></div>
              <div><dt>CNH</dt><dd>{{ res.cliente.cnh }}</dd></div>
              <div><dt>Código</dt><dd>#{{ res.cliente.codigo }}</dd></div>
            </dl>
          </section>

          <section class="via-card">
            <h2 class="card-title">Veículo e período</h2>
            @if (res.veiculo.imagemUrl) {
              <img
                [src]="res.veiculo.imagemUrl"
                [alt]="res.veiculo.marca + ' ' + res.veiculo.modelo"
                class="detail-car-photo"
              />
            }
            <dl class="detail-list">
              <div><dt>Veículo</dt><dd>{{ res.veiculo.marca }} {{ res.veiculo.modelo }} ({{ res.veiculo.placa }})</dd></div>
              @if (res.veiculo.categoriaNome) {
                <div>
                  <dt>Categoria / diária</dt>
                  <dd>
                    {{ res.veiculo.categoriaNome }}
                    @if (res.veiculo.valorDiaria != null) {
                      · {{ res.veiculo.valorDiaria | currency:'BRL':'symbol':'1.2-2' }}
                    }
                  </dd>
                </div>
              }
              <div>
                <dt>Retirada</dt>
                <dd>
                  {{ formatarBR(res.dataRetirada) }}
                  @if (res.horaRetirada) {
                    às {{ res.horaRetirada.slice(0, 5) }}
                  }
                </dd>
              </div>
              <div>
                <dt>Devolução</dt>
                <dd>
                  {{ formatarBR(res.dataDevolucao) }}
                  @if (res.horaDevolucao) {
                    às {{ res.horaDevolucao.slice(0, 5) }}
                  }
                </dd>
              </div>
              @if (res.agenciaRetirada; as agRet) {
                <div><dt>Agência de retirada</dt><dd>{{ agRet.nome }}</dd></div>
              }
              @if (res.agenciaDevolucao; as agDev) {
                <div><dt>Agência de devolução</dt><dd>{{ agDev.nome }}</dd></div>
              }
            </dl>
          </section>
        </div>

        @if (res.vistoriaRetirada || res.vistoriaDevolucao) {
          <section class="via-card">
            <div class="payments-header">
              <h2 class="card-title">Vistoria de retirada e devolução</h2>
              @if (kmPercorridos() != null) {
                <span class="km-driven-badge">Distância percorrida: {{ kmPercorridos() }} km</span>
              }
            </div>
            <div class="info-columns">
              @if (res.vistoriaRetirada; as vRet) {
                <div class="inspection-box">
                  <h3>Retirada</h3>
                  <dl class="detail-list">
                    <div>
                      <dt>Quilometragem</dt>
                      <dd>{{ vRet.quilometragem != null ? vRet.quilometragem + ' km' : 'Não informada' }}</dd>
                    </div>
                    <div>
                      <dt>Combustível</dt>
                      <dd>{{ rotuloCombustivel(vRet.nivelCombustivel) }}</dd>
                    </div>
                    @if (vRet.observacoes) {
                      <div><dt>Observações</dt><dd>{{ vRet.observacoes }}</dd></div>
                    }
                  </dl>
                </div>
              }
              @if (res.vistoriaDevolucao; as vDev) {
                <div class="inspection-box">
                  <h3>Devolução</h3>
                  <dl class="detail-list">
                    <div>
                      <dt>Quilometragem</dt>
                      <dd>{{ vDev.quilometragem != null ? vDev.quilometragem + ' km' : 'Não informada' }}</dd>
                    </div>
                    <div>
                      <dt>Combustível</dt>
                      <dd>{{ rotuloCombustivel(vDev.nivelCombustivel) }}</dd>
                    </div>
                    @if (vDev.observacoes) {
                      <div><dt>Observações</dt><dd>{{ vDev.observacoes }}</dd></div>
                    }
                  </dl>
                </div>
              }
            </div>
          </section>
        }

        <!-- Pagamentos vinculados -->
        <section class="via-card">
          <div class="payments-header">
            <h2 class="card-title">Pagamentos vinculados</h2>
            @if (res.status === 'PENDENTE') {
              <button mat-stroked-button type="button" class="via-pill-btn via-btn-secondary" (click)="abrirPagamento(res)">
                <mat-icon>add</mat-icon>
                <span>Novo pagamento</span>
              </button>
            }
          </div>

          @if (pagamentos().length === 0) {
            <p class="no-payments">Nenhum pagamento registrado para esta reserva até o momento.</p>
          } @else {
            <div class="payments-list">
              @for (pg of pagamentos(); track pg.codigo) {
                <div class="payment-row">
                  <div>
                    <strong>{{ pg.formaPagamento }} · {{ pg.valor | currency:'BRL':'symbol':'1.2-2' }}</strong>
                    <span class="sub-cell">Transação {{ pg.codigoTransacao }} · Data {{ formatarBR(pg.dataPagamento) }}</span>
                  </div>
                  <app-status-chip [status]="pg.status" />
                </div>
              }
            </div>
          }
        </section>
      </div>
    }
  `,
  styles: `
    .detail-stack {
      display: flex;
      flex-direction: column;
      gap: 20px;
    }

    .status-summary-card {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 20px;
      flex-wrap: wrap;
    }

    .status-summary-left {
      display: flex;
      flex-direction: column;
      gap: 10px;
    }

    .status-top {
      display: flex;
      align-items: center;
      gap: 12px;
      flex-wrap: wrap;
    }

    .created-date {
      font-size: 13px;
      color: var(--via-text-secondary);
    }

    .official-value {
      display: flex;
      align-items: baseline;
      gap: 10px;

      span {
        font-size: 13px;
        color: var(--via-text-secondary);
      }

      strong {
        font-size: 26px;
        color: var(--via-text-primary);
      }
    }

    .status-actions {
      display: flex;
      align-items: center;
      gap: 12px;
      flex-wrap: wrap;
    }

    .cancel-outline-btn {
      border-color: var(--via-error-border) !important;
      color: var(--via-error-text) !important;
    }

    .card-title {
      margin: 0 0 14px;
      font-size: 16px;
      font-weight: 700;
      color: var(--via-text-primary);
    }

    .info-columns {
      display: grid;
      grid-template-columns: repeat(2, 1fr);
      gap: 20px;

      @media (max-width: 820px) {
        grid-template-columns: 1fr;
      }
    }

    .detail-list {
      margin: 0;
      display: flex;
      flex-direction: column;
      gap: 10px;

      div {
        display: flex;
        justify-content: space-between;
        gap: 12px;
        font-size: 14px;
      }

      dt {
        color: var(--via-text-secondary);
      }

      dd {
        margin: 0;
        font-weight: 500;
        color: var(--via-text-primary);
        text-align: right;
      }
    }

    .payments-header {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 12px;
      margin-bottom: 12px;

      .card-title {
        margin: 0;
      }
    }

    .no-payments {
      margin: 0;
      font-size: 13px;
      color: var(--via-text-secondary);
    }

    .payments-list {
      display: flex;
      flex-direction: column;
      gap: 10px;
    }

    .payment-row {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 12px;
      padding: 12px 16px;
      border-radius: 10px;
      border: 1px solid var(--via-border);
      background: #fafbfc;
    }

    .sub-cell {
      display: block;
      font-size: 12px;
      color: var(--via-text-secondary);
      margin-top: 2px;
    }

    .detail-car-photo {
      width: 100%;
      height: 140px;
      object-fit: cover;
      border-radius: 10px;
      background: #f4f6f8;
      margin-bottom: 14px;
      display: block;
    }

    .inspection-box {
      padding: 14px 16px;
      border-radius: 10px;
      border: 1px solid var(--via-border);
      background: #fafbfc;

      h3 {
        margin: 0 0 10px;
        font-size: 14px;
        font-weight: 700;
        color: var(--via-primary);
      }
    }

    .km-driven-badge {
      padding: 4px 12px;
      border-radius: var(--via-radius-pill);
      background: var(--via-bg-soft);
      color: var(--via-primary);
      font-size: 12px;
      font-weight: 600;
    }
  `,
})
export class ReservaDetalhePageComponent implements OnInit {
  readonly authService = inject(AuthService);
  private readonly route = inject(ActivatedRoute);
  private readonly reservaService = inject(ReservaService);
  private readonly pagamentoService = inject(PagamentoService);
  private readonly dialog = inject(MatDialog);
  private readonly snackBar = inject(MatSnackBar);

  private codigoReserva = 0;

  readonly reserva = signal<ReservaResponse | null>(null);
  readonly pagamentos = signal<PagamentoResponse[]>([]);
  readonly carregando = signal(true);
  readonly erroCarregamento = signal<string | null>(null);
  readonly erroOperacao = signal<string | null>(null);

  readonly podeCancelar = computed(() => {
    const st = this.reserva()?.status;
    return st === 'PENDENTE' || st === 'RESERVADA';
  });

  readonly kmPercorridos = computed(() => {
    const ret = this.reserva()?.vistoriaRetirada?.quilometragem;
    const dev = this.reserva()?.vistoriaDevolucao?.quilometragem;
    if (ret == null || dev == null) return null;
    return Math.max(0, dev - ret);
  });

  rotuloCombustivel(nivel: NivelCombustivel | null | undefined): string {
    if (!nivel) return 'Não informado';
    return NIVEIS_COMBUSTIVEL_OPCOES.find((opt) => opt.valor === nivel)?.rotulo ?? nivel;
  }

  ngOnInit(): void {
    this.codigoReserva = Number(this.route.snapshot.paramMap.get('codigo'));
    this.carregarTudo();
  }

  formatarBR(dataCivil: string): string {
    return formatarDataBR(dataCivil);
  }

  carregarTudo(): void {
    this.carregando.set(true);
    this.erroCarregamento.set(null);

    this.reservaService
      .buscarPorCodigo(this.codigoReserva)
      .pipe(finalize(() => this.carregando.set(false)))
      .subscribe({
        next: (res) => {
          this.reserva.set(res);
          this.carregarPagamentos();
        },
        error: (erro) => {
          this.erroCarregamento.set(extrairErroApi(erro).mensagem);
        },
      });
  }

  private carregarPagamentos(): void {
    this.pagamentoService.listarPorReserva(this.codigoReserva).subscribe({
      next: (lista) => this.pagamentos.set(lista),
      error: () => undefined,
    });
  }

  abrirPagamento(res: ReservaResponse): void {
    this.erroOperacao.set(null);
    this.dialog
      .open(PagamentoDialogComponent, { width: '560px', maxWidth: '95vw', data: res })
      .afterClosed()
      .subscribe((pagamento: PagamentoResponse | null | undefined) => {
        if (!pagamento) return;

        // Sempre recarrega da API para refletir a transição real de status (APROVADO -> RESERVADA, RECUSADO -> PENDENTE)
        this.carregarTudo();
        const msg =
          pagamento.status === 'APROVADO'
            ? 'Pagamento APROVADO. Reserva atualizada para RESERVADA.'
            : `Pagamento registrado com status ${pagamento.status}. A reserva permanece PENDENTE.`;
        this.snackBar.open(msg, 'Fechar', { duration: 4000 });
      });
  }

  confirmarRetirada(res: ReservaResponse): void {
    this.erroOperacao.set(null);
    this.dialog
      .open(VistoriaDialogComponent, {
        width: '560px',
        maxWidth: '95vw',
        data: { tipo: 'RETIRADA', reserva: res },
      })
      .afterClosed()
      .subscribe((atualizada: ReservaResponse | null | undefined) => {
        if (!atualizada) return;
        this.reserva.set(atualizada);
        this.snackBar.open('Retirada e vistoria confirmadas (EM_ANDAMENTO).', 'Fechar', { duration: 3500 });
      });
  }

  registrarDevolucao(res: ReservaResponse): void {
    this.erroOperacao.set(null);
    this.dialog
      .open(VistoriaDialogComponent, {
        width: '560px',
        maxWidth: '95vw',
        data: { tipo: 'DEVOLUCAO', reserva: res },
      })
      .afterClosed()
      .subscribe((atualizada: ReservaResponse | null | undefined) => {
        if (!atualizada) return;
        this.reserva.set(atualizada);
        this.snackBar.open('Devolução e vistoria registradas (CONCLUIDA).', 'Fechar', { duration: 3500 });
      });
  }

  abrirCancelamento(res: ReservaResponse): void {
    this.erroOperacao.set(null);
    this.dialog
      .open(CancelamentoDialogComponent, { width: '540px', maxWidth: '95vw', data: res })
      .afterClosed()
      .subscribe((cancelada: ReservaResponse | null | undefined) => {
        if (!cancelada) return;

        this.reserva.set(cancelada);
        this.snackBar.open('Reserva cancelada com sucesso.', 'Fechar', { duration: 3500 });
      });
  }
}
