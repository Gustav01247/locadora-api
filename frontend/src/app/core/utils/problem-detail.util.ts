import { HttpErrorResponse } from '@angular/common/http';
import { ProblemDetail } from '../models/api.models';

export interface MensagemErroApi {
  status: number;
  titulo: string;
  mensagem: string;
  errosCampos: Record<string, string>;
}

export function extrairErroApi(erro: unknown, mensagemPadrao = 'Não foi possível concluir a operação.'): MensagemErroApi {
  if (erro instanceof HttpErrorResponse) {
    if (erro.status === 0) {
      return {
        status: 0,
        titulo: 'Falha de conexão',
        mensagem: 'Não foi possível conectar ao servidor da API. Verifique se o serviço está em execução.',
        errosCampos: {},
      };
    }

    const body = erro.error as Partial<ProblemDetail> | string | null | undefined;

    if (body && typeof body === 'object') {
      const errosCampos = body.erros && typeof body.erros === 'object' ? body.erros : {};
      const detalhe = body.detail?.trim();
      const titulo = body.title?.trim() || tituloPorStatus(erro.status);

      return {
        status: erro.status,
        titulo,
        mensagem: detalhe || mensagemPorStatus(erro.status, mensagemPadrao),
        errosCampos,
      };
    }

    return {
      status: erro.status,
      titulo: tituloPorStatus(erro.status),
      mensagem: mensagemPorStatus(erro.status, mensagemPadrao),
      errosCampos: {},
    };
  }

  return {
    status: -1,
    titulo: 'Erro inesperado',
    mensagem: mensagemPadrao,
    errosCampos: {},
  };
}

function tituloPorStatus(status: number): string {
  switch (status) {
    case 400:
      return 'Dados inválidos';
    case 401:
      return 'Não autenticado';
    case 403:
      return 'Acesso negado';
    case 404:
      return 'Recurso não encontrado';
    case 409:
      return 'Conflito de regra de negócio';
    default:
      return 'Erro na requisição';
  }
}

function mensagemPorStatus(status: number, fallback: string): string {
  switch (status) {
    case 400:
      return 'Revise os campos informados e tente novamente.';
    case 401:
      return 'Credenciais inválidas ou sessão expirada. Faça login novamente.';
    case 403:
      return 'Você não possui permissão para executar esta operação.';
    case 404:
      return 'O registro solicitado não foi encontrado.';
    case 409:
      return 'A operação não pôde ser concluída devido a uma restrição de integridade ou regra de negócio.';
    default:
      return fallback;
  }
}
