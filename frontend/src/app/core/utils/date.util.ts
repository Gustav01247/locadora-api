/**
 * Formata uma instância Date local como YYYY-MM-DD sem conversão para UTC,
 * evitando deslocamento de dia civil causado por fuso horário.
 */
export function formatarDataCivil(valor: Date | string | null | undefined): string | null {
  if (!valor) {
    return null;
  }
  if (typeof valor === 'string') {
    const limpa = valor.trim();
    if (!limpa) return null;
    if (/^\d{4}-\d{2}-\d{2}$/.test(limpa)) {
      return limpa;
    }
    const parsed = new Date(limpa);
    if (Number.isNaN(parsed.getTime())) return null;
    return formatarDataLocal(parsed);
  }
  if (Number.isNaN(valor.getTime())) {
    return null;
  }
  return formatarDataLocal(valor);
}

function formatarDataLocal(data: Date): string {
  const ano = data.getFullYear();
  const mes = String(data.getMonth() + 1).padStart(2, '0');
  const dia = String(data.getDate()).padStart(2, '0');
  return `${ano}-${mes}-${dia}`;
}

export function hojeCivil(): string {
  return formatarDataLocal(new Date());
}

/**
 * Calcula a diferença em dias inteiros entre duas datas civis YYYY-MM-DD
 * sem influência de horário de verão ou fuso horário.
 */
export function calcularDiasEntreDatasCivis(inicio: string | null | undefined, fim: string | null | undefined): number {
  if (!inicio || !fim) return 0;
  const matchIni = /^(\d{4})-(\d{2})-(\d{2})$/.exec(inicio);
  const matchFim = /^(\d{4})-(\d{2})-(\d{2})$/.exec(fim);
  if (!matchIni || !matchFim) return 0;

  const utcIni = Date.UTC(Number(matchIni[1]), Number(matchIni[2]) - 1, Number(matchIni[3]));
  const utcFim = Date.UTC(Number(matchFim[1]), Number(matchFim[2]) - 1, Number(matchFim[3]));
  const diffDias = Math.round((utcFim - utcIni) / 86_400_000);
  return diffDias;
}

export function formatarDataBR(dataCivil: string | null | undefined): string {
  if (!dataCivil) return '—';
  const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(dataCivil);
  if (!match) return dataCivil;
  return `${match[3]}/${match[2]}/${match[1]}`;
}
