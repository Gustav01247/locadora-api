import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { MatTableModule } from '@angular/material/table';
import { finalize } from 'rxjs';
import { ClienteResponse } from '../../core/models/cadastros.models';
import { ClienteService } from '../../core/services/cliente.service';
import { extrairErroApi } from '../../core/utils/problem-detail.util';
import {
  ConfirmDialogComponent,
  ConfirmDialogData,
} from '../../shared/components/confirm-dialog/confirm-dialog.component';
import { PageHeaderComponent } from '../../shared/components/page-header/page-header.component';
import { StateFeedbackComponent } from '../../shared/components/state-feedback/state-feedback.component';
import { StatusChipComponent } from '../../shared/components/status-chip/status-chip.component';
import { ClienteFormDialogComponent } from './cliente-form-dialog.component';

@Component({
  selector: 'app-clientes-page',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    MatButtonModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatPaginatorModule,
    MatSnackBarModule,
    MatTableModule,
    PageHeaderComponent,
    StateFeedbackComponent,
    StatusChipComponent,
  ],
  template: `
    <app-page-header
      titulo="Clientes"
      subtitulo="Busque por parte do nome ou CNH, gerencie endereços e controle o status ativo/inativo."
    >
      <button
        mat-flat-button
        type="button"
        class="via-pill-btn via-btn-primary"
        (click)="abrirFormulario()"
      >
        <mat-icon>add</mat-icon>
        <span>Novo cliente</span>
      </button>
    </app-page-header>

    @if (erroOperacao(); as erroOp) {
      <div class="via-error-banner via-mb-16" role="alert">
        <mat-icon aria-hidden="true">error_outline</mat-icon>
        <span>{{ erroOp }}</span>
      </div>
    }

    <section class="via-card via-filter-card">
      <form [formGroup]="filtroForm" (ngSubmit)="aplicarFiltros()" class="via-filter-grid via-filter-grid--clients">
        <mat-form-field appearance="outline" subscriptSizing="dynamic">
          <mat-label>Buscar por nome</mat-label>
          <input matInput formControlName="nome" placeholder="Parte do nome do cliente" />
        </mat-form-field>

        <mat-form-field appearance="outline" subscriptSizing="dynamic">
          <mat-label>Buscar por CNH</mat-label>
          <input matInput formControlName="cnh" placeholder="Número ou parte da CNH" />
        </mat-form-field>

        <div class="via-filter-actions">
          <button mat-flat-button type="submit" class="via-pill-btn via-btn-primary">
            <mat-icon>search</mat-icon>
            <span>Buscar</span>
          </button>
          <button mat-stroked-button type="button" class="via-pill-btn via-btn-secondary" (click)="limparFiltros()">
            Limpar
          </button>
        </div>
      </form>
    </section>

    <section class="via-card via-table-card">
      @if (carregando()) {
        <app-state-feedback estado="carregando" titulo="Carregando clientes..." />
      } @else if (erroCarregamento(); as erro) {
        <app-state-feedback estado="erro" titulo="Falha ao carregar clientes" [mensagem]="erro" (tentarNovamente)="carregar()" />
      } @else if (clientes().length === 0) {
        <app-state-feedback
          estado="vazio"
          iconeVazio="groups"
          titulo="Nenhum cliente encontrado"
          mensagem="Nenhum cliente corresponde aos critérios de busca informados."
        />
      } @else {
        <div class="via-table-scroll">
          <table mat-table [dataSource]="clientes()" class="via-table">
            <ng-container matColumnDef="nome">
              <th mat-header-cell *matHeaderCellDef>Cliente</th>
              <td mat-cell *matCellDef="let item">
                <strong>{{ item.nome }}</strong>
                <span class="sub-cell">{{ item.telefone }}</span>
              </td>
            </ng-container>

            <ng-container matColumnDef="cnh">
              <th mat-header-cell *matHeaderCellDef>CNH</th>
              <td mat-cell *matCellDef="let item"><code class="cnh-code">{{ item.cnh }}</code></td>
            </ng-container>

            <ng-container matColumnDef="endereco">
              <th mat-header-cell *matHeaderCellDef>Endereço</th>
              <td mat-cell *matCellDef="let item">
                {{ item.endereco.logradouro }}, {{ item.endereco.numero }}
                <span class="sub-cell">{{ item.endereco.bairro }} · {{ item.endereco.cidade }}/{{ item.endereco.estado }}</span>
              </td>
            </ng-container>

            <ng-container matColumnDef="ativo">
              <th mat-header-cell *matHeaderCellDef>Status</th>
              <td mat-cell *matCellDef="let item">
                <app-status-chip [status]="item.ativo ? 'ATIVO' : 'INATIVO'" />
              </td>
            </ng-container>

            <ng-container matColumnDef="acoes">
              <th mat-header-cell *matHeaderCellDef class="col-acoes">Ações</th>
              <td mat-cell *matCellDef="let item" class="col-acoes">
                <button
                  mat-icon-button
                  type="button"
                  (click)="alternarAtivo(item)"
                  [attr.aria-label]="item.ativo ? 'Inativar cliente' : 'Ativar cliente'"
                  [title]="item.ativo ? 'Inativar cliente' : 'Ativar cliente'"
                >
                  <mat-icon>{{ item.ativo ? 'person_off' : 'person' }}</mat-icon>
                </button>
                <button
                  mat-icon-button
                  type="button"
                  (click)="abrirFormulario(item)"
                  aria-label="Editar cliente"
                  title="Editar cliente"
                >
                  <mat-icon>edit</mat-icon>
                </button>
                <button
                  mat-icon-button
                  type="button"
                  class="btn-delete"
                  (click)="confirmarExclusao(item)"
                  aria-label="Excluir cliente"
                  title="Excluir cliente"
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
  `,
  styles: `
    .sub-cell {
      display: block;
      font-size: 12px;
      color: var(--via-text-secondary);
    }

    .cnh-code {
      background: var(--via-bg-page);
      padding: 3px 8px;
      border-radius: 6px;
      font-size: 12px;
      font-weight: 500;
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
export class ClientesPageComponent implements OnInit {
  private readonly clienteService = inject(ClienteService);
  private readonly fb = inject(FormBuilder);
  private readonly dialog = inject(MatDialog);
  private readonly snackBar = inject(MatSnackBar);

  readonly colunas = ['nome', 'cnh', 'endereco', 'ativo', 'acoes'];

  readonly clientes = signal<ClienteResponse[]>([]);
  readonly carregando = signal(false);
  readonly erroCarregamento = signal<string | null>(null);
  readonly erroOperacao = signal<string | null>(null);
  readonly paginaAtual = signal(0);
  readonly tamanhoPagina = signal(10);
  readonly totalElementos = signal(0);

  readonly filtroForm = this.fb.group({
    nome: [''],
    cnh: [''],
  });

  ngOnInit(): void {
    this.carregar();
  }

  carregar(): void {
    this.carregando.set(true);
    this.erroCarregamento.set(null);

    const { nome, cnh } = this.filtroForm.getRawValue();

    this.clienteService
      .listar({
        nome,
        cnh,
        page: this.paginaAtual(),
        size: this.tamanhoPagina(),
      })
      .pipe(finalize(() => this.carregando.set(false)))
      .subscribe({
        next: (res) => {
          this.clientes.set(res.conteudo);
          this.totalElementos.set(res.totalElementos);
        },
        error: (erro) => {
          this.erroCarregamento.set(extrairErroApi(erro).mensagem);
        },
      });
  }

  aplicarFiltros(): void {
    this.paginaAtual.set(0);
    this.carregar();
  }

  limparFiltros(): void {
    this.filtroForm.reset({ nome: '', cnh: '' });
    this.paginaAtual.set(0);
    this.carregar();
  }

  aoPaginar(event: PageEvent): void {
    this.paginaAtual.set(event.pageIndex);
    this.tamanhoPagina.set(event.pageSize);
    this.carregar();
  }

  abrirFormulario(cliente?: ClienteResponse): void {
    this.erroOperacao.set(null);
    this.dialog
      .open(ClienteFormDialogComponent, {
        width: '680px',
        maxWidth: '95vw',
        data: cliente ?? null,
      })
      .afterClosed()
      .subscribe((salvo: ClienteResponse | null | undefined) => {
        if (salvo) {
          this.snackBar.open(
            cliente ? 'Cliente atualizado com sucesso.' : 'Cliente cadastrado com sucesso.',
            'Fechar',
            { duration: 3500 }
          );
          this.carregar();
        }
      });
  }

  alternarAtivo(cliente: ClienteResponse): void {
    this.erroOperacao.set(null);
    const novoStatus = !cliente.ativo;

    this.clienteService.alterarStatusAtivo(cliente.codigo, novoStatus).subscribe({
      next: () => {
        this.snackBar.open(
          novoStatus ? `Cliente ${cliente.nome} ativado.` : `Cliente ${cliente.nome} inativado.`,
          'Fechar',
          { duration: 3500 }
        );
        this.carregar();
      },
      error: (erro) => {
        this.erroOperacao.set(extrairErroApi(erro, 'Não foi possível alterar o status do cliente.').mensagem);
      },
    });
  }

  confirmarExclusao(cliente: ClienteResponse): void {
    this.erroOperacao.set(null);
    const data: ConfirmDialogData = {
      titulo: 'Excluir cliente?',
      mensagem: `${cliente.nome} (CNH ${cliente.cnh}) será removido do cadastro de clientes.`,
      aviso: 'Clientes com reservas vinculadas não podem ser excluídos.',
      rotuloConfirmar: 'Excluir cliente',
      destrutivo: true,
    };

    this.dialog
      .open(ConfirmDialogComponent, { width: '520px', maxWidth: '95vw', data })
      .afterClosed()
      .subscribe((confirmado: boolean | undefined) => {
        if (!confirmado) return;

        // Não remove o item antes de confirmar sucesso na API
        this.clienteService.excluir(cliente.codigo).subscribe({
          next: () => {
            this.snackBar.open('Cliente excluído com sucesso.', 'Fechar', { duration: 3500 });
            this.carregar();
          },
          error: (erro) => {
            const detalhe = extrairErroApi(erro, 'Não foi possível excluir o cliente.');
            const msg =
              detalhe.status === 409
                ? `Exclusão bloqueada (409): o cliente "${cliente.nome}" possui reservas vinculadas. ${detalhe.mensagem}`
                : detalhe.mensagem;
            this.erroOperacao.set(msg);
          },
        });
      });
  }
}
