import { render, screen, within } from '@testing-library/react';
import { MemoryRouter } from 'react-router';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { sessaoAtual, type UsuarioSessao } from '../api/autenticacao';
import ProvedorAutenticacao from '../autenticacao/ProvedorAutenticacao';
import AppRoutes from './AppRoutes';

// <-------------------SIMULAÇÕES------------------->
// A sessão vem de GET /auth/sessao, aqui simulada
vi.mock('../api/autenticacao', () => ({
  login: vi.fn(),
  logout: vi.fn(),
  sessaoAtual: vi.fn(),
  alterarSenha: vi.fn(),
}));
vi.mock('../api/cliente', () => ({ registrarTratadoresSessao: vi.fn() }));
vi.mock('../api/usuarios', () => ({ servicoUsuarios: { listar: vi.fn().mockResolvedValue([]) } }));
// Estudos e protocolo simulados aqui: o web/.env local pode apontar para o backend real
vi.mock('../api/estudos', () => ({
  servicoEstudos: {
    listar: vi.fn().mockResolvedValue([
      {
        id: 1,
        titulo: 'Sono e rotina de estudantes',
        objetivo: 'Objetivo.',
        dataInicio: '2026-11-03',
        dataFim: '2027-02-28',
        limiteParticipantes: 45,
        estado: 'PLANEJAMENTO',
        responsavelId: 2,
        coordenadorId: null,
      },
    ]),
  },
  servicoCoordenadores: { listar: vi.fn().mockResolvedValue([]), atribuir: vi.fn() },
}));
vi.mock('../api/protocolo', () => ({
  servicoProtocolo: {
    recursos: { editarRemover: true },
    obter: vi.fn().mockResolvedValue({
      estudoId: 1,
      criteriosInclusao: [],
      criteriosExclusao: [],
      semCriteriosExclusao: false,
      visitas: [],
    }),
  },
}));

const PAULA: UsuarioSessao = {
  id: 2,
  nome: 'Paula Pesquisadora',
  email: 'paula@exemplo.com',
  perfil: 'PESQUISADOR',
  deveTrocarSenha: false,
};

// <-------------------TESTES DAS ROTAS------------------->
function renderizarEm(caminho: string) {
  render(
    <MemoryRouter initialEntries={[caminho]}>
      <ProvedorAutenticacao>
        <AppRoutes />
      </ProvedorAutenticacao>
    </MemoryRouter>,
  );
}

beforeEach(() => {
  vi.mocked(sessaoAtual).mockResolvedValue(PAULA);
});

describe('AppRoutes', () => {
  it('mostra a página inicial na rota /', async () => {
    renderizarEm('/');
    expect(await screen.findByRole('heading', { name: 'Olá, Paula' })).toBeInTheDocument();
  });

  it('mostra a barra com o usuário da sessão na página inicial', async () => {
    renderizarEm('/');
    expect(await screen.findByRole('button', { name: /Paula Pesquisadora/ })).toBeInTheDocument();
    expect(screen.getByRole('navigation', { name: 'Menu principal' })).toBeInTheDocument();
  });

  it('mostra a página não encontrada para rota inexistente', () => {
    renderizarEm('/rota-inexistente');
    expect(screen.getByRole('heading', { name: 'Página não encontrada' })).toBeInTheDocument();
  });

  it('leva ao login quando não há sessão', async () => {
    vi.mocked(sessaoAtual).mockResolvedValue(null);
    renderizarEm('/');
    expect(await screen.findByRole('heading', { name: 'Entrar na sua conta' })).toBeInTheDocument();
  });

  it('mostra a lista de usuários ao administrador', async () => {
    vi.mocked(sessaoAtual).mockResolvedValue({ ...PAULA, perfil: 'ADMINISTRADOR' });
    renderizarEm('/usuarios');
    expect(await screen.findByRole('heading', { name: 'Usuários' })).toBeInTheDocument();
    expect(await screen.findByRole('heading', { name: 'Nenhum usuário cadastrado' })).toBeInTheDocument();
  });

  it('leva ao acesso negado quando o perfil não pode abrir a rota', async () => {
    renderizarEm('/usuarios');
    expect(await screen.findByRole('heading', { name: 'Acesso negado' })).toBeInTheDocument();
    expect(screen.getByText('Erro 403')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Voltar ao início' })).toHaveAttribute('href', '/');
  });

  it('mantém a barra da sessão no acesso negado e na página não encontrada', async () => {
    renderizarEm('/usuarios');
    await screen.findByRole('heading', { name: 'Acesso negado' });
    expect(screen.getByRole('button', { name: /Paula Pesquisadora/ })).toBeInTheDocument();
  });

  it('mostra a página não encontrada sem a barra quando não há sessão', async () => {
    vi.mocked(sessaoAtual).mockResolvedValue(null);
    renderizarEm('/rota-inexistente');
    expect(screen.getByText('Erro 404')).toBeInTheDocument();
    // Espera a consulta da sessão terminar: sem usuário, a barra não aparece
    await vi.waitFor(() => expect(sessaoAtual).toHaveBeenCalled());
    expect(screen.queryByRole('navigation', { name: 'Menu principal' })).not.toBeInTheDocument();
  });

  it('mostra à pesquisadora o protocolo do estudo em /estudos/:id', async () => {
    renderizarEm('/estudos/1');
    expect(await screen.findByRole('heading', { name: 'Sono e rotina de estudantes' })).toBeInTheDocument();
    expect(screen.getByRole('tab', { name: 'Resumo', selected: true })).toBeInTheDocument();
  });

  it('mantém /estudos/novo no cadastro, sem confundir com /estudos/:id', async () => {
    renderizarEm('/estudos/novo');
    expect(await screen.findByRole('heading', { name: 'Novo estudo' })).toBeInTheDocument();
  });

  it('abre a avaliação de elegibilidade só para o coordenador', async () => {
    vi.mocked(sessaoAtual).mockResolvedValue({ ...PAULA, perfil: 'COORDENADOR' });
    renderizarEm('/estudos/1/candidatos/6/elegibilidade');
    expect(await screen.findByRole('heading', { name: 'Avaliação de elegibilidade' })).toBeInTheDocument();
  });

  it('leva a pesquisadora ao acesso negado na avaliação de elegibilidade', async () => {
    renderizarEm('/estudos/1/candidatos/6/elegibilidade');
    expect(await screen.findByRole('heading', { name: 'Acesso negado' })).toBeInTheDocument();
  });

  it('abre o consentimento para o coordenador', async () => {
    vi.mocked(sessaoAtual).mockResolvedValue({ ...PAULA, perfil: 'COORDENADOR' });
    renderizarEm('/estudos/1/candidatos/6/consentimento');
    expect(await screen.findByRole('heading', { name: 'Registrar consentimento' })).toBeInTheDocument();
  });

  it('abre a inclusão para o coordenador', async () => {
    vi.mocked(sessaoAtual).mockResolvedValue({ ...PAULA, perfil: 'COORDENADOR' });
    renderizarEm('/estudos/1/candidatos/6/inclusao');
    expect(await screen.findByRole('heading', { name: 'Incluir participante' })).toBeInTheDocument();
  });

  it('leva a pesquisadora ao acesso negado no consentimento e na inclusão', async () => {
    renderizarEm('/estudos/1/candidatos/6/inclusao');
    expect(await screen.findByRole('heading', { name: 'Acesso negado' })).toBeInTheDocument();
  });

  it('leva o coordenador ao acesso negado no protocolo do estudo (consulta prevista para a T51)', async () => {
    vi.mocked(sessaoAtual).mockResolvedValue({ ...PAULA, perfil: 'COORDENADOR' });
    renderizarEm('/estudos/1');
    expect(await screen.findByRole('heading', { name: 'Acesso negado' })).toBeInTheDocument();
  });

  it('abre os participantes incluídos para o coordenador', async () => {
    vi.mocked(sessaoAtual).mockResolvedValue({ ...PAULA, perfil: 'COORDENADOR' });
    renderizarEm('/estudos/1/participacoes');
    expect(await screen.findByRole('heading', { name: 'Participantes incluídos' })).toBeInTheDocument();
  });

  it('abre o agendamento de visitas para o coordenador', async () => {
    vi.mocked(sessaoAtual).mockResolvedValue({ ...PAULA, perfil: 'COORDENADOR' });
    renderizarEm('/estudos/1/participacoes/1/visitas');
    expect(await screen.findByRole('heading', { name: 'Agendamento de visitas' })).toBeInTheDocument();
  });

  it('leva a pesquisadora ao acesso negado no agendamento de visitas', async () => {
    renderizarEm('/estudos/1/participacoes/1/visitas');
    expect(await screen.findByRole('heading', { name: 'Acesso negado' })).toBeInTheDocument();
  });

  it('abre os pedidos do estudo para o coordenador', async () => {
    vi.mocked(sessaoAtual).mockResolvedValue({ ...PAULA, perfil: 'COORDENADOR' });
    renderizarEm('/estudos/1/pedidos');
    expect(await screen.findByRole('heading', { name: 'Pedidos do estudo' })).toBeInTheDocument();
  });

  it('leva a pesquisadora ao acesso negado nos pedidos do estudo, que só o coordenador responde', async () => {
    renderizarEm('/estudos/1/pedidos');
    expect(await screen.findByRole('heading', { name: 'Acesso negado' })).toBeInTheDocument();
  });

  // <-------------------PAINEL DE INDICADORES (RF21 e RF22)------------------->
  it.each(['PESQUISADOR', 'COORDENADOR'] as const)('abre o painel de indicadores para o perfil %s', async (perfil) => {
    vi.mocked(sessaoAtual).mockResolvedValue({ ...PAULA, perfil });
    renderizarEm('/painel');

    expect(await screen.findByRole('heading', { name: 'Painel de indicadores' })).toBeInTheDocument();
    const menu = screen.getByRole('navigation', { name: 'Menu principal' });
    expect(within(menu).getByRole('link', { name: 'Painel' })).toHaveAttribute('href', '/painel');
  });

  it.each(['ADMINISTRADOR', 'PARTICIPANTE'] as const)(
    'leva o perfil %s ao acesso negado no painel, sem o item Painel no menu',
    async (perfil) => {
      vi.mocked(sessaoAtual).mockResolvedValue({ ...PAULA, perfil });
      renderizarEm('/painel');

      expect(await screen.findByRole('heading', { name: 'Acesso negado' })).toBeInTheDocument();
      expect(screen.queryByRole('heading', { name: 'Painel de indicadores' })).not.toBeInTheDocument();
      expect(screen.queryByRole('link', { name: 'Painel' })).not.toBeInTheDocument();
    },
  );

  // <-------------------TROCA DE SENHA------------------->
  it.each(['/', '/estudos', '/painel', '/usuarios', '/estudos/1/pedidos'])(
    'com a troca de senha pendente, %s leva à tela de troca em modo obrigatório',
    async (caminho) => {
      vi.mocked(sessaoAtual).mockResolvedValue({ ...PAULA, deveTrocarSenha: true });
      renderizarEm(caminho);

      expect(await screen.findByRole('heading', { name: 'Alterar senha' })).toBeInTheDocument();
      expect(screen.getByText(/Sua senha inicial foi criada pelo administrador/)).toBeInTheDocument();
      expect(screen.queryByRole('navigation', { name: 'Menu principal' })).not.toBeInTheDocument();
      expect(screen.queryByRole('navigation', { name: 'Trilha de navegação' })).not.toBeInTheDocument();
    },
  );

  it.each(['ADMINISTRADOR', 'PESQUISADOR', 'COORDENADOR', 'PARTICIPANTE'] as const)(
    'sem pendência, abre /conta/senha para o perfil %s em modo voluntário',
    async (perfil) => {
      vi.mocked(sessaoAtual).mockResolvedValue({ ...PAULA, perfil });
      renderizarEm('/conta/senha');

      expect(await screen.findByRole('heading', { name: 'Alterar senha' })).toBeInTheDocument();
      expect(screen.getByRole('navigation', { name: 'Trilha de navegação' })).toBeInTheDocument();
      expect(screen.getByRole('button', { name: 'Cancelar' })).toBeInTheDocument();
      expect(screen.queryByText(/Sua senha inicial foi criada pelo administrador/)).not.toBeInTheDocument();
    },
  );

  it('leva ao login quem abre /conta/senha sem sessão', async () => {
    vi.mocked(sessaoAtual).mockResolvedValue(null);
    renderizarEm('/conta/senha');
    expect(await screen.findByRole('heading', { name: 'Entrar na sua conta' })).toBeInTheDocument();
  });

  it('leva ao login quem abre o painel sem sessão', async () => {
    vi.mocked(sessaoAtual).mockResolvedValue(null);
    renderizarEm('/painel');
    expect(await screen.findByRole('heading', { name: 'Entrar na sua conta' })).toBeInTheDocument();
  });
});
