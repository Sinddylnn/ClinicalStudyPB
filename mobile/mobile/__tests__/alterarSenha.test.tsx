import { fireEvent, render, screen } from '@testing-library/react-native';
import AlterarSenhaScreen from '../../components/AlterarSenhaScreen';
import { useAuth } from '../../contexts/AuthContext';
import { AlteracaoSenhaError } from '../../services/authService';

jest.mock('../../contexts/AuthContext');
jest.mock('expo-router', () => ({
  useRouter: () => ({ replace: jest.fn() }),
}));
jest.mock('react-native-safe-area-context', () => ({
  useSafeAreaInsets: () => ({ top: 0, bottom: 0, left: 0, right: 0 }),
}));
jest.mock('@expo/vector-icons', () => ({ Ionicons: () => null }));

const alterarSenha = jest.fn<Promise<void>, [string, string]>();

async function renderizar() {
  jest.mocked(useAuth).mockReturnValue({
    sessao: {
      id: 1,
      nome: 'Maria Souza',
      email: 'maria@example.test',
      perfil: 'PARTICIPANTE',
      deveTrocarSenha: false,
    },
    autenticado: true,
    restaurando: false,
    aviso: null,
    entrar: jest.fn(),
    alterarSenha,
    sair: jest.fn(),
    limparAviso: jest.fn(),
  });

  await render(<AlterarSenhaScreen aoVoltar={jest.fn()} />);
}

async function preencher(novaSenha: string, confirmacao: string) {
  await fireEvent.changeText(screen.getByTestId('campo-senhaAtual'), 'senha antiga');
  await fireEvent.changeText(screen.getByTestId('campo-novaSenha'), novaSenha);
  await fireEvent.changeText(screen.getByTestId('campo-confirmacao'), confirmacao);
}

async function salvar() {
  await fireEvent.press(screen.getByRole('button', { name: 'Salvar senha' }));
}

beforeEach(() => {
  alterarSenha.mockReset();
});

it('só mostra o olhinho quando a nova senha tem texto', async () => {
  await renderizar();

  expect(screen.queryByRole('button', { name: 'Mostrar nova senha' })).toBeNull();

  await fireEvent.changeText(screen.getByTestId('campo-novaSenha'), 'nova senha');
  await fireEvent.press(screen.getByRole('button', { name: 'Mostrar nova senha' }));

  expect(screen.getByTestId('campo-novaSenha').props.secureTextEntry).toBe(false);
  expect(screen.getByTestId('campo-novaSenha').props.value).toBe('nova senha');
  expect(screen.getByTestId('campo-senhaAtual').props.secureTextEntry).toBe(true);
  expect(screen.getByTestId('campo-confirmacao').props.secureTextEntry).toBe(true);

  await fireEvent.press(screen.getByRole('button', { name: 'Ocultar nova senha' }));
  expect(screen.getByTestId('campo-novaSenha').props.secureTextEntry).toBe(true);

  await fireEvent.press(screen.getByRole('button', { name: 'Mostrar nova senha' }));
  await fireEvent.changeText(screen.getByTestId('campo-novaSenha'), '');

  expect(screen.queryByRole('button', { name: /nova senha/i })).toBeNull();
  expect(screen.getByTestId('campo-novaSenha').props.secureTextEntry).toBe(true);
});

it('mostra o erro quando a confirmação diverge', async () => {
  await renderizar();
  await preencher('nova senha', 'outra senha');
  await salvar();

  expect(screen.getByText('As senhas não coincidem.')).toBeTruthy();
  expect(alterarSenha).not.toHaveBeenCalled();
});

it('valida o limite em bytes para senhas com acentos', async () => {
  await renderizar();
  const senha = 'á'.repeat(37);
  await preencher(senha, senha);
  await salvar();

  expect(screen.getByText('A nova senha deve ter no máximo 72 bytes em UTF-8.')).toBeTruthy();
  expect(alterarSenha).not.toHaveBeenCalled();
});

it('mostra o erro devolvido quando a senha atual está incorreta', async () => {
  alterarSenha.mockRejectedValueOnce(new AlteracaoSenhaError('SENHA_ATUAL_INCORRETA'));
  await renderizar();
  await preencher('nova senha', 'nova senha');
  await salvar();

  expect(await screen.findByText('A senha atual está incorreta.')).toBeTruthy();
  expect(alterarSenha).toHaveBeenCalledWith('senha antiga', 'nova senha');
});

it('troca o formulário pelo cartão de sucesso após salvar', async () => {
  alterarSenha.mockResolvedValueOnce(undefined);
  await renderizar();
  await preencher('nova senha', 'nova senha');
  await salvar();

  expect(await screen.findByTestId('cartao-senha-alterada')).toBeTruthy();
  expect(screen.queryByRole('button', { name: 'Salvar senha' })).toBeNull();
});
