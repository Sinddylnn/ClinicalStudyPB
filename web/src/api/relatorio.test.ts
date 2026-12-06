import { AxiosError, type AxiosResponse, type InternalAxiosRequestConfig } from 'axios';
import { describe, expect, it, vi } from 'vitest';
import { api } from './cliente';
import { ErroRequisicao, lerErroEmArquivo } from './erros';
import type { Estudo, ServicoEstudos } from './estudos';
import type { PainelEstudo, ServicoPainel } from './painel';
import { nomeDoArquivo, servicoRelatorioApi } from './relatorio';
import { criarServicoRelatorioSimulado, formatarGeracao, servicoRelatorioSimulado } from './relatorioSimulado';

// <-------------------SIMULAÇÃO DO BACKEND------------------->
// Mesmo arranjo de painel.test.ts, com cabeçalhos: o nome do arquivo vem em Content-Disposition
type Resposta = { status: number; data?: unknown; headers?: Record<string, string> };

function simularBackend(rotas: Record<string, Resposta>) {
  const chamadas: InternalAxiosRequestConfig[] = [];
  api.defaults.adapter = (config) => {
    chamadas.push(config);
    const { status, data, headers = {} } = rotas[`${config.method?.toUpperCase()} ${config.url}`] ?? { status: 404 };
    const resposta = { status, data, statusText: '', headers, config } as AxiosResponse;
    if (status >= 400) {
      return Promise.reject(new AxiosError('falha', 'ERR_BAD_RESPONSE', config, null, resposta));
    }
    return Promise.resolve(resposta);
  };
  return chamadas;
}

const PDF = new Blob(['%PDF-1.4 conteúdo'], { type: 'application/pdf' });
const erroEmArquivo = (codigo: string, mensagem: string) =>
  new Blob([JSON.stringify({ codigo, mensagem })], { type: 'application/json' });

/** Lê o PDF gerado como texto Latin-1 (um byte por caractere). */
async function lerPdf(arquivo: Blob): Promise<string> {
  const bytes = new Uint8Array(
    await new Promise<ArrayBuffer>((resolver) => {
      const leitor = new FileReader();
      leitor.onload = () => resolver(leitor.result as ArrayBuffer);
      leitor.readAsArrayBuffer(arquivo);
    }),
  );
  return Array.from(bytes, (byte) => String.fromCharCode(byte)).join('');
}

// <-------------------SERVIÇO REAL------------------->
describe('servicoRelatorioApi', () => {
  it('pede GET /estudos/{estudoId}/relatorio como arquivo e usa o nome do Content-Disposition', async () => {
    const chamadas = simularBackend({
      'GET /estudos/5/relatorio': {
        status: 200,
        data: PDF,
        headers: { 'content-disposition': 'attachment; filename="relatorio-estudo-5.pdf"' },
      },
    });

    const relatorio = await servicoRelatorioApi.gerar(5);

    expect(relatorio).toEqual({ arquivo: PDF, nomeArquivo: 'relatorio-estudo-5.pdf' });
    expect(chamadas).toHaveLength(1);
    expect(chamadas[0].responseType).toBe('blob');
    expect(chamadas[0].timeout).toBe(30_000);
  });

  it('sem Content-Disposition, usa o nome padrão e marca o arquivo como PDF', async () => {
    simularBackend({ 'GET /estudos/7/relatorio': { status: 200, data: new Blob(['%PDF-1.4']) } });

    const relatorio = await servicoRelatorioApi.gerar(7);

    expect(relatorio.nomeArquivo).toBe('relatorio-estudo-7.pdf');
    expect(relatorio.arquivo.type).toBe('application/pdf');
  });

  it('lê o erro do backend que chega como arquivo e devolve um ErroRequisicao', async () => {
    simularBackend({
      'GET /estudos/9/relatorio': {
        status: 404,
        data: erroEmArquivo('RECURSO_NAO_ENCONTRADO', 'Estudo não encontrado.'),
      },
    });

    const erro = await servicoRelatorioApi.gerar(9).catch((e: unknown) => e);

    expect(erro).toBeInstanceOf(ErroRequisicao);
    expect(erro).toMatchObject({ status: 404, codigo: 'RECURSO_NAO_ENCONTRADO', message: 'Estudo não encontrado.' });
  });

  it('com corpo de erro que não é JSON, responde como erro fora do contrato', async () => {
    simularBackend({ 'GET /estudos/9/relatorio': { status: 500, data: new Blob(['<html>falha</html>']) } });

    await expect(servicoRelatorioApi.gerar(9)).rejects.toMatchObject({ status: 500, codigo: 'ERRO_HTTP' });
  });
});

describe('nomeDoArquivo', () => {
  it('aceita o nome com ou sem aspas e cai no padrão quando não há nome', () => {
    expect(nomeDoArquivo('attachment; filename="relatorio-estudo-3.pdf"', 3)).toBe('relatorio-estudo-3.pdf');
    expect(nomeDoArquivo('attachment; filename=outro.pdf', 3)).toBe('outro.pdf');
    expect(nomeDoArquivo('attachment', 3)).toBe('relatorio-estudo-3.pdf');
    expect(nomeDoArquivo(undefined, 4)).toBe('relatorio-estudo-4.pdf');
  });
});

describe('lerErroEmArquivo', () => {
  it('ignora falhas que não são do Axios ou que não trazem arquivo', async () => {
    const semArquivo = new AxiosError('falha', 'ERR_BAD_RESPONSE', undefined, null, {
      status: 400,
      data: { codigo: 'X', mensagem: 'y' },
    } as AxiosResponse);

    await expect(lerErroEmArquivo(new Error('rede'))).resolves.toBeUndefined();
    await lerErroEmArquivo(semArquivo);
    expect(semArquivo.response?.data).toEqual({ codigo: 'X', mensagem: 'y' });
  });

  it('lê o arquivo pelo FileReader quando o Blob não tem text()', async () => {
    const arquivo = erroEmArquivo('ACESSO_NEGADO', 'Acesso negado.');
    Object.defineProperty(arquivo, 'text', { value: undefined });
    const erro = new AxiosError('falha', 'ERR_BAD_RESPONSE', undefined, null, {
      status: 403,
      data: arquivo,
    } as AxiosResponse);

    await lerErroEmArquivo(erro);

    expect(erro.response?.data).toEqual({ codigo: 'ACESSO_NEGADO', mensagem: 'Acesso negado.' });
  });

  it('com falha na leitura do arquivo, mantém o corpo e não lança erro', async () => {
    class LeitorComFalha {
      error = new Error('leitura');
      onload: (() => void) | null = null;
      onerror: (() => void) | null = null;
      readAsText() {
        this.onerror?.();
      }
    }
    vi.stubGlobal('FileReader', LeitorComFalha);
    try {
      const arquivo = new Blob(['{}'], { type: 'application/json' });
      Object.defineProperty(arquivo, 'text', { value: undefined });
      const erro = new AxiosError('falha', 'ERR_BAD_RESPONSE', undefined, null, {
        status: 500,
        data: arquivo,
      } as AxiosResponse);

      await expect(lerErroEmArquivo(erro)).resolves.toBeUndefined();
      expect(erro.response?.data).toBe(arquivo);
    } finally {
      vi.unstubAllGlobals();
    }
  });
});

// <-------------------SERVIÇO SIMULADO------------------->
const ESTUDO: Estudo = {
  id: 3,
  titulo: 'Hábitos (fase 1) e sono 😀',
  objetivo: 'Objetivo.',
  dataInicio: '2026-10-20',
  dataFim: '2026-12-20',
  limiteParticipantes: 30,
  estado: 'EXECUCAO',
  responsavelId: 2,
  coordenadorId: 3,
};

const PAINEL: PainelEstudo = {
  estudoId: 3,
  totalCandidatos: 8,
  totalIncluidos: 5,
  participantesAtivos: 4,
  participantesRetirados: 1,
  visitasRealizadas: 6,
  visitasPendentes: 2,
};

function criarDependencias() {
  const estudos = { listar: vi.fn().mockResolvedValue([ESTUDO]) } as unknown as ServicoEstudos;
  const painel: ServicoPainel = { consultar: vi.fn().mockResolvedValue(PAINEL) };
  return { estudos, painel };
}

describe('criarServicoRelatorioSimulado', () => {
  it('gera um PDF com a identificação, o estado, a data em UTC e as contagens do painel', async () => {
    const { estudos, painel } = criarDependencias();
    const servico = criarServicoRelatorioSimulado(estudos, painel, () => new Date('2026-12-04T13:05:00Z'));

    const { arquivo, nomeArquivo } = await servico.gerar(3);
    const texto = await lerPdf(arquivo);

    expect(nomeArquivo).toBe('relatorio-estudo-3.pdf');
    expect(arquivo.type).toBe('application/pdf');
    expect(texto.startsWith('%PDF-1.4')).toBe(true);
    expect(texto.trimEnd().endsWith('%%EOF')).toBe(true);
    expect(texto).toContain('(ClinicalStudyPB - Relatório do estudo)');
    expect(texto).toContain('(Identificador do estudo: 3)');
    // Parênteses escapados e emoji pelo código, como no backend
    expect(texto).toContain('(Título: Hábitos \\(fase 1\\) e sono [U+1F600])');
    expect(texto).toContain('(Estado: Execução)');
    expect(texto).toContain('(Data de geração: 04/12/2026 13:05 \\(UTC\\))');
    expect(texto).toContain('(Total de candidatos: 8)');
    expect(texto).toContain('(Total de incluídos: 5)');
    expect(texto).toContain('(Participantes ativos: 4)');
    expect(texto).toContain('(Participantes retirados: 1)');
    expect(texto).toContain('(Visitas realizadas: 6)');
    expect(texto).toContain('(Visitas pendentes: 2)');
    expect(painel.consultar).toHaveBeenCalledWith(3);
  });

  it('responde 404 para estudo fora da lista, sem consultar o painel', async () => {
    const { estudos, painel } = criarDependencias();

    await expect(criarServicoRelatorioSimulado(estudos, painel).gerar(99)).rejects.toMatchObject({
      status: 404,
      codigo: 'RECURSO_NAO_ENCONTRADO',
    });
    expect(painel.consultar).not.toHaveBeenCalled();
  });

  it('quebra o título longo em mais de uma linha, sem perder palavras', async () => {
    const { painel } = criarDependencias();
    const titulo = `${'Acompanhamento '.repeat(8)}final`;
    const estudos = { listar: vi.fn().mockResolvedValue([{ ...ESTUDO, titulo }]) } as unknown as ServicoEstudos;

    const texto = await lerPdf((await criarServicoRelatorioSimulado(estudos, painel).gerar(3)).arquivo);

    const linhasDoTitulo = [...texto.matchAll(/\((Título: [^)]*|Acompanhamento[^)]*)\) Tj/g)].map((m) => m[1]);
    expect(linhasDoTitulo.length).toBeGreaterThan(1);
    expect(linhasDoTitulo.join(' ')).toBe(`Título: ${titulo}`);
  });

  it('usa os estudos e o painel simulados das outras telas', async () => {
    const { arquivo } = await servicoRelatorioSimulado.gerar(3);
    expect(await lerPdf(arquivo)).toContain('(Identificador do estudo: 3)');
  });
});

describe('formatarGeracao', () => {
  it('formata em UTC com dois dígitos', () => {
    expect(formatarGeracao(new Date('2026-01-05T03:07:00Z'))).toBe('05/01/2026 03:07 (UTC)');
  });
});
