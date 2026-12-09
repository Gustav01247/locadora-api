import { Component, computed, input } from '@angular/core';
import { MatIconModule } from '@angular/material/icon';
import { StatusReserva } from '../../../core/models/reservas.models';

interface EtapaLinhaTempo {
  titulo: string;
  descricao: string;
  icone: string;
  concluida: boolean;
  ativa: boolean;
}

@Component({
  selector: 'app-reserva-timeline',
  standalone: true,
  imports: [MatIconModule],
  template: `
    @if (status() === 'CANCELADA') {
      <div class="timeline-cancelled" role="status">
        <mat-icon aria-hidden="true">cancel</mat-icon>
        <div>
          <strong>Reserva cancelada</strong>
          <p>{{ motivoCancelamento() || 'Cancelamento registrado.' }}</p>
        </div>
      </div>
    } @else {
      <ol class="timeline-grid" aria-label="Linha do tempo da reserva">
        @for (etapa of etapas(); track etapa.titulo) {
          <li
            class="timeline-step"
            [class.timeline-step--done]="etapa.concluida"
            [class.timeline-step--active]="etapa.ativa"
          >
            <div class="step-marker">
              <mat-icon aria-hidden="true">{{ etapa.concluida ? 'check' : etapa.icone }}</mat-icon>
            </div>
            <div class="step-body">
              <span class="step-title">{{ etapa.titulo }}</span>
              <span class="step-desc">{{ etapa.descricao }}</span>
            </div>
          </li>
        }
      </ol>
    }
  `,
  styles: `
    .timeline-grid {
      list-style: none;
      margin: 0;
      padding: 0;
      display: grid;
      grid-template-columns: repeat(4, minmax(140px, 1fr));
      gap: 12px;

      @media (max-width: 780px) {
        grid-template-columns: 1fr;
      }
    }

    .timeline-step {
      display: flex;
      align-items: flex-start;
      gap: 12px;
      padding: 14px;
      border-radius: 10px;
      border: 1px solid var(--via-border);
      background: #fafbfc;
      opacity: 0.72;

      &--done {
        opacity: 1;
        border-color: #c6e2d4;
        background: #f5fbf8;

        .step-marker {
          background: var(--via-success-text);
          color: #ffffff;
        }
      }

      &--active {
        opacity: 1;
        border-color: var(--via-primary);
        background: var(--via-bg-soft);

        .step-marker {
          background: var(--via-primary);
          color: #ffffff;
        }
      }
    }

    .step-marker {
      width: 32px;
      height: 32px;
      border-radius: 50%;
      background: var(--via-border-strong);
      color: var(--via-text-secondary);
      display: inline-flex;
      align-items: center;
      justify-content: center;
      flex-shrink: 0;

      mat-icon {
        font-size: 18px;
        width: 18px;
        height: 18px;
      }
    }

    .step-body {
      display: flex;
      flex-direction: column;
      gap: 2px;
    }

    .step-title {
      font-size: 13px;
      font-weight: 700;
      color: var(--via-text-primary);
    }

    .step-desc {
      font-size: 12px;
      color: var(--via-text-secondary);
      line-height: 1.35;
    }

    .timeline-cancelled {
      display: flex;
      align-items: flex-start;
      gap: 12px;
      padding: 16px;
      border-radius: 10px;
      background: var(--via-error-bg);
      border: 1px solid var(--via-error-border);
      color: var(--via-error-text);

      mat-icon {
        font-size: 24px;
        width: 24px;
        height: 24px;
        flex-shrink: 0;
      }

      strong {
        display: block;
        font-size: 14px;
        margin-bottom: 4px;
      }

      p {
        margin: 0;
        font-size: 13px;
      }
    }
  `,
})
export class ReservaTimelineComponent {
  readonly status = input.required<StatusReserva>();
  readonly motivoCancelamento = input<string | null>(null);

  readonly etapas = computed<EtapaLinhaTempo[]>(() => {
    const s = this.status();
    const ordem: Record<StatusReserva, number> = {
      PENDENTE: 0,
      RESERVADA: 1,
      EM_ANDAMENTO: 2,
      CONCLUIDA: 3,
      CANCELADA: -1,
    };
    const idx = ordem[s];

    return [
      {
        titulo: 'Solicitação',
        descricao: 'Reserva criada como PENDENTE.',
        icone: 'receipt_long',
        concluida: idx > 0,
        ativa: idx === 0,
      },
      {
        titulo: 'Pagamento',
        descricao: 'Aprovação confirma para RESERVADA.',
        icone: 'payments',
        concluida: idx > 1,
        ativa: idx === 1,
      },
      {
        titulo: 'Retirada',
        descricao: 'Entrega das chaves (EM_ANDAMENTO).',
        icone: 'directions_car',
        concluida: idx > 2,
        ativa: idx === 2,
      },
      {
        titulo: 'Devolução',
        descricao: 'Locação CONCLUIDA e frota liberada.',
        icone: 'task_alt',
        concluida: idx >= 3,
        ativa: false,
      },
    ];
  });
}
