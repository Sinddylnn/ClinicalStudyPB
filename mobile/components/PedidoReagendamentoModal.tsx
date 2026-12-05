import React, { useState } from 'react';
import {
  ActivityIndicator,
  KeyboardAvoidingView,
  Modal,
  Platform,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  View,
} from 'react-native';
import { Ionicons } from '@expo/vector-icons';

const MSG_DATA = 'Informe a nova data no formato DD/MM/AAAA.';
const MSG_HORA = 'Informe a nova hora no formato HH:mm.';
const LIMITE_MOTIVO = 500;

// Digita só números: a barra e os dois pontos entram sozinhos
function mascaraData(texto: string): string {
  const d = texto.replace(/\D/g, '').slice(0, 8);
  if (d.length <= 2) return d;
  if (d.length <= 4) return `${d.slice(0, 2)}/${d.slice(2)}`;
  return `${d.slice(0, 2)}/${d.slice(2, 4)}/${d.slice(4)}`;
}

function mascaraHora(texto: string): string {
  const d = texto.replace(/\D/g, '').slice(0, 4);
  return d.length <= 2 ? d : `${d.slice(0, 2)}:${d.slice(2)}`;
}

function lerData(texto: string): { dia: number; mes: number; ano: number } | null {
  const m = /^(\d{2})\/(\d{2})\/(\d{4})$/.exec(texto);
  if (!m) return null;
  const dia = Number(m[1]);
  const mes = Number(m[2]);
  const ano = Number(m[3]);
  const d = new Date(Date.UTC(ano, mes - 1, dia));
  // Recusa datas que não existem, como 31/02
  if (d.getUTCFullYear() !== ano || d.getUTCMonth() !== mes - 1 || d.getUTCDate() !== dia) {
    return null;
  }
  return { dia, mes, ano };
}

function lerHora(texto: string): { h: number; min: number } | null {
  const m = /^(\d{2}):(\d{2})$/.exec(texto);
  if (!m) return null;
  const h = Number(m[1]);
  const min = Number(m[2]);
  return h <= 23 && min <= 59 ? { h, min } : null;
}

type Props = {
  tituloVisita: string;
  dataAtual: string; // texto já formatado
  enviando: boolean;
  erro: string | null; // erro devolvido pela API
  aoEnviar: (dataHoraDesejada: string, motivo: string) => void;
  aoCancelar: () => void;
};

export default function PedidoReagendamentoModal({
  tituloVisita,
  dataAtual,
  enviando,
  erro,
  aoEnviar,
  aoCancelar,
}: Props) {
  const [data, setData] = useState('');
  const [hora, setHora] = useState('');
  const [motivo, setMotivo] = useState('');
  const [erroLocal, setErroLocal] = useState<string | null>(null);

  const enviar = () => {
    if (enviando) return;
    const d = lerData(data);
    if (!d) {
      setErroLocal(MSG_DATA);
      return;
    }
    const h = lerHora(hora);
    if (!h) {
      setErroLocal(MSG_HORA);
      return;
    }
    setErroLocal(null);
    // A hora digitada é a de Recife (UTC-3, sem horário de verão): vira o instante em UTC
    const instante = new Date(Date.UTC(d.ano, d.mes - 1, d.dia, h.h + 3, h.min));
    aoEnviar(instante.toISOString(), motivo.trim());
  };

  const mensagem = erroLocal ?? erro;

  return (
    <Modal visible transparent animationType="slide" onRequestClose={aoCancelar}>
      <KeyboardAvoidingView
        style={styles.overlay}
        behavior={Platform.OS === 'ios' ? 'padding' : 'height'}
      >
        <View style={styles.folha}>
          <ScrollView keyboardShouldPersistTaps="handled" showsVerticalScrollIndicator={false}>
            <Text style={styles.titulo}>Novo pedido de reagendamento</Text>
            <Text style={styles.subtitulo}>{tituloVisita}</Text>
            <Text style={styles.atual}>{`Data atual: ${dataAtual}`}</Text>

            {!!mensagem && (
              <View style={styles.erroBox} accessibilityRole="alert" testID="erro-reagendamento">
                <Ionicons name="alert-circle-outline" size={16} color="#DC2626" />
                <Text style={styles.erroText}>{mensagem}</Text>
              </View>
            )}

            <View style={styles.linha}>
              <View style={styles.colunaData}>
                <Text style={styles.label}>
                  Nova data <Text style={styles.required}>*</Text>
                </Text>
                <TextInput
                  testID="campo-data-reagendamento"
                  style={styles.input}
                  placeholder="DD/MM/AAAA"
                  placeholderTextColor="#94A3B8"
                  keyboardType="number-pad"
                  maxLength={10}
                  value={data}
                  onChangeText={(t) => setData(mascaraData(t))}
                  editable={!enviando}
                />
              </View>
              <View style={styles.colunaHora}>
                <Text style={styles.label}>
                  Nova hora <Text style={styles.required}>*</Text>
                </Text>
                <TextInput
                  testID="campo-hora-reagendamento"
                  style={styles.input}
                  placeholder="HH:mm"
                  placeholderTextColor="#94A3B8"
                  keyboardType="number-pad"
                  maxLength={5}
                  value={hora}
                  onChangeText={(t) => setHora(mascaraHora(t))}
                  editable={!enviando}
                />
              </View>
            </View>
            <Text style={styles.dica}>O horário é o de Recife.</Text>

            <Text style={styles.label}>Motivo (opcional)</Text>
            <TextInput
              testID="campo-motivo-reagendamento"
              style={[styles.input, styles.inputMotivo]}
              placeholder="Explique em poucas palavras"
              placeholderTextColor="#94A3B8"
              multiline
              textAlignVertical="top"
              maxLength={LIMITE_MOTIVO}
              value={motivo}
              onChangeText={setMotivo}
              editable={!enviando}
            />
            <Text style={styles.contador}>{`${motivo.length}/${LIMITE_MOTIVO}`}</Text>

            <Pressable
              testID="botao-enviar-reagendamento"
              accessibilityRole="button"
              onPress={enviar}
              disabled={enviando}
              style={({ pressed }) => [styles.botaoPrimario, (pressed || enviando) && styles.pressionado]}
            >
              {enviando ? (
                <ActivityIndicator color="#FFFFFF" />
              ) : (
                <Text style={styles.botaoPrimarioTexto}>Enviar pedido</Text>
              )}
            </Pressable>

            <Pressable
              testID="botao-cancelar-reagendamento"
              accessibilityRole="button"
              onPress={aoCancelar}
              disabled={enviando}
              style={({ pressed }) => [styles.botaoSecundario, pressed && styles.pressionado]}
            >
              <Text style={styles.botaoSecundarioTexto}>Cancelar</Text>
            </Pressable>
          </ScrollView>
        </View>
      </KeyboardAvoidingView>
    </Modal>
  );
}

const styles = StyleSheet.create({
  overlay: { flex: 1, justifyContent: 'flex-end', backgroundColor: 'rgba(15, 42, 58, 0.6)' },
  folha: {
    maxHeight: '90%',
    backgroundColor: '#F8FAFC',
    borderTopLeftRadius: 24,
    borderTopRightRadius: 24,
    paddingHorizontal: 20,
    paddingTop: 24,
    paddingBottom: 24,
  },
  titulo: { fontSize: 18, fontWeight: 'bold', color: '#0F2A3A', marginBottom: 4 },
  subtitulo: { fontSize: 14, fontWeight: '600', color: '#1E293B' },
  atual: { fontSize: 12, color: '#64748B', marginTop: 2, marginBottom: 16 },

  erroBox: {
    flexDirection: 'row',
    alignItems: 'flex-start',
    gap: 8,
    padding: 12,
    marginBottom: 16,
    borderRadius: 10,
    borderWidth: 1,
    borderColor: '#FECACA',
    backgroundColor: '#FEF2F2',
  },
  erroText: { flex: 1, fontSize: 12, lineHeight: 17, color: '#B91C1C' },

  linha: { flexDirection: 'row', gap: 12 },
  colunaData: { flex: 1.4 },
  colunaHora: { flex: 1 },
  label: { fontSize: 12, fontWeight: '600', color: '#334155', marginBottom: 6 },
  required: { color: '#DC2626' },
  input: {
    height: 46,
    paddingHorizontal: 12,
    borderRadius: 10,
    borderWidth: 1,
    borderColor: '#E2E8F0',
    backgroundColor: '#FFFFFF',
    fontSize: 14,
    color: '#1E293B',
  },
  inputMotivo: { height: 96, paddingTop: 12 },
  dica: { fontSize: 11, color: '#64748B', marginTop: 6, marginBottom: 14 },
  contador: { fontSize: 11, color: '#64748B', textAlign: 'right', marginTop: 4, marginBottom: 16 },

  botaoPrimario: {
    height: 48,
    borderRadius: 10,
    backgroundColor: '#0E7C86',
    justifyContent: 'center',
    alignItems: 'center',
  },
  botaoPrimarioTexto: { fontSize: 15, fontWeight: 'bold', color: '#FFFFFF' },
  botaoSecundario: {
    height: 48,
    marginTop: 8,
    borderRadius: 10,
    borderWidth: 1,
    borderColor: '#E2E8F0',
    backgroundColor: '#FFFFFF',
    justifyContent: 'center',
    alignItems: 'center',
  },
  botaoSecundarioTexto: { fontSize: 15, fontWeight: '600', color: '#1E293B' },
  pressionado: { opacity: 0.85 },
});