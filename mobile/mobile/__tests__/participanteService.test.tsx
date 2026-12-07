import { requisitar, requisitarAlteracao } from '../../services/authService';
import {
  confirmarPresenca,
  listarEstudos,
  listarProximasVisitas,
  pedirReagendamento,
  pedirRetirada,
} from '../../services/participanteService';

// Nenhum teste vai à rede: as requisições autenticadas são simuladas
jest.mock('../../services/authService', () => ({
  requisitar: jest.fn(),
  requisitarAlteracao: jest.fn(),
}));

const consultaMock = requisitar as jest.MockedFunction<typeof requisitar>;
const alteracaoMock = requisitarAlteracao as jest.MockedFunction<typeof requisitarAlteracao>;

function resposta(status: number, corpo?: object) {
  return {
    ok: status >= 200 && status < 300,
    status,
    json: async () => corpo,
  } as unknown as Response;
}

describe('Confirmação de presença (serviço)', () => {
  beforeEach(() => {
    alteracaoMock.mockReset();
  });

  it('chama o POST da visita e não falha quando a API confirma', async () => {
    alteracaoMock.mockResolvedValue(resposta(200, {}));

    await expect(confirmarPresenca(10)).resolves.toBeUndefined();
    expect(alteracaoMock).toHaveBeenCalledWith('/participante/visitas/10/confirmacao');
  });

  it('devolve o status e o código quando a API recusa', async () => {
    alteracaoMock.mockResolvedValue(
      resposta(400, { codigo: 'TRANSICAO_VISITA_INVALIDA', mensagem: 'Visita não agendada.' })
    );

    await expect(confirmarPresenca(10)).rejects.toMatchObject({
      status: 400,
      codigo: 'TRANSICAO_VISITA_INVALIDA',
    });
  });

  it('devolve só o status quando a resposta não tem JSON', async () => {
    alteracaoMock.mockResolvedValue({
      ok: false,
      status: 404,
      json: async () => {
        throw new Error('sem corpo');
      },
    } as unknown as Response);

    await expect(confirmarPresenca(10)).rejects.toMatchObject({ status: 404 });
  });
});

describe('Pedido de reagendamento (serviço)', () => {
  beforeEach(() => {
    alteracaoMock.mockReset();
  });

  it('envia a nova data e o motivo no corpo do POST', async () => {
    alteracaoMock.mockResolvedValue(resposta(201, {}));
    const pedido = { dataHoraDesejada: '2026-12-05T17:00:00.000Z', motivo: 'Consulta médica' };

    await expect(pedirReagendamento(10, pedido)).resolves.toBeUndefined();

    expect(alteracaoMock).toHaveBeenCalledWith(
      '/participante/visitas/10/reagendamentos',
      expect.objectContaining({
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(pedido),
      })
    );
  });

  it('omite o motivo do corpo quando ele não é informado', async () => {
    alteracaoMock.mockResolvedValue(resposta(201, {}));

    await pedirReagendamento(10, { dataHoraDesejada: '2026-12-05T17:00:00.000Z' });

    expect(alteracaoMock).toHaveBeenCalledWith(
      '/participante/visitas/10/reagendamentos',
      expect.objectContaining({
        body: JSON.stringify({ dataHoraDesejada: '2026-12-05T17:00:00.000Z' }),
      })
    );
  });

  it('devolve o código quando já existe um pedido pendente', async () => {
    alteracaoMock.mockResolvedValue(
      resposta(409, {
        codigo: 'SOLICITACAO_JA_PENDENTE',
        mensagem: 'Já existe um pedido de reagendamento pendente para esta visita.',
      })
    );

    await expect(
      pedirReagendamento(10, { dataHoraDesejada: '2026-12-05T17:00:00.000Z' })
    ).rejects.toMatchObject({ status: 409, codigo: 'SOLICITACAO_JA_PENDENTE' });
  });

  it('devolve a mensagem e os erros de campo quando a validação falha', async () => {
    alteracaoMock.mockResolvedValue(
      resposta(400, {
        codigo: 'VALIDACAO_INVALIDA',
        mensagem: 'Confira os campos informados.',
        errosCampos: { motivo: 'O motivo deve ter no máximo 500 caracteres.' },
      })
    );

    await expect(
      pedirReagendamento(10, { dataHoraDesejada: '2026-12-05T17:00:00.000Z' })
    ).rejects.toMatchObject({
      status: 400,
      codigo: 'VALIDACAO_INVALIDA',
      mensagemApi: 'Confira os campos informados.',
      errosCampos: { motivo: 'O motivo deve ter no máximo 500 caracteres.' },
    });
  });
});

describe('Próximas visitas (serviço)', () => {
  beforeEach(() => {
    consultaMock.mockReset();
  });

  const pedidoApi = (id: number, solicitadaEm: string) => ({
    id,
    situacao: 'PENDENTE',
    dataHoraOriginal: '2026-12-03T12:00:00Z',
    dataHoraDesejada: '2026-12-05T17:00:00Z',
    motivo: null,
    solicitadaEm,
    dataHoraAprovada: null,
    justificativaRecusa: null,
    encerradaEm: null,
  });

  it('traz a presença confirmada e o pedido de reagendamento mais recente', async () => {
    consultaMock.mockResolvedValue(
      resposta(200, [
        {
          visitaAgendadaId: 10,
          estudoId: 1,
          tituloEstudo: 'Acompanhamento de hábitos',
          nomeVisita: 'Visita 2 • Acompanhamento',
          dataHora: '2026-12-03T12:00:00Z',
          presencaConfirmadaEm: '2026-11-30T15:00:00Z',
          solicitacoesReagendamento: [
            pedidoApi(5, '2026-11-20T12:00:00Z'),
            pedidoApi(8, '2026-11-30T12:00:00Z'),
          ],
        },
      ])
    );

    const [visita] = await listarProximasVisitas();

    expect(visita.situacao).toBe('AGENDADA');
    expect(visita.estudoId).toBe(1);
    expect(visita.presencaConfirmadaEm).toBe('2026-11-30T15:00:00Z');
    expect(visita.pedidoReagendamento?.id).toBe(8);
  });

  it('deixa o pedido vazio quando a visita não tem pedidos', async () => {
    consultaMock.mockResolvedValue(
      resposta(200, [
        {
          visitaAgendadaId: 10,
          estudoId: 1,
          tituloEstudo: 'Acompanhamento de hábitos',
          nomeVisita: 'Visita 2 • Acompanhamento',
          dataHora: '2026-12-03T12:00:00Z',
          presencaConfirmadaEm: null,
          solicitacoesReagendamento: [],
        },
      ])
    );

    const [visita] = await listarProximasVisitas();

    expect(visita.pedidoReagendamento).toBeNull();
    expect(visita.presencaConfirmadaEm).toBeNull();
  });
});

describe('Retirada voluntária e detalhe do estudo (serviço)', () => {
  beforeEach(() => {
    alteracaoMock.mockReset();
    consultaMock.mockReset();
  });

  it('envia o pedido de retirada sem exigir motivo', async () => {
    alteracaoMock.mockResolvedValue(resposta(201, {}));

    await expect(pedirRetirada(7)).resolves.toBeUndefined();

    expect(alteracaoMock).toHaveBeenCalledWith(
      '/participante/estudos/7/retirada-solicitacoes',
      expect.objectContaining({ method: 'POST', body: '{}' })
    );
  });

  it('devolve o código quando já existe um pedido pendente', async () => {
    alteracaoMock.mockResolvedValue(resposta(409, { codigo: 'SOLICITACAO_JA_PENDENTE' }));

    await expect(pedirRetirada(7)).rejects.toMatchObject({
      status: 409,
      codigo: 'SOLICITACAO_JA_PENDENTE',
    });
  });

  it('completa os campos novos do estudo quando a API não os envia', async () => {
    consultaMock.mockResolvedValue(
      resposta(200, [{ estudoId: 1, titulo: 'Estudo', situacaoParticipacao: 'ATIVA' }])
    );

    const [estudo] = await listarEstudos();

    expect(estudo.dataInclusao).toBeNull();
    expect(estudo.dataRetirada).toBeNull();
    expect(estudo.solicitacoesRetirada).toEqual([]);
  });

  it('filtra as visitas pelo estudo na URL', async () => {
    consultaMock.mockResolvedValue(resposta(200, []));

    await listarProximasVisitas(7);

    expect(consultaMock).toHaveBeenCalledWith('/participante/visitas/proximas?estudoId=7');
  });
});