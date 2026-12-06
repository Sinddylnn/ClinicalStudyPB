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

const LIMITE_MOTIVO = 500;

type Props = {
  titulo: string;
  enviando: boolean;
  erro: string | null;
  aoConfirmar: (motivo: string) => void;
  aoCancelar: () => void;
};

export default function ConfirmarRetiradaModal({
  titulo,
  enviando,
  erro,
  aoConfirmar,
  aoCancelar,
}: Props) {
  const [motivo, setMotivo] = useState('');

  return (
    <Modal visible transparent animationType="fade" onRequestClose={aoCancelar}>
      <KeyboardAvoidingView
        style={styles.flex}
        behavior={Platform.OS === 'ios' ? 'padding' : undefined}
      >
        <ScrollView contentContainerStyle={styles.overlay} keyboardShouldPersistTaps="handled">
          <View style={styles.card}>
            <View style={styles.icone}>
              <Ionicons name="log-out-outline" size={22} color="#DC2626" />
            </View>
            <Text style={styles.titulo}>Solicitar retirada do estudo?</Text>
            <Text style={styles.texto}>
              {`Você está pedindo para sair de "${titulo}". Quando o coordenador concluir o pedido, as visitas agendadas serão canceladas e a retirada é definitiva. O histórico continua disponível para consulta.`}
            </Text>

            <Text style={styles.label}>Motivo (opcional)</Text>
            <TextInput
              testID="campo-motivo-retirada"
              style={styles.inputMotivo}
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

            {!!erro && (
              <View style={styles.erroBox} accessibilityRole="alert" testID="erro-retirada">
                <Ionicons name="alert-circle-outline" size={16} color="#DC2626" />
                <Text style={styles.erroText}>{erro}</Text>
              </View>
            )}

            <Pressable
              testID="botao-confirmar-retirada"
              accessibilityRole="button"
              onPress={() => aoConfirmar(motivo.trim())}
              disabled={enviando}
              style={({ pressed }) => [styles.botaoPerigo, (pressed || enviando) && styles.pressionado]}
            >
              {enviando ? (
                <ActivityIndicator color="#FFFFFF" />
              ) : (
                <Text style={styles.botaoPerigoTexto}>Confirmar pedido</Text>
              )}
            </Pressable>
            <Pressable
              testID="botao-voltar-retirada"
              accessibilityRole="button"
              onPress={aoCancelar}
              disabled={enviando}
              style={({ pressed }) => [styles.botaoSecundario, pressed && styles.pressionado]}
            >
              <Text style={styles.botaoSecundarioTexto}>Voltar</Text>
            </Pressable>
          </View>
        </ScrollView>
      </KeyboardAvoidingView>
    </Modal>
  );
}

const styles = StyleSheet.create({
  flex: { flex: 1, backgroundColor: 'rgba(15, 42, 58, 0.6)' },
  overlay: {
    flexGrow: 1,
    justifyContent: 'center',
    padding: 24,
  },
  card: { padding: 20, borderRadius: 20, backgroundColor: '#FFFFFF', gap: 10 },
  icone: {
    width: 44,
    height: 44,
    borderRadius: 22,
    alignItems: 'center',
    justifyContent: 'center',
    backgroundColor: '#FEF2F2',
  },
  titulo: { fontSize: 17, fontWeight: 'bold', color: '#0F2A3A' },
  texto: { fontSize: 13, lineHeight: 19, color: '#475569', marginBottom: 4 },
  label: { fontSize: 12, fontWeight: '600', color: '#334155' },
  inputMotivo: {
    height: 96,
    paddingHorizontal: 12,
    paddingTop: 12,
    borderRadius: 10,
    borderWidth: 1,
    borderColor: '#E2E8F0',
    backgroundColor: '#FFFFFF',
    fontSize: 14,
    color: '#1E293B',
  },
  contador: { fontSize: 11, color: '#64748B', textAlign: 'right', marginTop: -4 },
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
  botaoPerigo: {
    height: 46,
    borderRadius: 10,
    backgroundColor: '#DC2626',
    alignItems: 'center',
    justifyContent: 'center',
  },
  botaoPerigoTexto: { fontSize: 14, fontWeight: 'bold', color: '#FFFFFF' },
  botaoSecundario: {
    height: 46,
    borderRadius: 10,
    borderWidth: 1,
    borderColor: '#E2E8F0',
    backgroundColor: '#FFFFFF',
    alignItems: 'center',
    justifyContent: 'center',
  },
  botaoSecundarioTexto: { fontSize: 14, fontWeight: '600', color: '#1E293B' },
  pressionado: { opacity: 0.85 },
});