import { requisitar, requisitarAlteracao } from '../../services/authService';
import {
  confirmarPresenca,
  listarProximasVisitas,
  listarHistoricoVisitas,
  pedirReagendamento,
  pedirRetirada,
} from '../../services/participanteService';

import type { PedidoRetirada } from '../../services/participanteService';

// Nenhum teste vai à rede: as requisições autenticadas são simuladas
jest.mock('../../services/authService', () => ({
  requisitar: jest.fn(),
  requisitarAlteracao: jest.fn(),
}));

const consultaMock = requisitar as jest.MockedFunction<typeof requisitar>;

const alteracaoMock =
  requisitarAlteracao as jest.MockedFunction<typeof requisitarAlteracao>;

function resposta(status: number, corpo?: object) {
  return {
    ok: status >= 200 && status < 300,
    status,
    json: async () => corpo,
  } as unknown as Response;
}

// ============================================================
// Confirmação de presença
// ============================================================

describe('Confirmação de presença (serviço)', () => {
  beforeEach(() => {
    alteracaoMock.mockReset();
  });

  it('chama o POST da visita e não falha quando a API confirma', async () => {
    alteracaoMock.mockResolvedValue(resposta(200, {}));

    await expect(confirmarPresenca(10)).resolves.toBeUndefined();

    expect(alteracaoMock).toHaveBeenCalledWith(
      '/participante/visitas/10/confirmacao'
    );
  });

  it('devolve o status e o código quando a API recusa', async () => {
    alteracaoMock.mockResolvedValue(
      resposta(400, {
        codigo: 'TRANSICAO_VISITA_INVALIDA',
        mensagem: 'Visita não agendada.',
      })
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

    await expect(confirmarPresenca(10)).rejects.toMatchObject({
      status: 404,
    });
  });
});

// ============================================================
// Pedido de reagendamento
// ============================================================

describe('Pedido de reagendamento (serviço)', () => {
  beforeEach(() => {
    alteracaoMock.mockReset();
  });

  it('envia a nova data e o motivo no corpo do POST', async () => {
    alteracaoMock.mockResolvedValue(resposta(201, {}));

    const pedido = {
      dataHoraDesejada: '2026-12-05T17:00:00.000Z',
      motivo: 'Consulta médica',
    };

    await expect(
      pedirReagendamento(10, pedido)
    ).resolves.toBeUndefined();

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

    await pedirReagendamento(10, {
      dataHoraDesejada: '2026-12-05T17:00:00.000Z',
    });

    expect(alteracaoMock).toHaveBeenCalledWith(
      '/participante/visitas/10/reagendamentos',
      expect.objectContaining({
        body: JSON.stringify({
          dataHoraDesejada: '2026-12-05T17:00:00.000Z',
        }),
      })
    );
  });

  it('devolve o código quando já existe um pedido pendente', async () => {
    alteracaoMock.mockResolvedValue(
      resposta(409, {
        codigo: 'SOLICITACAO_JA_PENDENTE',
        mensagem:
          'Já existe um pedido de reagendamento pendente para esta visita.',
      })
    );

    await expect(
      pedirReagendamento(10, {
        dataHoraDesejada: '2026-12-05T17:00:00.000Z',
      })
    ).rejects.toMatchObject({
      status: 409,
      codigo: 'SOLICITACAO_JA_PENDENTE',
    });
  });

  it('devolve a mensagem e os erros de campo quando a validação falha', async () => {
    alteracaoMock.mockResolvedValue(
      resposta(400, {
        codigo: 'VALIDACAO_INVALIDA',
        mensagem: 'Confira os campos informados.',
        errosCampos: {
          motivo: 'O motivo deve ter no máximo 500 caracteres.',
        },
      })
    );

    await expect(
      pedirReagendamento(10, {
        dataHoraDesejada: '2026-12-05T17:00:00.000Z',
      })
    ).rejects.toMatchObject({
      status: 400,
      codigo: 'VALIDACAO_INVALIDA',
      mensagemApi: 'Confira os campos informados.',
      errosCampos: {
        motivo: 'O motivo deve ter no máximo 500 caracteres.',
      },
    });
  });
});

// ============================================================
// Próximas visitas
// ============================================================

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

// ============================================================
// Retirada voluntária (RF20)
// ============================================================

describe('Pedido de retirada voluntária (serviço)', () => {
  beforeEach(() => {
    alteracaoMock.mockReset();
  });

  const PEDIDO_RETIRADA: PedidoRetirada = {
    id: 15,
    situacao: 'PENDENTE',
    motivo: 'Motivos pessoais',
    solicitadaEm: '2026-12-05T18:00:00Z',
    encerradaEm: null,
  };

  it('envia o motivo no corpo do POST e retorna o pedido criado', async () => {
    alteracaoMock.mockResolvedValue(
      resposta(201, PEDIDO_RETIRADA)
    );

    const pedido = {
      motivo: 'Motivos pessoais',
    };

    await expect(
      pedirRetirada(1, pedido)
    ).resolves.toEqual(PEDIDO_RETIRADA);

    expect(alteracaoMock).toHaveBeenCalledTimes(1);

    expect(alteracaoMock).toHaveBeenCalledWith(
      '/participante/estudos/1/retirada-solicitacoes',
      expect.objectContaining({
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
        },
        body: JSON.stringify(pedido),
      })
    );
  });

  it('envia um objeto vazio quando o motivo não é informado', async () => {
    const pedidoSemMotivo: PedidoRetirada = {
      ...PEDIDO_RETIRADA,
      motivo: null,
    };

    alteracaoMock.mockResolvedValue(
      resposta(201, pedidoSemMotivo)
    );

    await expect(
      pedirRetirada(1)
    ).resolves.toEqual(pedidoSemMotivo);

    expect(alteracaoMock).toHaveBeenCalledWith(
      '/participante/estudos/1/retirada-solicitacoes',
      expect.objectContaining({
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({}),
      })
    );
  });

  it('devolve o código quando já existe uma solicitação pendente', async () => {
    alteracaoMock.mockResolvedValue(
      resposta(409, {
        codigo: 'SOLICITACAO_JA_PENDENTE',
        mensagem: 'Já existe uma solicitação de retirada pendente.',
      })
    );

    await expect(
      pedirRetirada(1)
    ).rejects.toMatchObject({
      status: 409,
      codigo: 'SOLICITACAO_JA_PENDENTE',
      mensagemApi: 'Já existe uma solicitação de retirada pendente.',
    });
  });

  it('devolve o código quando a participação é inválida', async () => {
    alteracaoMock.mockResolvedValue(
      resposta(400, {
        codigo: 'PARTICIPACAO_INVALIDA',
        mensagem: 'A participação não permite solicitar retirada.',
      })
    );

    await expect(
      pedirRetirada(1)
    ).rejects.toMatchObject({
      status: 400,
      codigo: 'PARTICIPACAO_INVALIDA',
    });
  });

  it('devolve o código quando o estado do estudo não permite retirada', async () => {
    alteracaoMock.mockResolvedValue(
      resposta(400, {
        codigo: 'ESTADO_ESTUDO_INVALIDO',
        mensagem: 'O estado do estudo não permite solicitar retirada.',
      })
    );

    await expect(
      pedirRetirada(1)
    ).rejects.toMatchObject({
      status: 400,
      codigo: 'ESTADO_ESTUDO_INVALIDO',
    });
  });

  it('devolve os erros de campo quando o motivo é inválido', async () => {
    alteracaoMock.mockResolvedValue(
      resposta(400, {
        codigo: 'VALIDACAO_INVALIDA',
        mensagem: 'Confira os campos informados.',
        errosCampos: {
          motivo: 'O motivo deve ter no máximo 500 caracteres.',
        },
      })
    );

    await expect(
      pedirRetirada(1, {
        motivo: 'a'.repeat(501),
      })
    ).rejects.toMatchObject({
      status: 400,
      codigo: 'VALIDACAO_INVALIDA',
      mensagemApi: 'Confira os campos informados.',
      errosCampos: {
        motivo: 'O motivo deve ter no máximo 500 caracteres.',
      },
    });
  });

  it('devolve o status 401 quando a sessão está expirada', async () => {
    alteracaoMock.mockResolvedValue(
      resposta(401, {})
    );

    await expect(
      pedirRetirada(1)
    ).rejects.toMatchObject({
      status: 401,
    });
  });

  it('devolve o status 403 quando o participante não possui permissão', async () => {
    alteracaoMock.mockResolvedValue(
      resposta(403, {})
    );

    await expect(
      pedirRetirada(1)
    ).rejects.toMatchObject({
      status: 403,
    });
  });

  it('devolve o status 404 quando a participação não é encontrada', async () => {
    alteracaoMock.mockResolvedValue(
      resposta(404, {})
    );

    await expect(
      pedirRetirada(999)
    ).rejects.toMatchObject({
      status: 404,
    });
  });
});

// ============================================================
// Consulta de visitas por estudo (RF20)
// ============================================================

describe('Consulta de visitas por estudo (serviço)', () => {
  beforeEach(() => {
    consultaMock.mockReset();
  });

  it('consulta as próximas visitas filtradas pelo identificador do estudo', async () => {
    consultaMock.mockResolvedValue(
      resposta(200, [
        {
          visitaAgendadaId: 10,
          estudoId: 1,
          tituloEstudo: 'Acompanhamento de hábitos',
          nomeVisita: 'Visita de acompanhamento',
          dataHora: '2026-12-10T12:00:00Z',
          situacao: 'AGENDADA',
          presencaConfirmadaEm: null,
          solicitacoesReagendamento: [],
        },
      ])
    );

    const visitas = await listarProximasVisitas(1);

    expect(consultaMock).toHaveBeenCalledWith(
      '/participante/visitas/proximas?estudoId=1'
    );

    expect(visitas).toHaveLength(1);

    expect(visitas[0]).toMatchObject({
      id: 10,
      estudoTitulo: 'Acompanhamento de hábitos',
      titulo: 'Visita de acompanhamento',
      situacao: 'AGENDADA',
    });
  });

  it('consulta o histórico filtrado pelo identificador do estudo', async () => {
    consultaMock.mockResolvedValue(
      resposta(200, [
        {
          visitaAgendadaId: 11,
          estudoId: 2,
          tituloEstudo: 'Piloto de hábitos alimentares',
          nomeVisita: 'Visita inicial',
          dataHora: '2026-11-10T12:00:00Z',
          situacao: 'REALIZADA',
          presencaConfirmadaEm: null,
          solicitacoesReagendamento: [],
        },
        {
          visitaAgendadaId: 12,
          estudoId: 2,
          tituloEstudo: 'Piloto de hábitos alimentares',
          nomeVisita: 'Visita de retorno',
          dataHora: '2026-12-10T12:00:00Z',
          situacao: 'CANCELADA',
          presencaConfirmadaEm: null,
          solicitacoesReagendamento: [],
        },
      ])
    );

    const visitas = await listarHistoricoVisitas(2);

    expect(consultaMock).toHaveBeenCalledWith(
      '/participante/visitas/historico?estudoId=2'
    );

    expect(visitas).toHaveLength(2);

    expect(visitas[0]).toMatchObject({
      id: 11,
      situacao: 'REALIZADA',
    });

    expect(visitas[1]).toMatchObject({
      id: 12,
      situacao: 'CANCELADA',
    });
  });

  it('mantém a consulta de próximas visitas sem filtro', async () => {
    consultaMock.mockResolvedValue(
      resposta(200, [])
    );

    await expect(
      listarProximasVisitas()
    ).resolves.toEqual([]);

    expect(consultaMock).toHaveBeenCalledWith(
      '/participante/visitas/proximas'
    );
  });

  it('mantém a consulta do histórico sem filtro', async () => {
    consultaMock.mockResolvedValue(
      resposta(200, [])
    );

    await expect(
      listarHistoricoVisitas()
    ).resolves.toEqual([]);

    expect(consultaMock).toHaveBeenCalledWith(
      '/participante/visitas/historico'
    );
  });
});