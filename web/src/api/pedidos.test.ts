import { AxiosError, type AxiosResponse, type InternalAxiosRequestConfig } from 'axios';
import { beforeEach, describe, expect, it } from 'vitest';
import { api, descartarTokenCsrf, registrarTratadoresSessao } from './cliente';
import { ErroRequisicao } from './erros';
import { servicoPedidos, servicoPedidosApi, type SolicitacaoReagendamento, type SolicitacaoRetirada } from './pedidos';
import { servicoPedidosSimulado } from './pedidosSimulado';

// <-------------------SIMULAÇÃO DO BACKEND------------------->
// Mesmo arranjo de acompanhamento.test.ts: cada teste define como o "backend" responde
type Resposta = { status: number; data?: unknown };

function simularBackend(rotas: Record<string, Resposta>) {
  const chamadas: InternalAxiosRequestConfig[] = [];
  api.defaults.adapter = (config) => {
    chamadas.push(config);
    const { status, data } = rotas[`${config.method?.toUpperCase()} ${config.url}`] ?? { status: 404 };
    const resposta = { status, data, statusText: '', headers: {}, config } as AxiosResponse;
    if (status >= 400) {
      return Promise.reject(new AxiosError('falha', 'ERR_BAD_RESPONSE', config, null, resposta));
    }
    return Promise.resolve(resposta);
  };
  return chamadas;
}

// Exemplos do contrato (docs/api/acompanhamento-de-participantes.md), com dados fictícios
const REAGENDAMENTO: SolicitacaoReagendamento = {
  id: 601,
  visitaAgendadaId: 501,
  visitaPrevistaId: 18,
  visitaNome: 'Visita inicial',
  participacaoId: 120,
  participanteId: 45,
  participanteNome: 'Ana Participante',
  dataHoraOriginal: '2026-11-29T13:30:00Z',
  dataHoraDesejada: '2026-12-03T17:00:00Z',
  motivo: 'Consulta médica no mesmo horário',
  situacao: 'PENDENTE',
  solicitadaEm: '2026-11-28T13:30:00Z',
  respondidaPorId: null,
  encerradaEm: null,
  dataHoraAprovada: null,
  justificativaRecusa: null,
};

const RETIRADA: SolicitacaoRetirada = {
  id: 701,
  participacaoId: 120,
  participanteId: 9,
  participanteNome: 'Participante Fictício',
  motivo: 'Mudança de cidade',
  situacao: 'PENDENTE',
  solicitadaEm: '2026-11-28T13:30:00Z',
  respondidaPorId: null,
  encerradaEm: null,
};

const CSRF: Resposta = { status: 200, data: { token: 'abc', headerName: 'X-CSRF-TOKEN' } };
const REAGENDAMENTOS_URL = '/estudos/30/solicitacoes-reagendamento';
const RETIRADAS_URL = '/estudos/30/solicitacoes-retirada';

beforeEach(() => {
  descartarTokenCsrf();
  registrarTratadoresSessao({ naoAutenticado: undefined, acessoNegado: undefined });
});

describe('servicoPedidosApi', () => {
  it('usa o serviço simulado quando VITE_ACOMPANHAMENTO_API não é real', () => {
    expect(servicoPedidos).toBe(servicoPedidosSimulado);
  });

  it('listarReagendamentosPendentes: GET com situacao=PENDENTE, sem pedir o token CSRF', async () => {
    const chamadas = simularBackend({ [`GET ${REAGENDAMENTOS_URL}`]: { status: 200, data: [REAGENDAMENTO] } });

    expect(await servicoPedidosApi.listarReagendamentosPendentes(30)).toEqual([REAGENDAMENTO]);

    expect(chamadas).toHaveLength(1);
    expect(chamadas[0].params).toEqual({ situacao: 'PENDENTE' });
  });

  it('listarRetiradasPendentes: GET com situacao=PENDENTE, sem pedir o token CSRF', async () => {
    const chamadas = simularBackend({ [`GET ${RETIRADAS_URL}`]: { status: 200, data: [RETIRADA] } });

    expect(await servicoPedidosApi.listarRetiradasPendentes(30)).toEqual([RETIRADA]);

    expect(chamadas).toHaveLength(1);
    expect(chamadas[0].params).toEqual({ situacao: 'PENDENTE' });
  });

  it('aprovarReagendamento: POST .../aprovacao com a data aprovada, levando o token CSRF', async () => {
    const aprovado = { ...REAGENDAMENTO, situacao: 'APROVADA', dataHoraAprovada: '2026-12-04T17:00:00Z' };
    const chamadas = simularBackend({
      'GET /auth/csrf': CSRF,
      [`POST ${REAGENDAMENTOS_URL}/601/aprovacao`]: { status: 200, data: aprovado },
    });

    const entrada = { dataHoraAprovada: '2026-12-04T17:00:00Z' };
    expect(await servicoPedidosApi.aprovarReagendamento(30, 601, entrada)).toEqual(aprovado);

    const post = chamadas.find((c) => c.method === 'post');
    expect(JSON.parse(post?.data as string)).toEqual(entrada);
    expect(post?.headers.get('X-CSRF-TOKEN')).toBe('abc');
  });

  it('recusarReagendamento: POST .../recusa com a justificativa, levando o token CSRF', async () => {
    const recusado = { ...REAGENDAMENTO, situacao: 'RECUSADA', justificativaRecusa: 'Sem disponibilidade.' };
    const chamadas = simularBackend({
      'GET /auth/csrf': CSRF,
      [`POST ${REAGENDAMENTOS_URL}/601/recusa`]: { status: 200, data: recusado },
    });

    const entrada = { justificativaRecusa: 'Sem disponibilidade.' };
    expect(await servicoPedidosApi.recusarReagendamento(30, 601, entrada)).toEqual(recusado);

    const post = chamadas.find((c) => c.method === 'post');
    expect(JSON.parse(post?.data as string)).toEqual(entrada);
    expect(post?.headers.get('X-CSRF-TOKEN')).toBe('abc');
  });

  it('concluirRetirada: POST .../conclusao sem corpo, levando o token CSRF', async () => {
    const concluido = { ...RETIRADA, situacao: 'CONCLUIDA', respondidaPorId: 12, encerradaEm: '2026-11-28T15:00:00Z' };
    const chamadas = simularBackend({
      'GET /auth/csrf': CSRF,
      [`POST ${RETIRADAS_URL}/701/conclusao`]: { status: 200, data: concluido },
    });

    expect(await servicoPedidosApi.concluirRetirada(30, 701)).toEqual(concluido);

    const post = chamadas.find((c) => c.method === 'post');
    expect(post?.data).toBeUndefined();
    expect(post?.headers.get('X-CSRF-TOKEN')).toBe('abc');
  });

  it('repassa os erros do backend com código e mensagem', async () => {
    simularBackend({
      'GET /auth/csrf': CSRF,
      [`POST ${REAGENDAMENTOS_URL}/601/aprovacao`]: {
        status: 400,
        data: { codigo: 'SOLICITACAO_NAO_PENDENTE', mensagem: 'O pedido já foi respondido ou cancelado.' },
      },
      [`POST ${REAGENDAMENTOS_URL}/601/recusa`]: {
        status: 400,
        data: { codigo: 'JUSTIFICATIVA_RECUSA_INVALIDA', mensagem: 'A justificativa deve ter entre 1 e 500 caracteres.' },
      },
      [`GET ${RETIRADAS_URL}`]: {
        status: 404,
        data: { codigo: 'RECURSO_NAO_ENCONTRADO', mensagem: 'Estudo não encontrado.' },
      },
    });

    await expect(
      servicoPedidosApi.aprovarReagendamento(30, 601, { dataHoraAprovada: '2026-12-04T17:00:00Z' }),
    ).rejects.toMatchObject({ status: 400, codigo: 'SOLICITACAO_NAO_PENDENTE' });
    await expect(servicoPedidosApi.recusarReagendamento(30, 601, { justificativaRecusa: '' })).rejects.toMatchObject({
      codigo: 'JUSTIFICATIVA_RECUSA_INVALIDA',
      message: 'A justificativa deve ter entre 1 e 500 caracteres.',
    });
    const erro = await servicoPedidosApi.listarRetiradasPendentes(30).catch((e: unknown) => e);
    expect(erro).toBeInstanceOf(ErroRequisicao);
    expect(erro).toMatchObject({ status: 404, codigo: 'RECURSO_NAO_ENCONTRADO' });
  });
});
