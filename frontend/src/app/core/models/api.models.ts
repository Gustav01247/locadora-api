import { Endereco } from './cadastros.models';

export type RoleSistema = 'ROLE_ADMIN' | 'ROLE_ATENDENTE' | 'ROLE_CLIENTE';

export interface PageResponse<T> {
  conteudo: T[];
  numero: number;
  tamanho: number;
  totalElementos: number;
  totalPaginas: number;
}

export interface ProblemDetail {
  type?: string;
  title?: string;
  status: number;
  detail?: string;
  instance?: string;
  timestamp?: string;
  erros?: Record<string, string>;
}

export interface LoginRequest {
  email: string;
  senha: string;
}

export interface CadastroClienteRequest {
  nome: string;
  email: string;
  senha: string;
  cnh: string;
  telefone: string;
  endereco: Endereco;
}

export interface TokenResponse {
  tipo: string;
  accessToken: string;
  expiresInSeconds: number;
  email: string;
  roles: string[];
  clienteCodigo?: number | null;
}

export interface SessaoUsuario {
  tipo: string;
  accessToken: string;
  expiresInSeconds: number;
  email: string;
  roles: string[];
  clienteCodigo?: number | null;
}
