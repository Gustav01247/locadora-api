import { Component, OnInit, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { MatTableModule } from '@angular/material/table';
import { finalize } from 'rxjs';
import { OPCOES_PERMISSAO, UsuarioResponse } from '../../core/models/usuarios.models';
import { UsuarioService } from '../../core/services/usuario.service';
import { extrairErroApi } from '../../core/utils/problem-detail.util';
import {
  ConfirmDialogComponent,
  ConfirmDialogData,
} from '../../shared/components/confirm-dialog/confirm-dialog.component';
import { PageHeaderComponent } from '../../shared/components/page-header/page-header.component';
import { StateFeedbackComponent } from '../../shared/components/state-feedback/state-feedback.component';
import { UsuarioFormDialogComponent } from './usuario-form-dialog.component';

@Component({
  selector: 'app-usuarios-page',
  standalone: true,
  imports: [
    MatButtonModule,
    MatIconModule,
    MatPaginatorModule,
    MatSnackBarModule,
    MatTableModule,
    PageHeaderComponent,
    StateFeedbackComponent,
  ],
  template: `
    <p class="via-breadcrumb">GESTÃO / USUÁRIOS E PERMISSÕES</p>
    <app-page-header
      titulo="Usuários e permissões"
      subtitulo="Controle quem pode acessar cada área da operação."
    >
      <button
        mat-flat-button
        type="button"
        class="via-pill-btn via-btn-primary"
        (click)="abrirFormulario()"
      >
        <mat-icon>person_add</mat-icon>
        <span>Novo usuário</span>
      </button>
    </app-page-header>

    @if (erroOperacao(); as erroOp) {
      <div class="via-error-banner via-mb-16" role="alert">
        <mat-icon aria-hidden="true">error_outline</mat-icon>
        <span>{{ erroOp }}</span>
      </div>
    }

    <section class="via-card via-table-card via-mb-24">
      @if (carregando()) {
        <app-state-feedback estado="carregando" titulo="Carregando usuários..." />
      } @else if (erroCarregamento(); as erro) {
        <app-state-feedback
          estado="erro"
          titulo="Falha ao carregar usuários"
          [mensagem]="erro"
          (tentarNovamente)="carregar()"
        />
      } @else if (usuarios().length === 0) {
        <app-state-feedback
          estado="vazio"
          iconeVazio="admin_panel_settings"
          titulo="Nenhum usuário encontrado"
          mensagem="Cadastre o primeiro operador ou cliente para gerenciar permissões."
        />
      } @else {
        <div class="via-table-scroll">
          <table mat-table [dataSource]="usuarios()" class="via-table">
            <ng-container matColumnDef="nome">
              <th mat-header-cell *matHeaderCellDef>Nome</th>
              <td mat-cell *matCellDef="let item">
                <strong>{{ item.nome }}</strong>
              </td>
            </ng-container>

            <ng-container matColumnDef="email">
              <th mat-header-cell *matHeaderCellDef>E-mail</th>
              <td mat-cell *matCellDef="let item">{{ item.email }}</td>
            </ng-container>

            <ng-container matColumnDef="perfil">
              <th mat-header-cell *matHeaderCellDef>Perfil</th>
              <td mat-cell *matCellDef="let item">{{ formatarPerfilPrincipal(item.permissoes) }}</td>
            </ng-container>

            <ng-container matColumnDef="permissoes">
              <th mat-header-cell *matHeaderCellDef>Permissões</th>
              <td mat-cell *matCellDef="let item">
                <div class="roles-list">
                  @for (role of item.permissoes; track role) {
                    <span class="via-status-chip" [class]="classeChipRole(role)">{{ role }}</span>
                  }
                </div>
              </td>
            </ng-container>

            <ng-container matColumnDef="acoes">
              <th mat-header-cell *matHeaderCellDef class="col-acoes">Ações</th>
              <td mat-cell *matCellDef="let item" class="col-acoes">
                <button
                  mat-icon-button
                  type="button"
                  (click)="abrirFormulario(item)"
                  aria-label="Editar usuário"
                  title="Editar usuário"
                >
                  <mat-icon>edit</mat-icon>
                </button>
                <button
                  mat-icon-button
                  type="button"
                  class="btn-delete"
                  (click)="confirmarExclusao(item)"
                  aria-label="Excluir usuário"
                  title="Excluir usuário"
                >
                  <mat-icon>delete</mat-icon>
                </button>
              </td>
            </ng-container>

            <tr mat-header-row *matHeaderRowDef="colunas"></tr>
            <tr mat-row *matRowDef="let row; columns: colunas"></tr>
          </table>
        </div>

        <mat-paginator
          [length]="totalElementos()"
          [pageIndex]="paginaAtual()"
          [pageSize]="tamanhoPagina()"
          [pageSizeOptions]="[10, 20, 50]"
          (page)="paginar($event)"
          aria-label="Paginação de usuários"
        />
      }
    </section>

    <section class="via-card matrix-card">
      <h2>Permissões por perfil</h2>
      <div class="matrix-rows">
        @for (opcao of opcoesPermissao; track opcao.valor) {
          <p class="matrix-row">
            <strong>{{ opcao.rotulo }} ({{ opcao.valor }})</strong> — {{ opcao.descricao }}
          </p>
        }
      </div>
    </section>
  `,
  styles: `
    .via-mb-24 {
      margin-bottom: 24px;
    }

    .roles-list {
      display: flex;
      flex-wrap: wrap;
      gap: 6px;
    }

    .col-acoes {
      width: 112px;
      text-align: right;
      white-space: nowrap;
    }

    .btn-delete {
      color: var(--via-error-text);
    }

    .matrix-card {
      display: flex;
      flex-direction: column;
      gap: 12px;

      h2 {
        margin: 0;
        font-size: 18px;
        font-weight: 500;
        color: var(--via-text-primary);
      }
    }

    .matrix-rows {
      display: flex;
      flex-direction: column;
      gap: 8px;
    }

    .matrix-row {
      margin: 0;
      font-size: 13px;
      line-height: 1.5;
      color: var(--via-text-secondary);

      strong {
        color: var(--via-text-primary);
      }
    }
  `,
})
export class UsuariosPageComponent implements OnInit {
  private readonly usuarioService = inject(UsuarioService);
  private readonly dialog = inject(MatDialog);
  private readonly snackBar = inject(MatSnackBar);

  readonly opcoesPermissao = OPCOES_PERMISSAO;
  readonly colunas = ['nome', 'email', 'perfil', 'permissoes', 'acoes'];

  readonly carregando = signal(true);
  readonly erroCarregamento = signal<string | null>(null);
  readonly erroOperacao = signal<string | null>(null);
  readonly usuarios = signal<UsuarioResponse[]>([]);
  readonly totalElementos = signal(0);
  readonly paginaAtual = signal(0);
  readonly tamanhoPagina = signal(20);

  ngOnInit(): void {
    this.carregar();
  }

  carregar(): void {
    this.carregando.set(true);
    this.erroCarregamento.set(null);

    this.usuarioService
      .listar(this.paginaAtual(), this.tamanhoPagina())
      .pipe(finalize(() => this.carregando.set(false)))
      .subscribe({
        next: (pagina) => {
          this.usuarios.set(pagina.conteudo);
          this.totalElementos.set(pagina.totalElementos);
        },
        error: (erro) => {
          const detalhe = extrairErroApi(erro, 'Erro ao consultar usuários.');
          this.erroCarregamento.set(detalhe.mensagem);
        },
      });
  }

  paginar(evento: PageEvent): void {
    this.paginaAtual.set(evento.pageIndex);
    this.tamanhoPagina.set(evento.pageSize);
    this.carregar();
  }

  abrirFormulario(usuario?: UsuarioResponse): void {
    this.erroOperacao.set(null);
    const ref = this.dialog.open(UsuarioFormDialogComponent, {
      width: '540px',
      maxWidth: '95vw',
      data: usuario ?? null,
    });

    ref.afterClosed().subscribe((salvo) => {
      if (salvo) {
        this.snackBar.open(
          usuario ? 'Usuário atualizado com sucesso.' : 'Usuário criado com sucesso.',
          'Fechar',
          { duration: 3500 }
        );
        this.carregar();
      }
    });
  }

  confirmarExclusao(usuario: UsuarioResponse): void {
    this.erroOperacao.set(null);
    const data: ConfirmDialogData = {
      titulo: 'Excluir usuário?',
      mensagem: `O acesso de ${usuario.nome} (${usuario.email}) será removido permanentemente.`,
      rotuloConfirmar: 'Excluir usuário',
      destrutivo: true,
    };

    const ref = this.dialog.open(ConfirmDialogComponent, {
      width: '480px',
      maxWidth: '95vw',
      data,
    });

    ref.afterClosed().subscribe((confirmado) => {
      if (!confirmado) return;
      this.usuarioService.excluir(usuario.codigo).subscribe({
        next: () => {
          this.snackBar.open('Usuário excluído com sucesso.', 'Fechar', { duration: 3500 });
          this.carregar();
        },
        error: (erro) => {
          const detalhe = extrairErroApi(erro, 'Não foi possível excluir o usuário.');
          this.erroOperacao.set(detalhe.mensagem);
        },
      });
    });
  }

  formatarPerfilPrincipal(permissoes: string[]): string {
    if (permissoes.includes('ROLE_ADMIN')) return 'Admin';
    if (permissoes.includes('ROLE_ATENDENTE')) return 'Atendente';
    if (permissoes.includes('ROLE_CLIENTE')) return 'Cliente';
    return 'Operador';
  }

  classeChipRole(role: string): string {
    switch (role) {
      case 'ROLE_ADMIN':
        return 'via-status-chip--em-andamento';
      case 'ROLE_ATENDENTE':
        return 'via-status-chip--reservada';
      default:
        return 'via-status-chip--disponivel';
    }
  }
}
