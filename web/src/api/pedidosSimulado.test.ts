import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import {
  PARTICIPACOES_INICIAIS,
  REAGENDAMENTOS_INICIAIS,
  RETIRADAS_INICIAIS,
  criarMemoriaAcompanhamento,
  criarServicoAcompanhamentoSimulado,
  type ParticipacaoSimulada,
  type PedidoReagendamentoSimulado,
  type PedidoRetiradaSimulado,
  type VisitaSimulada,
} from './acompanhamentoSimulado';
import type { Estudo, ServicoEstudos } from './estudos';
import { criarServicoPedidosSimulado, servicoPedidosSimulado } from './pedidosSimulado';
import type { ServicoProtocolo } from './protocolo';

// <-------------------TESTES DO SERVIÇO DE PEDIDOS SIMULADO------------------->
async function executar<T>(promessa: Promise<T>): Promise<T> {
  const resultado = promessa.then(
    (valor) => ({ valor }),
    (erro: unknown) => ({ erro }),
  );
  await vi.runAllTimersAsync();
  const final = await resultado;
  if ('erro' in final) throw final.erro;
  return final.valor;
}

// Hoje é 30/11/2026 (12:00 em Recife). O estudo 3 está em Recrutamento, de 20/10 a 20/12; o 4, encerrado
const AGORA = '2026-11-30T15:00:00Z';
const INSTANT = /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}Z$/;

function criarEstudos(): ServicoEstudos {
  const estudos = [
    { id: 3, estado: 'RECRUTAMENTO', dataInicio: '2026-10-20', dataFim: '2026-12-20' },
    { id: 4, estado: 'ENCERRADO', dataInicio: '2026-09-01', dataFim: '2026-12-31' },
  ] as Estudo[];
  return { listar: vi.fn(() => Promise.resolve(estudos)), cadastrar: vi.fn(), alterarEstado: vi.fn() };
}

const visitaAgendada = (id: number, dataHora: string): VisitaSimulada => ({
  id,
  visitaPrevistaId: 4,
  nomeVisita: 'Visita de acompanhamento',
  dataHora,
  situacao: 'AGENDADA',
  motivo: null,
  registradoPorId: null,
  registradoEm: null,
  presencaConfirmadaEm: null,
  resultados: [],
  correcoes: [],
});

// Participação ativa no estudo encerrado e participação retirada no estudo 3, cada uma com uma visita
// ainda agendada, só para isolar as regras do estado do estudo e da participação
const NO_ENCERRADO: ParticipacaoSimulada = {
  id: 20,
  estudoId: 4,
  participanteId: 120,
  participanteNome: 'Bruno Encerrado',
  dataInclusao: '2026-10-01T12:00:00Z',
  situacao: 'ATIVA',
  visitas: [visitaAgendada(60, '2026-12-05T12:00:00Z')],
};

const RETIRADA_INCONSISTENTE: ParticipacaoSimulada = {
  id: 21,
  estudoId: 3,
  participanteId: 121,
  participanteNome: 'Joana Retirada',
  dataInclusao: '2026-10-25T12:00:00Z',
  situacao: 'RETIRADA',
  dataRetirada: '2026-11-10T12:00:00Z',
  visitas: [visitaAgendada(61, '2026-12-05T12:00:00Z')],
};

const reagendamento = (
  id: number,
  participacaoId: number,
  visitaAgendadaId: number,
  extra: Partial<PedidoReagendamentoSimulado> = {},
): PedidoReagendamentoSimulado => ({
  id,
  participacaoId,
  visitaAgendadaId,
  dataHoraOriginal: '2026-12-05T12:00:00Z',
  dataHoraDesejada: '2026-12-06T12:00:00Z',
  motivo: null,
  situacao: 'PENDENTE',
  solicitadaEm: '2026-11-20T12:00:00Z',
  respondidaPorId: null,
  encerradaEm: null,
  dataHoraAprovada: null,
  justificativaRecusa: null,
  ...extra,
});

const retirada = (id: number, participacaoId: number, extra: Partial<PedidoRetiradaSimulado> = {}): PedidoRetiradaSimulado => ({
  id,
  participacaoId,
  motivo: null,
  situacao: 'PENDENTE',
  solicitadaEm: '2026-11-20T12:00:00Z',
  respondidaPorId: null,
  encerradaEm: null,
  ...extra,
});

// Dados iniciais (Maria Souza pediu reagendamento da visita 3; João Pereira, a retirada) e pedidos
// extras: um já recusado, um de visita ausente, um no estudo encerrado e um de participação retirada
const REAGENDAMENTOS_EXTRAS = [
  reagendamento(2, 1, 5, { situacao: 'RECUSADA', solicitadaEm: '2026-11-29T12:00:00Z' }),
  reagendamento(3, 1, 2, { solicitadaEm: '2026-11-10T12:00:00Z' }),
  reagendamento(4, 20, 60),
  reagendamento(5, 21, 61, { solicitadaEm: '2026-11-05T12:00:00Z' }),
];

const RETIRADAS_EXTRAS = [retirada(2, 20), retirada(3, 21), retirada(4, 6, { situacao: 'CONCLUIDA' })];

function criar(
  reagendamentos = [...REAGENDAMENTOS_INICIAIS, ...REAGENDAMENTOS_EXTRAS],
  retiradas = [...RETIRADAS_INICIAIS, ...RETIRADAS_EXTRAS],
) {
  const memoria = criarMemoriaAcompanhamento(
    [...PARTICIPACOES_INICIAIS, NO_ENCERRADO, RETIRADA_INCONSISTENTE],
    reagendamentos,
    retiradas,
  );
  const estudos = criarEstudos();
  const protocolo = { obter: vi.fn() } as unknown as ServicoProtocolo;
  return {
    pedidos: criarServicoPedidosSimulado(estudos, memoria),
    acompanhamento: criarServicoAcompanhamentoSimulado(estudos, memoria, protocolo),
  };
}

beforeEach(() => {
  vi.useFakeTimers();
  vi.setSystemTime(new Date(AGORA));
});

afterEach(() => {
  vi.useRealTimers();
});

describe('servicoPedidosSimulado: listagem', () => {
  it('lista só os pedidos pendentes do estudo, do mais recente para o mais antigo, com os nomes', async () => {
    const { pedidos } = criar();

    const reagendamentos = await executar(pedidos.listarReagendamentosPendentes(3));
    expect(reagendamentos.map((p) => p.id)).toEqual([1, 3, 5]);
    expect(reagendamentos[0]).toEqual({
      id: 1,
      visitaAgendadaId: 3,
      visitaPrevistaId: 5,
      visitaNome: 'Visita final',
      participacaoId: 1,
      participanteId: 14,
      participanteNome: 'Maria Souza',
      dataHoraOriginal: '2026-12-10T12:00:00Z',
      dataHoraDesejada: '2026-12-12T17:00:00Z',
      motivo: 'Consulta médica no mesmo horário (fictício).',
      situacao: 'PENDENTE',
      solicitadaEm: '2026-11-28T13:30:00Z',
      respondidaPorId: null,
      encerradaEm: null,
      dataHoraAprovada: null,
      justificativaRecusa: null,
    });
    expect((await executar(pedidos.listarReagendamentosPendentes(4))).map((p) => p.id)).toEqual([4]);

    const retiradas = await executar(pedidos.listarRetiradasPendentes(3));
    expect(retiradas.map((p) => p.id)).toEqual([1, 3]);
    expect(retiradas[0]).toEqual({
      id: 1,
      participacaoId: 6,
      participanteId: 15,
      participanteNome: 'João Pereira',
      motivo: 'Mudança de cidade (fictício).',
      situacao: 'PENDENTE',
      solicitadaEm: '2026-11-29T14:00:00Z',
      respondidaPorId: null,
      encerradaEm: null,
    });
  });

  it('no empate da data do pedido, o maior id vem primeiro', async () => {
    const { pedidos } = criar([], [retirada(7, 1), retirada(8, 6)]);

    expect((await executar(pedidos.listarRetiradasPendentes(3))).map((p) => p.id)).toEqual([8, 7]);
  });

  it('responde 404 para estudo fora da sessão', async () => {
    const { pedidos } = criar();

    await expect(executar(pedidos.listarReagendamentosPendentes(9))).rejects.toMatchObject({
      status: 404,
      codigo: 'RECURSO_NAO_ENCONTRADO',
    });
    await expect(executar(pedidos.listarRetiradasPendentes(9))).rejects.toMatchObject({ status: 404 });
  });

  it('o serviço das telas traz um pedido de cada tipo no estudo de exemplo', async () => {
    const reagendamentos = await executar(servicoPedidosSimulado.listarReagendamentosPendentes(3));
    const retiradas = await executar(servicoPedidosSimulado.listarRetiradasPendentes(3));

    expect(reagendamentos.map((p) => p.participanteNome)).toEqual(['Maria Souza']);
    expect(retiradas.map((p) => p.participanteNome)).toEqual(['João Pereira']);
  });
});

describe('servicoPedidosSimulado: aprovação do reagendamento', () => {
  it('aprova e muda a data da mesma visita, sem criar outra, e o pedido não fica mais pendente', async () => {
    const { pedidos, acompanhamento } = criar();

    const aprovado = await executar(
      pedidos.aprovarReagendamento(3, 1, { dataHoraAprovada: '2026-12-11T14:00:00-03:00' }),
    );

    expect(aprovado).toMatchObject({
      id: 1,
      situacao: 'APROVADA',
      dataHoraAprovada: '2026-12-11T17:00:00Z',
      respondidaPorId: 3,
      dataHoraOriginal: '2026-12-10T12:00:00Z',
      dataHoraDesejada: '2026-12-12T17:00:00Z',
      justificativaRecusa: null,
    });
    expect(aprovado.encerradaEm).toMatch(INSTANT);

    const visitas = await executar(acompanhamento.listarVisitas(3, 1));
    expect(visitas).toHaveLength(5);
    expect(visitas.find((v) => v.id === 3)).toMatchObject({
      nomeVisita: 'Visita final',
      situacao: 'AGENDADA',
      dataHora: '2026-12-11T17:00:00Z',
      // A confirmação de presença valia para a data antiga
      presencaConfirmadaEm: null,
    });
    expect((await executar(pedidos.listarReagendamentosPendentes(3))).map((p) => p.id)).toEqual([3, 5]);

    // Uma segunda resposta ao mesmo pedido é recusada, como na concorrência do backend
    await expect(
      executar(pedidos.aprovarReagendamento(3, 1, { dataHoraAprovada: '2026-12-12T17:00:00Z' })),
    ).rejects.toMatchObject({ status: 400, codigo: 'SOLICITACAO_NAO_PENDENTE', message: 'O pedido já foi respondido ou cancelado.' });
    await expect(
      executar(pedidos.recusarReagendamento(3, 1, { justificativaRecusa: 'Ok.' })),
    ).rejects.toMatchObject({ codigo: 'SOLICITACAO_NAO_PENDENTE' });
  });

  it('confere a data antes de tudo: ausente responde VALIDACAO_INVALIDA com o erro do campo', async () => {
    const { pedidos } = criar();

    await expect(executar(pedidos.aprovarReagendamento(9, 99, { dataHoraAprovada: '' }))).rejects.toMatchObject({
      status: 400,
      codigo: 'VALIDACAO_INVALIDA',
      errosCampos: { dataHoraAprovada: 'Informe a nova data e hora.' },
    });
  });

  it('recusa dia anterior a hoje ou fora do período do estudo, no fuso de Recife', async () => {
    const { pedidos } = criar();
    const aprovar = (dataHoraAprovada: string) => executar(pedidos.aprovarReagendamento(3, 1, { dataHoraAprovada }));
    const dataInvalida = { codigo: 'DATA_VISITA_INVALIDA', message: 'A data da visita está fora do período permitido.' };

    await expect(aprovar('2026-11-29T17:00:00Z')).rejects.toMatchObject(dataInvalida);
    await expect(aprovar('2026-12-21T17:00:00Z')).rejects.toMatchObject(dataInvalida);
    // 22:00 do último dia em Recife ainda está no período, mesmo sendo 21/12 em UTC
    await expect(aprovar('2026-12-21T01:00:00Z')).resolves.toMatchObject({ situacao: 'APROVADA' });
  });

  it('responde 404 para pedido inexistente ou de outro estudo', async () => {
    const { pedidos } = criar();
    const entrada = { dataHoraAprovada: '2026-12-11T17:00:00Z' };

    await expect(executar(pedidos.aprovarReagendamento(3, 99, entrada))).rejects.toMatchObject({
      status: 404,
      message: 'Pedido de reagendamento não encontrado.',
    });
    await expect(executar(pedidos.aprovarReagendamento(3, 4, entrada))).rejects.toMatchObject({ status: 404 });
    await expect(executar(pedidos.aprovarReagendamento(9, 1, entrada))).rejects.toMatchObject({
      status: 404,
      message: 'Estudo não encontrado.',
    });
  });

  it('recusa visita que não está agendada, participação retirada e estudo encerrado', async () => {
    const { pedidos } = criar();
    const entrada = { dataHoraAprovada: '2026-12-11T17:00:00Z' };

    await expect(executar(pedidos.aprovarReagendamento(3, 3, entrada))).rejects.toMatchObject({
      codigo: 'TRANSICAO_VISITA_INVALIDA',
    });
    await expect(executar(pedidos.aprovarReagendamento(3, 5, entrada))).rejects.toMatchObject({
      codigo: 'PARTICIPACAO_INVALIDA',
    });
    await expect(executar(pedidos.aprovarReagendamento(4, 4, entrada))).rejects.toMatchObject({
      codigo: 'ESTADO_ESTUDO_INVALIDO',
    });
  });
});

describe('servicoPedidosSimulado: recusa do reagendamento', () => {
  it('recusa com a justificativa aparada, sem mudar a data da visita', async () => {
    const { pedidos, acompanhamento } = criar();

    const recusado = await executar(
      pedidos.recusarReagendamento(3, 1, { justificativaRecusa: '  Sem disponibilidade na data.  ' }),
    );

    expect(recusado).toMatchObject({
      situacao: 'RECUSADA',
      justificativaRecusa: 'Sem disponibilidade na data.',
      respondidaPorId: 3,
      dataHoraAprovada: null,
    });
    expect(recusado.encerradaEm).toMatch(INSTANT);
    const visitas = await executar(acompanhamento.listarVisitas(3, 1));
    expect(visitas.find((v) => v.id === 3)).toMatchObject({ dataHora: '2026-12-10T12:00:00Z', situacao: 'AGENDADA' });
  });

  it('exige justificativa de 1 a 500 caracteres depois de aparar, depois das regras do pedido', async () => {
    const { pedidos } = criar();
    const invalida = {
      status: 400,
      codigo: 'JUSTIFICATIVA_RECUSA_INVALIDA',
      message: 'A justificativa deve ter entre 1 e 500 caracteres.',
    };

    await expect(executar(pedidos.recusarReagendamento(3, 1, { justificativaRecusa: '   ' }))).rejects.toMatchObject(invalida);
    await expect(
      executar(pedidos.recusarReagendamento(3, 1, { justificativaRecusa: 'a'.repeat(501) })),
    ).rejects.toMatchObject(invalida);
    await expect(
      executar(pedidos.recusarReagendamento(3, 1, { justificativaRecusa: undefined as unknown as string })),
    ).rejects.toMatchObject(invalida);
    // Pedido já encerrado: o backend confere a situação antes da justificativa
    await expect(executar(pedidos.recusarReagendamento(3, 2, { justificativaRecusa: '' }))).rejects.toMatchObject({
      codigo: 'SOLICITACAO_NAO_PENDENTE',
    });
    await expect(
      executar(pedidos.recusarReagendamento(3, 1, { justificativaRecusa: ` ${'a'.repeat(500)} ` })),
    ).resolves.toMatchObject({ situacao: 'RECUSADA' });
  });
});

describe('servicoPedidosSimulado: conclusão da retirada', () => {
  it('conclui pela retirada do RF16: participação retirada, visitas agendadas canceladas e histórico', async () => {
    const { pedidos, acompanhamento } = criar();

    const concluido = await executar(pedidos.concluirRetirada(3, 1));

    expect(concluido).toMatchObject({ id: 1, situacao: 'CONCLUIDA', respondidaPorId: 3, participanteNome: 'João Pereira' });
    expect(concluido.encerradaEm).toMatch(INSTANT);
    const participacoes = await executar(acompanhamento.listarParticipacoes(3));
    expect(participacoes.find((p) => p.id === 6)).toMatchObject({ situacao: 'RETIRADA', dataRetirada: concluido.encerradaEm });

    const { itens } = await executar(acompanhamento.obterHistorico(3, 6));
    expect(itens.map((i) => (i.tipo === 'VISITA' ? i.situacao : i.tipo))).toEqual(['REALIZADA', 'CANCELADA', 'RETIRADA']);
    expect(itens[1]).toMatchObject({ motivo: 'Retirada do participante', registradoPorId: 3 });
    expect(itens[2]).toMatchObject({ motivo: 'Mudança de cidade (fictício).', retiradaPorNome: 'Carlos Coordenador' });

    expect((await executar(pedidos.listarRetiradasPendentes(3))).map((p) => p.id)).toEqual([3]);
    await expect(executar(pedidos.concluirRetirada(3, 1))).rejects.toMatchObject({
      status: 400,
      codigo: 'SOLICITACAO_NAO_PENDENTE',
      message: 'O pedido já foi concluído.',
    });
  });

  it('sem motivo no pedido, grava o texto automático e cancela os reagendamentos pendentes do participante', async () => {
    const { pedidos, acompanhamento } = criar(REAGENDAMENTOS_INICIAIS, [retirada(9, 1)]);

    await executar(pedidos.concluirRetirada(3, 9));

    const { itens } = await executar(acompanhamento.obterHistorico(3, 1));
    expect(itens.at(-1)).toMatchObject({ tipo: 'RETIRADA', motivo: 'Retirada voluntária solicitada pelo participante' });
    expect(await executar(pedidos.listarReagendamentosPendentes(3))).toEqual([]);
    await expect(
      executar(pedidos.aprovarReagendamento(3, 1, { dataHoraAprovada: '2026-12-11T17:00:00Z' })),
    ).rejects.toMatchObject({ codigo: 'SOLICITACAO_NAO_PENDENTE' });
  });

  it('recusa pedido de outro estudo, estudo encerrado e participação já retirada', async () => {
    const { pedidos } = criar();

    await expect(executar(pedidos.concluirRetirada(3, 2))).rejects.toMatchObject({
      status: 404,
      message: 'Pedido de retirada não encontrado.',
    });
    await expect(executar(pedidos.concluirRetirada(3, 99))).rejects.toMatchObject({ status: 404 });
    await expect(executar(pedidos.concluirRetirada(4, 2))).rejects.toMatchObject({ codigo: 'ESTADO_ESTUDO_INVALIDO' });
    await expect(executar(pedidos.concluirRetirada(3, 3))).rejects.toMatchObject({
      codigo: 'PARTICIPACAO_JA_RETIRADA',
      message: 'A participação já foi retirada.',
    });
    await expect(executar(pedidos.concluirRetirada(3, 4))).rejects.toMatchObject({ codigo: 'SOLICITACAO_NAO_PENDENTE' });
  });
});

describe('servicoPedidosSimulado: retirada direta (RF16)', () => {
  it('a retirada pela lista conclui o pedido de retirada e cancela os reagendamentos pendentes', async () => {
    const { pedidos, acompanhamento } = criar(REAGENDAMENTOS_INICIAIS, [retirada(9, 1)]);

    await executar(acompanhamento.retirarParticipante(3, 1, { motivo: 'Registrada pelo coordenador.' }));

    expect(await executar(pedidos.listarRetiradasPendentes(3))).toEqual([]);
    expect(await executar(pedidos.listarReagendamentosPendentes(3))).toEqual([]);
    await expect(executar(pedidos.concluirRetirada(3, 9))).rejects.toMatchObject({ codigo: 'SOLICITACAO_NAO_PENDENTE' });
    // O motivo da retirada direta é o do coordenador, não o do pedido
    const { itens } = await executar(acompanhamento.obterHistorico(3, 1));
    expect(itens.at(-1)).toMatchObject({ tipo: 'RETIRADA', motivo: 'Registrada pelo coordenador.' });
  });
});
