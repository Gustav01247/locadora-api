export type StatusReserva = 'PENDENTE' | 'RESERVADA' | 'EM_ANDAMENTO' | 'CONCLUIDA' | 'CANCELADA';
export type FormaPagamento = 'PIX' | 'CARTAO_CREDITO' | 'CARTAO_DEBITO';
export type StatusPagamento = 'PENDENTE' | 'APROVADO' | 'RECUSADO';
export type NivelCombustivel = 'RESERVA' | 'UM_QUARTO' | 'MEIO_TANQUE' | 'TRES_QUARTOS' | 'CHEIO';

export const STATUS_RESERVA_OPCOES: readonly { valor: StatusReserva; rotulo: string }[] = [
  { valor: 'PENDENTE', rotulo: 'Pendente' },
  { valor: 'RESERVADA', rotulo: 'Reservada' },
  { valor: 'EM_ANDAMENTO', rotulo: 'Em andamento' },
  { valor: 'CONCLUIDA', rotulo: 'Concluída' },
  { valor: 'CANCELADA', rotulo: 'Cancelada' },
];

export const FORMAS_PAGAMENTO_OPCOES: readonly { valor: FormaPagamento; rotulo: string }[] = [
  { valor: 'PIX', rotulo: 'PIX' },
  { valor: 'CARTAO_CREDITO', rotulo: 'Cartão de crédito' },
  { valor: 'CARTAO_DEBITO', rotulo: 'Cartão de débito' },
];

export const STATUS_PAGAMENTO_OPCOES: readonly { valor: StatusPagamento; rotulo: string }[] = [
  { valor: 'APROVADO', rotulo: 'Aprovado' },
  { valor: 'PENDENTE', rotulo: 'Pendente' },
  { valor: 'RECUSADO', rotulo: 'Recusado' },
];

export const NIVEIS_COMBUSTIVEL_OPCOES: readonly { valor: NivelCombustivel; rotulo: string }[] = [
  { valor: 'CHEIO', rotulo: 'Cheio (4/4)' },
  { valor: 'TRES_QUARTOS', rotulo: '3/4 de tanque' },
  { valor: 'MEIO_TANQUE', rotulo: 'Meio tanque (1/2)' },
  { valor: 'UM_QUARTO', rotulo: '1/4 de tanque' },
  { valor: 'RESERVA', rotulo: 'Reserva' },
];

export interface AgenciaResponse {
  codigo: number;
  nome: string;
  cidade: string;
  estado: string;
  endereco: string;
  telefone: string;
  horarioAbertura: string;
  horarioFechamento: string;
  ativa: boolean;
}

export interface VistoriaRequest {
  quilometragem?: number | null;
  nivelCombustivel?: NivelCombustivel | null;
  observacoes?: string | null;
}

export interface VistoriaResponse {
  quilometragem?: number | null;
  nivelCombustivel?: NivelCombustivel | null;
  observacoes?: string | null;
  dataHoraRegistro?: string | null;
}

export interface ClienteResumo {
  codigo: number;
  nome: string;
  cnh: string;
}

export interface VeiculoResumo {
  codigo: number;
  placa: string;
  modelo: string;
  marca: string;
  categoriaNome?: string | null;
  valorDiaria?: number | null;
  imagemUrl?: string | null;
}

export interface ReservaRequest {
  clienteCodigo?: number | null;
  veiculoCodigo: number;
  dataRetirada: string;
  dataDevolucao: string;
  horaRetirada?: string | null;
  horaDevolucao?: string | null;
  agenciaRetiradaCodigo?: number | null;
  agenciaDevolucaoCodigo?: number | null;
}

export interface ReservaResponse {
  codigo: number;
  dataReserva: string;
  dataRetirada: string;
  dataDevolucao: string;
  valorTotal: number;
  motivoCancelamento: string | null;
  status: StatusReserva;
  cliente: ClienteResumo;
  veiculo: VeiculoResumo;
  horaRetirada?: string | null;
  horaDevolucao?: string | null;
  agenciaRetirada?: AgenciaResponse | null;
  agenciaDevolucao?: AgenciaResponse | null;
  vistoriaRetirada?: VistoriaResponse | null;
  vistoriaDevolucao?: VistoriaResponse | null;
}

export interface DashboardMetricasResponse {
  faturamentoConfirmado: number;
  receitaPendente: number;
  ticketMedio: number;
  pagamentosAprovados: number;
  devolucoesHoje: number;
  devolucoesAtrasadas: number;
  devolucoesEmAlerta: ReservaResponse[];
}

export interface CancelamentoReservaRequest {
  motivo: string;
}

export interface ReservaFiltro {
  dataInicio?: string | null;
  dataFim?: string | null;
  clienteCodigo?: number | null;
  veiculoCodigo?: number | null;
  status?: StatusReserva | null;
  page?: number;
  size?: number;
}

export interface PagamentoRequest {
  reservaCodigo?: number;
  valor: number;
  formaPagamento: FormaPagamento;
  status?: StatusPagamento;
  codigoTransacao: string;
}

export interface PagamentoResponse {
  codigo: number;
  dataPagamento: string;
  valor: number;
  formaPagamento: FormaPagamento;
  status: StatusPagamento;
  codigoTransacao: string;
  reservaCodigo: number;
}
