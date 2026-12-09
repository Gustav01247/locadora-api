import { Component, computed, inject } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { MatIconModule } from '@angular/material/icon';
import { AuthService } from '../../core/auth/auth.service';

@Component({
  selector: 'app-fase-pendente-page',
  standalone: true,
  imports: [MatIconModule],
  template: `
    @if (modoCatalogoCliente()) {
      <section class="hero-banner">
        <div>
          <p class="hero-eyebrow">SUA VIAGEM COMEÇA AQUI</p>
          <h1>Encontre seu próximo destino</h1>
          <p class="hero-sub">
            Sessão autenticada como <strong>{{ authService.email() }}</strong> ({{ authService.rotuloPerfil() }}).
          </p>
        </div>
        <mat-icon class="hero-icon" aria-hidden="true">directions_car</mat-icon>
      </section>
    } @else {
      <div class="via-page-header">
        <div>
          <h1>{{ titulo() }}</h1>
          <p>{{ descricao() }}</p>
        </div>
      </div>
    }

    <div class="via-card info-box">
      <mat-icon aria-hidden="true">construction</mat-icon>
      <div>
        <h2>Módulo previsto para a {{ faseDestino() }}</h2>
        <p>
          A estrutura de autenticação JWT em memória, proteção de rotas por perfil e shell compartilhado
          está concluída nesta Fase 1. A funcionalidade completa de <strong>{{ titulo() }}</strong> será
          implementada na {{ faseDestino() }}.
        </p>
      </div>
    </div>
  `,
  styles: `
    .hero-banner {
      background: var(--via-petrol-900);
      color: #ffffff;
      border-radius: var(--via-radius-lg);
      padding: 28px;
      margin-bottom: 24px;
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 20px;

      h1 {
        margin: 6px 0 8px;
        font-size: 28px;
        font-weight: 700;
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
      font-size: 56px;
      width: 56px;
      height: 56px;
      color: var(--via-accent);
      opacity: 0.9;
    }

    .info-box {
      display: flex;
      align-items: flex-start;
      gap: 16px;

      mat-icon {
        color: var(--via-primary);
        font-size: 28px;
        width: 28px;
        height: 28px;
        flex-shrink: 0;
      }

      h2 {
        margin: 0 0 6px;
        font-size: 17px;
        font-weight: 700;
      }

      p {
        margin: 0;
        font-size: 14px;
        line-height: 1.5;
        color: var(--via-text-secondary);
      }
    }
  `,
})
export class FasePendentePageComponent {
  readonly authService = inject(AuthService);
  private readonly route = inject(ActivatedRoute);

  readonly titulo = computed(() => (this.route.snapshot.data['titulo'] as string) ?? 'Módulo');
  readonly descricao = computed(() => (this.route.snapshot.data['descricao'] as string) ?? '');
  readonly faseDestino = computed(() => (this.route.snapshot.data['fase'] as string) ?? 'próxima fase');
  readonly modoCatalogoCliente = computed(
    () => this.route.snapshot.data['recurso'] === 'veiculos' && !this.authService.isOperacional()
  );
}
