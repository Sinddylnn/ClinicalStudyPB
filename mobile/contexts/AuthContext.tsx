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
  const [aviso, setAviso] = useState<Aviso | null>(null);

  const sessaoRef = useRef<Sessao | null>(null);
  sessaoRef.current = sessao;

  const expirar = useCallback(() => {
    if (!sessaoRef.current) return;

    setSessao(null);
    setAviso('SESSAO_EXPIRADA');
  }, []);

  const entrar = useCallback(async (email: string, senha: string) => {
    const novaSessao = await auth.login(email, senha);

    if (novaSessao.perfil !== 'PARTICIPANTE') {
      auth.logout().catch(() => {
        // Se o logout falhar, a sessão no servidor expira por inatividade.
      });
      setSessao(null);
      setAviso('PERFIL_NAO_PARTICIPANTE');
      return;
    }

    setAviso(null);
    setSessao(novaSessao);
  }, []);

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

  // Verifica a sessão em uso quando o app volta ao primeiro plano.
  useEffect(() => {
    if (!sessao) return;

    const inscricao = AppState.addEventListener('change', async (estado) => {
      if (estado !== 'active') return;

      try {
        const sessaoNoServidor = await auth.consultarSessao();

        if (sessaoNoServidor === null && sessaoRef.current === sessao) {
          expirar();
        }
      } catch {
        // Se a consulta falhar, mantém a sessão local.
      }
    });

    return () => inscricao.remove();
  }, [sessao, expirar]);

  const value = useMemo<AuthContextValue>(
    () => ({
      sessao,
      autenticado: sessao !== null,
      restaurando: false,
      aviso,
      entrar,
      alterarSenha,
      sair,
      limparAviso,
    }),
    [sessao, aviso, entrar, alterarSenha, sair, limparAviso],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
