import React from 'react';
import { fireEvent, render, screen } from '@testing-library/react-native';
import { router } from 'expo-router';
import EstudosScreen from '../../app/(tabs)/estudos';
import { listarEstudos, listarProximasVisitas } from '../../services/participanteService';
import type { EstudoParticipante, VisitaParticipante } from '../../services/participanteService';

// Fontes não existem no ambiente de teste (mesmo mock do navegacao.test.tsx)
jest.mock('expo-font', () => ({
  useFonts: () => [true, null],
  isLoaded: () => true,
  loadAsync: jest.fn(),
}));

// A tela usa useFocusEffect, que exige um navegador: aqui ele roda uma vez ao montar
jest.mock('expo-router', () => {
  const { useEffect } = require('react');
    return {
    useFocusEffect: (efeito: () => void) => useEffect(efeito, [efeito]),
    router: { push: jest.fn() },
  };
});

// Nenhum teste vai à rede: o serviço é simulado
jest.mock('../../services/participanteService', () => ({
  listarEstudos: jest.fn(),
  listarProximasVisitas: jest.fn(),
}));

const listarEstudosMock = listarEstudos as jest.MockedFunction<typeof listarEstudos>;

const ATIVO: EstudoParticipante = {
  estudoId: 1,
  titulo: 'Acompanhamento de hábitos',
  objetivo: 'Acompanhar hábitos de sono, alimentação e atividade física.',
  estado: 'EXECUCAO',
  dataInicio: '2026-10-20',
  dataFim: '2026-12-20',
  situacaoParticipacao: 'ATIVA',
};

const proximasMock = listarProximasVisitas as jest.MockedFunction<typeof listarProximasVisitas>;

const visita = (estudoId: number, dataHora: string): VisitaParticipante => ({
  id: estudoId * 100,
  estudoId,
  estudoTitulo: 'Estudo',
  titulo: 'Visita',
  dataHora,
  situacao: 'AGENDADA',
});

const RETIRADO: EstudoParticipante = {
  estudoId: 2,
  titulo: 'Piloto de hábitos alimentares',
  objetivo: 'Avaliar hábitos alimentares.',
  estado: 'ENCERRADO',
  dataInicio: '2026-09-01',
  dataFim: '2026-10-30',
  situacaoParticipacao: 'RETIRADA',
};

describe('Tela de estudos do participante', () => {
  beforeEach(() => {
    listarEstudosMock.mockReset();
    proximasMock.mockReset();
    proximasMock.mockResolvedValue([]);
  });

  it('exibe o estudo com participação ativa', async () => {
    listarEstudosMock.mockResolvedValue([ATIVO]);
    await render(<EstudosScreen />);

    expect(await screen.findByText('Acompanhamento de hábitos')).toBeTruthy();
    expect(screen.getByText('Participação ativa')).toBeTruthy();
    expect(screen.getByText('Estado do estudo: Execução')).toBeTruthy();
    expect(screen.queryByText('Retirada')).toBeNull();
    expect(screen.queryByText('Histórico de visitas disponível')).toBeNull();
  });

  it('exibe o estudo com retirada e o histórico disponível', async () => {
    listarEstudosMock.mockResolvedValue([RETIRADO]);
    await render(<EstudosScreen />);

    expect(await screen.findByText('Piloto de hábitos alimentares')).toBeTruthy();
    expect(screen.getByText('Retirada')).toBeTruthy();
    expect(screen.getByText('Histórico de visitas disponível')).toBeTruthy();
    expect(screen.getByText('Estado do estudo: Encerrado')).toBeTruthy();
  });

  it('exibe os dois estudos quando o participante tem ativo e retirado', async () => {
    listarEstudosMock.mockResolvedValue([ATIVO, RETIRADO]);
    await render(<EstudosScreen />);

    expect(await screen.findByText('Acompanhamento de hábitos')).toBeTruthy();
    expect(screen.getByText('Piloto de hábitos alimentares')).toBeTruthy();
    expect(screen.getAllByTestId('cartao-estudo')).toHaveLength(2);
  });

  it('exibe a mensagem de lista vazia', async () => {
    listarEstudosMock.mockResolvedValue([]);
    await render(<EstudosScreen />);

    expect(await screen.findByText('Você ainda não está incluída em nenhum estudo.')).toBeTruthy();
    expect(screen.queryByTestId('cartao-estudo')).toBeNull();
  });

  it('exibe o aviso de erro quando a API falha', async () => {
    listarEstudosMock.mockRejectedValue(new Error('falha'));
    await render(<EstudosScreen />);

    expect(
      await screen.findByText('Não foi possível carregar seus estudos. Tente novamente.')
    ).toBeTruthy();
  });

  it('exibe o carregamento enquanto a lista não chega', async () => {
    listarEstudosMock.mockReturnValue(new Promise<EstudoParticipante[]>(() => {}));
    await render(<EstudosScreen />);

    expect(await screen.findByText('Carregando seus estudos...')).toBeTruthy();
  });

  it('abre o detalhe do estudo ao tocar no cartão', async () => {
    listarEstudosMock.mockResolvedValue([ATIVO]);
    await render(<EstudosScreen />);

    await fireEvent.press(await screen.findByTestId('cartao-estudo'));

    expect(router.push).toHaveBeenCalledWith({ pathname: '/estudos/[id]', params: { id: '1' } });
  });

  it('mostra a data de inclusão e a próxima visita no cartão', async () => {
    listarEstudosMock.mockResolvedValue([{ ...ATIVO, dataInclusao: '2026-10-28T15:00:00Z' }]);
    proximasMock.mockResolvedValue([visita(1, '2099-11-05T12:00:00Z')]);
    await render(<EstudosScreen />);

    expect(await screen.findByText('Incluída em 28/10/2026')).toBeTruthy();
    expect(screen.getByText('Próxima visita: 05/11/2099 às 09:00')).toBeTruthy();
  });

  it('escolhe a visita futura mais próxima do próprio estudo', async () => {
    listarEstudosMock.mockResolvedValue([ATIVO]);
    proximasMock.mockResolvedValue([
      visita(1, '2099-12-03T12:00:00Z'),
      visita(1, '2099-11-05T12:00:00Z'),
      visita(1, '2020-01-01T12:00:00Z'),
      visita(2, '2099-10-01T12:00:00Z'),
    ]);
    await render(<EstudosScreen />);

    expect(await screen.findByText('Próxima visita: 05/11/2099 às 09:00')).toBeTruthy();
    expect(screen.queryByText(/03\/12\/2099/)).toBeNull();
  });

  it('não mostra a próxima visita quando não há visita futura', async () => {
    listarEstudosMock.mockResolvedValue([ATIVO]);
    await render(<EstudosScreen />);

    await screen.findByText('Acompanhamento de hábitos');
    expect(screen.queryByText(/Próxima visita/)).toBeNull();
  });

  it('mostra a saída registrada no estudo retirado quando a API envia a data', async () => {
    listarEstudosMock.mockResolvedValue([{ ...RETIRADO, dataRetirada: '2026-10-25T15:00:00Z' }]);
    await render(<EstudosScreen />);

    expect(await screen.findByText('Saída registrada em 25/10/2026')).toBeTruthy();
    expect(screen.getByText('Histórico de visitas disponível')).toBeTruthy();
  });

  it('mostra o cartão mesmo quando a consulta das próximas visitas falha', async () => {
    listarEstudosMock.mockResolvedValue([ATIVO]);
    proximasMock.mockRejectedValue(new Error('falha'));
    await render(<EstudosScreen />);

    expect(await screen.findByText('Acompanhamento de hábitos')).toBeTruthy();
    expect(screen.queryByTestId('erro-estudos')).toBeNull();
  });
});