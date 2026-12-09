export interface UsuarioResponse {
  codigo: number;
  nome: string;
  email: string;
  permissoes: string[];
}

export interface UsuarioCriacaoRequest {
  nome: string;
  email: string;
  senha: string;
  permissoes: string[];
}

export interface UsuarioAtualizacaoRequest {
  nome: string;
  email: string;
  senha?: string;
  permissoes: string[];
}

export interface PermissaoOpcao {
  valor: string;
  rotulo: string;
  descricao: string;
}

export const OPCOES_PERMISSAO: readonly PermissaoOpcao[] = [
  {
    valor: 'ROLE_ADMIN',
    rotulo: 'Admin',
    descricao: 'Acesso irrestrito a todas as telas, cadastros e usuários.',
  },
  {
    valor: 'ROLE_ATENDENTE',
    rotulo: 'Atendente',
    descricao: 'Cadastros operacionais, validações, retiradas e devoluções.',
  },
  {
    valor: 'ROLE_CLIENTE',
    rotulo: 'Cliente',
    descricao: 'Consulta de veículos disponíveis e criação/acompanhamento das próprias reservas.',
  },
];
