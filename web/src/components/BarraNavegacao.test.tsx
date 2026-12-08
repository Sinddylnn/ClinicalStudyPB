import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router';
import { describe, expect, it, vi } from 'vitest';
import type { PerfilUsuario, UsuarioSessao } from '../api/autenticacao';
import { ContextoAutenticacao, type Autenticacao } from '../autenticacao/contextoAutenticacao';
import BarraNavegacao from './BarraNavegacao';

// <-------------------SIMULAÇÕES------------------->
// Dados fictícios; o contexto simulado só precisa do sair()
function usuarioCom(perfil: PerfilUsuario, deveTrocarSenha = false): UsuarioSessao {
  return { id: 7, nome: 'Rita Fictícia', email: 'rita@exemplo.com', perfil, deveTrocarSenha };
}

function renderizarCom(usuario: UsuarioSessao, sair = vi.fn().mockResolvedValue(undefined)) {
  const autenticacao: Autenticacao = {
    usuario,
    carregando: false,
    avisoSessao: null,
    saidaVoluntaria: false,
    entrar: vi.fn(),
    sair,
    atualizarSessao: vi.fn(),
    atualizarUsuario: vi.fn(),
  };
  render(
    <ContextoAutenticacao.Provider value={autenticacao}>
      <MemoryRouter initialEntries={['/']}>
        <Routes>
          <Route path="/" element={<BarraNavegacao usuario={usuario} />} />
          <Route path="/conta/senha" element={<h1>Tela de troca de senha</h1>} />
        </Routes>
      </MemoryRouter>
    </ContextoAutenticacao.Provider>,
  );
  return sair;
}

async function abrirMenuDaConta() {
  const usuario = userEvent.setup();
  await usuario.click(screen.getByRole('button', { name: /Rita Fictícia/ }));
  return usuario;
}

// <-------------------TESTES DA BARRA------------------->
describe('BarraNavegacao', () => {
  it.each(['ADMINISTRADOR', 'PESQUISADOR', 'COORDENADOR', 'PARTICIPANTE'] as const)(
    'mostra "Alterar senha" no menu da conta para o perfil %s',
    async (perfil) => {
      renderizarCom(usuarioCom(perfil));
      await abrirMenuDaConta();

      const menu = screen.getByRole('menu');
      expect(within(menu).getByRole('menuitem', { name: 'Alterar senha' })).toHaveAttribute(
        'href',
        '/conta/senha',
      );
      expect(within(menu).getByRole('menuitem', { name: 'Sair' })).toBeInTheDocument();
    },
  );

  it('"Alterar senha" abre a tela de troca e fecha o menu', async () => {
    renderizarCom(usuarioCom('PESQUISADOR'));
    const usuario = await abrirMenuDaConta();

    await usuario.click(screen.getByRole('menuitem', { name: 'Alterar senha' }));

    expect(screen.getByRole('heading', { name: 'Tela de troca de senha' })).toBeInTheDocument();
  });

  it('sem pendência, mostra a marca como link e o menu principal', () => {
    renderizarCom(usuarioCom('COORDENADOR'));

    expect(screen.getByRole('link', { name: 'ClinicalStudyPB' })).toHaveAttribute('href', '/');
    const menu = screen.getByRole('navigation', { name: 'Menu principal' });
    expect(within(menu).getByRole('link', { name: 'Início' })).toBeInTheDocument();
    expect(within(menu).getByRole('link', { name: 'Estudos' })).toBeInTheDocument();
  });

  describe('com a troca de senha pendente', () => {
    it('mostra só a marca, sem links de navegação', () => {
      renderizarCom(usuarioCom('PESQUISADOR', true));

      expect(screen.getByText('ClinicalStudyPB')).toBeInTheDocument();
      expect(screen.queryByRole('navigation', { name: 'Menu principal' })).not.toBeInTheDocument();
      expect(screen.queryAllByRole('link')).toHaveLength(0);
    });

    it('o menu da conta tem só "Sair"', async () => {
      const sair = renderizarCom(usuarioCom('ADMINISTRADOR', true));
      const usuario = await abrirMenuDaConta();

      const menu = screen.getByRole('menu');
      expect(within(menu).getAllByRole('menuitem')).toHaveLength(1);
      expect(within(menu).queryByRole('menuitem', { name: 'Alterar senha' })).not.toBeInTheDocument();

      await usuario.click(within(menu).getByRole('menuitem', { name: 'Sair' }));
      expect(sair).toHaveBeenCalledOnce();
    });
  });
});
