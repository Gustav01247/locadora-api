export type StatusVeiculo = 'DISPONIVEL' | 'RESERVADO' | 'EM_USO' | 'INATIVO';
export type TipoCambio = 'MANUAL' | 'AUTOMATICO';

export const STATUS_VEICULO_OPCOES: readonly { valor: StatusVeiculo; rotulo: string }[] = [
  { valor: 'DISPONIVEL', rotulo: 'Disponível' },
  { valor: 'RESERVADO', rotulo: 'Reservado' },
  { valor: 'EM_USO', rotulo: 'Em uso' },
  { valor: 'INATIVO', rotulo: 'Inativo' },
];

export const TIPO_CAMBIO_OPCOES: readonly { valor: TipoCambio; rotulo: string }[] = [
  { valor: 'AUTOMATICO', rotulo: 'Automático' },
  { valor: 'MANUAL', rotulo: 'Manual' },
];

export interface CategoriaRequest {
  nome: string;
  valorDiaria: number;
}

export interface CategoriaResponse {
  codigo: number;
  nome: string;
  valorDiaria: number;
}

export interface VeiculoRequest {
  placa: string;
  modelo: string;
  marca: string;
  ano: number;
  status?: StatusVeiculo;
  categoriaCodigo: number;
  imagemUrl?: string | null;
  cambio?: TipoCambio | null;
  lugares?: number | null;
  portas?: number | null;
  capacidadeMalas?: number | null;
  combustivel?: string | null;
  arCondicionado?: boolean | null;
}

export interface VeiculoResponse {
  codigo: number;
  placa: string;
  modelo: string;
  marca: string;
  ano: number;
  status: StatusVeiculo;
  categoria: CategoriaResponse;
  imagemUrl?: string | null;
  cambio?: TipoCambio | null;
  lugares?: number | null;
  portas?: number | null;
  capacidadeMalas?: number | null;
  combustivel?: string | null;
  arCondicionado?: boolean | null;
}

export interface VeiculoFiltro {
  categoriaCodigo?: number | null;
  status?: StatusVeiculo | null;
  modelo?: string | null;
  apenasFavoritos?: boolean | null;
  dataRetirada?: string | null;
  dataDevolucao?: string | null;
  page?: number;
  size?: number;
}

export interface FavoritoStatusResponse {
  veiculoCodigo: number;
  favorito: boolean;
}

export interface Endereco {
  logradouro: string;
  numero: string;
  complemento?: string | null;
  bairro: string;
  cep: string;
  cidade: string;
  estado: string;
}

export interface ClienteRequest {
  nome: string;
  cnh: string;
  telefone: string;
  ativo?: boolean;
  endereco: Endereco;
}

export interface ClienteAtivoRequest {
  ativo: boolean;
}

export interface ClienteResponse {
  codigo: number;
  nome: string;
  cnh: string;
  telefone: string;
  ativo: boolean;
  endereco: Endereco;
}

export interface ClienteFiltro {
  nome?: string | null;
  cnh?: string | null;
  page?: number;
  size?: number;
}
