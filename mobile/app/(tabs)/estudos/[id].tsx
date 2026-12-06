import React, { useCallback, useState } from 'react';
import {
  Platform,
  Pressable,
  SafeAreaView,
  ScrollView,
  StatusBar,
  StyleSheet,
  Text,
  View,
} from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { router, useFocusEffect, useLocalSearchParams } from 'expo-router';
import ConfirmarRetiradaModal from '../../../components/ConfirmarRetiradaModal';
import {
  listarEstudos,
  listarHistoricoVisitas,
  listarProximasVisitas,
  pedirRetirada,
} from '../../../services/participanteService';
import type {
  EstudoParticipante,
  SituacaoVisita,
  VisitaParticipante,
} from '../../../services/participanteService';

const MSG_ERRO = 'Não foi possível carregar o estudo. Tente novamente.';
const MSG_INDISPONIVEL = 'Este estudo não está mais disponível.';
const MSG_SEM_VISITAS = 'Este estudo ainda não tem visitas.';
const MSG_ERRO_PEDIDO = 'Não foi possível enviar o pedido. Tente novamente.';

const MENSAGENS_RETIRADA: Record<string, string> = {
  SOLICITACAO_JA_PENDENTE: 'Já existe um pedido de retirada pendente para este estudo.',
  PARTICIPACAO_INVALIDA: 'Sua participação neste estudo não está mais ativa.',
};

function mensagemDaRetirada(e: unknown): string {
  const { status, codigo } = (e ?? {}) as { status?: number; codigo?: string };
  if (codigo && MENSAGENS_RETIRADA[codigo]) return MENSAGENS_RETIRADA[codigo];
  if (status === 409) return MENSAGENS_RETIRADA.SOLICITACAO_JA_PENDENTE;
  if (status === 404) return MSG_INDISPONIVEL;
  return MSG_ERRO_PEDIDO;
}

const PILULA: Record<SituacaoVisita, { rotulo: string; fundo: string; texto: string; ponto: string }> = {
  AGENDADA: { rotulo: 'Agendada', fundo: '#E0EAFF', texto: '#1D4ED8', ponto: '#3B82F6' },
  REALIZADA: { rotulo: 'Realizada', fundo: '#E7F6EC', texto: '#15803D', ponto: '#16A34A' },
  AUSENTE: { rotulo: 'Ausente', fundo: '#FEF3C7', texto: '#B45309', ponto: '#F59E0B' },
  CANCELADA: { rotulo: 'Cancelada', fundo: '#F1F5F9', texto: '#64748B', ponto: '#94A3B8' },
};
const CONFIRMADA = { rotulo: 'Confirmada', fundo: '#E0F2F3', texto: '#0E7C86', ponto: '#0E7C86' };
const PENDENTE = { rotulo: 'Pendente', fundo: '#FEF3C7', texto: '#B45309', ponto: '#F59E0B' };

// Datas no fuso America/Recife (UTC-3, sem horário de verão)
const TEM_FUSO = /(Z|[+-]\d{2}:?\d{2})$/;
const dois = (n: number) => String(n).padStart(2, '0');

function emRecife(iso: string): Date {
  if (TEM_FUSO.test(iso)) return new Date(new Date(iso).getTime() - 3 * 60 * 60 * 1000);
  const [dia, hora] = iso.split('T');
  const [a, m, d] = dia.split('-').map(Number);
  const [h = 0, min = 0] = (hora ?? '').split(':').map(Number);
  return new Date(Date.UTC(a, m - 1, d, h, min));
}

function formatarData(iso: string): string {
  const d = emRecife(iso);
  return `${dois(d.getUTCDate())}/${dois(d.getUTCMonth() + 1)}/${d.getUTCFullYear()}`;
}

function formatarDiaHora(iso: string): string {
  const d = emRecife(iso);
  return `${dois(d.getUTCDate())}/${dois(d.getUTCMonth() + 1)} • ${dois(d.getUTCHours())}:${dois(d.getUTCMinutes())}`;
}

function formatarDataHora(iso: string): string {
  return `${formatarData(iso)} • ${formatarDiaHora(iso).split(' • ')[1]}`;
}

function ListaVisitas({ visitas, comSeta }: { visitas: VisitaParticipante[]; comSeta: boolean }) {
  return (
    <View style={styles.lista}>
      {visitas.map((v, i) => {
        const p =
          v.situacao === 'AGENDADA' && v.presencaConfirmadaEm ? CONFIRMADA : PILULA[v.situacao];
        return (
          <View
            key={`${v.id}-${i}`}
            style={[styles.visita, i > 0 && styles.visitaBorda]}
            testID="linha-visita"
          >
            <View style={styles.visitaInfo}>
              <Text style={styles.visitaTitulo}>{v.titulo}</Text>
              <Text style={styles.visitaData}>{formatarDiaHora(v.dataHora)}</Text>
            </View>
            <View style={[styles.badge, { backgroundColor: p.fundo }]}>
              <View style={[styles.badgeDot, { backgroundColor: p.ponto }]} />
              <Text style={[styles.badgeText, { color: p.texto }]}>{p.rotulo}</Text>
            </View>
            {comSeta && <Ionicons name="chevron-forward" size={16} color="#94A3B8" />}
          </View>
        );
      })}
    </View>
  );
}

export default function EstudoDetalheScreen() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const estudoId = Number(id);

  const [dados, setDados] = useState<{
    estudo: EstudoParticipante | null;
    visitas: VisitaParticipante[];
  } | null>(null);
  const [erro, setErro] = useState(false);
  const [confirmando, setConfirmando] = useState(false);
  const [enviando, setEnviando] = useState(false);
  const [erroPedido, setErroPedido] = useState<string | null>(null);

  const carregar = useCallback(async () => {
    try {
      const [estudos, proximas, historico] = await Promise.all([
        listarEstudos(),
        listarProximasVisitas(estudoId),
        listarHistoricoVisitas(estudoId),
      ]);
      const visitas = [...historico, ...proximas].sort(
        (a, b) => new Date(a.dataHora).getTime() - new Date(b.dataHora).getTime()
      );
      setDados({ estudo: estudos.find((e) => e.estudoId === estudoId) ?? null, visitas });
      setErro(false);
    } catch {
      setErro(true);
    }
  }, [estudoId]);

  useFocusEffect(
    useCallback(() => {
      carregar();
    }, [carregar])
  );

  const enviarPedido = async (motivo: string) => {
  if (enviando) return;
  setErroPedido(null);
  setEnviando(true);
  try {
    await pedirRetirada(estudoId, motivo || undefined);
    setConfirmando(false);
  } catch (e) {
    setErroPedido(mensagemDaRetirada(e));
  } finally {
    setEnviando(false);
    await carregar();
  }
};

  const estudo = dados?.estudo ?? null;
  const retirada = estudo?.situacaoParticipacao === 'RETIRADA';
  const pedidoPendente = (estudo?.solicitacoesRetirada ?? []).find((p) => p.situacao === 'PENDENTE');

  let subtitulo = '';
  if (estudo) {
    if (retirada) {
      subtitulo = estudo.dataRetirada
        ? `Retirada registrada em ${formatarData(estudo.dataRetirada)}`
        : 'Retirada registrada';
    } else {
      subtitulo = estudo.dataInclusao
        ? `Participação ativa desde ${formatarData(estudo.dataInclusao)}`
        : 'Participação ativa';
    }
  }

  return (
    <SafeAreaView style={styles.safeArea}>
      <View style={styles.container}>
        <View style={styles.header}>
          <Pressable
            testID="botao-voltar-estudos"
            accessibilityRole="button"
            onPress={() => router.back()}
            style={styles.voltar}
          >
            <Ionicons name="chevron-back" size={16} color="#5EEAD4" />
            <Text style={styles.voltarTexto}>Meus estudos</Text>
          </Pressable>
          <Text style={styles.title}>{estudo?.titulo ?? 'Estudo'}</Text>
          {!!subtitulo && <Text style={styles.subtitle}>{subtitulo}</Text>}
        </View>

        <ScrollView style={styles.contentContainer} contentContainerStyle={styles.content}>
          {erro && (
            <View style={styles.erroBox} accessibilityRole="alert" testID="erro-estudo">
              <Ionicons name="alert-circle-outline" size={16} color="#DC2626" />
              <Text style={styles.erroText}>{MSG_ERRO}</Text>
            </View>
          )}

          {!erro && !dados && <Text style={styles.suave}>Carregando o estudo...</Text>}

          {dados && !estudo && !erro && <Text style={styles.suave}>{MSG_INDISPONIVEL}</Text>}

          {dados && estudo && retirada && (
            <>
              <View style={styles.card}>
                <View style={styles.situacaoLinha}>
                  <Text style={styles.rotuloPequeno}>Situação</Text>
                  <View style={[styles.badge, { backgroundColor: '#F1F5F9' }]}>
                    <View style={[styles.badgeDot, { backgroundColor: '#94A3B8' }]} />
                    <Text style={[styles.badgeText, { color: '#64748B' }]}>Retirada</Text>
                  </View>
                </View>
                <Text style={styles.texto}>
                  Você saiu deste estudo. O histórico continua disponível para consulta, mas não é
                  possível fazer novas solicitações.
                </Text>
                {!!estudo.dataInclusao && !!estudo.dataRetirada && (
                  <View style={styles.linha}>
                    <Ionicons name="calendar-outline" size={14} color="#64748B" />
                    <Text style={styles.textoPequeno}>
                      {`Participação: ${formatarData(estudo.dataInclusao)} a ${formatarData(estudo.dataRetirada)}`}
                    </Text>
                  </View>
                )}
              </View>

              <Text style={styles.secao}>Histórico de visitas</Text>
              {dados.visitas.length > 0 ? (
                <ListaVisitas visitas={dados.visitas} comSeta={false} />
              ) : (
                <Text style={styles.suave}>{MSG_SEM_VISITAS}</Text>
              )}
            </>
          )}

          {dados && estudo && !retirada && (
            <>
              <View style={styles.card}>
                <Text style={styles.rotuloPequeno}>Objetivo</Text>
                <Text style={styles.texto}>{estudo.objetivo}</Text>
                <View style={styles.linha}>
                  <Ionicons name="calendar-outline" size={14} color="#64748B" />
                  <Text style={styles.textoPequeno}>
                    {`Período: ${formatarData(estudo.dataInicio)} a ${formatarData(estudo.dataFim)}`}
                  </Text>
                </View>
              </View>

              <Text style={styles.secao}>Visitas deste estudo</Text>
              {dados.visitas.length > 0 ? (
                <ListaVisitas visitas={dados.visitas} comSeta />
              ) : (
                <Text style={styles.suave}>{MSG_SEM_VISITAS}</Text>
              )}

              {pedidoPendente ? (
                <View style={styles.card} testID="bloco-pedido-retirada">
                    <View style={styles.situacaoLinha}>
                    <Text style={styles.pedidoTitulo}>Pedido de retirada</Text>
                    <View style={[styles.badge, { backgroundColor: PENDENTE.fundo }]}>
                        <View style={[styles.badgeDot, { backgroundColor: PENDENTE.ponto }]} />
                        <Text style={[styles.badgeText, { color: PENDENTE.texto }]}>
                        {PENDENTE.rotulo}
                        </Text>
                    </View>
                    </View>
                    <Text style={styles.textoPequeno}>
                    {`Pedido feito em ${formatarDataHora(pedidoPendente.solicitadaEm)}`}
                    </Text>
                    {!!pedidoPendente.motivo && (
                    <Text style={styles.textoPequeno}>{`Motivo: ${pedidoPendente.motivo}`}</Text>
                    )}
                    <Text style={styles.textoPequeno}>Aguardando o coordenador concluir o pedido.</Text>
                </View>
                ) : (
                <Pressable
                    testID="botao-solicitar-retirada"
                    accessibilityRole="button"
                    onPress={() => {
                    setErroPedido(null);
                    setConfirmando(true);
                    }}
                    style={({ pressed }) => [styles.botaoRetirada, pressed && styles.pressionado]}
                >
                    <Ionicons name="log-out-outline" size={16} color="#DC2626" />
                    <Text style={styles.botaoRetiradaTexto}>Solicitar retirada do estudo</Text>
                </Pressable>
                )}
            </>
          )}
        </ScrollView>
      </View>

      {confirmando && estudo && (
        <ConfirmarRetiradaModal
          titulo={estudo.titulo}
          enviando={enviando}
          erro={erroPedido}
          aoConfirmar={enviarPedido}
          aoCancelar={() => {
            if (!enviando) setConfirmando(false);
          }}
        />
      )}
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  safeArea: { flex: 1, backgroundColor: '#0F293B' },
  container: {
    flex: 1,
    backgroundColor: '#0F2A3A',
    paddingTop: Platform.OS === 'android' ? StatusBar.currentHeight : 0,
  },
  header: { paddingHorizontal: 24, paddingTop: 16, paddingBottom: 24 },
  voltar: { flexDirection: 'row', alignItems: 'center', gap: 2, marginBottom: 12, alignSelf: 'flex-start' },
  voltarTexto: { fontSize: 12, color: '#5EEAD4' },
  title: { fontSize: 22, fontWeight: 'bold', color: '#FFFFFF', marginBottom: 4 },
  subtitle: { fontSize: 13, color: '#94A3B8' },
  contentContainer: {
    flex: 1,
    backgroundColor: '#F8FAFC',
    borderTopLeftRadius: 32,
    borderTopRightRadius: 32,
  },
  content: { paddingHorizontal: 20, paddingTop: 24, paddingBottom: 24, gap: 12 },

  card: {
    gap: 8,
    padding: 16,
    borderRadius: 16,
    borderWidth: 1,
    borderColor: '#E2E8F0',
    backgroundColor: '#FFFFFF',
  },
  rotuloPequeno: { fontSize: 12, color: '#64748B' },
  texto: { fontSize: 13, lineHeight: 19, color: '#334155' },
  textoPequeno: { fontSize: 12, lineHeight: 17, color: '#64748B' },
  linha: { flexDirection: 'row', alignItems: 'center', gap: 8 },
  situacaoLinha: { flexDirection: 'row', alignItems: 'center', gap: 8 },
  pedidoTitulo: { flex: 1, fontSize: 13, fontWeight: '700', color: '#334155' },
  secao: { fontSize: 15, fontWeight: 'bold', color: '#1E293B', marginTop: 4 },
  suave: { fontSize: 13, color: '#64748B', textAlign: 'center', padding: 16 },

  lista: {
    borderRadius: 16,
    borderWidth: 1,
    borderColor: '#E2E8F0',
    backgroundColor: '#FFFFFF',
  },
  visita: { flexDirection: 'row', alignItems: 'center', gap: 8, paddingVertical: 12, paddingHorizontal: 14 },
  visitaBorda: { borderTopWidth: 1, borderTopColor: '#E2E8F0' },
  visitaInfo: { flex: 1 },
  visitaTitulo: { fontSize: 13, fontWeight: '600', color: '#1E293B' },
  visitaData: { fontSize: 11, color: '#64748B', marginTop: 2 },

  badge: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 5,
    paddingVertical: 2,
    paddingHorizontal: 8,
    borderRadius: 999,
  },
  badgeDot: { width: 6, height: 6, borderRadius: 3 },
  badgeText: { fontSize: 11, fontWeight: '600' },

  botaoRetirada: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 8,
    height: 44,
    borderRadius: 10,
    borderWidth: 1,
    borderColor: '#FCA5A5',
    backgroundColor: '#FFFFFF',
  },
  botaoRetiradaTexto: { fontSize: 13, fontWeight: '600', color: '#DC2626' },
  pressionado: { opacity: 0.85 },

  erroBox: {
    flexDirection: 'row',
    alignItems: 'flex-start',
    gap: 8,
    padding: 12,
    borderRadius: 10,
    borderWidth: 1,
    borderColor: '#FECACA',
    backgroundColor: '#FEF2F2',
  },
  erroText: { flex: 1, fontSize: 12, lineHeight: 17, color: '#B91C1C' },
});