import React from 'react';
import { fireEvent, render, screen, waitFor } from '@testing-library/react-native';
import VisitasScreen from '../../app/(tabs)/visitas';
import {
  confirmarPresenca,
  listarHistoricoVisitas,
  listarProximasVisitas,
  pedirReagendamento,
} from '../../services/participanteService';
import type { PedidoReagendamento, VisitaParticipante } from '../../services/participanteService';

// Fontes não existem no ambiente de teste (mesmo mock dos outros testes)
jest.mock('expo-font', () => ({
  useFonts: () => [true, null],
  isLoaded: () => true,
  loadAsync: jest.fn(),
}));

// A tela usa useFocusEffect, que exige um navegador: aqui ele roda uma vez ao montar
jest.mock('expo-router', () => {
  const { useEffect } = require('react');
  return { useFocusEffect: (efeito: () => void) => useEffect(efeito, [efeito]) };
});

// Nenhum teste vai à rede: o serviço é simulado
jest.mock('../../services/participanteService', () => ({
  listarProximasVisitas: jest.fn(),
  listarHistoricoVisitas: jest.fn(),
  confirmarPresenca: jest.fn(),
  pedirReagendamento: jest.fn(),
}));

const proximasMock = listarProximasVisitas as jest.MockedFunction<typeof listarProximasVisitas>;
const historicoMock = listarHistoricoVisitas as jest.MockedFunction<typeof listarHistoricoVisitas>;
const confirmarMock = confirmarPresenca as jest.MockedFunction<typeof confirmarPresenca>;
const pedirMock = pedirReagendamento as jest.MockedFunction<typeof pedirReagendamento>;

const PROXIMA_1: VisitaParticipante = {
  id: 10,
  estudoTitulo: 'Acompanhamento de hábitos',
  titulo: 'Visita 2 • Acompanhamento',
  dataHora: '2026-11-05T12:00:00Z', // 09:00 em Recife
  situacao: 'AGENDADA',
};

const PROXIMA_2: VisitaParticipante = {
  id: 11,
  estudoTitulo: 'Acompanhamento de hábitos',
  titulo: 'Visita 3 • Encerramento',
  dataHora: '2026-12-03T12:00:00Z', // 09:00 em Recife
  situacao: 'AGENDADA',
};

const HISTORICO: VisitaParticipante[] = [
  { id: 1, estudoTitulo: 'Acompanhamento de hábitos', titulo: 'Visita 1 • Inicial', dataHora: '2026-10-28T12:00:00Z', situacao: 'REALIZADA' },
  { id: 2, estudoTitulo: 'Piloto de hábitos alimentares', titulo: 'Visita 3', dataHora: '2026-10-28T17:00:00Z', situacao: 'CANCELADA' },
  { id: 3, estudoTitulo: 'Piloto de hábitos alimentares', titulo: 'Visita 2', dataHora: '2026-10-21T17:00:00Z', situacao: 'AUSENTE' },
  { id: 4, estudoTitulo: 'Piloto de hábitos alimentares', titulo: 'Visita 1 • Inicial', dataHora: '2026-10-14T17:00:00Z', situacao: 'REALIZADA' },
];

// Datas relativas a agora: o teste não depende do dia em que roda
const UM_DIA = 24 * 60 * 60 * 1000;
const FUTURA = new Date(Date.now() + 3 * UM_DIA).toISOString();
const PASSADA = new Date(Date.now() - UM_DIA).toISOString();

describe('Tela de visitas do participante', () => {
  beforeEach(() => {
    proximasMock.mockReset();
    historicoMock.mockReset();
    historicoMock.mockResolvedValue([]);
  });

  it('exibe as próximas visitas com a data formatada', async () => {
    proximasMock.mockResolvedValue([PROXIMA_1, PROXIMA_2]);
    await render(<VisitasScreen />);

    expect(await screen.findByText('Visita 2 • Acompanhamento')).toBeTruthy();
    expect(screen.getByText('Quinta, 05/11/2026 • 09:00')).toBeTruthy();
    expect(screen.getByText('Visita 3 • Encerramento')).toBeTruthy();
    expect(screen.getByText('Quinta, 03/12/2026 • 09:00')).toBeTruthy();
    expect(screen.getAllByText('Agendada')).toHaveLength(2);
  });

  it('exibe os botões em todas as próximas visitas futuras', async () => {
    proximasMock.mockResolvedValue([
      { ...PROXIMA_1, dataHora: FUTURA },
      { ...PROXIMA_2, dataHora: FUTURA },
    ]);
    await render(<VisitasScreen />);

    await screen.findByText('Visita 2 • Acompanhamento');
    expect(screen.getAllByText('Confirmar presença')).toHaveLength(2);
    expect(screen.getAllByText('Pedir reagendamento')).toHaveLength(2);
  });

  it('converte o horário para America/Recife sem mudar o dia', async () => {
    // 01:30 UTC de 06/11 é 22:30 de 05/11 em Recife (UTC-3)
    proximasMock.mockResolvedValue([{ ...PROXIMA_1, dataHora: '2026-11-06T01:30:00Z' }]);
    await render(<VisitasScreen />);

    expect(await screen.findByText('Quinta, 05/11/2026 • 22:30')).toBeTruthy();
  });

  it('exibe a mensagem quando não há próximas visitas', async () => {
    proximasMock.mockResolvedValue([]);
    await render(<VisitasScreen />);

    expect(await screen.findByText('Você não tem visitas agendadas.')).toBeTruthy();
    expect(screen.queryByTestId('cartao-visita')).toBeNull();
  });

  it('exibe o histórico com o resumo de comparecimento', async () => {
    proximasMock.mockResolvedValue([]);
    historicoMock.mockResolvedValue(HISTORICO);
    await render(<VisitasScreen />);

    await screen.findByText('Você não tem visitas agendadas.');
    await fireEvent.press(screen.getByText('Histórico'));

    expect(await screen.findByText('2 realizadas')).toBeTruthy();
    expect(screen.getByText('1 ausência')).toBeTruthy();
    expect(screen.getByText('1 cancelada')).toBeTruthy();
    expect(screen.getAllByTestId('cartao-visita')).toHaveLength(4);
    expect(screen.getByText('28/10/2026 • 09:00')).toBeTruthy();
    expect(screen.queryByText('Confirmar presença')).toBeNull();
  });

  it('exibe a mensagem quando não há histórico', async () => {
    proximasMock.mockResolvedValue([PROXIMA_1]);
    await render(<VisitasScreen />);

    await screen.findByText('Visita 2 • Acompanhamento');
    await fireEvent.press(screen.getByText('Histórico'));

    expect(await screen.findByText('Você ainda não tem histórico de visitas.')).toBeTruthy();
  });

  it('exibe o aviso de erro quando a API falha', async () => {
    proximasMock.mockRejectedValue(new Error('falha'));
    await render(<VisitasScreen />);

    expect(
      await screen.findByText('Não foi possível carregar suas visitas. Tente novamente.')
    ).toBeTruthy();
  });

  it('exibe o carregamento enquanto as listas não chegam', async () => {
    proximasMock.mockReturnValue(new Promise<VisitaParticipante[]>(() => {}));
    await render(<VisitasScreen />);

    expect(await screen.findByText('Carregando suas visitas...')).toBeTruthy();
  });
});

describe('Confirmação de presença', () => {
  const FUTURA_AGENDADA: VisitaParticipante = {
    ...PROXIMA_1,
    dataHora: FUTURA,
    presencaConfirmadaEm: null,
  };

  beforeEach(() => {
    proximasMock.mockReset();
    historicoMock.mockReset();
    confirmarMock.mockReset();
    historicoMock.mockResolvedValue([]);
    confirmarMock.mockResolvedValue(undefined);
  });

  it('mostra o botão Confirmar presença na próxima visita futura', async () => {
    proximasMock.mockResolvedValue([FUTURA_AGENDADA]);
    await render(<VisitasScreen />);

    expect(await screen.findByTestId('botao-confirmar-presenca')).toBeTruthy();
    expect(screen.getByText('Agendada')).toBeTruthy();
  });

  it('não mostra o botão quando a visita já passou', async () => {
    proximasMock.mockResolvedValue([{ ...FUTURA_AGENDADA, dataHora: PASSADA }]);
    await render(<VisitasScreen />);

    await screen.findByText('Visita 2 • Acompanhamento');
    expect(screen.queryByTestId('botao-confirmar-presenca')).toBeNull();
  });

  it('confirma a presença e troca a pílula Agendada por Confirmada', async () => {
    proximasMock
      .mockResolvedValueOnce([FUTURA_AGENDADA])
      .mockResolvedValueOnce([
        { ...FUTURA_AGENDADA, presencaConfirmadaEm: new Date().toISOString() },
      ]);
    await render(<VisitasScreen />);

    await fireEvent.press(await screen.findByTestId('botao-confirmar-presenca'));

    await waitFor(() => expect(confirmarMock).toHaveBeenCalledWith(10));
    expect(await screen.findByText('Confirmada')).toBeTruthy();
    expect(screen.queryByText('Agendada')).toBeNull();
    expect(screen.queryByTestId('botao-confirmar-presenca')).toBeNull();
    expect(screen.getByText('Pedir reagendamento')).toBeTruthy();
  });

  it('mostra Confirmada, sem o botão, quando a visita já vem confirmada', async () => {
    proximasMock.mockResolvedValue([
      { ...FUTURA_AGENDADA, presencaConfirmadaEm: new Date().toISOString() },
    ]);
    await render(<VisitasScreen />);

    expect(await screen.findByText('Confirmada')).toBeTruthy();
    expect(screen.queryByTestId('botao-confirmar-presenca')).toBeNull();
  });

  it('mostra o botão só na visita ainda não confirmada quando há duas', async () => {
    proximasMock.mockResolvedValue([
      { ...FUTURA_AGENDADA, presencaConfirmadaEm: new Date().toISOString() },
      { ...PROXIMA_2, dataHora: FUTURA, presencaConfirmadaEm: null },
    ]);
    await render(<VisitasScreen />);

    expect(await screen.findByText('Confirmada')).toBeTruthy();
    expect(screen.getByText('Agendada')).toBeTruthy();
    expect(screen.getAllByTestId('botao-confirmar-presenca')).toHaveLength(1);
  });

  it('não mostra nenhum botão de ação em visita que já passou', async () => {
    proximasMock.mockResolvedValue([{ ...FUTURA_AGENDADA, dataHora: PASSADA }]);
    await render(<VisitasScreen />);

    await screen.findByText('Visita 2 • Acompanhamento');
    expect(screen.queryByText('Pedir reagendamento')).toBeNull();
  });

  it('mostra o aviso e mantém a visita Agendada quando a confirmação falha', async () => {
    proximasMock.mockResolvedValue([FUTURA_AGENDADA]);
    confirmarMock.mockRejectedValue(new Error('falha'));
    await render(<VisitasScreen />);

    await fireEvent.press(await screen.findByTestId('botao-confirmar-presenca'));

    expect(
      await screen.findByText('Não foi possível confirmar a presença. Tente novamente.')
    ).toBeTruthy();
    expect(screen.getByText('Agendada')).toBeTruthy();
    expect(screen.getByTestId('botao-confirmar-presenca')).toBeTruthy();
  });

  it.each<[string | undefined, number, string]>([
    ['PARTICIPACAO_INVALIDA', 400, 'Sua participação neste estudo não está ativa.'],
    ['ESTADO_ESTUDO_INVALIDO', 400, 'Este estudo não está em andamento.'],
    ['TRANSICAO_VISITA_INVALIDA', 400, 'Esta visita não pode mais ser confirmada.'],
    [undefined, 404, 'Esta visita não está mais disponível.'],
  ])('mostra a mensagem do erro %s (status %s) da confirmação', async (codigo, status, mensagem) => {
    proximasMock.mockResolvedValue([FUTURA_AGENDADA]);
    confirmarMock.mockRejectedValue(Object.assign(new Error('falha'), { status, codigo }));
    await render(<VisitasScreen />);

    await fireEvent.press(await screen.findByTestId('botao-confirmar-presenca'));

    expect(await screen.findByText(mensagem)).toBeTruthy();
  });
});

describe('Pedido de reagendamento', () => {
  const VISITA: VisitaParticipante = {
    ...PROXIMA_1,
    dataHora: FUTURA,
    presencaConfirmadaEm: null,
    pedidoReagendamento: null,
  };

  const pedido = (extra: Partial<PedidoReagendamento> = {}): PedidoReagendamento => ({
    id: 7,
    situacao: 'PENDENTE',
    dataHoraOriginal: FUTURA,
    dataHoraDesejada: '2026-12-05T17:00:00Z', // sábado, 14:00 em Recife
    motivo: null,
    solicitadaEm: '2026-11-30T12:00:00Z',
    dataHoraAprovada: null,
    justificativaRecusa: null,
    encerradaEm: null,
    ...extra,
  });

  async function abrirFormulario() {
    await fireEvent.press(await screen.findByTestId('botao-pedir-reagendamento'));
  }

  async function preencher(data: string, hora: string, motivo?: string) {
    await fireEvent.changeText(screen.getByTestId('campo-data-reagendamento'), data);
    await fireEvent.changeText(screen.getByTestId('campo-hora-reagendamento'), hora);
    if (motivo) {
      await fireEvent.changeText(screen.getByTestId('campo-motivo-reagendamento'), motivo);
    }
  }

  beforeEach(() => {
    proximasMock.mockReset();
    historicoMock.mockReset();
    pedirMock.mockReset();
    historicoMock.mockResolvedValue([]);
    pedirMock.mockResolvedValue(undefined);
  });

  it('abre o formulário ao tocar em Pedir reagendamento', async () => {
    proximasMock.mockResolvedValue([VISITA]);
    await render(<VisitasScreen />);

    await abrirFormulario();

    expect(await screen.findByText('Novo pedido de reagendamento')).toBeTruthy();
    expect(screen.getByTestId('campo-data-reagendamento')).toBeTruthy();
  });

  it('envia o pedido com a hora de Recife em UTC e mostra o pedido Pendente', async () => {
    proximasMock
      .mockResolvedValueOnce([VISITA])
      .mockResolvedValueOnce([
        { ...VISITA, pedidoReagendamento: pedido({ motivo: 'Consulta médica' }) },
      ]);
    await render(<VisitasScreen />);

    await abrirFormulario();
    await preencher('05/12/2026', '14:00', '  Consulta médica  ');
    await fireEvent.press(screen.getByTestId('botao-enviar-reagendamento'));

    await waitFor(() =>
      expect(pedirMock).toHaveBeenCalledWith(10, {
        dataHoraDesejada: '2026-12-05T17:00:00.000Z',
        motivo: 'Consulta médica',
      })
    );
    expect(await screen.findByText('Pendente')).toBeTruthy();
    expect(screen.getByText('Motivo: Consulta médica')).toBeTruthy();
    expect(screen.queryByTestId('campo-data-reagendamento')).toBeNull();
    expect(screen.queryByTestId('botao-pedir-reagendamento')).toBeNull();
  });

  it('envia o pedido sem motivo quando ele não é informado', async () => {
    proximasMock.mockResolvedValue([VISITA]);
    await render(<VisitasScreen />);

    await abrirFormulario();
    await preencher('05/12/2026', '14:00');
    await fireEvent.press(screen.getByTestId('botao-enviar-reagendamento'));

    await waitFor(() =>
      expect(pedirMock).toHaveBeenCalledWith(10, {
        dataHoraDesejada: '2026-12-05T17:00:00.000Z',
      })
    );
  });

  it('mostra o pedido pendente e esconde o botão, bloqueando um segundo pedido', async () => {
    proximasMock.mockResolvedValue([{ ...VISITA, pedidoReagendamento: pedido() }]);
    await render(<VisitasScreen />);

    expect(await screen.findByText('Pendente')).toBeTruthy();
    expect(screen.getByText('Data pedida: Sábado, 05/12/2026 • 14:00')).toBeTruthy();
    expect(screen.getByText('Aguardando resposta do coordenador.')).toBeTruthy();
    expect(screen.queryByTestId('botao-pedir-reagendamento')).toBeNull();
  });

  it('mostra a aprovação com a nova data e permite pedir de novo', async () => {
    proximasMock.mockResolvedValue([
      {
        ...VISITA,
        pedidoReagendamento: pedido({
          situacao: 'APROVADA',
          dataHoraAprovada: '2026-12-08T13:00:00Z', // terça, 10:00 em Recife
          encerradaEm: '2026-12-01T12:00:00Z',
        }),
      },
    ]);
    await render(<VisitasScreen />);

    expect(await screen.findByText('Aprovado')).toBeTruthy();
    expect(screen.getByText('Nova data aprovada: Terça, 08/12/2026 • 10:00')).toBeTruthy();
    expect(screen.getByTestId('botao-pedir-reagendamento')).toBeTruthy();
  });

  it('mostra a recusa com a justificativa do coordenador', async () => {
    proximasMock.mockResolvedValue([
      {
        ...VISITA,
        pedidoReagendamento: pedido({
          situacao: 'RECUSADA',
          justificativaRecusa: 'Sala indisponível nesse dia.',
          encerradaEm: '2026-12-01T12:00:00Z',
        }),
      },
    ]);
    await render(<VisitasScreen />);

    expect(await screen.findByText('Recusado')).toBeTruthy();
    expect(screen.getByText('Justificativa: Sala indisponível nesse dia.')).toBeTruthy();
    expect(screen.getByTestId('botao-pedir-reagendamento')).toBeTruthy();
  });

  it('mostra a mensagem da API e mantém o formulário aberto quando já há pedido pendente', async () => {
    proximasMock.mockResolvedValue([VISITA]);
    pedirMock.mockRejectedValue(
      Object.assign(new Error('falha'), { status: 409, codigo: 'SOLICITACAO_JA_PENDENTE' })
    );
    await render(<VisitasScreen />);

    await abrirFormulario();
    await preencher('05/12/2026', '14:00');
    await fireEvent.press(screen.getByTestId('botao-enviar-reagendamento'));

    expect(
      await screen.findByText('Já existe um pedido de reagendamento pendente para esta visita.')
    ).toBeTruthy();
    expect(screen.getByTestId('campo-data-reagendamento')).toBeTruthy();
  });

  it('mostra a mensagem que a API devolve quando a data não é válida', async () => {
    proximasMock.mockResolvedValue([VISITA]);
    pedirMock.mockRejectedValue(
      Object.assign(new Error('falha'), {
        status: 400,
        codigo: 'DATA_VISITA_INVALIDA',
        mensagemApi: 'A data deve estar dentro do período do estudo.',
      })
    );
    await render(<VisitasScreen />);

    await abrirFormulario();
    await preencher('05/12/2030', '14:00');
    await fireEvent.press(screen.getByTestId('botao-enviar-reagendamento'));

    expect(
      await screen.findByText('A data deve estar dentro do período do estudo.')
    ).toBeTruthy();
  });

  it('mostra o primeiro erro de validação devolvido pela API', async () => {
    proximasMock.mockResolvedValue([VISITA]);
    pedirMock.mockRejectedValue(
      Object.assign(new Error('falha'), {
        status: 400,
        codigo: 'VALIDACAO_INVALIDA',
        errosCampos: { motivo: 'O motivo deve ter no máximo 500 caracteres.' },
      })
    );
    await render(<VisitasScreen />);

    await abrirFormulario();
    await preencher('05/12/2026', '14:00');
    await fireEvent.press(screen.getByTestId('botao-enviar-reagendamento'));

    expect(
      await screen.findByText('O motivo deve ter no máximo 500 caracteres.')
    ).toBeTruthy();
  });

  it('mostra o aviso genérico quando o erro não é conhecido', async () => {
    proximasMock.mockResolvedValue([VISITA]);
    pedirMock.mockRejectedValue(new Error('rede'));
    await render(<VisitasScreen />);

    await abrirFormulario();
    await preencher('05/12/2026', '14:00');
    await fireEvent.press(screen.getByTestId('botao-enviar-reagendamento'));

    expect(
      await screen.findByText('Não foi possível enviar o pedido. Tente novamente.')
    ).toBeTruthy();
  });

  it('fecha o formulário sem enviar ao cancelar', async () => {
    proximasMock.mockResolvedValue([VISITA]);
    await render(<VisitasScreen />);

    await abrirFormulario();
    await fireEvent.press(screen.getByTestId('botao-cancelar-reagendamento'));

    expect(screen.queryByTestId('campo-data-reagendamento')).toBeNull();
    expect(pedirMock).not.toHaveBeenCalled();
  });

    it('mostra Cancelado quando o pedido foi cancelado', async () => {
    proximasMock.mockResolvedValue([
      {
        ...VISITA,
        pedidoReagendamento: pedido({
          situacao: 'CANCELADA',
          encerradaEm: '2026-12-01T12:00:00Z',
        }),
      },
    ]);
    await render(<VisitasScreen />);

    expect(await screen.findByText('Cancelado')).toBeTruthy();
    expect(screen.queryByText('Encerrado')).toBeNull();
  });
});