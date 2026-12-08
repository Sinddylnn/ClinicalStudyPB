import { Ionicons } from '@expo/vector-icons';
import { useRouter } from 'expo-router';
import { StatusBar } from 'expo-status-bar';
import { useEffect, useRef, useState } from 'react';
import {
  ActivityIndicator,
  KeyboardAvoidingView,
  Platform,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  View,
} from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { useAuth } from '../contexts/AuthContext';
import { AlteracaoSenhaError } from '../services/authService';

type Campo = 'senhaAtual' | 'novaSenha' | 'confirmacao';
type Senhas = Record<Campo, string>;
type Erros = Partial<Record<Campo, string>>;

const SENHAS_VAZIAS: Senhas = {
  senhaAtual: '',
  novaSenha: '',
  confirmacao: '',
};

const CAMPOS: { nome: Campo; rotulo: string }[] = [
  { nome: 'senhaAtual', rotulo: 'Senha atual' },
  { nome: 'novaSenha', rotulo: 'Nova senha' },
  { nome: 'confirmacao', rotulo: 'Confirme a nova senha' },
];

// Mesmo conjunto de caracteres em branco usado por String.isBlank() no Java.
const EM_BRANCO =
  /^[\t-\r\u001c-\u0020\u1680\u2000-\u2006\u2008-\u200a\u2028\u2029\u205f\u3000]*$/u;

function bytesUtf8(valor: string): number {
  let bytes = 0;

  for (const caractere of valor) {
    const ponto = caractere.codePointAt(0)!;

    if (ponto <= 0x7f || (ponto >= 0xd800 && ponto <= 0xdfff)) bytes += 1;
    else if (ponto <= 0x7ff) bytes += 2;
    else if (ponto <= 0xffff) bytes += 3;
    else bytes += 4;
  }

  return bytes;
}

function validar({ senhaAtual, novaSenha, confirmacao }: Senhas): Erros {
  const erros: Erros = {};

  if (EM_BRANCO.test(senhaAtual)) {
    erros.senhaAtual = 'Informe a senha atual.';
  }

  if (EM_BRANCO.test(novaSenha)) {
    erros.novaSenha = 'Informe a nova senha.';
  } else if (novaSenha.length < 8) {
    erros.novaSenha = 'A nova senha deve ter pelo menos 8 caracteres.';
  } else if (bytesUtf8(novaSenha) > 72) {
    erros.novaSenha = 'A nova senha deve ter no máximo 72 bytes em UTF-8.';
  } else if (novaSenha === senhaAtual) {
    erros.novaSenha = 'A nova senha deve ser diferente da senha atual.';
  }

  if (!confirmacao) {
    erros.confirmacao = 'Confirme a nova senha.';
  } else if (confirmacao !== novaSenha) {
    erros.confirmacao = 'As senhas não coincidem.';
  }

  return erros;
}

export function CartaoSenhaAlterada() {
  return (
    <View
      testID="cartao-senha-alterada"
      accessibilityRole="alert"
      accessibilityLiveRegion="polite"
      style={styles.cartaoSucesso}
    >
      <View style={styles.linhaSucesso}>
        <Ionicons name="checkmark-circle-outline" size={18} color="#15803D" />
        <Text style={styles.tituloSucesso}>Senha alterada</Text>
      </View>
      <Text style={styles.textoSucesso}>
        Use a nova senha da próxima vez que entrar.
      </Text>
    </View>
  );
}

type Props = {
  aoVoltar?: () => void;
};

export default function AlterarSenhaScreen({ aoVoltar }: Props) {
  const router = useRouter();
  const insets = useSafeAreaInsets();
  const { sessao, alterarSenha, sair } = useAuth();
  const trocaPendente = sessao?.deveTrocarSenha === true;

  const [senhas, setSenhas] = useState<Senhas>(SENHAS_VAZIAS);
  const [mostrarNovaSenha, setMostrarNovaSenha] = useState(false);
  const [erros, setErros] = useState<Erros>({});
  const [mensagem, setMensagem] = useState('');
  const [ocupada, setOcupada] = useState(false);
  const [concluida, setConcluida] = useState(false);
  const operacaoEmCurso = useRef(false);

  // A rota obrigatória continua montada até as abas serem liberadas.
  useEffect(() => {
    if (aoVoltar || !sessao || trocaPendente || ocupada) return;

    if (concluida) {
      router.replace({
        pathname: '/(tabs)/perfil',
        params: { senhaAlterada: '1' },
      });
    } else {
      router.replace('/(tabs)/perfil');
    }
  }, [aoVoltar, sessao, trocaPendente, ocupada, concluida, router]);

  function editar(campo: Campo, valor: string) {
    setSenhas((atual) => ({ ...atual, [campo]: valor }));

    if (campo === 'novaSenha' && valor.length === 0) {
      setMostrarNovaSenha(false);
    }

    setErros({});
    setMensagem('');
  }

  async function salvar() {
    if (operacaoEmCurso.current || concluida) return;

    const errosFormulario = validar(senhas);
    setErros(errosFormulario);
    setMensagem('');

    if (Object.keys(errosFormulario).length > 0) return;

    operacaoEmCurso.current = true;
    setOcupada(true);

    try {
      await alterarSenha(senhas.senhaAtual, senhas.novaSenha);
      setSenhas(SENHAS_VAZIAS);
      setMostrarNovaSenha(false);
      setConcluida(true);
    } catch (erro) {
      const falhaGenerica = 'Não foi possível alterar a senha. Tente novamente.';

      if (!(erro instanceof AlteracaoSenhaError)) {
        setMensagem(falhaGenerica);
      } else if (erro.codigo === 'SENHA_ATUAL_INCORRETA') {
        setErros({ senhaAtual: 'A senha atual está incorreta.' });
      } else if (erro.codigo === 'SENHA_NOVA_IGUAL_ATUAL') {
        setErros({ novaSenha: 'A nova senha deve ser diferente da senha atual.' });
      } else if (erro.codigo === 'VALIDACAO_INVALIDA') {
        const errosApi = {
          senhaAtual: erro.errosCampos?.senhaAtual,
          novaSenha: erro.errosCampos?.novaSenha,
        };

        setErros(errosApi);

        if (!errosApi.senhaAtual && !errosApi.novaSenha) {
          setMensagem('Confira os campos informados.');
        }
      } else if (erro.codigo === 'CSRF_INVALIDO') {
        setMensagem(
          'Não foi possível validar a proteção da sessão. Tente novamente.',
        );
      } else if (erro.codigo !== 'AUTENTICACAO_NECESSARIA') {
        setMensagem(falhaGenerica);
      }
    } finally {
      operacaoEmCurso.current = false;
      setOcupada(false);
    }
  }

  async function encerrarSessao() {
    if (operacaoEmCurso.current) return;

    operacaoEmCurso.current = true;
    setOcupada(true);

    try {
      await sair();
    } finally {
      operacaoEmCurso.current = false;
      setOcupada(false);
    }
  }

  return (
    <KeyboardAvoidingView
      style={styles.tela}
      behavior={Platform.OS === 'ios' ? 'padding' : 'height'}
    >
      <StatusBar style="light" />

      <View style={[styles.cabecalho, { paddingTop: insets.top + 16 }]}>
        {aoVoltar && (
          <Pressable
            accessibilityRole="button"
            accessibilityLabel="Voltar ao perfil"
            disabled={ocupada}
            onPress={aoVoltar}
            style={styles.voltar}
          >
            <Ionicons name="arrow-back" size={24} color="#FFFFFF" />
          </Pressable>
        )}

        <Text accessibilityRole="header" style={styles.titulo}>
          Alterar senha
        </Text>

        <Text style={styles.subtitulo}>
          {trocaPendente
            ? 'Altere sua senha para acessar o aplicativo.'
            : 'Segurança da sua conta'}
        </Text>
      </View>

      <ScrollView
        style={styles.painel}
        contentContainerStyle={[
          styles.formulario,
          { paddingBottom: aoVoltar ? 24 : insets.bottom + 24 },
        ]}
        keyboardShouldPersistTaps="handled"
      >
        {concluida ? (
          <CartaoSenhaAlterada />
        ) : (
          <>
            {!!mensagem && (
              <Text accessibilityRole="alert" style={styles.mensagem}>
                {mensagem}
              </Text>
            )}

            {CAMPOS.map(({ nome, rotulo }) => {
              const atual = nome === 'senhaAtual';
              const campoNovaSenha = nome === 'novaSenha';

              return (
                <View key={nome} style={styles.campo}>
                  <Text style={styles.rotulo}>{rotulo}</Text>

                  <View style={[styles.caixa, erros[nome] && styles.caixaComErro]}>
                    <Ionicons name="lock-closed-outline" size={16} color="#64748B" />

                    <TextInput
                      testID={`campo-${nome}`}
                      accessibilityLabel={rotulo}
                      style={styles.entrada}
                      secureTextEntry={!campoNovaSenha || !mostrarNovaSenha}
                      autoCapitalize="none"
                      autoCorrect={false}
                      autoComplete={atual ? 'current-password' : 'new-password'}
                      editable={!ocupada}
                      value={senhas[nome]}
                      onChangeText={(valor) => editar(nome, valor)}
                      onSubmitEditing={nome === 'confirmacao' ? salvar : undefined}
                    />

                    {campoNovaSenha && senhas.novaSenha.length > 0 && (
                      <Pressable
                        accessibilityRole="button"
                        accessibilityLabel={
                          mostrarNovaSenha ? 'Ocultar nova senha' : 'Mostrar nova senha'
                        }
                        onPress={() => setMostrarNovaSenha((visivel) => !visivel)}
                        style={styles.botaoVisibilidade}
                      >
                        <Ionicons
                          name={mostrarNovaSenha ? 'eye-off-outline' : 'eye-outline'}
                          size={20}
                          color="#0E5F67"
                        />
                      </Pressable>
                    )}
                  </View>

                  {campoNovaSenha && (
                    <Text style={styles.ajuda}>Use pelo menos 8 caracteres.</Text>
                  )}

                  {!!erros[nome] && (
                    <Text accessibilityRole="alert" style={styles.erro}>
                      {erros[nome]}
                    </Text>
                  )}
                </View>
              );
            })}

            <Pressable
              accessibilityRole="button"
              accessibilityLabel="Salvar senha"
              accessibilityState={{ disabled: ocupada, busy: ocupada }}
              disabled={ocupada}
              onPress={salvar}
              style={[styles.botao, ocupada && styles.botaoOcupado]}
            >
              {ocupada ? (
                <ActivityIndicator color="#FFFFFF" />
              ) : (
                <Text style={styles.textoBotao}>Salvar senha</Text>
              )}
            </Pressable>

            {trocaPendente && (
              <Pressable
                accessibilityRole="button"
                disabled={ocupada}
                onPress={encerrarSessao}
                style={styles.sair}
              >
                <Text style={styles.textoSair}>Sair</Text>
              </Pressable>
            )}
          </>
        )}
      </ScrollView>
    </KeyboardAvoidingView>
  );
}

const styles = StyleSheet.create({
  tela: { flex: 1, backgroundColor: '#0F2A3A' },
  cabecalho: { paddingHorizontal: 24, paddingBottom: 24 },
  voltar: {
    minWidth: 44,
    minHeight: 44,
    justifyContent: 'center',
    alignSelf: 'flex-start',
  },
  titulo: { fontSize: 24, fontWeight: 'bold', color: '#FFFFFF' },
  subtitulo: { marginTop: 4, fontSize: 14, color: '#CBD5E1' },
  painel: {
    flex: 1,
    backgroundColor: '#F8FAFC',
    borderTopLeftRadius: 32,
    borderTopRightRadius: 32,
  },
  formulario: { paddingHorizontal: 20, paddingTop: 28 },
  campo: { marginBottom: 16 },
  rotulo: {
    marginBottom: 6,
    fontSize: 13,
    fontWeight: '600',
    color: '#334155',
  },
  caixa: {
    minHeight: 46,
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
    paddingHorizontal: 12,
    borderWidth: 1,
    borderColor: '#E2E8F0',
    borderRadius: 10,
    backgroundColor: '#FFFFFF',
  },
  caixaComErro: { borderColor: '#DC2626' },
  entrada: { flex: 1, minHeight: 44, fontSize: 14, color: '#1E293B' },
  botaoVisibilidade: {
    width: 44,
    height: 44,
    alignItems: 'center',
    justifyContent: 'center',
  },
  ajuda: { marginTop: 5, fontSize: 12, color: '#64748B' },
  erro: { marginTop: 5, fontSize: 13, color: '#B91C1C' },
  mensagem: {
    marginBottom: 16,
    padding: 12,
    borderRadius: 10,
    color: '#B91C1C',
    backgroundColor: '#FEF2F2',
  },
  botao: {
    minHeight: 48,
    alignItems: 'center',
    justifyContent: 'center',
    borderRadius: 10,
    backgroundColor: '#0E7C86',
  },
  botaoOcupado: { opacity: 0.8 },
  textoBotao: { fontSize: 15, fontWeight: 'bold', color: '#FFFFFF' },
  sair: {
    minHeight: 44,
    marginTop: 8,
    alignItems: 'center',
    justifyContent: 'center',
  },
  textoSair: { fontSize: 14, fontWeight: '600', color: '#B91C1C' },
  cartaoSucesso: {
    gap: 6,
    padding: 12,
    borderRadius: 12,
    borderWidth: 1,
    borderColor: '#E2E8F0',
    backgroundColor: '#F8FAFC',
  },
  linhaSucesso: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
  },
  tituloSucesso: { fontSize: 12, fontWeight: '700', color: '#334155' },
  textoSucesso: { fontSize: 12, lineHeight: 17, color: '#64748B' },
});
