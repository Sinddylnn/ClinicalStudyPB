import React, { useCallback, useState } from 'react';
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
import { useFocusEffect } from 'expo-router';
import PedidoReagendamentoModal from '../../components/PedidoReagendamentoModal';
import {
  confirmarPresenca,
  listarHistoricoVisitas,
  listarProximasVisitas,
  pedirReagendamento,
} from '../../services/participanteService';
import type {
  PedidoReagendamento,
  SituacaoVisita,
  VisitaParticipante,
} from '../../services/participanteService';

const MSG_VAZIO_PROXIMAS = 'Você não tem visitas agendadas.';
const MSG_VAZIO_HISTORICO = 'Você ainda não tem histórico de visitas.';
const MSG_ERRO = 'Não foi possível carregar suas visitas. Tente novamente.';
const MSG_ERRO_CONFIRMACAO = 'Não foi possível confirmar a presença. Tente novamente.';
const MSG_VISITA_INDISPONIVEL = 'Esta visita não está mais disponível.';
const MSG_ERRO_PEDIDO = 'Não foi possível enviar o pedido. Tente novamente.';
const MSG_DATA_INVALIDA = 'A nova data não é válida para esta visita.';

// Códigos de erro da API para a confirmação de presença
const MENSAGENS_CONFIRMACAO: Record<string, string> = {
  PARTICIPACAO_INVALIDA: 'Sua participação neste estudo não está ativa.',
  ESTADO_ESTUDO_INVALIDO: 'Este estudo não está em andamento.',
  TRANSICAO_VISITA_INVALIDA: 'Esta visita não pode mais ser confirmada.',
};

function mensagemDaConfirmacao(e: unknown): string {
  const { status, codigo } = (e ?? {}) as { status?: number; codigo?: string };
  if (codigo && MENSAGENS_CONFIRMACAO[codigo]) return MENSAGENS_CONFIRMACAO[codigo];
  if (status === 404) return MSG_VISITA_INDISPONIVEL;
  return MSG_ERRO_CONFIRMACAO;
}

// Códigos de erro da API para o pedido de reagendamento
const MENSAGENS_PEDIDO: Record<string, string> = {
  PARTICIPACAO_INVALIDA: 'Sua participação neste estudo não está ativa.',
  ESTADO_ESTUDO_INVALIDO: 'Este estudo não está em andamento.',
  TRANSICAO_VISITA_INVALIDA: 'Esta visita não aceita mais pedidos de reagendamento.',
  SOLICITACAO_JA_PENDENTE: 'Já existe um pedido de reagendamento pendente para esta visita.',
};

function mensagemDoPedido(e: unknown): string {
  const { status, codigo, mensagemApi, errosCampos } = (e ?? {}) as {
    status?: number;
    codigo?: string;
    mensagemApi?: string;
    errosCampos?: Record<string, string>;
  };
  if (codigo && MENSAGENS_PEDIDO[codigo]) return MENSAGENS_PEDIDO[codigo];
  // A regra da data (período do estudo) fica no backend: mostra a mensagem dele
  if (codigo === 'DATA_VISITA_INVALIDA') return mensagemApi || MSG_DATA_INVALIDA;
  if (codigo === 'VALIDACAO_INVALIDA') {
    const primeira = errosCampos ? Object.values(errosCampos)[0] : undefined;
    if (primeira) return primeira;
  }
  if (status === 404) return MSG_VISITA_INDISPONIVEL;
  return MSG_ERRO_PEDIDO;
}

const SITUACAO: Record<
  SituacaoVisita,
  { rotulo: string; fundo: string; texto: string; ponto: string }
> = {
  AGENDADA: { rotulo: 'Agendada', fundo: '#E0EAFF', texto: '#1D4ED8', ponto: '#3B82F6' },
  REALIZADA: { rotulo: 'Realizada', fundo: '#E7F6EC', texto: '#15803D', ponto: '#16A34A' },
  AUSENTE: { rotulo: 'Ausente', fundo: '#FEF3C7', texto: '#B45309', ponto: '#F59E0B' },
  CANCELADA: { rotulo: 'Cancelada', fundo: '#F1F5F9', texto: '#64748B', ponto: '#94A3B8' },
};

// Presença confirmada: a visita continua AGENDADA, só a pílula muda
const CONFIRMADA = { rotulo: 'Confirmada', fundo: '#E0F2F3', texto: '#0E7C86', ponto: '#0E7C86' };

type EstadoPedido = 'PENDENTE' | 'APROVADO' | 'RECUSADO' | 'CANCELADO' | 'ENCERRADO';

const ESTADO_PEDIDO: Record<
  EstadoPedido,
  { rotulo: string; fundo: string; texto: string; ponto: string }
> = {
  PENDENTE: { rotulo: 'Pendente', fundo: '#FEF3C7', texto: '#B45309', ponto: '#F59E0B' },
  APROVADO: { rotulo: 'Aprovado', fundo: '#E7F6EC', texto: '#15803D', ponto: '#16A34A' },
  RECUSADO: { rotulo: 'Recusado', fundo: '#FEE2E2', texto: '#B91C1C', ponto: '#EF4444' },
  CANCELADO: { rotulo: 'Cancelado', fundo: '#F1F5F9', texto: '#64748B', ponto: '#94A3B8' },
  ENCERRADO: { rotulo: 'Encerrado', fundo: '#F1F5F9', texto: '#64748B', ponto: '#94A3B8' },
};

// Aprovado e recusado são reconhecidos pelos dados da resposta do coordenador
// Estado do pedido pelo campo situacao da API (SituacaoSolicitacao)
function estadoDoPedido(pedido: PedidoReagendamento): EstadoPedido {
  switch (pedido.situacao) {
    case 'PENDENTE':
      return 'PENDENTE';
    case 'APROVADA':
      return 'APROVADO';
    case 'RECUSADA':
      return 'RECUSADO';
    case 'CANCELADA':
      return 'CANCELADO';
    default:
      return 'ENCERRADO'; // CONCLUIDA é da retirada voluntária e não aparece no reagendamento
  }
}

const SEMANA = ['Domingo', 'Segunda', 'Terça', 'Quarta', 'Quinta', 'Sexta', 'Sábado'];
const TEM_FUSO = /(Z|[+-]\d{2}:?\d{2})$/;
const dois = (n: number) => String(n).padStart(2, '0');

// Datas no fuso America/Recife (UTC-3, sem horário de verão).
// Com fuso na resposta (Z ou -03:00), converte o instante; sem fuso, lê o texto como está.
function formatarDataHora(iso: string, comSemana: boolean): string {
  if (!iso) return '';
  let d: Date;
  let temHora = true;
  if (TEM_FUSO.test(iso)) {
    d = new Date(new Date(iso).getTime() - 3 * 60 * 60 * 1000);
  } else {
    const [dia, hora] = iso.split('T');
    const [a, m, dd] = dia.split('-').map(Number);
    const [h, min] = (hora ?? '00:00').split(':').map(Number);
    temHora = hora !== undefined;
    d = new Date(Date.UTC(a, m - 1, dd, h, min));
  }
  const data = `${dois(d.getUTCDate())}/${dois(d.getUTCMonth() + 1)}/${d.getUTCFullYear()}`;
  const prefixo = comSemana ? `${SEMANA[d.getUTCDay()]}, ` : '';
  const hora = temHora ? ` • ${dois(d.getUTCHours())}:${dois(d.getUTCMinutes())}` : '';
  return `${prefixo}${data}${hora}`;
}

// Só visitas futuras podem ter a presença confirmada ou o reagendamento pedido.
// Sem fuso no texto, vale o horário de Recife (UTC-3).
function ehFutura(iso: string): boolean {
  if (!iso) return false;
  const instante = TEM_FUSO.test(iso) ? new Date(iso) : new Date(`${iso}-03:00`);
  return instante.getTime() > Date.now();
}

const plural = (n: number, um: string, varios: string) => `${n} ${n === 1 ? um : varios}`;

type Aba = 'PROXIMAS' | 'HISTORICO';

function Abas({ aba, aoTrocar }: { aba: Aba; aoTrocar: (a: Aba) => void }) {
  const itens: { chave: Aba; rotulo: string }[] = [
    { chave: 'PROXIMAS', rotulo: 'Próximas' },
    { chave: 'HISTORICO', rotulo: 'Histórico' },
  ];
  return (
    <View style={styles.segmento}>
      {itens.map((item) => {
        const ativa = aba === item.chave;
        return (
          <Pressable
            key={item.chave}
            accessibilityRole="tab"
            accessibilityState={{ selected: ativa }}
            onPress={() => aoTrocar(item.chave)}
            style={[styles.segmentoItem, ativa && styles.segmentoItemAtivo]}
          >
            <Text style={[styles.segmentoTexto, ativa && styles.segmentoTextoAtivo]}>
              {item.rotulo}
            </Text>
          </Pressable>
        );
      })}
    </View>
  );
}

function BlocoPedido({ pedido }: { pedido: PedidoReagendamento }) {
  const estado = estadoDoPedido(pedido);
  const s = ESTADO_PEDIDO[estado];

  return (
    <View style={styles.pedido} testID="bloco-pedido-reagendamento">
      <View style={styles.pedidoTop}>
        <Text style={styles.pedidoTitulo}>Pedido de reagendamento</Text>
        <View style={[styles.badge, { backgroundColor: s.fundo }]}>
          <View style={[styles.badgeDot, { backgroundColor: s.ponto }]} />
          <Text style={[styles.badgeText, { color: s.texto }]}>{s.rotulo}</Text>
        </View>
      </View>
      <Text style={styles.pedidoTexto}>
        {`Data pedida: ${formatarDataHora(pedido.dataHoraDesejada, true)}`}
      </Text>
      {!!pedido.motivo && <Text style={styles.pedidoTexto}>{`Motivo: ${pedido.motivo}`}</Text>}
      {estado === 'PENDENTE' && (
        <Text style={styles.pedidoTexto}>Aguardando resposta do coordenador.</Text>
      )}
      {estado === 'APROVADO' && !!pedido.dataHoraAprovada && (
        <Text style={styles.pedidoTexto}>
          {`Nova data aprovada: ${formatarDataHora(pedido.dataHoraAprovada, true)}`}
        </Text>
      )}
      {estado === 'RECUSADO' && (
        <Text style={styles.pedidoTexto}>{`Justificativa: ${pedido.justificativaRecusa}`}</Text>
      )}
    </View>
  );
}

function Cartao({
  visita,
  comAcoes,
  comSemana,
  confirmando,
  aoConfirmar,
  aoPedirReagendamento,
}: {
  visita: VisitaParticipante;
  comAcoes: boolean;
  comSemana: boolean;
  confirmando: boolean;
  aoConfirmar: () => void;
  aoPedirReagendamento: () => void;
}) {
  const agendada = visita.situacao === 'AGENDADA';
  const confirmada = agendada && !!visita.presencaConfirmadaEm;
  const futura = agendada && ehFutura(visita.dataHora);
  const pedido = visita.pedidoReagendamento ?? null;
  const pedidoPendente = pedido?.situacao === 'PENDENTE';
  const podeConfirmar = comAcoes && futura && !confirmada;
  // Com um pedido pendente não cabe outro: o botão some até o coordenador responder
  const podePedir = comAcoes && futura && !pedidoPendente;

  const s = confirmada
    ? CONFIRMADA
    : SITUACAO[visita.situacao] ?? {
        rotulo: String(visita.situacao),
        fundo: '#F1F5F9',
        texto: '#64748B',
        ponto: '#94A3B8',
      };

  return (
    <View style={styles.card} testID="cartao-visita">
      <View style={styles.cardTop}>
        <Text style={styles.cardTitle}>{visita.titulo}</Text>
        <View style={[styles.badge, { backgroundColor: s.fundo }]}>
          <View style={[styles.badgeDot, { backgroundColor: s.ponto }]} />
          <Text style={[styles.badgeText, { color: s.texto }]}>{s.rotulo}</Text>
        </View>
      </View>
      {!!visita.estudoTitulo && <Text style={styles.estudo}>{visita.estudoTitulo}</Text>}
      <View style={styles.row}>
        <Ionicons name="calendar-outline" size={14} color="#64748B" />
        <Text style={styles.rowText}>{formatarDataHora(visita.dataHora, comSemana)}</Text>
      </View>

      {comAcoes && !!pedido && <BlocoPedido pedido={pedido} />}

      {podeConfirmar && (
        <Pressable
          testID="botao-confirmar-presenca"
          accessibilityRole="button"
          onPress={aoConfirmar}
          disabled={confirmando}
          style={({ pressed }) => [
            styles.botaoPrimario,
            (pressed || confirmando) && styles.botaoPressionado,
          ]}
        >
          {confirmando ? (
            <ActivityIndicator color="#FFFFFF" />
          ) : (
            <>
              <Ionicons name="checkmark-circle-outline" size={16} color="#FFFFFF" />
              <Text style={styles.botaoPrimarioTexto}>Confirmar presença</Text>
            </>
          )}
        </Pressable>
      )}

      {podePedir && (
        <Pressable
          testID="botao-pedir-reagendamento"
          accessibilityRole="button"
          onPress={aoPedirReagendamento}
          style={({ pressed }) => [styles.botaoSecundario, pressed && styles.botaoPressionado]}
        >
          <Ionicons name="calendar-outline" size={16} color="#1E293B" />
          <Text style={styles.botaoSecundarioTexto}>Pedir reagendamento</Text>
        </Pressable>
      )}
    </View>
  );
}

function CartaoCarregando() {
  return (
    <View style={styles.card}>
      <View style={[styles.skeleton, { width: '65%', height: 12 }]} />
      <View style={[styles.skeleton, { width: '45%', height: 10 }]} />
      <View style={[styles.skeleton, { width: '55%', height: 10 }]} />
    </View>
  );
}

function Resumo({ visitas }: { visitas: VisitaParticipante[] }) {
  const conta = (s: SituacaoVisita) => visitas.filter((v) => v.situacao === s).length;
  const itens = [
    { texto: plural(conta('REALIZADA'), 'realizada', 'realizadas'), ponto: '#16A34A', fundo: '#E7F6EC' },
    { texto: plural(conta('AUSENTE'), 'ausência', 'ausências'), ponto: '#F59E0B', fundo: '#FEF3C7' },
    { texto: plural(conta('CANCELADA'), 'cancelada', 'canceladas'), ponto: '#94A3B8', fundo: '#F1F5F9' },
  ];
  return (
    <View style={styles.resumo}>
      {itens.map((item) => (
        <View key={item.texto} style={[styles.resumoItem, { backgroundColor: item.fundo }]}>
          <View style={[styles.badgeDot, { backgroundColor: item.ponto }]} />
          <Text style={styles.resumoTexto}>{item.texto}</Text>
        </View>
      ))}
    </View>
  );
}

export default function VisitasScreen() {
  const [aba, setAba] = useState<Aba>('PROXIMAS');
  const [dados, setDados] = useState<{
    proximas: VisitaParticipante[];
    historico: VisitaParticipante[];
  } | null>(null);
  const [erro, setErro] = useState(false);
  const [atualizando, setAtualizando] = useState(false);
  const [confirmandoId, setConfirmandoId] = useState<number | null>(null);
  const [erroConfirmacao, setErroConfirmacao] = useState<string | null>(null);
  const [alvoPedido, setAlvoPedido] = useState<VisitaParticipante | null>(null);
  const [enviandoPedido, setEnviandoPedido] = useState(false);
  const [erroPedido, setErroPedido] = useState<string | null>(null);

  const carregar = useCallback(async () => {
    try {
      const [proximas, historico] = await Promise.all([
        listarProximasVisitas(),
        listarHistoricoVisitas(),
      ]);
      setDados({ proximas, historico });
      setErro(false);
    } catch {
      setErro(true);
    }
  }, []);

  // Recarrega ao entrar na aba: uma visita agendada na web aparece aqui
  useFocusEffect(
    useCallback(() => {
      carregar();
    }, [carregar])
  );

  const atualizar = async () => {
    setAtualizando(true);
    setErroConfirmacao(null);
    await carregar();
    setAtualizando(false);
  };

  // Depois de confirmar (ou de falhar) recarrega as listas: a tela mostra o estado real da visita
  const confirmar = async (visita: VisitaParticipante) => {
    if (confirmandoId !== null) return;
    setErroConfirmacao(null);
    setConfirmandoId(visita.id);
    try {
      await confirmarPresenca(visita.id);
    } catch (e) {
      setErroConfirmacao(mensagemDaConfirmacao(e));
    } finally {
      setConfirmandoId(null);
      await carregar();
    }
  };

  const abrirPedido = (visita: VisitaParticipante) => {
    setErroPedido(null);
    setAlvoPedido(visita);
  };

  const fecharPedido = () => {
    if (enviandoPedido) return;
    setAlvoPedido(null);
    setErroPedido(null);
  };

  // O pedido fica PENDENTE no servidor; as listas são recarregadas para mostrar o estado real
  const enviarPedido = async (dataHoraDesejada: string, motivo: string) => {
    if (!alvoPedido || enviandoPedido) return;
    setErroPedido(null);
    setEnviandoPedido(true);
    try {
      await pedirReagendamento(alvoPedido.id, { dataHoraDesejada, motivo: motivo || undefined });
      setAlvoPedido(null);
    } catch (e) {
      setErroPedido(mensagemDoPedido(e));
    } finally {
      setEnviandoPedido(false);
      await carregar();
    }
  };

  const carregando = dados === null && !erro;
  const lista = dados ? (aba === 'PROXIMAS' ? dados.proximas : dados.historico) : [];

  return (
    <SafeAreaView style={styles.safeArea}>
      <View style={styles.container}>
        <View style={styles.header}>
          <Text style={styles.title}>Visitas</Text>
          <Text style={styles.subtitle}>Próximas visitas e comparecimento</Text>
        </View>

        <ScrollView
          style={styles.contentContainer}
          contentContainerStyle={styles.content}
          refreshControl={<RefreshControl refreshing={atualizando} onRefresh={atualizar} />}
        >
          <Abas
            aba={aba}
            aoTrocar={(nova) => {
              setAba(nova);
              setErroConfirmacao(null);
            }}
          />

          {erro && (
            <View style={styles.erroBox} accessibilityRole="alert" testID="erro-visitas">
              <Ionicons name="alert-circle-outline" size={16} color="#DC2626" />
              <Text style={styles.erroText}>{MSG_ERRO}</Text>
            </View>
          )}

          {!!erroConfirmacao && (
            <View style={styles.erroBox} accessibilityRole="alert" testID="erro-confirmacao">
              <Ionicons name="alert-circle-outline" size={16} color="#DC2626" />
              <Text style={styles.erroText}>{erroConfirmacao}</Text>
            </View>
          )}

          {carregando && (
            <>
              <CartaoCarregando />
              <CartaoCarregando />
              <View style={styles.row}>
                <Ionicons name="time-outline" size={14} color="#64748B" />
                <Text style={styles.rowText}>Carregando suas visitas...</Text>
              </View>
            </>
          )}

          {dados && aba === 'HISTORICO' && lista.length > 0 && <Resumo visitas={lista} />}

          {dados && !erro && lista.length === 0 && (
            <View style={styles.vazioBox} testID="visitas-vazio">
              <View style={styles.vazioIcone}>
                <Ionicons name="calendar-outline" size={24} color="#374151" />
              </View>
              <Text style={styles.vazioText}>
                {aba === 'PROXIMAS' ? MSG_VAZIO_PROXIMAS : MSG_VAZIO_HISTORICO}
              </Text>
            </View>
          )}

          {lista.map((visita, i) => (
            <Cartao
              key={`${visita.id}-${i}`}
              visita={visita}
              comAcoes={aba === 'PROXIMAS'}
              comSemana={aba === 'PROXIMAS'}
              confirmando={confirmandoId === visita.id}
              aoConfirmar={() => confirmar(visita)}
              aoPedirReagendamento={() => abrirPedido(visita)}
            />
          ))}
        </ScrollView>
      </View>

      {alvoPedido && (
        <PedidoReagendamentoModal
          key={alvoPedido.id}
          tituloVisita={alvoPedido.titulo}
          dataAtual={formatarDataHora(alvoPedido.dataHora, true)}
          enviando={enviandoPedido}
          erro={erroPedido}
          aoEnviar={enviarPedido}
          aoCancelar={fecharPedido}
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
  header: { paddingHorizontal: 24, paddingTop: 20, paddingBottom: 24 },
  title: { fontSize: 24, fontWeight: 'bold', color: '#FFFFFF', marginBottom: 4 },
  subtitle: { fontSize: 14, color: '#94A3B8' },
  contentContainer: {
    flex: 1,
    backgroundColor: '#F8FAFC',
    borderTopLeftRadius: 32,
    borderTopRightRadius: 32,
  },
  content: { paddingHorizontal: 20, paddingTop: 24, paddingBottom: 24, gap: 12 },

  segmento: {
    flexDirection: 'row',
    padding: 3,
    borderRadius: 10,
    backgroundColor: '#E5E7EB',
  },
  segmentoItem: { flex: 1, paddingVertical: 8, borderRadius: 8, alignItems: 'center' },
  segmentoItemAtivo: { backgroundColor: '#FFFFFF' },
  segmentoTexto: { fontSize: 13, color: '#64748B' },
  segmentoTextoAtivo: { fontWeight: '600', color: '#1E293B' },

  resumo: { flexDirection: 'row', flexWrap: 'wrap', gap: 8 },
  resumoItem: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 5,
    paddingVertical: 3,
    paddingHorizontal: 8,
    borderRadius: 999,
  },
  resumoTexto: { fontSize: 11, color: '#475569' },

  card: {
    backgroundColor: '#FFFFFF',
    borderRadius: 16,
    padding: 16,
    gap: 8,
    borderWidth: 1,
    borderColor: '#E2E8F0',
    shadowColor: '#000',
    shadowOffset: { width: 0, height: 1 },
    shadowOpacity: 0.05,
    shadowRadius: 3,
    elevation: 2,
  },
  cardTop: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: 8 },
  cardTitle: { flex: 1, fontSize: 14, fontWeight: 'bold', color: '#1E293B' },
  estudo: { fontSize: 12, color: '#64748B' },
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
  row: { flexDirection: 'row', alignItems: 'center', gap: 8 },
  rowText: { fontSize: 12, color: '#64748B' },

  pedido: {
    gap: 6,
    padding: 12,
    borderRadius: 12,
    borderWidth: 1,
    borderColor: '#E2E8F0',
    backgroundColor: '#F8FAFC',
  },
  pedidoTop: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: 8 },
  pedidoTitulo: { flex: 1, fontSize: 12, fontWeight: '700', color: '#334155' },
  pedidoTexto: { fontSize: 12, lineHeight: 17, color: '#64748B' },

  botaoPrimario: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 8,
    height: 40,
    marginTop: 4,
    borderRadius: 10,
    backgroundColor: '#0E7C86',
  },
  botaoPressionado: { opacity: 0.85 },
  botaoPrimarioTexto: { fontSize: 13, fontWeight: 'bold', color: '#FFFFFF' },
  botaoSecundario: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 8,
    height: 40,
    borderRadius: 10,
    borderWidth: 1,
    borderColor: '#E2E8F0',
    backgroundColor: '#FFFFFF',
  },
  botaoSecundarioTexto: { fontSize: 13, fontWeight: '600', color: '#1E293B' },

  skeleton: { backgroundColor: '#E2E8F0', borderRadius: 6 },

  vazioBox: { alignItems: 'center', padding: 24, gap: 12 },
  vazioIcone: {
    width: 48,
    height: 48,
    borderRadius: 24,
    backgroundColor: '#F1F5F9',
    justifyContent: 'center',
    alignItems: 'center',
  },
  vazioText: { fontSize: 13, color: '#64748B', textAlign: 'center' },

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