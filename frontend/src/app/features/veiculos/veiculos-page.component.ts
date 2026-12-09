import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatSelectModule } from '@angular/material/select';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { MatTableModule } from '@angular/material/table';
import { RouterLink } from '@angular/router';
import { finalize } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import {
  CategoriaResponse,
  STATUS_VEICULO_OPCOES,
  StatusVeiculo,
  VeiculoResponse,
} from '../../core/models/cadastros.models';
import { CategoriaService } from '../../core/services/categoria.service';
import { FavoritoService } from '../../core/services/favorito.service';
import { VeiculoService } from '../../core/services/veiculo.service';
import {
  calcularDiasEntreDatasCivis,
  formatarDataBR,
  formatarDataCivil,
  hojeCivil,
} from '../../core/utils/date.util';
import { extrairErroApi } from '../../core/utils/problem-detail.util';
import {
  ConfirmDialogComponent,
  ConfirmDialogData,
} from '../../shared/components/confirm-dialog/confirm-dialog.component';
import { PageHeaderComponent } from '../../shared/components/page-header/page-header.component';
import { StateFeedbackComponent } from '../../shared/components/state-feedback/state-feedback.component';
import { StatusChipComponent } from '../../shared/components/status-chip/status-chip.component';
import {
  VeiculoFormDialogComponent,
  VeiculoFormDialogData,
} from './veiculo-form-dialog.component';

@Component({
  selector: 'app-veiculos-page',
  standalone: true,
  imports: [
    CurrencyPipe,
    ReactiveFormsModule,
    MatButtonModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatPaginatorModule,
    MatSelectModule,
    MatSnackBarModule,
    MatTableModule,
    RouterLink,
    PageHeaderComponent,
    StateFeedbackComponent,
    StatusChipComponent,
  ],
  template: `
    @if (modoCatalogo()) {
      <!-- Modo Catálogo para perfil CLIENTE (Figma 2:1127) -->
      <section class="hero-banner">
        <div>
          <p class="hero-eyebrow">SUA VIAGEM</p>
          <h1>Encontre seu próximo destino</h1>
          <p class="hero-sub">Consulte os veículos disponíveis para locação e compare diárias por categoria.</p>
        </div>
        <mat-icon class="hero-icon" aria-hidden="true">directions_car</mat-icon>
      </section>

      <section class="via-card catalog-filters">
        <form [formGroup]="periodoForm" (ngSubmit)="aplicarPeriodoCatalogo()" class="period-bar" novalidate>
          <mat-form-field appearance="outline" class="period-field">
            <mat-label>Retirada</mat-label>
            <input matInput type="date" [min]="hoje" formControlName="dataRetirada" />
          </mat-form-field>

          <mat-form-field appearance="outline" class="period-field">
            <mat-label>Devolução</mat-label>
            <input
              matInput
              type="date"
              [min]="periodoForm.controls.dataRetirada.value || hoje"
              formControlName="dataDevolucao"
            />
          </mat-form-field>

          <div class="period-actions">
            <button mat-flat-button type="submit" class="via-pill-btn via-btn-primary period-btn">
              <mat-icon>event_available</mat-icon>
              <span>Ver disponíveis</span>
            </button>
            @if (periodoAtivo() || periodoForm.controls.dataRetirada.value || periodoForm.controls.dataDevolucao.value) {
              <button
                mat-stroked-button
                type="button"
                class="via-pill-btn via-btn-secondary period-btn"
                (click)="limparPeriodoCatalogo()"
              >
                <mat-icon>close</mat-icon>
                <span>Limpar datas</span>
              </button>
            }
          </div>
        </form>

        @if (erroPeriodo(); as erroP) {
          <p class="period-error" role="alert">{{ erroP }}</p>
        } @else if (periodoAtivo(); as periodo) {
          <p class="period-summary">
            <mat-icon aria-hidden="true">check_circle</mat-icon>
            <span>
              Mostrando apenas veículos livres de <strong>{{ formatarDataBR(periodo.dataRetirada) }}</strong> a
              <strong>{{ formatarDataBR(periodo.dataDevolucao) }}</strong>
              ({{ periodo.dias }} {{ periodo.dias === 1 ? 'diária' : 'diárias' }}).
            </span>
          </p>
        }

        <div class="category-pills" role="group" aria-label="Filtrar catálogo">
          <button
            type="button"
            class="pill-filter"
            [class.pill-filter--active]="filtroForm.controls.categoriaCodigo.value === null && !apenasFavoritos()"
            (click)="limparFiltrosCatalogo()"
          >
            Todos os veículos
          </button>
          <button
            type="button"
            class="pill-filter pill-filter--favorite"
            [class.pill-filter--favorite-active]="apenasFavoritos()"
            [attr.aria-pressed]="apenasFavoritos()"
            (click)="alternarFiltroFavoritos()"
          >
            <mat-icon aria-hidden="true">{{ apenasFavoritos() ? 'favorite' : 'favorite_border' }}</mat-icon>
            <span>Meus favoritos ({{ favoritoService.quantidadeFavoritos() }})</span>
          </button>
          @for (cat of categorias(); track cat.codigo) {
            <button
              type="button"
              class="pill-filter"
              [class.pill-filter--active]="filtroForm.controls.categoriaCodigo.value === cat.codigo"
              (click)="selecionarCategoriaCatalogo(cat.codigo)"
            >
              {{ cat.nome }}
            </button>
          }
        </div>
      </section>

      @if (carregando()) {
        <div class="via-card"><app-state-feedback estado="carregando" titulo="Buscando veículos disponíveis..." /></div>
      } @else if (erroCarregamento(); as erro) {
        <div class="via-card">
          <app-state-feedback estado="erro" titulo="Erro ao carregar catálogo" [mensagem]="erro" (tentarNovamente)="carregar()" />
        </div>
      } @else if (veiculos().length === 0) {
        <div class="via-card">
          <app-state-feedback
            estado="vazio"
            [iconeVazio]="apenasFavoritos() ? 'favorite_border' : 'directions_car'"
            [titulo]="apenasFavoritos() ? 'Nenhum veículo favorito encontrado' : 'Nenhum veículo disponível encontrado'"
            [mensagem]="apenasFavoritos() ? 'Toque no coração em qualquer carro do catálogo para salvá-lo aqui e reservar mais rápido.' : 'Tente selecionar outra categoria ou volte em breve.'"
          />
        </div>
      } @else {
        <div class="catalog-grid">
          @for (veiculo of veiculos(); track veiculo.codigo) {
            <article class="via-card offer-card" [class.offer-card--favorited]="ehFavorito(veiculo.codigo)">
              <div class="offer-visual">
                <img
                  [src]="imagemVeiculo(veiculo)"
                  [alt]="veiculo.marca + ' ' + veiculo.modelo"
                  class="offer-photo"
                  loading="lazy"
                />
                <button
                  mat-icon-button
                  type="button"
                  class="favorite-btn"
                  [class.favorite-btn--active]="ehFavorito(veiculo.codigo)"
                  [disabled]="favoritandoCodigo() === veiculo.codigo"
                  [attr.aria-label]="ehFavorito(veiculo.codigo) ? 'Remover ' + veiculo.marca + ' ' + veiculo.modelo + ' dos favoritos' : 'Favoritar ' + veiculo.marca + ' ' + veiculo.modelo"
                  [attr.aria-pressed]="ehFavorito(veiculo.codigo)"
                  [title]="ehFavorito(veiculo.codigo) ? 'Remover dos favoritos' : 'Favoritar este carro'"
                  (click)="alternarFavorito(veiculo)"
                >
                  <mat-icon>{{ ehFavorito(veiculo.codigo) ? 'favorite' : 'favorite_border' }}</mat-icon>
                </button>
              </div>
              <div class="offer-meta">
                <span class="offer-category">{{ veiculo.categoria.nome }}</span>
                <app-status-chip [status]="veiculo.status" />
              </div>
              <h3>{{ veiculo.marca }} {{ veiculo.modelo }}</h3>
              <p class="offer-details">Ano {{ veiculo.ano }} · {{ veiculo.combustivel || 'Flex' }}</p>
              <ul class="specs-strip" aria-label="Ficha técnica do veículo">
                <li title="Câmbio">
                  <mat-icon aria-hidden="true">settings</mat-icon>
                  <span>{{ veiculo.cambio === 'MANUAL' ? 'Manual' : 'Automático' }}</span>
                </li>
                <li title="Lugares">
                  <mat-icon aria-hidden="true">person</mat-icon>
                  <span>{{ veiculo.lugares ?? 5 }} lugares</span>
                </li>
                <li title="Portas">
                  <mat-icon aria-hidden="true">sensor_door</mat-icon>
                  <span>{{ veiculo.portas ?? 4 }} portas</span>
                </li>
                <li title="Capacidade de malas">
                  <mat-icon aria-hidden="true">luggage</mat-icon>
                  <span>{{ veiculo.capacidadeMalas ?? 2 }} malas</span>
                </li>
                @if (veiculo.arCondicionado !== false) {
                  <li title="Ar-condicionado">
                    <mat-icon aria-hidden="true">ac_unit</mat-icon>
                    <span>Ar-cond.</span>
                  </li>
                }
              </ul>
              <div class="offer-price">
                <div class="offer-price-values">
                  <div>
                    <strong>{{ veiculo.categoria.valorDiaria | currency:'BRL':'symbol':'1.2-2' }}</strong>
                    <span>/ diária</span>
                  </div>
                  @if (periodoAtivo(); as periodo) {
                    <span class="offer-total-preview">
                      Total ({{ periodo.dias }} {{ periodo.dias === 1 ? 'diária' : 'diárias' }}):
                      <strong>{{ veiculo.categoria.valorDiaria * periodo.dias | currency:'BRL':'symbol':'1.2-2' }}</strong>
                    </span>
                  }
                </div>
                <a
                  mat-flat-button
                  [routerLink]="['/reservas/nova']"
                  [queryParams]="queryParamsReserva(veiculo.codigo)"
                  class="via-pill-btn via-btn-primary reserve-btn"
                >
                  Reservar
                </a>
              </div>
            </article>
          }
        </div>

        <div class="via-card paginator-card">
          <mat-paginator
            [length]="totalElementos()"
            [pageIndex]="paginaAtual()"
            [pageSize]="tamanhoPagina()"
            [pageSizeOptions]="[6, 12, 20]"
            (page)="aoPaginar($event)"
          />
        </div>
      }
    } @else {
      <!-- Modo Gestão para ADMIN e ATENDENTE (Figma 2:146, 2:203, 2:317) -->
      <app-page-header
        titulo="Veículos"
        subtitulo="Gerencie a frota com filtros combinados por categoria, status e modelo."
      >
        <button
          mat-flat-button
          type="button"
          class="via-pill-btn via-btn-primary"
          (click)="abrirFormulario()"
        >
          <mat-icon>add</mat-icon>
          <span>Novo veículo</span>
        </button>
      </app-page-header>

      @if (erroOperacao(); as erroOp) {
        <div class="via-error-banner via-mb-16" role="alert">
          <mat-icon aria-hidden="true">error_outline</mat-icon>
          <span>{{ erroOp }}</span>
        </div>
      }

      <section class="via-card via-filter-card">
        <form [formGroup]="filtroForm" (ngSubmit)="aplicarFiltros()" class="via-filter-grid">
          <mat-form-field appearance="outline" subscriptSizing="dynamic">
            <mat-label>Categoria</mat-label>
            <mat-select formControlName="categoriaCodigo">
              <mat-option [value]="null">Todas</mat-option>
              @for (cat of categorias(); track cat.codigo) {
                <mat-option [value]="cat.codigo">{{ cat.nome }}</mat-option>
              }
            </mat-select>
          </mat-form-field>

          <mat-form-field appearance="outline" subscriptSizing="dynamic">
            <mat-label>Status</mat-label>
            <mat-select formControlName="status">
              <mat-option [value]="null">Todos</mat-option>
              @for (opt of statusOpcoes; track opt.valor) {
                <mat-option [value]="opt.valor">{{ opt.valor }}</mat-option>
              }
            </mat-select>
          </mat-form-field>

          <mat-form-field appearance="outline" subscriptSizing="dynamic">
            <mat-label>Modelo</mat-label>
            <input matInput formControlName="modelo" placeholder="Ex.: Onix, Corolla" />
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
          <app-state-feedback estado="carregando" titulo="Carregando veículos..." />
        } @else if (erroCarregamento(); as erro) {
          <app-state-feedback estado="erro" titulo="Falha ao carregar veículos" [mensagem]="erro" (tentarNovamente)="carregar()" />
        } @else if (veiculos().length === 0) {
          <app-state-feedback
            estado="vazio"
            iconeVazio="directions_car"
            titulo="Nenhum veículo encontrado"
            mensagem="Nenhum veículo corresponde aos filtros aplicados."
          />
        } @else {
          <div class="via-table-scroll">
            <table mat-table [dataSource]="veiculos()" class="via-table">
              <ng-container matColumnDef="veiculo">
                <th mat-header-cell *matHeaderCellDef>Veículo</th>
                <td mat-cell *matCellDef="let item">
                  <strong>{{ item.marca }} {{ item.modelo }}</strong>
                  <span class="sub-cell">Ano {{ item.ano }}</span>
                </td>
              </ng-container>

              <ng-container matColumnDef="placa">
                <th mat-header-cell *matHeaderCellDef>Placa</th>
                <td mat-cell *matCellDef="let item"><code class="placa-code">{{ item.placa }}</code></td>
              </ng-container>

              <ng-container matColumnDef="categoria">
                <th mat-header-cell *matHeaderCellDef>Categoria</th>
                <td mat-cell *matCellDef="let item">
                  {{ item.categoria.nome }}
                  <span class="sub-cell">{{ item.categoria.valorDiaria | currency:'BRL':'symbol':'1.2-2' }}/dia</span>
                </td>
              </ng-container>

              <ng-container matColumnDef="status">
                <th mat-header-cell *matHeaderCellDef>Status</th>
                <td mat-cell *matCellDef="let item">
                  <app-status-chip [status]="item.status" />
                </td>
              </ng-container>

              <ng-container matColumnDef="acoes">
                <th mat-header-cell *matHeaderCellDef class="col-acoes">Ações</th>
                <td mat-cell *matCellDef="let item" class="col-acoes">
                  <button
                    mat-icon-button
                    type="button"
                    (click)="abrirFormulario(item)"
                    aria-label="Editar veículo"
                    title="Editar veículo"
                  >
                    <mat-icon>edit</mat-icon>
                  </button>
                  <button
                    mat-icon-button
                    type="button"
                    class="btn-delete"
                    (click)="confirmarExclusao(item)"
                    aria-label="Excluir veículo"
                    title="Excluir veículo"
                  >
                    <mat-icon>delete</mat-icon>
                  </button>
                </td>
              </ng-container>

              <tr mat-header-row *matHeaderRowDef="colunas"></tr>
              <tr mat-row *matRowDef="let row; columns: colunas;"></tr>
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
    }
  `,
  styles: `
    .hero-banner {
      background: var(--via-petrol-900);
      color: #ffffff;
      border-radius: var(--via-radius-lg);
      padding: 28px;
      margin-bottom: 20px;
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 16px;
      overflow: hidden;

      > div {
        min-width: 0;
        flex: 1;
      }

      h1 {
        margin: 4px 0 6px;
        font-size: 28px;
        font-weight: 700;
      }

      @media (max-width: 600px) {
        padding: 20px;

        h1 {
          font-size: 22px;
        }
      }
    }

    .hero-eyebrow {
      margin: 0;
      font-size: 11px;
      font-weight: 700;
      letter-spacing: 0.08em;
      color: var(--via-accent);
    }

    .hero-sub {
      margin: 0;
      font-size: 14px;
      color: var(--via-text-on-dark-muted);
    }

    .hero-icon {
      flex-shrink: 0;
      font-size: 52px;
      width: 52px;
      height: 52px;
      color: var(--via-accent);

      @media (max-width: 600px) {
        font-size: 36px;
        width: 36px;
        height: 36px;
      }
    }

    .catalog-filters {
      margin-bottom: 20px;
      padding: 16px 20px;
      display: flex;
      flex-direction: column;
      gap: 14px;
    }

    .period-bar {
      display: flex;
      align-items: flex-start;
      flex-wrap: wrap;
      gap: 12px;
    }

    .period-field {
      flex: 1 1 170px;
      max-width: 210px;
    }

    .period-actions {
      display: flex;
      align-items: center;
      gap: 8px;
      padding-top: 6px;
      flex-wrap: wrap;
    }

    .period-btn {
      height: 44px !important;
    }

    .period-error {
      margin: -4px 0 0;
      font-size: 13px;
      color: var(--via-error-text);
      font-weight: 500;
    }

    .period-summary {
      margin: -4px 0 0;
      display: flex;
      align-items: center;
      gap: 6px;
      font-size: 13px;
      color: var(--via-primary);

      mat-icon {
        font-size: 18px;
        width: 18px;
        height: 18px;
      }
    }

    .offer-price-values {
      display: flex;
      flex-direction: column;
      gap: 2px;
    }

    .offer-total-preview {
      font-size: 12px;
      color: var(--via-primary);

      strong {
        font-size: 13px !important;
        color: var(--via-primary) !important;
      }
    }

    .category-pills {
      display: flex;
      gap: 10px;
      flex-wrap: wrap;
    }

    .pill-filter {
      height: 40px;
      padding: 0 18px;
      border-radius: var(--via-radius-pill);
      border: 1px solid var(--via-border-strong);
      background: #ffffff;
      color: var(--via-primary);
      font-size: 13px;
      font-weight: 500;
      cursor: pointer;
      display: inline-flex;
      align-items: center;
      gap: 6px;

      mat-icon {
        font-size: 17px;
        width: 17px;
        height: 17px;
      }

      &--active {
        background: var(--via-primary);
        border-color: var(--via-primary);
        color: #ffffff;
      }

      &--favorite {
        color: #b4233b;
        border-color: rgba(180, 35, 59, 0.35);
      }

      &--favorite-active {
        background: #b4233b;
        border-color: #b4233b;
        color: #ffffff;
      }
    }

    .catalog-grid {
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(290px, 1fr));
      gap: 20px;
      margin-bottom: 20px;
    }

    .offer-card {
      display: flex;
      flex-direction: column;
      gap: 12px;
      transition: border-color 0.2s ease, box-shadow 0.2s ease;

      h3 {
        margin: 0;
        font-size: 18px;
        font-weight: 700;
      }

      &--favorited {
        border-color: rgba(180, 35, 59, 0.35);
      }
    }

    .offer-visual {
      position: relative;
      height: 156px;
      border-radius: 10px;
      background: #f4f6f8;
      overflow: hidden;
      display: flex;
      align-items: center;
      justify-content: center;
    }

    .offer-photo {
      width: 100%;
      height: 100%;
      object-fit: cover;
      display: block;
    }

    .specs-strip {
      list-style: none;
      margin: 0;
      padding: 0;
      display: flex;
      flex-wrap: wrap;
      gap: 6px;

      li {
        display: inline-flex;
        align-items: center;
        gap: 4px;
        padding: 4px 9px;
        border-radius: var(--via-radius-pill);
        background: var(--via-bg-soft);
        color: var(--via-text-primary);
        font-size: 11px;
        font-weight: 500;

        mat-icon {
          font-size: 14px;
          width: 14px;
          height: 14px;
          color: var(--via-primary);
        }
      }
    }

    .favorite-btn {
      position: absolute;
      top: 8px;
      right: 8px;
      background: rgba(255, 255, 255, 0.92) !important;
      color: var(--via-text-secondary) !important;
      box-shadow: 0 1px 4px rgba(15, 23, 42, 0.08);
      transition: transform 0.15s ease, color 0.15s ease;

      &:hover {
        transform: scale(1.06);
        color: #b4233b !important;
      }

      &--active {
        color: #e11d48 !important;
      }
    }

    .offer-meta {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 8px;
    }

    .offer-category {
      font-size: 12px;
      font-weight: 700;
      color: var(--via-primary);
    }

    .offer-details {
      margin: 0;
      font-size: 13px;
      color: var(--via-text-secondary);
    }

    .offer-price {
      margin-top: auto;
      padding-top: 8px;
      border-top: 1px solid var(--via-border);
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 8px;

      strong {
        font-size: 20px;
        color: var(--via-text-primary);
      }

      span {
        font-size: 12px;
        color: var(--via-text-secondary);
      }
    }

    .reserve-btn {
      height: 38px !important;
      padding: 0 16px !important;
    }

    .paginator-card {
      padding: 6px 16px;
    }

    .sub-cell {
      display: block;
      font-size: 12px;
      color: var(--via-text-secondary);
    }

    .placa-code {
      background: var(--via-bg-page);
      padding: 3px 8px;
      border-radius: 6px;
      font-weight: 500;
      font-size: 12px;
    }

    .col-acoes {
      text-align: right;
      white-space: nowrap;
    }

    .btn-delete {
      color: var(--via-error-text);
    }
  `,
})
export class VeiculosPageComponent implements OnInit {
  private readonly authService = inject(AuthService);
  private readonly veiculoService = inject(VeiculoService);
  private readonly categoriaService = inject(CategoriaService);
  readonly favoritoService = inject(FavoritoService);
  private readonly fb = inject(FormBuilder);
  private readonly dialog = inject(MatDialog);
  private readonly snackBar = inject(MatSnackBar);

  readonly statusOpcoes = STATUS_VEICULO_OPCOES;
  readonly colunas = ['veiculo', 'placa', 'categoria', 'status', 'acoes'];
  readonly hoje = hojeCivil();

  readonly modoCatalogo = computed(() => !this.authService.isOperacional());
  readonly categorias = signal<CategoriaResponse[]>([]);
  readonly veiculos = signal<VeiculoResponse[]>([]);
  readonly carregando = signal(false);
  readonly erroCarregamento = signal<string | null>(null);
  readonly erroOperacao = signal<string | null>(null);
  readonly apenasFavoritos = signal(false);
  readonly favoritandoCodigo = signal<number | null>(null);
  readonly periodoAtivo = signal<{ dataRetirada: string; dataDevolucao: string; dias: number } | null>(null);
  readonly erroPeriodo = signal<string | null>(null);
  readonly paginaAtual = signal(0);
  readonly tamanhoPagina = signal(10);
  readonly totalElementos = signal(0);

  readonly filtroForm = this.fb.group({
    categoriaCodigo: [null as number | null],
    status: [null as StatusVeiculo | null],
    modelo: [''],
  });

  readonly periodoForm = this.fb.group({
    dataRetirada: [''],
    dataDevolucao: [''],
  });

  ngOnInit(): void {
    if (this.modoCatalogo()) {
      this.tamanhoPagina.set(6);
      this.carregarCodigosFavoritos();
    }
    this.carregarCategorias();
    this.carregar();
  }

  private carregarCodigosFavoritos(): void {
    this.favoritoService.carregarCodigos().subscribe({
      error: () => undefined,
    });
  }

  private carregarCategorias(): void {
    this.categoriaService.listar(0, 100).subscribe({
      next: (res) => this.categorias.set(res.conteudo),
      error: () => undefined,
    });
  }

  carregar(): void {
    this.carregando.set(true);
    this.erroCarregamento.set(null);

    const filtros = this.filtroForm.getRawValue();
    // Cliente consulta EXCLUSIVAMENTE veículos disponíveis
    const statusEfetivo: StatusVeiculo | null = this.modoCatalogo() ? 'DISPONIVEL' : filtros.status;
    const periodo = this.modoCatalogo() ? this.periodoAtivo() : null;

    this.veiculoService
      .listar({
        categoriaCodigo: filtros.categoriaCodigo,
        status: statusEfetivo,
        modelo: filtros.modelo,
        apenasFavoritos: this.modoCatalogo() && this.apenasFavoritos() ? true : null,
        dataRetirada: periodo?.dataRetirada ?? null,
        dataDevolucao: periodo?.dataDevolucao ?? null,
        page: this.paginaAtual(),
        size: this.tamanhoPagina(),
      })
      .pipe(finalize(() => this.carregando.set(false)))
      .subscribe({
        next: (res) => {
          this.veiculos.set(res.conteudo);
          this.totalElementos.set(res.totalElementos);
        },
        error: (erro) => {
          this.erroCarregamento.set(extrairErroApi(erro).mensagem);
        },
      });
  }

  ehFavorito(veiculoCodigo: number): boolean {
    return this.favoritoService.ehFavorito(veiculoCodigo);
  }

  imagemVeiculo(veiculo: VeiculoResponse): string {
    if (veiculo.imagemUrl) {
      return veiculo.imagemUrl;
    }
    const nomeCat = (veiculo.categoria?.nome ?? '').toLowerCase();
    if (nomeCat.includes('suv')) {
      return '/cars/suv-urbano.jpg';
    }
    if (nomeCat.includes('sedan') || nomeCat.includes('luxo')) {
      return '/cars/sedan-premium.jpg';
    }
    return '/cars/hatch-economico.jpg';
  }

  alternarFavorito(veiculo: VeiculoResponse): void {
    if (this.favoritandoCodigo() === veiculo.codigo) {
      return;
    }
    this.favoritandoCodigo.set(veiculo.codigo);

    this.favoritoService
      .alternar(veiculo.codigo)
      .pipe(finalize(() => this.favoritandoCodigo.set(null)))
      .subscribe({
        next: (novoEstado) => {
          this.snackBar.open(
            novoEstado
              ? `${veiculo.marca} ${veiculo.modelo} adicionado aos favoritos.`
              : `${veiculo.marca} ${veiculo.modelo} removido dos favoritos.`,
            'Fechar',
            { duration: 3000 }
          );
          if (this.apenasFavoritos() && !novoEstado) {
            this.carregar();
          }
        },
        error: (erro) => {
          this.snackBar.open(
            extrairErroApi(erro, 'Não foi possível atualizar seus favoritos.').mensagem,
            'Fechar',
            { duration: 4000 }
          );
        },
      });
  }

  aplicarFiltros(): void {
    this.paginaAtual.set(0);
    this.carregar();
  }

  limparFiltros(): void {
    this.filtroForm.reset({ categoriaCodigo: null, status: null, modelo: '' });
    this.paginaAtual.set(0);
    this.carregar();
  }

  limparFiltrosCatalogo(): void {
    this.apenasFavoritos.set(false);
    this.filtroForm.controls.categoriaCodigo.setValue(null);
    this.paginaAtual.set(0);
    this.carregar();
  }

  aplicarPeriodoCatalogo(): void {
    this.erroPeriodo.set(null);
    const raw = this.periodoForm.getRawValue();
    const dataRetirada = formatarDataCivil(raw.dataRetirada);
    const dataDevolucao = formatarDataCivil(raw.dataDevolucao);

    if (!dataRetirada && !dataDevolucao) {
      this.periodoAtivo.set(null);
      this.paginaAtual.set(0);
      this.carregar();
      return;
    }

    if (!dataRetirada || !dataDevolucao) {
      this.erroPeriodo.set('Informe as datas de retirada e devolução para verificar disponibilidade.');
      return;
    }

    if (dataRetirada < this.hoje) {
      this.erroPeriodo.set('A data de retirada não pode ser anterior a hoje.');
      return;
    }

    const dias = calcularDiasEntreDatasCivis(dataRetirada, dataDevolucao);
    if (dias <= 0) {
      this.erroPeriodo.set('A devolução deve ser posterior à data de retirada.');
      return;
    }

    this.periodoAtivo.set({ dataRetirada, dataDevolucao, dias });
    this.paginaAtual.set(0);
    this.carregar();
  }

  limparPeriodoCatalogo(): void {
    this.erroPeriodo.set(null);
    this.periodoForm.reset({ dataRetirada: '', dataDevolucao: '' });
    this.periodoAtivo.set(null);
    this.paginaAtual.set(0);
    this.carregar();
  }

  formatarDataBR(dataCivil: string): string {
    return formatarDataBR(dataCivil);
  }

  queryParamsReserva(veiculoCodigo: number): Record<string, string | number> {
    const periodo = this.periodoAtivo();
    if (!periodo) {
      return { veiculoCodigo };
    }
    return {
      veiculoCodigo,
      dataRetirada: periodo.dataRetirada,
      dataDevolucao: periodo.dataDevolucao,
    };
  }

  alternarFiltroFavoritos(): void {
    this.apenasFavoritos.update((atual) => !atual);
    this.paginaAtual.set(0);
    this.carregar();
  }

  selecionarCategoriaCatalogo(categoriaCodigo: number | null): void {
    this.filtroForm.controls.categoriaCodigo.setValue(categoriaCodigo);
    this.paginaAtual.set(0);
    this.carregar();
  }

  aoPaginar(event: PageEvent): void {
    this.paginaAtual.set(event.pageIndex);
    this.tamanhoPagina.set(event.pageSize);
    this.carregar();
  }

  abrirFormulario(veiculo?: VeiculoResponse): void {
    this.erroOperacao.set(null);
    const data: VeiculoFormDialogData = {
      veiculo: veiculo ?? null,
      categorias: this.categorias(),
    };

    this.dialog
      .open(VeiculoFormDialogComponent, { width: '560px', maxWidth: '95vw', data })
      .afterClosed()
      .subscribe((salvo: VeiculoResponse | null | undefined) => {
        if (salvo) {
          this.snackBar.open(
            veiculo ? 'Veículo atualizado com sucesso.' : 'Veículo cadastrado com sucesso.',
            'Fechar',
            { duration: 3500 }
          );
          this.carregar();
        }
      });
  }

  confirmarExclusao(veiculo: VeiculoResponse): void {
    this.erroOperacao.set(null);
    const data: ConfirmDialogData = {
      titulo: 'Excluir veículo?',
      mensagem: `O veículo ${veiculo.marca} ${veiculo.modelo}, placa ${veiculo.placa}, será removido do cadastro.`,
      aviso: 'Veículos com reservas vinculadas não podem ser excluídos.',
      rotuloConfirmar: 'Excluir veículo',
      destrutivo: true,
    };

    this.dialog
      .open(ConfirmDialogComponent, { width: '520px', maxWidth: '95vw', data })
      .afterClosed()
      .subscribe((confirmado: boolean | undefined) => {
        if (!confirmado) return;

        // Não remove antes de confirmar sucesso na API
        this.veiculoService.excluir(veiculo.codigo).subscribe({
          next: () => {
            this.snackBar.open('Veículo excluído com sucesso.', 'Fechar', { duration: 3500 });
            this.carregar();
          },
          error: (erro) => {
            const detalhe = extrairErroApi(erro, 'Não foi possível excluir o veículo.');
            const msg =
              detalhe.status === 409
                ? `Exclusão bloqueada (409): o veículo "${veiculo.placa}" possui vínculos ativos. ${detalhe.mensagem}`
                : detalhe.mensagem;
            this.erroOperacao.set(msg);
          },
        });
      });
  }
}
