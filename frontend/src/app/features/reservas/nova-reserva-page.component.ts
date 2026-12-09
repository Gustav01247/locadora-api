import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSelectModule } from '@angular/material/select';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { finalize } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { ClienteResponse, VeiculoResponse } from '../../core/models/cadastros.models';
import { AgenciaResponse } from '../../core/models/reservas.models';
import { AgenciaService } from '../../core/services/agencia.service';
import { ClienteService } from '../../core/services/cliente.service';
import { FavoritoService } from '../../core/services/favorito.service';
import { ReservaService } from '../../core/services/reserva.service';
import { VeiculoService } from '../../core/services/veiculo.service';
import {
  calcularDiasEntreDatasCivis,
  formatarDataBR,
  formatarDataCivil,
  hojeCivil,
} from '../../core/utils/date.util';
import { extrairErroApi } from '../../core/utils/problem-detail.util';
import { PageHeaderComponent } from '../../shared/components/page-header/page-header.component';
import { StateFeedbackComponent } from '../../shared/components/state-feedback/state-feedback.component';

@Component({
  selector: 'app-nova-reserva-page',
  standalone: true,
  imports: [
    CurrencyPipe,
    ReactiveFormsModule,
    RouterLink,
    MatButtonModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatProgressSpinnerModule,
    MatSelectModule,
    MatSnackBarModule,
    PageHeaderComponent,
    StateFeedbackComponent,
  ],
  template: `
    <app-page-header
      titulo="Nova reserva"
      subtitulo="Informe cliente, veículo e período de locação. A reserva inicia com status PENDENTE."
    >
      <a mat-stroked-button routerLink="/reservas" class="via-pill-btn via-btn-secondary">
        <mat-icon>arrow_back</mat-icon>
        <span>Voltar às reservas</span>
      </a>
    </app-page-header>

    @if (carregandoDados()) {
      <div class="via-card"><app-state-feedback estado="carregando" titulo="Carregando veículos e clientes..." /></div>
    } @else {
      <div class="new-reserve-layout">
        <section class="via-card">
          <h2>Dados da reserva</h2>

          @if (erroMensagem(); as erro) {
            <div class="via-error-banner via-mb-16" role="alert">
              <mat-icon aria-hidden="true">error_outline</mat-icon>
              <span>{{ erro }}</span>
            </div>
          }

          <form [formGroup]="formulario" (ngSubmit)="confirmar()" class="via-dialog-form" novalidate>
            @if (ehOperacional()) {
              <mat-form-field appearance="outline" class="full-width">
                <mat-label>Cliente</mat-label>
                <mat-select formControlName="clienteCodigo">
                  @for (cli of clientes(); track cli.codigo) {
                    <mat-option [value]="cli.codigo">
                      #{{ cli.codigo }} · {{ cli.nome }} (CNH {{ cli.cnh }}) — {{ cli.ativo ? 'Ativo' : 'Inativo' }}
                    </mat-option>
                  }
                </mat-select>
                @if (formulario.controls.clienteCodigo.hasError('required') && formulario.controls.clienteCodigo.touched) {
                  <mat-error>Selecione o cliente da reserva.</mat-error>
                }
              </mat-form-field>
            } @else {
              <div class="client-bound-info">
                <mat-icon aria-hidden="true">person</mat-icon>
                <span>Reserva vinculada automaticamente à sua conta (<strong>{{ authService.email() }}</strong>).</span>
              </div>
            }

            <mat-form-field appearance="outline" class="full-width">
              <mat-label>Veículo</mat-label>
              <mat-select formControlName="veiculoCodigo">
                @if (!ehOperacional() && veiculosFavoritos().length > 0) {
                  <mat-optgroup label="Seus carros favoritos">
                    @for (vei of veiculosFavoritos(); track vei.codigo) {
                      <mat-option [value]="vei.codigo">
                        ★ #{{ vei.codigo }} · {{ vei.marca }} {{ vei.modelo }} ({{ vei.placa }}) · {{ vei.categoria.nome }} —
                        {{ vei.categoria.valorDiaria | currency:'BRL':'symbol':'1.2-2' }}/dia
                      </mat-option>
                    }
                  </mat-optgroup>
                  <mat-optgroup label="Demais veículos disponíveis">
                    @for (vei of veiculosDemais(); track vei.codigo) {
                      <mat-option [value]="vei.codigo">
                        #{{ vei.codigo }} · {{ vei.marca }} {{ vei.modelo }} ({{ vei.placa }}) · {{ vei.categoria.nome }} —
                        {{ vei.categoria.valorDiaria | currency:'BRL':'symbol':'1.2-2' }}/dia
                      </mat-option>
                    }
                  </mat-optgroup>
                } @else {
                  @for (vei of veiculos(); track vei.codigo) {
                    <mat-option [value]="vei.codigo">
                      #{{ vei.codigo }} · {{ vei.marca }} {{ vei.modelo }} ({{ vei.placa }}) · {{ vei.categoria.nome }} —
                      {{ vei.categoria.valorDiaria | currency:'BRL':'symbol':'1.2-2' }}/dia [{{ vei.status }}]
                    </mat-option>
                  }
                }
              </mat-select>
              @if (formulario.controls.veiculoCodigo.hasError('required') && formulario.controls.veiculoCodigo.touched) {
                <mat-error>Selecione um veículo.</mat-error>
              }
            </mat-form-field>

            <div class="via-form-row">
              <mat-form-field appearance="outline">
                <mat-label>Agência de retirada</mat-label>
                <mat-select formControlName="agenciaRetiradaCodigo">
                  @for (ag of agencias(); track ag.codigo) {
                    <mat-option [value]="ag.codigo">
                      {{ ag.nome }} ({{ ag.horarioAbertura.slice(0, 5) }}–{{ ag.horarioFechamento.slice(0, 5) }})
                    </mat-option>
                  }
                </mat-select>
              </mat-form-field>

              <mat-form-field appearance="outline">
                <mat-label>Agência de devolução</mat-label>
                <mat-select formControlName="agenciaDevolucaoCodigo">
                  @for (ag of agencias(); track ag.codigo) {
                    <mat-option [value]="ag.codigo">
                      {{ ag.nome }} ({{ ag.horarioAbertura.slice(0, 5) }}–{{ ag.horarioFechamento.slice(0, 5) }})
                    </mat-option>
                  }
                </mat-select>
              </mat-form-field>
            </div>

            <div class="via-form-row">
              <mat-form-field appearance="outline">
                <mat-label>Data de retirada</mat-label>
                <input matInput type="date" formControlName="dataRetirada" />
                @if (formulario.controls.dataRetirada.hasError('required') && formulario.controls.dataRetirada.touched) {
                  <mat-error>Informe a data de retirada.</mat-error>
                }
              </mat-form-field>

              <mat-form-field appearance="outline">
                <mat-label>Horário de retirada</mat-label>
                <input matInput type="time" formControlName="horaRetirada" />
              </mat-form-field>
            </div>

            <div class="via-form-row">
              <mat-form-field appearance="outline">
                <mat-label>Data de devolução</mat-label>
                <input matInput type="date" formControlName="dataDevolucao" />
                @if (formulario.controls.dataDevolucao.hasError('required') && formulario.controls.dataDevolucao.touched) {
                  <mat-error>Informe a data de devolução.</mat-error>
                }
              </mat-form-field>

              <mat-form-field appearance="outline">
                <mat-label>Horário de devolução</mat-label>
                <input matInput type="time" formControlName="horaDevolucao" />
              </mat-form-field>
            </div>

            <p class="validation-hint">
              Regras validadas na API: cliente ativo, horário dentro do expediente da agência, tolerância de 3h na
              devolução (após 3h soma 1 diária) e ausência de sobreposição de datas.
            </p>

            <div class="via-dialog-actions">
              <a mat-stroked-button routerLink="/reservas" class="via-pill-btn via-btn-secondary">Cancelar</a>
              <button mat-flat-button type="submit" class="via-pill-btn via-btn-primary" [disabled]="salvando()">
                @if (salvando()) {
                  <mat-spinner diameter="18"></mat-spinner>
                } @else {
                  <span>Criar reserva</span>
                }
              </button>
            </div>
          </form>
        </section>

        <aside class="via-card summary-card" aria-label="Resumo da locação">
          <h2>Resumo da locação</h2>

          @if (veiculoSelecionado(); as vei) {
            <div class="summary-vehicle">
              <mat-icon aria-hidden="true">directions_car</mat-icon>
              <div class="summary-vehicle-info">
                <strong>{{ vei.marca }} {{ vei.modelo }}</strong>
                <span>Placa {{ vei.placa }} · {{ vei.categoria.nome }}</span>
              </div>
              @if (!ehOperacional()) {
                <button
                  mat-icon-button
                  type="button"
                  class="summary-fav-btn"
                  [class.summary-fav-btn--active]="favoritoService.ehFavorito(vei.codigo)"
                  [attr.aria-label]="favoritoService.ehFavorito(vei.codigo) ? 'Remover dos favoritos' : 'Favoritar este carro'"
                  [title]="favoritoService.ehFavorito(vei.codigo) ? 'Remover dos favoritos' : 'Favoritar este carro'"
                  (click)="alternarFavoritoSelecionado(vei)"
                >
                  <mat-icon>{{ favoritoService.ehFavorito(vei.codigo) ? 'favorite' : 'favorite_border' }}</mat-icon>
                </button>
              }
            </div>

            <dl class="summary-list">
              <div>
                <dt>Diária da categoria</dt>
                <dd>{{ vei.categoria.valorDiaria | currency:'BRL':'symbol':'1.2-2' }}</dd>
              </div>
              <div>
                <dt>Retirada</dt>
                <dd>{{ formatarBR(dataRetiradaValor()) }} às {{ horaRetiradaValor() || '09:00' }}</dd>
              </div>
              <div>
                <dt>Devolução</dt>
                <dd>{{ formatarBR(dataDevolucaoValor()) }} às {{ horaDevolucaoValor() || '09:00' }}</dd>
              </div>
              @if (agenciaRetiradaSelecionada(); as agRet) {
                <div>
                  <dt>Local de retirada</dt>
                  <dd>{{ agRet.nome }}</dd>
                </div>
              }
              @if (agenciaDevolucaoSelecionada(); as agDev) {
                <div>
                  <dt>Local de devolução</dt>
                  <dd>{{ agDev.nome }}</dd>
                </div>
              }
              <div>
                <dt>Diárias estimadas</dt>
                <dd>
                  {{ diasEstimados() > 0 ? diasEstimados() + ' dia(s)' : '—' }}
                  @if (possuiHoraExtra()) {
                    <small class="extra-day-tag">(+1 por hora extra)</small>
                  }
                </dd>
              </div>
            </dl>

            <div class="summary-total">
              <span>Valor estimado (referência)</span>
              <strong>{{ valorEstimado() | currency:'BRL':'symbol':'1.2-2' }}</strong>
              <small>O valor oficial é calculado e confirmado pela API no registro da reserva.</small>
            </div>
          } @else {
            <p class="empty-summary">Selecione um veículo e o período para visualizar o valor estimado da locação.</p>
          }
        </aside>
      </div>
    }
  `,
  styles: `
    .new-reserve-layout {
      display: grid;
      grid-template-columns: 1.5fr 1fr;
      gap: 20px;
      align-items: start;

      @media (max-width: 960px) {
        grid-template-columns: 1fr;
      }

      h2 {
        margin: 0 0 18px;
        font-size: 18px;
        font-weight: 700;
        color: var(--via-text-primary);
      }
    }

    .client-bound-info {
      display: flex;
      align-items: center;
      gap: 10px;
      padding: 12px 14px;
      margin-bottom: 12px;
      border-radius: 10px;
      background: var(--via-bg-soft);
      color: var(--via-text-primary);
      font-size: 13px;

      mat-icon {
        color: var(--via-primary);
      }
    }

    .validation-hint {
      margin: 4px 0 8px;
      font-size: 12px;
      line-height: 1.45;
      color: var(--via-text-secondary);
    }

    .summary-vehicle {
      display: flex;
      align-items: center;
      gap: 12px;
      padding: 14px;
      border-radius: 10px;
      background: var(--via-bg-soft);
      margin-bottom: 18px;

      mat-icon {
        color: var(--via-primary);
        font-size: 28px;
        width: 28px;
        height: 28px;
      }

      strong {
        display: block;
        font-size: 15px;
      }

      span {
        font-size: 12px;
        color: var(--via-text-secondary);
      }
    }

    .summary-vehicle-info {
      flex: 1;
      min-width: 0;
    }

    .summary-fav-btn {
      color: var(--via-text-secondary) !important;

      &--active {
        color: #e11d48 !important;
      }
    }

    .extra-day-tag {
      display: block;
      font-size: 11px;
      color: var(--via-primary);
    }

    .summary-list {
      margin: 0;
      display: flex;
      flex-direction: column;
      gap: 10px;

      div {
        display: flex;
        justify-content: space-between;
        gap: 12px;
        font-size: 13px;
      }

      dt {
        color: var(--via-text-secondary);
      }

      dd {
        margin: 0;
        font-weight: 500;
        color: var(--via-text-primary);
      }
    }

    .summary-total {
      margin-top: 18px;
      padding-top: 16px;
      border-top: 1px solid var(--via-border);
      display: flex;
      flex-direction: column;
      gap: 4px;

      span {
        font-size: 12px;
        color: var(--via-text-secondary);
      }

      strong {
        font-size: 26px;
        color: var(--via-primary);
      }

      small {
        font-size: 11px;
        line-height: 1.4;
        color: var(--via-text-secondary);
      }
    }

    .empty-summary {
      margin: 0;
      font-size: 13px;
      color: var(--via-text-secondary);
      line-height: 1.5;
    }
  `,
})
export class NovaReservaPageComponent implements OnInit {
  readonly authService = inject(AuthService);
  private readonly reservaService = inject(ReservaService);
  private readonly clienteService = inject(ClienteService);
  private readonly veiculoService = inject(VeiculoService);
  private readonly agenciaService = inject(AgenciaService);
  readonly favoritoService = inject(FavoritoService);
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly snackBar = inject(MatSnackBar);

  readonly ehOperacional = computed(() => this.authService.isOperacional());
  readonly carregandoDados = signal(true);
  readonly salvando = signal(false);
  readonly erroMensagem = signal<string | null>(null);
  readonly clientes = signal<ClienteResponse[]>([]);
  readonly veiculos = signal<VeiculoResponse[]>([]);
  readonly agencias = signal<AgenciaResponse[]>([]);
  readonly veiculosFavoritos = computed(() => {
    const codigos = this.favoritoService.codigosFavoritos();
    return this.veiculos().filter((v) => codigos.has(v.codigo));
  });
  readonly veiculosDemais = computed(() => {
    const codigos = this.favoritoService.codigosFavoritos();
    return this.veiculos().filter((v) => !codigos.has(v.codigo));
  });

  readonly formulario = this.fb.group({
    clienteCodigo: [null as number | null],
    veiculoCodigo: [null as number | null, [Validators.required]],
    agenciaRetiradaCodigo: [null as number | null],
    agenciaDevolucaoCodigo: [null as number | null],
    dataRetirada: [hojeCivil(), [Validators.required]],
    horaRetirada: ['09:00', [Validators.required]],
    dataDevolucao: ['', [Validators.required]],
    horaDevolucao: ['09:00', [Validators.required]],
  });

  readonly veiculoCodigoSelecionado = signal<number | null>(null);
  readonly agenciaRetiradaSelecionadaCodigo = signal<number | null>(null);
  readonly agenciaDevolucaoSelecionadaCodigo = signal<number | null>(null);
  readonly dataRetiradaValor = signal<string>(hojeCivil());
  readonly dataDevolucaoValor = signal<string>('');
  readonly horaRetiradaValor = signal<string>('09:00');
  readonly horaDevolucaoValor = signal<string>('09:00');

  readonly veiculoSelecionado = computed(() => {
    const codigo = this.veiculoCodigoSelecionado();
    return this.veiculos().find((v) => v.codigo === codigo) ?? null;
  });

  readonly agenciaRetiradaSelecionada = computed(() => {
    const codigo = this.agenciaRetiradaSelecionadaCodigo();
    return this.agencias().find((a) => a.codigo === codigo) ?? null;
  });

  readonly agenciaDevolucaoSelecionada = computed(() => {
    const codigo = this.agenciaDevolucaoSelecionadaCodigo();
    return this.agencias().find((a) => a.codigo === codigo) ?? null;
  });

  readonly possuiHoraExtra = computed(() => {
    const base = calcularDiasEntreDatasCivis(this.dataRetiradaValor(), this.dataDevolucaoValor());
    if (base <= 0) return false;
    const minRet = this.converterHoraParaMinutos(this.horaRetiradaValor());
    const minDev = this.converterHoraParaMinutos(this.horaDevolucaoValor());
    return minRet != null && minDev != null && minDev > minRet + 180;
  });

  readonly diasEstimados = computed(() => {
    const base = calcularDiasEntreDatasCivis(this.dataRetiradaValor(), this.dataDevolucaoValor());
    if (base <= 0) return 0;
    return this.possuiHoraExtra() ? base + 1 : base;
  });

  readonly valorEstimado = computed(() => {
    const veiculo = this.veiculoSelecionado();
    const dias = this.diasEstimados();
    if (!veiculo || dias <= 0) return 0;
    return dias * veiculo.categoria.valorDiaria;
  });

  ngOnInit(): void {
    if (this.ehOperacional()) {
      this.formulario.controls.clienteCodigo.setValidators([Validators.required]);
      this.formulario.controls.clienteCodigo.updateValueAndValidity();
    }

    const veiculoQuery = Number(this.route.snapshot.queryParamMap.get('veiculoCodigo'));
    if (veiculoQuery) {
      this.formulario.controls.veiculoCodigo.setValue(veiculoQuery);
      this.veiculoCodigoSelecionado.set(veiculoQuery);
    }

    const retiradaQuery = formatarDataCivil(this.route.snapshot.queryParamMap.get('dataRetirada'));
    const devolucaoQuery = formatarDataCivil(this.route.snapshot.queryParamMap.get('dataDevolucao'));
    if (retiradaQuery && devolucaoQuery && calcularDiasEntreDatasCivis(retiradaQuery, devolucaoQuery) > 0) {
      this.formulario.controls.dataRetirada.setValue(retiradaQuery);
      this.dataRetiradaValor.set(retiradaQuery);
      this.formulario.controls.dataDevolucao.setValue(devolucaoQuery);
      this.dataDevolucaoValor.set(devolucaoQuery);
    } else {
      // Define sugestão inicial de devolução para amanhã usando data civil local
      const amanha = new Date();
      amanha.setDate(amanha.getDate() + 1);
      const amanhaCivil = formatarDataCivil(amanha) ?? '';
      this.formulario.controls.dataDevolucao.setValue(amanhaCivil);
      this.dataDevolucaoValor.set(amanhaCivil);
    }

    this.formulario.controls.veiculoCodigo.valueChanges.subscribe((v) => this.veiculoCodigoSelecionado.set(v));
    this.formulario.controls.agenciaRetiradaCodigo.valueChanges.subscribe((v) =>
      this.agenciaRetiradaSelecionadaCodigo.set(v)
    );
    this.formulario.controls.agenciaDevolucaoCodigo.valueChanges.subscribe((v) =>
      this.agenciaDevolucaoSelecionadaCodigo.set(v)
    );
    this.formulario.controls.dataRetirada.valueChanges.subscribe((v) =>
      this.dataRetiradaValor.set(formatarDataCivil(v) ?? '')
    );
    this.formulario.controls.dataDevolucao.valueChanges.subscribe((v) =>
      this.dataDevolucaoValor.set(formatarDataCivil(v) ?? '')
    );
    this.formulario.controls.horaRetirada.valueChanges.subscribe((v) =>
      this.horaRetiradaValor.set(v || '09:00')
    );
    this.formulario.controls.horaDevolucao.valueChanges.subscribe((v) =>
      this.horaDevolucaoValor.set(v || '09:00')
    );

    this.carregarDadosIniciais();
  }

  private converterHoraParaMinutos(hora: string | null | undefined): number | null {
    if (!hora || !/^\d{2}:\d{2}/.test(hora)) return null;
    const [hh, mm] = hora.split(':').map(Number);
    return hh * 60 + mm;
  }

  formatarBR(dataCivil: string): string {
    return formatarDataBR(dataCivil);
  }

  private carregarDadosIniciais(): void {
    this.carregandoDados.set(true);
    const statusFiltro = this.ehOperacional() ? null : 'DISPONIVEL';

    this.veiculoService
      .listar({ status: statusFiltro, page: 0, size: 100 })
      .pipe(finalize(() => this.carregandoDados.set(false)))
      .subscribe({
        next: (res) => this.veiculos.set(res.conteudo),
        error: (erro) => this.erroMensagem.set(extrairErroApi(erro).mensagem),
      });

    this.agenciaService.listar().subscribe({
      next: (lista) => {
        this.agencias.set(lista);
        if (lista.length > 0) {
          const padrao = lista[0].codigo;
          if (!this.formulario.controls.agenciaRetiradaCodigo.value) {
            this.formulario.controls.agenciaRetiradaCodigo.setValue(padrao);
            this.agenciaRetiradaSelecionadaCodigo.set(padrao);
          }
          if (!this.formulario.controls.agenciaDevolucaoCodigo.value) {
            this.formulario.controls.agenciaDevolucaoCodigo.setValue(padrao);
            this.agenciaDevolucaoSelecionadaCodigo.set(padrao);
          }
        }
      },
      error: () => undefined,
    });

    if (this.ehOperacional()) {
      this.clienteService.listar({ page: 0, size: 100 }).subscribe({
        next: (res) => this.clientes.set(res.conteudo),
        error: () => undefined,
      });
    } else {
      this.favoritoService.carregarCodigos().subscribe({
        error: () => undefined,
      });
    }
  }

  alternarFavoritoSelecionado(veiculo: VeiculoResponse): void {
    this.favoritoService.alternar(veiculo.codigo).subscribe({
      next: (novoEstado) => {
        this.snackBar.open(
          novoEstado ? 'Veículo adicionado aos favoritos.' : 'Veículo removido dos favoritos.',
          'Fechar',
          { duration: 3000 }
        );
      },
      error: (erro) => {
        this.snackBar.open(
          extrairErroApi(erro, 'Não foi possível atualizar favoritos.').mensagem,
          'Fechar',
          { duration: 4000 }
        );
      },
    });
  }

  confirmar(): void {
    this.erroMensagem.set(null);
    if (this.formulario.invalid) {
      this.formulario.markAllAsTouched();
      return;
    }

    const raw = this.formulario.getRawValue();
    const dataRetirada = formatarDataCivil(raw.dataRetirada);
    const dataDevolucao = formatarDataCivil(raw.dataDevolucao);

    if (!dataRetirada || !dataDevolucao || raw.veiculoCodigo == null) {
      return;
    }

    const clienteCodigo = this.ehOperacional()
      ? raw.clienteCodigo
      : (this.authService.sessao()?.clienteCodigo ?? null);

    this.salvando.set(true);
    this.reservaService
      .criar({
        clienteCodigo,
        veiculoCodigo: Number(raw.veiculoCodigo),
        dataRetirada,
        dataDevolucao,
        horaRetirada: raw.horaRetirada || '09:00',
        horaDevolucao: raw.horaDevolucao || '09:00',
        agenciaRetiradaCodigo: raw.agenciaRetiradaCodigo ?? null,
        agenciaDevolucaoCodigo: raw.agenciaDevolucaoCodigo ?? null,
      })
      .pipe(finalize(() => this.salvando.set(false)))
      .subscribe({
        next: (reserva) => {
          this.snackBar.open(
            `Reserva #${reserva.codigo} criada (PENDENTE) · Valor oficial: R$ ${reserva.valorTotal.toFixed(2)}`,
            'Fechar',
            { duration: 4500 }
          );
          void this.router.navigate(['/reservas', reserva.codigo]);
        },
        error: (erro) => {
          const detalhe = extrairErroApi(erro, 'Não foi possível criar a reserva.');
          const campos = Object.values(detalhe.errosCampos);
          this.erroMensagem.set(campos.length ? `${detalhe.mensagem} (${campos.join(' · ')})` : detalhe.mensagem);
        },
      });
  }
}
