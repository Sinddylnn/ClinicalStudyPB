import { describe, it, expect, jest, beforeEach } from '@jest/globals';
import { renderRouter, screen, fireEvent } from 'expo-router/testing-library';

import { listarEstudos } from '../../services/participanteService';
import type { EstudoParticipante } from '../../services/participanteService';

// Fontes e splash screen não existem no ambiente de teste
jest.mock('expo-font', () => ({
  useFonts: () => [true, null],
  isLoaded: () => true,
  loadAsync: jest.fn(),
}));

jest.mock('expo-splash-screen', () => ({
  preventAutoHideAsync: jest.fn(),
  hideAsync: jest.fn(),
}));

// Simula um participante já logado
jest.mock('../../contexts/AuthContext', () => ({
  AuthProvider: ({ children }: any) => children,

  useAuth: () => ({
    sessao: {
      id: 1,
      nome: 'Maria Souza',
      email: 'maria.souza@exemplo.com',
      perfil: 'PARTICIPANTE',
    },
    autenticado: true,
    entrar: jest.fn(),
    sair: jest.fn(),
  }),
}));

// Nenhum teste realiza consultas reais à API
jest.mock('../../services/participanteService', () => ({
  listarEstudos: jest.fn(async () => []),
  listarProximasVisitas: jest.fn(async () => []),
  listarHistoricoVisitas: jest.fn(async () => []),
  pedirRetirada: jest.fn(),
}));

// A primeira execução compila o app inteiro
jest.setTimeout(30000);

const APP = './app';

const listarEstudosMock =
  listarEstudos as jest.MockedFunction<typeof listarEstudos>;

const ESTUDO_ATIVO: EstudoParticipante = {
  estudoId: 1,
  titulo: 'Acompanhamento de hábitos',
  objetivo: 'Acompanhar hábitos de sono e alimentação.',
  estado: 'EXECUCAO',
  dataInicio: '2026-10-20',
  dataFim: '2026-12-20',
  situacaoParticipacao: 'ATIVA',
  dataInclusao: '2026-10-25',
  solicitacoesRetirada: [],
};

beforeEach(() => {
  listarEstudosMock.mockReset();
  listarEstudosMock.mockResolvedValue([]);
});

// ============================================================
// Estrutura inicial do aplicativo
// ============================================================

describe('Estrutura inicial do app (Sprint 1)', () => {
  it('exibe os elementos principais da tela Início', async () => {
    await renderRouter(APP);

    expect(screen.getByText('ClinicalStudyPB')).toBeTruthy();
    expect(screen.getByText('Olá!')).toBeTruthy();
    expect(screen.getByText('Aplicativo do participante')).toBeTruthy();
    expect(screen.getByText('Disponível na Sprint 3')).toBeTruthy();
  });

  it('exibe os quatro botões da barra de navegação', async () => {
    await renderRouter(APP);

    ['Início', 'Estudos', 'Visitas', 'Perfil'].forEach((rotulo) => {
      expect(screen.getByText(rotulo)).toBeTruthy();
    });
  });

  it('navega para a tela Meus estudos', async () => {
    await renderRouter(APP);

    await fireEvent.press(screen.getByText('Estudos'));

    expect(screen.getByText('Meus estudos')).toBeTruthy();

    expect(
      screen.getByText('Estudos em que você está incluída')
    ).toBeTruthy();
  });

  it('navega para a tela Visitas', async () => {
    await renderRouter(APP);

    await fireEvent.press(screen.getByText('Visitas'));

    expect(
      screen.getByText('Próximas visitas e comparecimento')
    ).toBeTruthy();
  });

  it('navega para a tela Perfil', async () => {
    await renderRouter(APP);

    await fireEvent.press(screen.getByText('Perfil'));

    expect(
      screen.getByText('Dados da sua conta')
    ).toBeTruthy();
  });

  it('volta para a tela Início depois de navegar para outra aba', async () => {
    await renderRouter(APP);

    await fireEvent.press(screen.getByText('Estudos'));

    expect(
      screen.getByText('Meus estudos')
    ).toBeTruthy();

    await fireEvent.press(screen.getByText('Início'));

    expect(screen.getByText('Olá!')).toBeTruthy();
  });
});

// ============================================================
// Navegação para detalhes do estudo (RF20)
// ============================================================

describe('Navegação para detalhes do estudo (RF20)', () => {
  it('navega da lista de estudos para a tela de detalhe', async () => {
    listarEstudosMock.mockResolvedValue([ESTUDO_ATIVO]);

    await renderRouter(APP);

    await fireEvent.press(screen.getByText('Estudos'));

    const cartao = await screen.findByLabelText(
      'Ver detalhes de Acompanhamento de hábitos'
    );

    await fireEvent.press(cartao);

    expect(
      await screen.findByText('Sobre o estudo')
    ).toBeTruthy();

    expect(
      screen.getByText('Acompanhar hábitos de sono e alimentação.')
    ).toBeTruthy();

    expect(
      screen.getByTestId('solicitar-retirada')
    ).toBeTruthy();

  });

  it('retorna da tela de detalhe para a lista de estudos', async () => {
    listarEstudosMock.mockResolvedValue([ESTUDO_ATIVO]);

    await renderRouter(APP);

    await fireEvent.press(screen.getByText('Estudos'));

    const cartao = await screen.findByLabelText(
      'Ver detalhes de Acompanhamento de hábitos'
    );

    await fireEvent.press(cartao);

    const botaoVoltar = await screen.findByLabelText(
      'Voltar para meus estudos'
    );

    await fireEvent.press(botaoVoltar);

    expect(
      await screen.findByText('Meus estudos')
    ).toBeTruthy();

    expect(
      await screen.findByLabelText(
        'Ver detalhes de Acompanhamento de hábitos'
      )
    ).toBeTruthy();

  });
});