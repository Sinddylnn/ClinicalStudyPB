import React, { useCallback, useRef, useState } from 'react';
import {
  ActivityIndicator,
  Platform,
  Pressable,
  RefreshControl,
  SafeAreaView,
  ScrollView,
  StatusBar,
  StyleSheet,
  Text,
  View,
} from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import {
  useFocusEffect,
  useLocalSearchParams,
  useRouter,
} from 'expo-router';

import PedidoRetiradaModal from '../../../components/PedidoRetiradaModal';

import {
  listarEstudos,
  listarProximasVisitas,
  listarHistoricoVisitas,
  pedirRetirada,
} from '../../../services/participanteService';

import type {
  EstudoParticipante,
  VisitaParticipante,
  PedidoRetirada,
  ErroDaApi,
} from '../../../services/participanteService';

// ---------- Rótulos ----------

const ROTULO_VISITA: Record<string, string> = {
  AGENDADA: 'Agendada',
  REALIZADA: 'Realizada',
  AUSENTE: 'Ausente',
  CANCELADA: 'Cancelada',
};

const ESTADOS_ELEGIVEIS = ['RECRUTAMENTO', 'EXECUCAO'];

// ---------- Funções auxiliares ----------

function formatarData(data?: string | null): string {
  if (!data) return 'Não informada';

  // Evita alterações de dia causadas pelo fuso horário
  // quando o backend retorna somente a data.
  const partes = /^(\d{4})-(\d{2})-(\d{2})$/.exec(data);

  if (partes) {
    return `${partes[3]}/${partes[2]}/${partes[1]}`;
  }

  const valor = new Date(data);

  if (Number.isNaN(valor.getTime())) {
    return 'Não informada';
  }

  return valor.toLocaleDateString('pt-BR');
}

function formatarDataHora(data?: string | null): string {
  if (!data) return 'Não informada';

  const valor = new Date(data);

  if (Number.isNaN(valor.getTime())) {
    return 'Não informada';
  }

  const dia = valor.toLocaleDateString('pt-BR');

  const hora = valor.toLocaleTimeString('pt-BR', {
    hour: '2-digit',
    minute: '2-digit',
  });

  return `${dia} às ${hora}`;
}

function pedidoMaisRecente(
  pedidos: PedidoRetirada[] = []
): PedidoRetirada | null {
  if (pedidos.length === 0) return null;

  return [...pedidos].sort(
    (a, b) =>
      new Date(b.solicitadaEm).getTime() -
        new Date(a.solicitadaEm).getTime() ||
      b.id - a.id
  )[0];
}

function ordenarVisitas(
  visitas: VisitaParticipante[]
): VisitaParticipante[] {
  return [...visitas].sort(
    (a, b) =>
      new Date(a.dataHora).getTime() -
        new Date(b.dataHora).getTime()
  );
}

function mensagemErroRetirada(erro: unknown): string {
  const falha = erro as ErroDaApi;

  switch (falha?.codigo) {
    case 'SOLICITACAO_JA_PENDENTE':
      return 'Já existe uma solicitação de retirada pendente para este estudo.';

    case 'PARTICIPACAO_INVALIDA':
      return 'Sua participação não permite uma nova solicitação de retirada.';

    case 'ESTADO_ESTUDO_INVALIDO':
      return 'O estudo não está em uma situação que permite solicitar a retirada.';

    case 'VALIDACAO_INVALIDA':
      return (
        falha.errosCampos?.motivo ??
        'Verifique as informações preenchidas.'
      );
  }

  if (falha?.status === 401) {
    return 'Sua sessão expirou. Entre novamente no aplicativo.';
  }

  if (falha?.status === 403) {
    return 'Você não possui permissão para realizar esta solicitação.';
  }

  if (falha?.status === 404) {
    return 'Sua participação neste estudo não foi encontrada.';
  }

  if (falha?.status === 409) {
    return 'Já existe uma solicitação de retirada pendente.';
  }

  return 'Não foi possível solicitar a retirada. Tente novamente.';
}

// ---------- Componentes auxiliares ----------

function Secao({
  titulo,
  children,
}: {
  titulo: string;
  children: React.ReactNode;
}) {
  return (
    <View style={styles.secao}>
      <Text style={styles.tituloSecao}>{titulo}</Text>
      {children}
    </View>
  );
}

function CartaoVisita({
  visita,
}: {
  visita: VisitaParticipante;
}) {
  const realizada = visita.situacao === 'REALIZADA';
  const agendada = visita.situacao === 'AGENDADA';
  const ausente = visita.situacao === 'AUSENTE';

  const cor = realizada
    ? '#15803D'
    : agendada
      ? '#0E7C86'
      : ausente
        ? '#B45309'
        : '#64748B';

  const fundo = realizada
    ? '#E7F6EC'
    : agendada
      ? '#E0F2F3'
      : ausente
        ? '#FEF3C7'
        : '#F1F5F9';

  return (
    <View style={styles.cartaoVisita} testID="visita-estudo">
      <View style={[styles.iconeVisita, { backgroundColor: fundo }]}>
        <Ionicons
          name={realizada ? 'checkmark-circle-outline' : 'calendar-outline'}
          size={20}
          color={cor}
        />
      </View>

      <View style={styles.infoVisita}>
        <Text style={styles.nomeVisita}>{visita.titulo}</Text>

        <Text style={styles.dataVisita}>
          {formatarDataHora(visita.dataHora)}
        </Text>
      </View>

      <View style={[styles.badgeVisita, { backgroundColor: fundo }]}>
        <Text style={[styles.textoBadgeVisita, { color: cor }]}>
          {ROTULO_VISITA[visita.situacao] ?? visita.situacao}
        </Text>
      </View>
    </View>
  );
}

function SituacaoRetirada({
  pedido,
}: {
  pedido: PedidoRetirada;
}) {
  const pendente = pedido.situacao === 'PENDENTE';

  const cor = pendente ? '#B45309' : '#475569';

  return (
    <View
      style={[
        styles.pedidoBox,
        !pendente && styles.pedidoConcluido,
      ]}
      testID="situacao-pedido-retirada"
    >
      <View style={styles.pedidoHeader}>
        <Ionicons
          name={
            pendente
              ? 'time-outline'
              : 'checkmark-circle-outline'
          }
          size={22}
          color={cor}
        />

        <Text style={[styles.pedidoTitulo, { color: cor }]}>
          {pendente
            ? 'Solicitação de retirada pendente'
            : 'Solicitação de retirada concluída'}
        </Text>
      </View>

      <Text style={styles.pedidoTexto}>
        Solicitada em: {formatarDataHora(pedido.solicitadaEm)}
      </Text>

      {!!pedido.motivo && (
        <Text style={styles.pedidoTexto}>
          Motivo: {pedido.motivo}
        </Text>
      )}

      {!pendente && !!pedido.encerradaEm && (
        <Text style={styles.pedidoTexto}>
          Concluída em: {formatarDataHora(pedido.encerradaEm)}
        </Text>
      )}

      <Text style={styles.pedidoDescricao}>
        {pendente
          ? 'Sua solicitação está aguardando a conclusão pela coordenação do estudo.'
          : 'Sua solicitação de retirada foi concluída.'}
      </Text>
    </View>
  );
}

// ---------- Tela principal ----------

export default function DetalheEstudoScreen() {
  const router = useRouter();

  const { id } = useLocalSearchParams<{ id: string }>();

  const estudoId = Number(id);

  const [estudo, setEstudo] =
    useState<EstudoParticipante | null>(null);

  const [visitas, setVisitas] =
    useState<VisitaParticipante[]>([]);

  const [carregando, setCarregando] = useState(true);
  const [atualizando, setAtualizando] = useState(false);
  const [erro, setErro] = useState<string | null>(null);

  const [modalVisivel, setModalVisivel] = useState(false);
  const [enviando, setEnviando] = useState(false);
  const [erroRetirada, setErroRetirada] =
    useState<string | null>(null);

  const bloqueioEnvio = useRef(false);
  const versaoCarga = useRef(0);

  // ---------- Carregamento ----------

  const carregar = useCallback(async () => {
    const versao = ++versaoCarga.current;

    try {
      setErro(null);

      if (
        !Number.isSafeInteger(estudoId) ||
        estudoId <= 0
      ) {
        setEstudo(null);
        setErro('Estudo inválido.');
        return;
      }

      const estudos = await listarEstudos();

      if (versao !== versaoCarga.current) return;

      const encontrado = estudos.find(
        (item) => item.estudoId === estudoId
      );

      if (!encontrado) {
        setEstudo(null);
        setVisitas([]);
        setErro('Sua participação neste estudo não foi encontrada.');
        return;
      }

      setEstudo(encontrado);

      const [proximas, historico] = await Promise.all([
        encontrado.situacaoParticipacao === 'RETIRADA'
          ? Promise.resolve([] as VisitaParticipante[])
          : listarProximasVisitas(estudoId),

        listarHistoricoVisitas(estudoId),
      ]);

      if (versao !== versaoCarga.current) return;

      // Evita duplicidades entre próximas visitas e histórico.
      const visitasUnicas = new Map<number, VisitaParticipante>();

      for (const visita of [...proximas, ...historico]) {
        visitasUnicas.set(visita.id, visita);
      }

      setVisitas(
        ordenarVisitas(Array.from(visitasUnicas.values()))
      );
    } catch {
      if (versao !== versaoCarga.current) return;

      setErro(
        'Não foi possível carregar os detalhes do estudo. Tente novamente.'
      );
    } finally {
      if (versao === versaoCarga.current) {
        setCarregando(false);
      }
    }
  }, [estudoId]);

  useFocusEffect(
    useCallback(() => {
      void carregar();

      return () => {
        versaoCarga.current += 1;
      };
    }, [carregar])
  );

  const atualizar = async () => {
    setAtualizando(true);

    try {
      await carregar();
    } finally {
      setAtualizando(false);
    }
  };

  // ---------- Situação da participação ----------

  const retirada =
    estudo?.situacaoParticipacao === 'RETIRADA';

  const pedidos = estudo?.solicitacoesRetirada ?? [];

  const pedidoPendente = pedidos.find(
    (pedido) => pedido.situacao === 'PENDENTE'
  );

  const pedido = pedidoPendente ?? pedidoMaisRecente(pedidos);

  const pedidoConcluido = pedidoMaisRecente(
    pedidos.filter((item) => item.situacao === 'CONCLUIDA')
  );

  const podeSolicitarRetirada =
    !!estudo &&
    !erro &&
    estudo.situacaoParticipacao === 'ATIVA' &&
    ESTADOS_ELEGIVEIS.includes(estudo.estado) &&
    !pedidoPendente;

  // ---------- Retirada voluntária ----------

  const abrirModal = () => {
    if (!podeSolicitarRetirada || bloqueioEnvio.current) return;

    setErroRetirada(null);
    setModalVisivel(true);
  };

  const fecharModal = () => {
    if (bloqueioEnvio.current) return;

    setModalVisivel(false);
    setErroRetirada(null);
  };

  const confirmarRetirada = async (motivo?: string) => {
    if (!podeSolicitarRetirada || bloqueioEnvio.current) return;

    bloqueioEnvio.current = true;
    setEnviando(true);
    setErroRetirada(null);

    try {
      const novoPedido = await pedirRetirada(
        estudoId,
        motivo ? { motivo } : {}
      );

      // Atualiza imediatamente a situação apresentada.
      // A participação permanece ativa até a conclusão.
      setEstudo((anterior) => {
        if (!anterior || anterior.estudoId !== estudoId) {
          return anterior;
        }

        return {
          ...anterior,
          solicitacoesRetirada: [
            novoPedido,
            ...(anterior.solicitacoesRetirada ?? []).filter(
              (item) => item.id !== novoPedido.id
            ),
          ],
        };
      });

      setModalVisivel(false);

      // Sincroniza os dados com o backend.
      await carregar();
    } catch (falha) {
      setErroRetirada(mensagemErroRetirada(falha));
    } finally {
      bloqueioEnvio.current = false;
      setEnviando(false);
    }
  };

  const voltar = () => {
    if (router.canGoBack()) {
      router.back();
    } else {
      router.replace('/(tabs)/estudos');
    }
  };

  // ---------- Interface ----------

  return (
    <SafeAreaView style={styles.safeArea}>
      <View style={styles.container}>
        <View style={styles.header}>
          <Pressable
            style={styles.botaoVoltar}
            onPress={voltar}
            accessibilityRole="button"
            accessibilityLabel="Voltar para meus estudos"
            hitSlop={10}
          >
            <Ionicons
              name="arrow-back"
              size={24}
              color="#FFFFFF"
            />
          </Pressable>

          <View style={styles.headerInfo}>
            <Text style={styles.headerTitulo}>
              {estudo?.titulo ?? 'Detalhe do estudo'}
            </Text>

            {estudo && (
              <Text style={styles.headerSubtitulo}>
                {retirada
                  ? pedidoConcluido?.encerradaEm
                    ? `Retirada em ${formatarData(
                        pedidoConcluido.encerradaEm
                      )}`
                    : 'Participação retirada'
                  : estudo.dataInclusao
                    ? `Participação ativa desde ${formatarData(
                        estudo.dataInclusao
                      )}`
                    : 'Participação ativa'}
              </Text>
            )}
          </View>
        </View>

        <ScrollView
          style={styles.contentContainer}
          contentContainerStyle={styles.content}
          refreshControl={
            <RefreshControl
              refreshing={atualizando}
              onRefresh={atualizar}
            />
          }
        >
          {carregando && (
            <View style={styles.carregamento}>
              <ActivityIndicator
                size="large"
                color="#0E7C86"
              />

              <Text style={styles.textoSecundario}>
                Carregando detalhes do estudo...
              </Text>
            </View>
          )}

          {!!erro && (
            <View
              style={styles.erroBox}
              accessibilityRole="alert"
              testID="erro-detalhe-estudo"
            >
              <Ionicons
                name="alert-circle-outline"
                size={20}
                color="#DC2626"
              />

              <View style={styles.erroConteudo}>
                <Text style={styles.erroTexto}>{erro}</Text>

                <Pressable
                  onPress={atualizar}
                  accessibilityRole="button"
                >
                  <Text style={styles.tentarNovamente}>
                    Tentar novamente
                  </Text>
                </Pressable>
              </View>
            </View>
          )}

          {!carregando && estudo && (
            <>
              {/* Situação da participação */}

              <View
                style={[
                  styles.participacaoBox,
                  retirada && styles.participacaoRetirada,
                ]}
                testID="situacao-participacao"
              >
                <Ionicons
                  name={
                    retirada
                      ? 'information-circle-outline'
                      : 'checkmark-circle-outline'
                  }
                  size={24}
                  color={retirada ? '#64748B' : '#15803D'}
                />

                <View style={styles.participacaoInfo}>
                  <Text
                    style={[
                      styles.participacaoTitulo,
                      retirada && styles.textoRetirada,
                    ]}
                  >
                    {retirada ? 'Retirada' : 'Participação ativa'}
                  </Text>

                  <Text
                    style={[
                      styles.participacaoDescricao,
                      retirada && styles.textoRetirada,
                    ]}
                  >
                    {retirada
                      ? 'Seu histórico de visitas continua disponível para consulta. Não é possível realizar novas solicitações neste estudo.'
                      : 'Você está incluída neste estudo.'}
                  </Text>
                </View>
              </View>

              {/* Informações do estudo */}

              {!retirada && (
                <Secao titulo="Sobre o estudo">
                  <View style={styles.cartaoInformacoes}>
                    <Text style={styles.label}>Objetivo</Text>

                    <Text style={styles.descricao}>
                      {estudo.objetivo || 'Não informado.'}
                    </Text>

                    <View style={styles.divider} />

                    <Text style={styles.label}>Período</Text>

                    <View style={styles.linhaInformacao}>
                      <Ionicons
                        name="calendar-outline"
                        size={17}
                        color="#64748B"
                      />

                      <Text style={styles.descricao}>
                        {formatarData(estudo.dataInicio)}
                        {' a '}
                        {formatarData(estudo.dataFim)}
                      </Text>
                    </View>
                  </View>
                </Secao>
              )}

              {/* Período da participação retirada */}

              {retirada && (
                <Secao titulo="Participação no estudo">
                  <View style={styles.cartaoInformacoes}>
                    <Text style={styles.label}>
                      Período de participação
                    </Text>

                    <View style={styles.linhaInformacao}>
                      <Ionicons
                        name="calendar-outline"
                        size={17}
                        color="#64748B"
                      />

                      <Text style={styles.descricao}>
                        {formatarData(estudo.dataInclusao)}
                        {' a '}
                        {formatarData(pedidoConcluido?.encerradaEm)}
                      </Text>
                    </View>
                  </View>
                </Secao>
              )}

              {/* Visitas */}

              <Secao
                titulo={
                  retirada
                    ? 'Histórico de visitas'
                    : 'Visitas do estudo'
                }
              >
                {visitas.length === 0 && !erro && (
                  <View style={styles.vazioBox}>
                    <Ionicons
                      name="calendar-outline"
                      size={24}
                      color="#94A3B8"
                    />

                    <Text style={styles.textoSecundario}>
                      Nenhuma visita disponível.
                    </Text>
                  </View>
                )}

                {visitas.map((visita) => (
                  <CartaoVisita
                    key={visita.id}
                    visita={visita}
                  />
                ))}
              </Secao>

              {/* Situação da solicitação de retirada */}

              {!!pedido && (
                <Secao titulo="Solicitação de retirada">
                  <SituacaoRetirada pedido={pedido} />
                </Secao>
              )}

              {/* Ação de retirada voluntária */}

              {podeSolicitarRetirada && (
                <Pressable
                  style={styles.botaoRetirada}
                  onPress={abrirModal}
                  accessibilityRole="button"
                  testID="solicitar-retirada"
                >
                  <Ionicons
                    name="exit-outline"
                    size={20}
                    color="#DC2626"
                  />

                  <Text style={styles.textoBotaoRetirada}>
                    Solicitar retirada do estudo
                  </Text>
                </Pressable>
              )}
            </>
          )}
        </ScrollView>

        {/* Modal de confirmação */}

        {!!estudo && (
          <PedidoRetiradaModal
            visivel={modalVisivel}
            tituloEstudo={estudo.titulo}
            enviando={enviando}
            erro={erroRetirada}
            onCancelar={fecharModal}
            onConfirmar={confirmarRetirada}
          />
        )}
      </View>
    </SafeAreaView>
  );
}

// ---------- Estilos ----------

const styles = StyleSheet.create({
  safeArea: {
    flex: 1,
    backgroundColor: '#0F293B',
  },

  container: {
    flex: 1,
    backgroundColor: '#0F2A3A',
    paddingTop:
      Platform.OS === 'android'
        ? StatusBar.currentHeight
        : 0,
  },

  header: {
    flexDirection: 'row',
    alignItems: 'flex-start',
    paddingHorizontal: 24,
    paddingTop: 20,
    paddingBottom: 24,
    gap: 14,
  },

  botaoVoltar: {
    paddingTop: 3,
  },

  headerInfo: {
    flex: 1,
    gap: 6,
  },

  headerTitulo: {
    fontSize: 22,
    fontWeight: 'bold',
    color: '#FFFFFF',
  },

  headerSubtitulo: {
    fontSize: 13,
    color: '#94A3B8',
    lineHeight: 19,
  },

  contentContainer: {
    flex: 1,
    backgroundColor: '#F8FAFC',
    borderTopLeftRadius: 32,
    borderTopRightRadius: 32,
  },

  content: {
    paddingHorizontal: 20,
    paddingTop: 24,
    paddingBottom: 32,
    gap: 22,
  },

  carregamento: {
    alignItems: 'center',
    paddingVertical: 40,
    gap: 16,
  },

  textoSecundario: {
    fontSize: 13,
    color: '#64748B',
    textAlign: 'center',
  },

  participacaoBox: {
    flexDirection: 'row',
    alignItems: 'flex-start',
    padding: 16,
    gap: 12,
    borderRadius: 12,
    backgroundColor: '#E7F6EC',
    borderWidth: 1,
    borderColor: '#BBF7D0',
  },

  participacaoRetirada: {
    backgroundColor: '#F1F5F9',
    borderColor: '#CBD5E1',
  },

  participacaoInfo: {
    flex: 1,
    gap: 5,
  },

  participacaoTitulo: {
    fontSize: 15,
    fontWeight: 'bold',
    color: '#15803D',
  },

  participacaoDescricao: {
    fontSize: 12,
    lineHeight: 18,
    color: '#15803D',
  },

  textoRetirada: {
    color: '#64748B',
  },

  secao: {
    gap: 12,
  },

  tituloSecao: {
    fontSize: 17,
    fontWeight: 'bold',
    color: '#1E293B',
  },

  cartaoInformacoes: {
    backgroundColor: '#FFFFFF',
    borderRadius: 14,
    borderWidth: 1,
    borderColor: '#E2E8F0',
    padding: 16,
    gap: 10,
  },

  label: {
    fontSize: 13,
    fontWeight: '600',
    color: '#1E293B',
  },

  descricao: {
    flexShrink: 1,
    fontSize: 13,
    lineHeight: 20,
    color: '#64748B',
  },

  divider: {
    height: 1,
    backgroundColor: '#E2E8F0',
    marginVertical: 4,
  },

  linhaInformacao: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
  },

  cartaoVisita: {
    flexDirection: 'row',
    alignItems: 'center',
    backgroundColor: '#FFFFFF',
    borderRadius: 12,
    borderWidth: 1,
    borderColor: '#E2E8F0',
    padding: 12,
    gap: 10,
  },

  iconeVisita: {
    width: 38,
    height: 38,
    borderRadius: 10,
    alignItems: 'center',
    justifyContent: 'center',
  },

  infoVisita: {
    flex: 1,
    gap: 5,
  },

  nomeVisita: {
    fontSize: 13,
    fontWeight: '600',
    color: '#1E293B',
  },

  dataVisita: {
    fontSize: 11,
    color: '#64748B',
  },

  badgeVisita: {
    paddingHorizontal: 8,
    paddingVertical: 4,
    borderRadius: 999,
  },

  textoBadgeVisita: {
    fontSize: 10,
    fontWeight: '600',
  },

  vazioBox: {
    alignItems: 'center',
    padding: 24,
    gap: 10,
    backgroundColor: '#FFFFFF',
    borderRadius: 12,
    borderWidth: 1,
    borderColor: '#E2E8F0',
  },

  pedidoBox: {
    backgroundColor: '#FFFBEB',
    borderWidth: 1,
    borderColor: '#FDE68A',
    borderRadius: 12,
    padding: 16,
    gap: 10,
  },

  pedidoConcluido: {
    backgroundColor: '#F1F5F9',
    borderColor: '#CBD5E1',
  },

  pedidoHeader: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
  },

  pedidoTitulo: {
    flex: 1,
    fontSize: 14,
    fontWeight: 'bold',
  },

  pedidoTexto: {
    fontSize: 12,
    lineHeight: 18,
    color: '#475569',
  },

  pedidoDescricao: {
    fontSize: 12,
    lineHeight: 18,
    color: '#64748B',
  },

  botaoRetirada: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    backgroundColor: '#FFFFFF',
    borderWidth: 1,
    borderColor: '#DC2626',
    borderRadius: 12,
    padding: 16,
    gap: 8,
  },

  textoBotaoRetirada: {
    flexShrink: 1,
    fontSize: 14,
    fontWeight: '600',
    color: '#DC2626',
    textAlign: 'center',
  },

  erroBox: {
    flexDirection: 'row',
    alignItems: 'flex-start',
    padding: 14,
    gap: 10,
    borderRadius: 12,
    backgroundColor: '#FEF2F2',
    borderWidth: 1,
    borderColor: '#FECACA',
  },

  erroConteudo: {
    flex: 1,
    gap: 8,
  },

  erroTexto: {
    fontSize: 13,
    lineHeight: 19,
    color: '#B91C1C',
  },

  tentarNovamente: {
    fontSize: 13,
    fontWeight: '600',
    color: '#B91C1C',
    textDecorationLine: 'underline',
  },
});