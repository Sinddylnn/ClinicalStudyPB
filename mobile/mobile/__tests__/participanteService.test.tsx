import { requisitarAlteracao } from '../../services/authService';
import { confirmarPresenca } from '../../services/participanteService';

// Nenhum teste vai à rede: a requisição autenticada é simulada
jest.mock('../../services/authService', () => ({
  requisitar: jest.fn(),
  requisitarAlteracao: jest.fn(),
}));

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