import React from 'react';
import { fireEvent, render, screen, waitFor } from '@testing-library/react-native';
import EstudoDetalheScreen from '../../app/(tabs)/estudos/[id]';
import {
  listarEstudos,
  listarHistoricoVisitas,
  listarProximasVisitas,
  pedirRetirada,
} from '../../services/participanteService';
import type { EstudoParticipante, VisitaParticipante } from '../../services/participanteService';

jest.mock('expo-font', () => ({
  useFonts: () => [true, null],
  isLoaded: () => true,
  loadAsync: jest.fn(),
}));

jest.mock('expo-router', () => {
  const { useEffect } = require('react');
  return {
    useFocusEffect: (efeito: () => void) => useEffect(efeito, [efeito]),
    useLocalSearchParams: () => ({ id: '1' }),
    router: { back: jest.fn(), push: jest.fn() },
  };
});

jest.mock('../../services/participanteService', () => ({
  listarEstudos: jest.fn(),
  listarProximasVisitas: jest.fn(),
  listarHistoricoVisitas: jest.fn(),
  pedirRetirada: jest.fn(),
}));

const estudosMock = listarEstudos as jest.MockedFunction<typeof listarEstudos>;
const proximasMock = listarProximasVisitas as jest.MockedFunction<typeof listarProximasVisitas>;
const historicoMock = listarHistoricoVisitas as jest.MockedFunction<typeof listarHistoricoVisitas>;
const retiradaMock = pedirRetirada as jest.MockedFunction<typeof pedirRetirada>;

const ATIVO: EstudoParticipante = {
  estudoId: 1,
  titulo: 'Acompanhamento de hábitos',
  objetivo: 'Acompanhar hábitos de sono, alimentação e atividade física de adultos durante dois meses.',
  estado: 'EXECUCAO',
  dataInicio: '2026-10-20',
  dataFim: '2026-12-20',
  situacaoParticipacao: 'ATIVA',
  dataInclusao: '2026-10-28',
  dataRetirada: null,
  solicitacoesRetirada: [],
};

const PEDIDO_PENDENTE = { id: 3, situacao: 'PENDENTE' as const, solicitadaEm: '2026-12-05T15:00:00Z' };

const V1: VisitaParticipante = {
  id: 1, estudoTitulo: 'Acompanhamento de hábitos', titulo: 'Visita 1 • Inicial',
  dataHora: '2026-10-28T12:00:00Z', situacao: 'REALIZADA',
};
const V2: VisitaParticipante = {
  id: 2, estudoTitulo: 'Acompanhamento de hábitos', titulo: 'Visita 2 • Acompanhamento',
  dataHora: '2026-11-05T12:00:00Z', situacao: 'AGENDADA',
};

describe('Detalhe do estudo', () => {
  beforeEach(() => {
    estudosMock.mockReset();
    proximasMock.mockReset();
    historicoMock.mockReset();
    retiradaMock.mockReset();
    estudosMock.mockResolvedValue([ATIVO]);
    proximasMock.mockResolvedValue([V2]);
    historicoMock.mockResolvedValue([V1]);
    retiradaMock.mockResolvedValue(undefined);
  });

  it('mostra o estudo ativo com objetivo, período e as visitas em ordem', async () => {
    await render(<EstudoDetalheScreen />);

    expect(await screen.findByText('Participação ativa desde 28/10/2026')).toBeTruthy();
    expect(screen.getByText('Objetivo')).toBeTruthy();
    expect(screen.getByText('Período: 20/10/2026 a 20/12/2026')).toBeTruthy();
    expect(screen.getByText('Visitas deste estudo')).toBeTruthy();
    expect(screen.getAllByTestId('linha-visita')).toHaveLength(2);
    expect(screen.getByText('28/10 • 09:00')).toBeTruthy();
    expect(screen.getByText('05/11 • 09:00')).toBeTruthy();
    expect(screen.getByTestId('botao-solicitar-retirada')).toBeTruthy();
  });

  it('pede só as visitas do estudo aberto', async () => {
    await render(<EstudoDetalheScreen />);

    await screen.findByText('Objetivo');
    expect(proximasMock).toHaveBeenCalledWith(1);
    expect(historicoMock).toHaveBeenCalledWith(1);
  });

  it('mostra o estudo retirado com o histórico e sem o botão de retirada', async () => {
    estudosMock.mockResolvedValue([
      { ...ATIVO, situacaoParticipacao: 'RETIRADA', dataInclusao: '2026-10-10', dataRetirada: '2026-10-25' },
    ]);
    proximasMock.mockResolvedValue([]);
    await render(<EstudoDetalheScreen />);

    expect(await screen.findByText('Retirada registrada em 25/10/2026')).toBeTruthy();
    expect(screen.getByText('Participação: 10/10/2026 a 25/10/2026')).toBeTruthy();
    expect(screen.getByText('Histórico de visitas')).toBeTruthy();
    expect(
      screen.getByText(
        'Você saiu deste estudo. O histórico continua disponível para consulta, mas não é possível fazer novas solicitações.'
      )
    ).toBeTruthy();
    expect(screen.queryByTestId('botao-solicitar-retirada')).toBeNull();
  });

  it('mostra o pedido pendente e esconde o botão de retirada', async () => {
    estudosMock.mockResolvedValue([{ ...ATIVO, solicitacoesRetirada: [PEDIDO_PENDENTE] }]);
    await render(<EstudoDetalheScreen />);

    expect(await screen.findByText('Pedido de retirada')).toBeTruthy();
    expect(screen.getByText('Pendente')).toBeTruthy();
    expect(screen.getByText('Pedido feito em 05/12/2026 • 12:00')).toBeTruthy();
    expect(screen.queryByTestId('botao-solicitar-retirada')).toBeNull();
  });

  it('mostra o motivo no pedido pendente quando ele foi informado', async () => {
    estudosMock.mockResolvedValue([
      { ...ATIVO, solicitacoesRetirada: [{ ...PEDIDO_PENDENTE, motivo: 'Mudei de cidade' }] },
    ]);
    await render(<EstudoDetalheScreen />);

    expect(await screen.findByText('Motivo: Mudei de cidade')).toBeTruthy();
  });

  it('pede a confirmação antes de enviar e não envia ao voltar', async () => {
    await render(<EstudoDetalheScreen />);

    await fireEvent.press(await screen.findByTestId('botao-solicitar-retirada'));
    expect(await screen.findByText('Solicitar retirada do estudo?')).toBeTruthy();

    await fireEvent.press(screen.getByTestId('botao-voltar-retirada'));

    expect(screen.queryByText('Solicitar retirada do estudo?')).toBeNull();
    expect(retiradaMock).not.toHaveBeenCalled();
  });

  it('envia o motivo digitado junto com o pedido de retirada', async () => {
    estudosMock
      .mockResolvedValueOnce([ATIVO])
      .mockResolvedValueOnce([{ ...ATIVO, solicitacoesRetirada: [PEDIDO_PENDENTE] }]);
    await render(<EstudoDetalheScreen />);

    await fireEvent.press(await screen.findByTestId('botao-solicitar-retirada'));
    expect(await screen.findByText('Motivo (opcional)')).toBeTruthy();
    await fireEvent.changeText(screen.getByTestId('campo-motivo-retirada'), '  Mudei de cidade  ');
    await fireEvent.press(screen.getByTestId('botao-confirmar-retirada'));

    await waitFor(() => expect(retiradaMock).toHaveBeenCalledWith(1, 'Mudei de cidade'));
  });

  it('envia o pedido ao confirmar e passa a mostrar o pedido pendente', async () => {
    estudosMock
      .mockResolvedValueOnce([ATIVO])
      .mockResolvedValueOnce([{ ...ATIVO, solicitacoesRetirada: [PEDIDO_PENDENTE] }]);
    await render(<EstudoDetalheScreen />);

    await fireEvent.press(await screen.findByTestId('botao-solicitar-retirada'));
    await fireEvent.press(await screen.findByTestId('botao-confirmar-retirada'));

    await waitFor(() => expect(retiradaMock).toHaveBeenCalledWith(1, undefined));
    expect(await screen.findByText('Pedido de retirada')).toBeTruthy();
    expect(screen.queryByText('Solicitar retirada do estudo?')).toBeNull();
    expect(screen.queryByTestId('botao-solicitar-retirada')).toBeNull();
  });

  it('mostra a mensagem quando já existe um pedido pendente (409)', async () => {
    retiradaMock.mockRejectedValue(
      Object.assign(new Error('falha'), { status: 409, codigo: 'SOLICITACAO_JA_PENDENTE' })
    );
    await render(<EstudoDetalheScreen />);

    await fireEvent.press(await screen.findByTestId('botao-solicitar-retirada'));
    await fireEvent.press(await screen.findByTestId('botao-confirmar-retirada'));

    expect(
      await screen.findByText('Já existe um pedido de retirada pendente para este estudo.')
    ).toBeTruthy();
    expect(screen.getByTestId('botao-confirmar-retirada')).toBeTruthy();
  });

  it('mostra o aviso genérico quando o pedido falha por outro motivo', async () => {
    retiradaMock.mockRejectedValue(new Error('rede'));
    await render(<EstudoDetalheScreen />);

    await fireEvent.press(await screen.findByTestId('botao-solicitar-retirada'));
    await fireEvent.press(await screen.findByTestId('botao-confirmar-retirada'));

    expect(
      await screen.findByText('Não foi possível enviar o pedido. Tente novamente.')
    ).toBeTruthy();
  });

  it('avisa quando o estudo não está mais na lista do participante', async () => {
    estudosMock.mockResolvedValue([]);
    await render(<EstudoDetalheScreen />);

    expect(await screen.findByText('Este estudo não está mais disponível.')).toBeTruthy();
  });

  it('mostra o aviso quando o carregamento falha', async () => {
    estudosMock.mockRejectedValue(new Error('falha'));
    await render(<EstudoDetalheScreen />);

    expect(
      await screen.findByText('Não foi possível carregar o estudo. Tente novamente.')
    ).toBeTruthy();
  });

    it('converte as datas de inclusão e retirada (instantes UTC) para o dia de Recife', async () => {
    estudosMock.mockResolvedValue([
      {
        ...ATIVO,
        situacaoParticipacao: 'RETIRADA',
        dataInclusao: '2026-10-10T02:00:00Z', // 09/10 23:00 em Recife
        dataRetirada: '2026-10-26T01:30:00Z', // 25/10 22:30 em Recife
      },
    ]);
    proximasMock.mockResolvedValue([]);
    await render(<EstudoDetalheScreen />);

    expect(await screen.findByText('Retirada registrada em 25/10/2026')).toBeTruthy();
    expect(screen.getByText('Participação: 09/10/2026 a 25/10/2026')).toBeTruthy();
  });
});