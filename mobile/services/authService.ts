import { API_URL } from '../config/api';

export type PerfilUsuario = 'ADMINISTRADOR' | 'PESQUISADOR' | 'COORDENADOR' | 'PARTICIPANTE';

// SessaoResposta: id, nome, email e perfil, devolvidos pelo login
export type Sessao = {
  id: number;
  nome: string;
  email: string;
  perfil: PerfilUsuario;
  deveTrocarSenha: boolean;
};

// 401 em POST /auth/login (CREDENCIAIS_INVALIDAS)
export class CredenciaisInvalidasError extends Error {}

type Csrf = { headerName: string; token: string };

// Os cookies da sessão (JSESSIONID) ficam no armazenamento nativo do sistema
// e são reenviados com credentials: 'include'.
async function obterCsrf(): Promise<Csrf> {
  const res = await fetchComTimeout(`${API_URL}/auth/csrf`, {
    credentials: 'include',
    headers: { Accept: 'application/json' },
  });
  if (!res.ok) throw new Error('Falha ao obter o CSRF.');
  const dados = await res.json(); // CsrfResposta: { token, headerName }
  return { headerName: dados.headerName ?? 'X-CSRF-TOKEN', token: dados.token };
}


export async function login(email: string, senha: string): Promise<Sessao> {
  const csrf = await obterCsrf();
  const res = await fetchComTimeout(`${API_URL}/auth/login`, {
    method: 'POST',
    credentials: 'include',
    headers: {
      'Content-Type': 'application/json',
      Accept: 'application/json',
      [csrf.headerName]: csrf.token,
    },
    body: JSON.stringify({ email, senha }), // LoginEntrada: email() e senha()
  });
  if (res.status === 400 || res.status === 401) throw new CredenciaisInvalidasError();
  if (!res.ok) throw new Error('Falha no login.');
  return res.json(); // SessaoResposta devolvida pelo login
}


export async function logout(): Promise<void> {
  // O login renova a sessão e descarta o token anterior: busca um novo.
  const csrf = await obterCsrf();
  const res = await fetchComTimeout(`${API_URL}/auth/logout`, {
    method: 'POST',
    credentials: 'include',
    headers: { [csrf.headerName]: csrf.token },
  });
  if (!res.ok) throw new Error('Falha no logout.');
}


// null = não há sessão ativa (401)
export async function consultarSessao(): Promise<Sessao | null> {
  const controle = new AbortController();
  const limite = setTimeout(() => controle.abort(), 5000); // 5 s
  try {
    const res = await fetch(`${API_URL}/auth/sessao`, {
      credentials: 'include',
      headers: { Accept: 'application/json' },
      signal: controle.signal,
    });
    if (res.status === 401) return null;
    if (!res.ok) throw new Error('Falha ao consultar a sessão.');
    return res.json();
  } finally {
    clearTimeout(limite);
  }
}


let aoExpirar: (() => void) | null = null;
export function definirAoExpirar(fn: (() => void) | null) {
  aoExpirar = fn;
}

let aoExigirTrocaSenha: (() => Promise<void>) | null = null;
export function definirAoExigirTrocaSenha(fn: (() => Promise<void>) | null) {
  aoExigirTrocaSenha = fn;
}

export async function requisitar(caminho: string, init: RequestInit = {}): Promise<Response> {
  const res = await fetchComTimeout(`${API_URL}${caminho}`, {
    ...init,
    credentials: 'include',
    headers: { Accept: 'application/json', ...(init.headers as Record<string, string>) },
  });
  if (res.status === 401) aoExpirar?.();
  if (res.status === 403 && aoExigirTrocaSenha) {
    const erro = await res.clone().json().catch(() => null);
    if (erro?.codigo === 'TROCA_SENHA_OBRIGATORIA') {
      await aoExigirTrocaSenha?.();
    }
  }
  return res;
}

async function fetchComTimeout(
  url: string,
  init: RequestInit = {},
  ms = 10000
): Promise<Response> {
  const controle = new AbortController();
  const limite = setTimeout(() => controle.abort(), ms);
  try {
    return await fetch(url, { ...init, signal: controle.signal });
  } finally {
    clearTimeout(limite);
  }
}

// POST autenticado: busca o token CSRF e o envia no cabeçalho.
// Um 401 volta o app ao login, como em requisitar.
export async function requisitarAlteracao(
  caminho: string,
  init: RequestInit = {}
): Promise<Response> {
  const csrf = await obterCsrf();
  return requisitar(caminho, {
    ...init,
    method: init.method ?? 'POST',
    headers: {
      ...(init.headers as Record<string, string>),
      [csrf.headerName]: csrf.token,
    },
  });
}

type CampoSenhaApi = 'senhaAtual' | 'novaSenha';

type ErroSenhaApi = {
  codigo?: string;
  errosCampos?: Partial<Record<CampoSenhaApi, string>>;
};

export class AlteracaoSenhaError extends Error {
  constructor(
    public readonly codigo: string,
    public readonly errosCampos: ErroSenhaApi['errosCampos'] = {},
  ) {
    super(codigo);
    this.name = 'AlteracaoSenhaError';
  }
}

export async function alterarSenha(
  senhaAtual: string,
  novaSenha: string,
): Promise<Sessao> {
  const resposta = await requisitarAlteracao('/auth/senha', {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ senhaAtual, novaSenha }),
  });

  if (resposta.ok) return resposta.json();

  const erro: ErroSenhaApi | null = await resposta.json().catch(() => null);

  if (resposta.status === 403 && erro?.codigo === 'CSRF_INVALIDO') {
    // O Spring pode rejeitar o CSRF antes de verificar a autenticação.
    if ((await consultarSessao()) === null) {
      aoExpirar?.();
      throw new AlteracaoSenhaError('AUTENTICACAO_NECESSARIA');
    }
  }

  throw new AlteracaoSenhaError(
    erro?.codigo ?? 'FALHA_ALTERACAO_SENHA',
    erro?.errosCampos,
  );
}
