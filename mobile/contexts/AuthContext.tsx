import React, {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useRef,
  useState,
} from 'react';
import { AppState } from 'react-native';
import * as auth from '../services/authService';
import type { Sessao } from '../services/authService';

export type Aviso = 'SESSAO_EXPIRADA' | 'PERFIL_NAO_PARTICIPANTE';

type AuthContextValue = {
  sessao: Sessao | null;
  autenticado: boolean;
  restaurando: boolean;
  aviso: Aviso | null;
  entrar: (email: string, senha: string) => Promise<void>;
  alterarSenha: (senhaAtual: string, novaSenha: string) => Promise<void>;
  sair: () => Promise<void>;
  limparAviso: () => void;
};

const AuthContext = createContext<AuthContextValue | null>(null);

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);

  if (!ctx) {
    throw new Error('useAuth deve ser usado dentro de AuthProvider.');
  }

  return ctx;
}

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [sessao, setSessao] = useState<Sessao | null>(null);
  const [restaurando, setRestaurando] = useState(true);
  const [aviso, setAviso] = useState<Aviso | null>(null);

  const sessaoRef = useRef<Sessao | null>(null);
  sessaoRef.current = sessao;

  const aceitar = useCallback(async (nova: Sessao) => {
    if (nova.perfil !== 'PARTICIPANTE') {
      auth.logout().catch(() => {
        // Se o logout falhar, a sessão no servidor expira por inatividade.
      });
      setSessao(null);
      setAviso('PERFIL_NAO_PARTICIPANTE');
      return;
    }

    setAviso(null);
    setSessao(nova);
  }, []);

  const expirar = useCallback(() => {
    if (!sessaoRef.current) return;

    setSessao(null);
    setAviso('SESSAO_EXPIRADA');
  }, []);

  const entrar = useCallback(
    async (email: string, senha: string) => {
      await aceitar(await auth.login(email, senha));
    },
    [aceitar],
  );

  const alterarSenha = useCallback(
    async (senhaAtual: string, novaSenha: string) => {
      const sessaoInicial = sessaoRef.current;

      if (!sessaoInicial) {
        throw new auth.AlteracaoSenhaError('AUTENTICACAO_NECESSARIA');
      }

      const sessaoAtualizada = await auth.alterarSenha(senhaAtual, novaSenha);
      setSessao((atual) => (atual === sessaoInicial ? sessaoAtualizada : atual));
    },
    [],
  );

  const sair = useCallback(async () => {
    try {
      await auth.logout();
    } catch {
      // Se o logout falhar, a sessão no servidor expira por inatividade.
    } finally {
      setAviso(null);
      setSessao(null);
    }
  }, []);

  const limparAviso = useCallback(() => {
    setAviso(null);
  }, []);

  useEffect(() => {
    auth.definirAoExpirar(expirar);

    return () => auth.definirAoExpirar(null);
  }, [expirar]);

  // Recupera a sessão ao abrir o aplicativo.
  useEffect(() => {
    let ativo = true;

    auth
      .consultarSessao()
      .then((atual) => {
        if (ativo && atual) return aceitar(atual);
      })
      .catch(() => {
        // Sem conexão, o aplicativo mostra o login.
      })
      .finally(() => {
        if (ativo) setRestaurando(false);
      });

    return () => {
      ativo = false;
    };
  }, [aceitar]);

  // Confere se a sessão ainda existe quando o app volta ao primeiro plano.
  useEffect(() => {
    if (!sessao) return;

    const inscricao = AppState.addEventListener('change', async (estado) => {
      if (estado !== 'active') return;

      try {
        if ((await auth.consultarSessao()) === null && sessaoRef.current === sessao) {
          expirar();
        }
      } catch {
        // Sem conexão, o aplicativo mantém a sessão local.
      }
    });

    return () => inscricao.remove();
  }, [sessao, expirar]);

  const value = useMemo(
    () => ({
      sessao,
      autenticado: sessao !== null,
      restaurando,
      aviso,
      entrar,
      alterarSenha,
      sair,
      limparAviso,
    }),
    [sessao, restaurando, aviso, entrar, alterarSenha, sair, limparAviso],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
