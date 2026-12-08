import * as auth from '../../services/authService';

jest.mock('../../config/api', () => ({ API_URL: 'http://api.test' }));

const sessao: auth.Sessao = {
  id: 1,
  nome: 'Maria Souza',
  email: 'maria@example.test',
  perfil: 'PARTICIPANTE',
  deveTrocarSenha: false,
};

function resposta(status: number, corpo: unknown): Response {
  return {
    ok: status >= 200 && status < 300,
    status,
    json: async () => corpo,
    clone: () => resposta(status, corpo),
  } as Response;
}

function prepararFetch() {
  return jest.spyOn(globalThis, 'fetch').mockResolvedValueOnce(
    resposta(200, { headerName: 'X-CSRF-TOKEN', token: 'csrf-de-teste' }),
  );
}

afterEach(() => {
  auth.definirAoExpirar(null);
  auth.definirAoExigirTrocaSenha(null);
  jest.restoreAllMocks();
});

it.each([
  ['TROCA_SENHA_OBRIGATORIA', 1],
  ['ACESSO_NEGADO', 0],
  ['CSRF_INVALIDO', 0],
])('trata o 403 %s e preserva o corpo para o serviço', async (codigo, chamadas) => {
  const aoExigirTrocaSenha = jest.fn(async () => undefined);
  auth.definirAoExigirTrocaSenha(aoExigirTrocaSenha);
  jest.spyOn(globalThis, 'fetch').mockResolvedValueOnce(resposta(403, { codigo }));

  const res = await auth.requisitar('/participante/estudos');

  expect(aoExigirTrocaSenha).toHaveBeenCalledTimes(chamadas);
  expect(res.status).toBe(403);
  await expect(res.json()).resolves.toEqual({ codigo });
});

it('busca o CSRF e envia o PUT com credenciais e as senhas digitadas', async () => {
  const fetchMock = prepararFetch();
  fetchMock.mockResolvedValueOnce(resposta(200, sessao));

  await expect(auth.alterarSenha(' senha antiga ', ' senha nova ')).resolves.toEqual(sessao);

  expect(fetchMock).toHaveBeenNthCalledWith(
    1,
    'http://api.test/auth/csrf',
    expect.objectContaining({ credentials: 'include' }),
  );
  expect(fetchMock).toHaveBeenNthCalledWith(
    2,
    'http://api.test/auth/senha',
    expect.objectContaining({
      method: 'PUT',
      credentials: 'include',
      headers: {
        Accept: 'application/json',
        'Content-Type': 'application/json',
        'X-CSRF-TOKEN': 'csrf-de-teste',
      },
      body: JSON.stringify({ senhaAtual: ' senha antiga ', novaSenha: ' senha nova ' }),
    }),
  );
});

it('preserva a sessão quando a senha atual está incorreta', async () => {
  const aoExpirar = jest.fn();
  auth.definirAoExpirar(aoExpirar);
  prepararFetch().mockResolvedValueOnce(resposta(400, { codigo: 'SENHA_ATUAL_INCORRETA' }));

  await expect(auth.alterarSenha('antiga', 'nova senha')).rejects.toMatchObject({
    codigo: 'SENHA_ATUAL_INCORRETA',
  });
  expect(aoExpirar).not.toHaveBeenCalled();
});

it('preserva os erros de campo devolvidos pela API', async () => {
  const errosCampos = { novaSenha: 'A nova senha deve ter pelo menos 8 caracteres.' };
  prepararFetch().mockResolvedValueOnce(
    resposta(400, { codigo: 'VALIDACAO_INVALIDA', errosCampos }),
  );

  await expect(auth.alterarSenha('antiga', 'curta')).rejects.toMatchObject({
    codigo: 'VALIDACAO_INVALIDA',
    errosCampos,
  });
});

it('avisa sobre expiração quando o PUT retorna 401', async () => {
  const aoExpirar = jest.fn();
  auth.definirAoExpirar(aoExpirar);
  prepararFetch().mockResolvedValueOnce(resposta(401, { codigo: 'AUTENTICACAO_NECESSARIA' }));

  await expect(auth.alterarSenha('antiga', 'nova senha')).rejects.toMatchObject({
    codigo: 'AUTENTICACAO_NECESSARIA',
  });
  expect(aoExpirar).toHaveBeenCalledTimes(1);
});

it('verifica a sessão após erro de CSRF antes de avisar sobre expiração', async () => {
  const aoExpirar = jest.fn();
  auth.definirAoExpirar(aoExpirar);
  const fetchMock = prepararFetch()
    .mockResolvedValueOnce(resposta(403, { codigo: 'CSRF_INVALIDO' }))
    .mockResolvedValueOnce(resposta(401, { codigo: 'AUTENTICACAO_NECESSARIA' }));

  await expect(auth.alterarSenha('antiga', 'nova senha')).rejects.toMatchObject({
    codigo: 'AUTENTICACAO_NECESSARIA',
  });
  expect(fetchMock).toHaveBeenLastCalledWith(
    'http://api.test/auth/sessao',
    expect.objectContaining({ credentials: 'include' }),
  );
  expect(aoExpirar).toHaveBeenCalledTimes(1);
});
