import { Component, computed, input } from '@angular/core';

@Component({
  selector: 'app-status-chip',
  standalone: true,
  template: `
    <span class="via-status-chip" [class]="classeCss()">
      {{ rotulo() }}
    </span>
  `,
})
export class StatusChipComponent {
  readonly status = input.required<string>();

  readonly classeCss = computed(() => {
    switch (this.status().toUpperCase()) {
      case 'DISPONIVEL':
      case 'CONCLUIDA':
      case 'ATIVO':
      case 'APROVADO':
        return 'via-status-chip--disponivel';
      case 'RESERVADO':
      case 'RESERVADA':
        return 'via-status-chip--reservada';
      case 'EM_USO':
      case 'EM_ANDAMENTO':
        return 'via-status-chip--em-uso';
      case 'PENDENTE':
        return 'via-status-chip--pendente';
      case 'INATIVO':
      case 'CANCELADA':
      case 'RECUSADO':
      default:
        return 'via-status-chip--inativo';
    }
  });

  readonly rotulo = computed(() => {
    switch (this.status().toUpperCase()) {
      case 'DISPONIVEL':
        return 'Disponível';
      case 'RESERVADO':
        return 'Reservado';
      case 'EM_USO':
        return 'Em uso';
      case 'INATIVO':
        return 'Inativo';
      case 'ATIVO':
        return 'Ativo';
      case 'PENDENTE':
        return 'Pendente';
      case 'RESERVADA':
        return 'Reservada';
      case 'EM_ANDAMENTO':
        return 'Em andamento';
      case 'CONCLUIDA':
        return 'Concluída';
      case 'CANCELADA':
        return 'Cancelada';
      case 'APROVADO':
        return 'Aprovado';
      case 'RECUSADO':
        return 'Recusado';
      default:
        return this.status();
    }
  });
}
