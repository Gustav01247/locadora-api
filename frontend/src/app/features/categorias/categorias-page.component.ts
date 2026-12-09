import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { MatTableModule } from '@angular/material/table';
import { finalize } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { CategoriaResponse } from '../../core/models/cadastros.models';
import { CategoriaService } from '../../core/services/categoria.service';
import { extrairErroApi } from '../../core/utils/problem-detail.util';
import {
  ConfirmDialogComponent,
  ConfirmDialogData,
} from '../../shared/components/confirm-dialog/confirm-dialog.component';
import { PageHeaderComponent } from '../../shared/components/page-header/page-header.component';
import { StateFeedbackComponent } from '../../shared/components/state-feedback/state-feedback.component';
import { HasRoleDirective } from '../../shared/directives/has-role.directive';
import { CategoriaFormDialogComponent } from './categoria-form-dialog.component';

@Component({
  selector: 'app-categorias-page',
  standalone: true,
  imports: [
    CurrencyPipe,
    MatButtonModule,
    MatIconModule,
    MatPaginatorModule,
    MatSnackBarModule,
    MatTableModule,
    PageHeaderComponent,
    StateFeedbackComponent,
    HasRoleDirective,
  ],
  template: `
    <app-page-header
      titulo="Categorias"
      [subtitulo]="authService.isAdmin() ? 'Gerencie classes tarifárias e valores de diária da frota.' : 'Consulta de classes tarifárias e valores de diária vigentes.'"
    >
      <button
        *appHasRole="'ROLE_ADMIN'"
        mat-flat-button
        type="button"
        class="via-pill-btn via-btn-primary"
        (click)="abrirFormulario()"
      >
        <mat-icon>add</mat-icon>
        <span>Nova categoria</span>
      </button>
    </app-page-header>

    @if (erroOperacao(); as erroOp) {
      <div class="via-error-banner via-mb-16" role="alert">
        <mat-icon aria-hidden="true">error_outline</mat-icon>
        <span>{{ erroOp }}</span>
      </div>
    }

    <section class="via-card via-table-card">
      @if (carregando()) {
        <app-state-feedback estado="carregando" titulo="Carregando categorias..." />
      } @else if (erroCarregamento(); as erro) {
        <app-state-feedback
          estado="erro"
          titulo="Falha ao carregar categorias"
          [mensagem]="erro"
          (tentarNovamente)="carregar()"
        />
      } @else if (categorias().length === 0) {
        <app-state-feedback
          estado="vazio"
          iconeVazio="category"
          titulo="Nenhuma categoria cadastrada"
          mensagem="Cadastre a primeira categoria de veículos para iniciar a tabela tarifária."
        />
      } @else {
        <div class="via-table-scroll">
          <table mat-table [dataSource]="categorias()" class="via-table">
            <ng-container matColumnDef="codigo">
              <th mat-header-cell *matHeaderCellDef>Código</th>
              <td mat-cell *matCellDef="let item">#{{ item.codigo }}</td>
            </ng-container>

            <ng-container matColumnDef="nome">
              <th mat-header-cell *matHeaderCellDef>Nome</th>
              <td mat-cell *matCellDef="let item"><strong>{{ item.nome }}</strong></td>
            </ng-container>

            <ng-container matColumnDef="valorDiaria">
              <th mat-header-cell *matHeaderCellDef>Valor da diária</th>
              <td mat-cell *matCellDef="let item">{{ item.valorDiaria | currency:'BRL':'symbol':'1.2-2' }}</td>
            </ng-container>

            <ng-container matColumnDef="acoes">
              <th mat-header-cell *matHeaderCellDef class="col-acoes">Ações</th>
              <td mat-cell *matCellDef="let item" class="col-acoes">
                <button
                  mat-icon-button
                  type="button"
                  (click)="abrirFormulario(item)"
                  aria-label="Editar categoria"
                  title="Editar categoria"
                >
                  <mat-icon>edit</mat-icon>
                </button>
                <button
                  mat-icon-button
                  type="button"
                  class="btn-delete"
                  (click)="confirmarExclusao(item)"
                  aria-label="Excluir categoria"
                  title="Excluir categoria"
                >
                  <mat-icon>delete</mat-icon>
                </button>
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
    .col-acoes {
      text-align: right;
      white-space: nowrap;
    }

    .btn-delete {
      color: var(--via-error-text);
    }
  `,
})
export class CategoriasPageComponent implements OnInit {
  readonly authService = inject(AuthService);
  private readonly categoriaService = inject(CategoriaService);
  private readonly dialog = inject(MatDialog);
  private readonly snackBar = inject(MatSnackBar);

  readonly categorias = signal<CategoriaResponse[]>([]);
  readonly carregando = signal(false);
  readonly erroCarregamento = signal<string | null>(null);
  readonly erroOperacao = signal<string | null>(null);
  readonly paginaAtual = signal(0);
  readonly tamanhoPagina = signal(10);
  readonly totalElementos = signal(0);

  readonly colunas = computed(() =>
    this.authService.isAdmin() ? ['codigo', 'nome', 'valorDiaria', 'acoes'] : ['codigo', 'nome', 'valorDiaria']
  );

  ngOnInit(): void {
    this.carregar();
  }

  carregar(): void {
    this.carregando.set(true);
    this.erroCarregamento.set(null);

    this.categoriaService
      .listar(this.paginaAtual(), this.tamanhoPagina())
      .pipe(finalize(() => this.carregando.set(false)))
      .subscribe({
        next: (res) => {
          this.categorias.set(res.conteudo);
          this.totalElementos.set(res.totalElementos);
        },
        error: (erro) => {
          this.erroCarregamento.set(extrairErroApi(erro).mensagem);
        },
      });
  }

  aoPaginar(event: PageEvent): void {
    this.paginaAtual.set(event.pageIndex);
    this.tamanhoPagina.set(event.pageSize);
    this.carregar();
  }

  abrirFormulario(categoria?: CategoriaResponse): void {
    this.erroOperacao.set(null);
    const ref = this.dialog.open(CategoriaFormDialogComponent, {
      width: '540px',
      maxWidth: '95vw',
      data: categoria ?? null,
    });

    ref.afterClosed().subscribe((resultado: CategoriaResponse | null | undefined) => {
      if (resultado) {
        this.snackBar.open(
          categoria ? 'Categoria atualizada com sucesso.' : 'Categoria cadastrada com sucesso.',
          'Fechar',
          { duration: 3500 }
        );
        this.carregar();
      }
    });
  }

  confirmarExclusao(categoria: CategoriaResponse): void {
    this.erroOperacao.set(null);
    const data: ConfirmDialogData = {
      titulo: 'Excluir categoria?',
      mensagem: `A categoria ${categoria.nome} será excluída. Esta ação não pode ser desfeita.`,
      aviso: 'Uma categoria com veículos vinculados não pode ser excluída.',
      rotuloConfirmar: 'Excluir categoria',
      destrutivo: true,
    };

    this.dialog
      .open(ConfirmDialogComponent, { width: '520px', maxWidth: '95vw', data })
      .afterClosed()
      .subscribe((confirmado: boolean | undefined) => {
        if (!confirmado) return;

        // Não remove o item da lista antes de confirmar sucesso na API
        this.categoriaService.excluir(categoria.codigo).subscribe({
          next: () => {
            this.snackBar.open('Categoria excluída com sucesso.', 'Fechar', { duration: 3500 });
            this.carregar();
          },
          error: (erro) => {
            const detalhe = extrairErroApi(erro, 'Não foi possível excluir a categoria.');
            const msg =
              detalhe.status === 409
                ? `Exclusão bloqueada (409): a categoria "${categoria.nome}" possui veículos vinculados. ${detalhe.mensagem}`
                : detalhe.mensagem;
            this.erroOperacao.set(msg);
          },
        });
      });
  }
}
