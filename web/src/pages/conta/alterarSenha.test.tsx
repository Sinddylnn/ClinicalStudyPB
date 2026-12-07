import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { Link, MemoryRouter, Route, Routes } from 'react-router';
import { describe, expect, it, vi } from 'vitest';
import type { UsuarioSessao } from '../../api/autenticacao';
import { ErroRequisicao } from '../../api/erros';
import { ContextoAutenticacao, type Autenticacao } from '../../autenticacao/contextoAutenticacao';
import Inicio from '../Inicio';
import AlterarSenha from './AlterarSenha';
import { bytesUtf8 } from './validacao';

// <-------------------SIMULAÇÕES------------------->
// Só dados fictícios. A API vem pela prop "alterar" e o contexto é simulado
const RITA: UsuarioSessao = {
  id: 7,
  nome: 'Rita Fictícia',
  email: 'rita@exemplo.com',
  perfil: 'COORDENADOR',
  deveTrocarSenha: false,
};

const SENHA_ATUAL = 'senha-inicial-123';
const NOVA_SENHA = 'nova-senha-456';

const erroApi = (status: number, codigo: string, mensagem: string, errosCampos?: Record<string, string>) =>
  new ErroRequisicao(status, { codigo, mensagem, errosCampos });

type Opcoes = {
  usuario?: UsuarioSessao;
  alterar?: (senhaAtual: string, novaSenha: string) => Promise<UsuarioSessao>;
  inicio?: string;
};

function renderizar({
  usuario = RITA,
  alterar = vi.fn().mockResolvedValue({ ...usuario, deveTrocarSenha: false }),
  inicio = '/conta/senha',
}: Opcoes = {}) {
  const atualizarUsuario = vi.fn();
  const autenticacao: Autenticacao = {
    usuario,
    carregando: false,
    avisoSessao: null,
    saidaVoluntaria: false,
    entrar: vi.fn(),
    sair: vi.fn(),
    atualizarSessao: vi.fn(),
    atualizarUsuario,
  };
  render(
    <ContextoAutenticacao.Provider value={autenticacao}>
      <MemoryRouter initialEntries={[inicio]}>
        <Routes>
          <Route path="/" element={<Inicio />} />
          <Route
            path="/estudos"
            element={
              <>
                <h1>Estudos</h1>
                <Link to="/conta/senha">Ir para alterar senha</Link>
              </>
            }
          />
          <Route path="/conta/senha" element={<AlterarSenha alterar={alterar} />} />
        </Routes>
      </MemoryRouter>
    </ContextoAutenticacao.Provider>,
  );
  return { alterar, atualizarUsuario };
}

const campoAtual = () => screen.getByLabelText('Senha atual');
const campoNova = () => screen.getByLabelText('Nova senha');
const campoConfirmacao = () => screen.getByLabelText('Confirmar nova senha');

async function preencherEEnviar({
  atual = SENHA_ATUAL,
  nova = NOVA_SENHA,
  confirmacao = nova,
}: { atual?: string; nova?: string; confirmacao?: string } = {}) {
  const usuario = userEvent.setup();
  if (atual) await usuario.type(campoAtual(), atual);
  if (nova) await usuario.type(campoNova(), nova);
  if (confirmacao) await usuario.type(campoConfirmacao(), confirmacao);
  await usuario.click(screen.getByRole('button', { name: 'Salvar nova senha' }));
  return usuario;
}

// <-------------------CAMPOS------------------->
describe('AlterarSenha: campos', () => {
  it('tem os três campos de senha, obrigatórios e com rótulo', () => {
    renderizar();
    for (const campo of [campoAtual(), campoNova(), campoConfirmacao()]) {
      expect(campo).toHaveAttribute('type', 'password');
      expect(campo).toHaveAttribute('aria-required', 'true');
      expect(campo).toHaveAttribute('aria-invalid', 'false');
    }
    expect(campoAtual()).toHaveAttribute('autocomplete', 'current-password');
    expect(campoNova()).toHaveAttribute('autocomplete', 'new-password');
    expect(campoNova()).toHaveAccessibleDescription('Pelo menos 8 caracteres, diferente da senha atual.');
  });
});

// <-------------------VALIDAÇÃO LOCAL------------------->
describe('AlterarSenha: validação local', () => {
  it('aponta os campos vazios sem chamar a API', async () => {
    const { alterar } = renderizar();
    await userEvent.setup().click(screen.getByRole('button', { name: 'Salvar nova senha' }));

    expect(screen.getByRole('alert')).toHaveTextContent(
      'Não foi possível alterar a senha. Confira os campos destacados.',
    );
    expect(campoAtual()).toHaveAccessibleDescription('Informe a senha atual.');
    expect(campoNova()).toHaveAccessibleDescription('Informe a nova senha.');
    expect(campoConfirmacao()).toHaveAccessibleDescription('Confirme a nova senha.');
    expect(campoAtual()).toHaveAttribute('aria-invalid', 'true');
    expect(alterar).not.toHaveBeenCalled();
  });

  it('trata senha só de espaços como vazia', async () => {
    const { alterar } = renderizar();
    await preencherEEnviar({ atual: '   ' });

    expect(campoAtual()).toHaveAccessibleDescription('Informe a senha atual.');
    expect(alterar).not.toHaveBeenCalled();
  });

  it('exige pelo menos 8 caracteres na nova senha', async () => {
    const { alterar } = renderizar();
    await preencherEEnviar({ nova: 'curta12' });

    expect(campoNova()).toHaveAccessibleDescription('A nova senha deve ter pelo menos 8 caracteres.');
    expect(alterar).not.toHaveBeenCalled();
  });

  it('recusa nova senha acima de 72 bytes em UTF-8, contando os acentos', async () => {
    // 37 caracteres, mas 74 bytes: cada "á" ocupa 2 bytes
    const longa = 'á'.repeat(37);
    expect(longa).toHaveLength(37);
    expect(bytesUtf8(longa)).toBe(74);
    const { alterar } = renderizar();
    await preencherEEnviar({ nova: longa });

    expect(campoNova()).toHaveAccessibleDescription(
      'A nova senha é longa demais. Use até 72 bytes: letras acentuadas contam como 2.',
    );
    expect(alterar).not.toHaveBeenCalled();
  });

  it('aceita nova senha com exatamente 72 bytes', async () => {
    const limite = 'ç'.repeat(36);
    expect(bytesUtf8(limite)).toBe(72);
    const { alterar } = renderizar();
    await preencherEEnviar({ nova: limite });

    await waitFor(() => expect(alterar).toHaveBeenCalledWith(SENHA_ATUAL, limite));
  });

  it('exige a confirmação igual à nova senha', async () => {
    const { alterar } = renderizar();
    await preencherEEnviar({ confirmacao: 'nova-senha-789' });

    expect(campoConfirmacao()).toHaveAccessibleDescription('A confirmação não é igual à nova senha.');
    expect(campoNova()).toHaveAttribute('aria-invalid', 'false');
    expect(alterar).not.toHaveBeenCalled();
  });

  it('exige a nova senha diferente da atual', async () => {
    const { alterar } = renderizar();
    await preencherEEnviar({ nova: SENHA_ATUAL });

    expect(campoNova()).toHaveAccessibleDescription('A nova senha deve ser diferente da senha atual.');
    expect(alterar).not.toHaveBeenCalled();
  });

  it('limpa o erro do campo ao digitar de novo', async () => {
    renderizar();
    const usuario = await preencherEEnviar({ nova: 'curta12', confirmacao: 'curta12' });
    expect(campoNova()).toHaveAttribute('aria-invalid', 'true');

    await usuario.type(campoNova(), 'x');

    expect(campoNova()).toHaveAttribute('aria-invalid', 'false');
    expect(campoNova()).toHaveAccessibleDescription('Pelo menos 8 caracteres, diferente da senha atual.');
  });
});

// <-------------------ENVIO E ERROS DA API------------------->
describe('AlterarSenha: envio e erros da API', () => {
  it('envia as senhas como digitadas, sem a confirmação', async () => {
    const { alterar } = renderizar();
    await preencherEEnviar({ atual: ' atual com espaço ', nova: ' nova com espaço ' });

    await waitFor(() => expect(alterar).toHaveBeenCalledOnce());
    expect(alterar).toHaveBeenCalledWith(' atual com espaço ', ' nova com espaço ');
    expect(vi.mocked(alterar).mock.calls[0]).toHaveLength(2);
  });

  it('desabilita o botão enquanto envia', async () => {
    renderizar({ alterar: vi.fn().mockReturnValue(new Promise(() => {})) });
    await preencherEEnviar();

    expect(screen.getByRole('button', { name: 'Salvando…' })).toBeDisabled();
  });

  it.each([
    ['SENHA_ATUAL_INCORRETA', 'A senha atual está incorreta.', 'Senha atual'],
    ['SENHA_NOVA_IGUAL_ATUAL', 'A nova senha deve ser diferente da atual.', 'Nova senha'],
  ])('mostra %s no campo certo', async (codigo, mensagem, rotulo) => {
    renderizar({ alterar: vi.fn().mockRejectedValue(erroApi(400, codigo, mensagem)) });
    await preencherEEnviar();

    await waitFor(() => expect(screen.getByLabelText(rotulo)).toHaveAccessibleDescription(mensagem));
    expect(screen.getByLabelText(rotulo)).toHaveAttribute('aria-invalid', 'true');
    expect(screen.getByRole('alert')).toHaveTextContent(
      'Não foi possível alterar a senha. Confira os campos destacados.',
    );
    // Continua na tela, com o botão liberado para tentar de novo
    expect(screen.getByRole('button', { name: 'Salvar nova senha' })).toBeEnabled();
  });

  it('mostra os errosCampos de VALIDACAO_INVALIDA nos campos', async () => {
    renderizar({
      alterar: vi.fn().mockRejectedValue(
        erroApi(400, 'VALIDACAO_INVALIDA', 'Dados inválidos.', {
          senhaAtual: 'Informe a senha atual.',
          novaSenha: 'A nova senha deve ter no máximo 72 bytes em UTF-8.',
        }),
      ),
    });
    await preencherEEnviar();

    await waitFor(() =>
      expect(campoNova()).toHaveAccessibleDescription('A nova senha deve ter no máximo 72 bytes em UTF-8.'),
    );
    expect(campoAtual()).toHaveAccessibleDescription('Informe a senha atual.');
  });

  it('mostra a mensagem do backend quando VALIDACAO_INVALIDA não aponta campo da tela', async () => {
    renderizar({
      alterar: vi.fn().mockRejectedValue(
        erroApi(400, 'VALIDACAO_INVALIDA', 'O corpo da requisição é inválido.', { outro: 'Inválido.' }),
      ),
    });
    await preencherEEnviar();

    expect(await screen.findByRole('alert')).toHaveTextContent('O corpo da requisição é inválido.');
    expect(campoAtual()).toHaveAttribute('aria-invalid', 'false');
  });

  it('mostra outros erros num alerta da tela', async () => {
    renderizar({
      alterar: vi
        .fn()
        .mockRejectedValue(
          erroApi(0, 'SEM_CONEXAO', 'Não foi possível conectar ao servidor. Tente novamente.'),
        ),
    });
    await preencherEEnviar();

    expect(await screen.findByRole('alert')).toHaveTextContent(
      'Não foi possível conectar ao servidor. Tente novamente.',
    );
    expect(campoAtual()).toHaveAttribute('aria-invalid', 'false');
    expect(campoNova()).toHaveAttribute('aria-invalid', 'false');
  });

  it('mostra uma mensagem padrão para falha fora do contrato', async () => {
    renderizar({ alterar: vi.fn().mockRejectedValue(new Error('falha inesperada')) });
    await preencherEEnviar();

    expect(await screen.findByRole('alert')).toHaveTextContent('Não foi possível alterar a senha.');
  });
});

// <-------------------SUCESSO------------------->
describe('AlterarSenha: sucesso', () => {
  it('atualiza o usuário do contexto, vai para o início e notifica', async () => {
    const pendente = { ...RITA, deveTrocarSenha: true };
    const devolvida = { ...RITA, deveTrocarSenha: false };
    const { atualizarUsuario } = renderizar({
      usuario: pendente,
      alterar: vi.fn().mockResolvedValue(devolvida),
    });
    await preencherEEnviar();

    expect(await screen.findByRole('heading', { name: 'Olá, Rita' })).toBeInTheDocument();
    expect(screen.getByRole('status')).toHaveTextContent('Senha alterada.');
    expect(atualizarUsuario).toHaveBeenCalledWith(devolvida);
  });
});

// <-------------------MODOS DA TELA------------------->
describe('AlterarSenha: modos', () => {
  it('no modo obrigatório explica a troca e não tem navegação nem cancelar', () => {
    renderizar({ usuario: { ...RITA, deveTrocarSenha: true } });

    expect(screen.getByRole('heading', { name: 'Alterar senha' })).toBeInTheDocument();
    expect(
      screen.getByText(/Sua senha inicial foi criada pelo administrador. Para usar o sistema, troque-a/),
    ).toBeInTheDocument();
    expect(screen.queryByRole('navigation', { name: 'Trilha de navegação' })).not.toBeInTheDocument();
    expect(screen.queryByRole('navigation', { name: 'Menu principal' })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Cancelar' })).not.toBeInTheDocument();
    expect(screen.queryAllByRole('link')).toHaveLength(0);
    // Conteúdo centralizado pela classe modificadora
    expect(document.querySelector('.conta-pagina')).toHaveClass('conta-pagina--obrigatoria');
  });

  it('no modo voluntário tem trilha e menu principal, sem o texto do primeiro acesso', () => {
    renderizar();

    const trilha = screen.getByRole('navigation', { name: 'Trilha de navegação' });
    expect(trilha).toHaveTextContent('InícioAlterar senha');
    expect(screen.getByRole('navigation', { name: 'Menu principal' })).toBeInTheDocument();
    expect(screen.queryByText(/Sua senha inicial foi criada pelo administrador/)).not.toBeInTheDocument();
    // Alinhada às outras páginas, sem a centralização do primeiro acesso
    expect(document.querySelector('.conta-pagina')).not.toHaveClass('conta-pagina--obrigatoria');
  });

  it('"Cancelar" volta para a página anterior', async () => {
    const { alterar } = renderizar({ inicio: '/estudos' });
    const usuario = userEvent.setup();
    await usuario.click(screen.getByRole('link', { name: 'Ir para alterar senha' }));
    await usuario.type(campoAtual(), SENHA_ATUAL);

    await usuario.click(screen.getByRole('button', { name: 'Cancelar' }));

    expect(await screen.findByRole('heading', { name: 'Estudos' })).toBeInTheDocument();
    expect(alterar).not.toHaveBeenCalled();
  });

  it('"Cancelar" vai para o início quando a tela foi aberta direto', async () => {
    renderizar();
    await userEvent.setup().click(screen.getByRole('button', { name: 'Cancelar' }));

    expect(await screen.findByRole('heading', { name: 'Olá, Rita' })).toBeInTheDocument();
    expect(screen.queryByRole('status')).not.toBeInTheDocument();
  });
});
