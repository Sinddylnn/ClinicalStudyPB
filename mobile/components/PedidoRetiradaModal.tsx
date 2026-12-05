import React, { useEffect, useRef, useState } from 'react';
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
  visivel: boolean;
  tituloEstudo: string;
  enviando: boolean;
  erro?: string | null;
  onCancelar: () => void;
  onConfirmar: (motivo?: string) => Promise<void>;
};

export default function PedidoRetiradaModal({
  visivel,
  tituloEstudo,
  enviando,
  erro,
  onCancelar,
  onConfirmar,
}: Props) {
  const [motivo, setMotivo] = useState('');
  const [confirmando, setConfirmando] = useState(false);
  const bloqueioEnvio = useRef(false);

  const ocupado = enviando || confirmando;

  useEffect(() => {
    if (!visivel) {
      setMotivo('');
    }
  }, [visivel]);

  const cancelar = () => {
    if (!ocupado && !bloqueioEnvio.current) {
      onCancelar();
    }
  };

  const confirmar = async () => {
    if (ocupado || bloqueioEnvio.current) return;

    bloqueioEnvio.current = true;
    setConfirmando(true);

    try {
      const motivoTratado = motivo.trim();

      await onConfirmar(
        motivoTratado.length > 0 ? motivoTratado : undefined
      );
    } finally {
      bloqueioEnvio.current = false;
      setConfirmando(false);
    }
  };

  return (
    <Modal
      visible={visivel}
      transparent
      animationType="fade"
      onRequestClose={cancelar}
    >
      <KeyboardAvoidingView
        style={styles.overlay}
        behavior={Platform.OS === 'ios' ? 'padding' : undefined}
      >
        <View
          style={styles.modal}
          accessibilityViewIsModal
          testID="modal-retirada"
        >
          <ScrollView
            keyboardShouldPersistTaps="handled"
            showsVerticalScrollIndicator={false}
            contentContainerStyle={styles.conteudo}
          >
            <View style={styles.header}>
              <View style={styles.iconeHeader}>
                <Ionicons
                  name="exit-outline"
                  size={24}
                  color="#DC2626"
                />
              </View>

              <Pressable
                onPress={cancelar}
                disabled={ocupado}
                accessibilityRole="button"
                accessibilityLabel="Fechar solicitação de retirada"
                hitSlop={10}
              >
                <Ionicons
                  name="close"
                  size={24}
                  color="#64748B"
                />
              </Pressable>
            </View>

            <Text style={styles.titulo}>
              Solicitar retirada do estudo
            </Text>

            <Text style={styles.descricao}>
              Você deseja solicitar sua retirada do estudo
              {' '}
              <Text style={styles.nomeEstudo}>
                {tituloEstudo}
              </Text>
              ?
            </Text>

            <Text style={styles.descricao}>
              Sua solicitação será encaminhada à coordenação
              do estudo. Você poderá acompanhar a situação
              do pedido pelo aplicativo.
            </Text>

            <View style={styles.aviso}>
              <Ionicons
                name="alert-circle-outline"
                size={20}
                color="#B91C1C"
              />

              <View style={styles.avisoConteudo}>
                <Text style={styles.avisoTitulo}>
                  Atenção
                </Text>

                <Text style={styles.avisoTexto}>
                  Após a conclusão da retirada, suas visitas
                  agendadas serão canceladas. O histórico
                  de visitas continuará disponível para consulta.
                </Text>
              </View>
            </View>

            <View style={styles.campo}>
              <Text style={styles.label}>
                Motivo da retirada
                {' '}
                <Text style={styles.opcional}>
                  (opcional)
                </Text>
              </Text>

              <TextInput
                style={[
                  styles.input,
                  ocupado && styles.inputDesabilitado,
                ]}
                value={motivo}
                onChangeText={setMotivo}
                placeholder="Informe o motivo, se desejar..."
                placeholderTextColor="#94A3B8"
                multiline
                maxLength={LIMITE_MOTIVO}
                editable={!ocupado}
                textAlignVertical="top"
                accessibilityLabel="Motivo da retirada"
                testID="motivo-retirada"
              />

              <Text style={styles.contador}>
                {motivo.length}/{LIMITE_MOTIVO}
              </Text>
            </View>

            {!!erro && (
              <View
                style={styles.erroBox}
                accessibilityRole="alert"
                testID="erro-retirada"
              >
                <Ionicons
                  name="alert-circle-outline"
                  size={18}
                  color="#DC2626"
                />

                <Text style={styles.erroTexto}>
                  {erro}
                </Text>
              </View>
            )}

            <View style={styles.acoes}>
              <Pressable
                style={[
                  styles.botaoCancelar,
                  ocupado && styles.botaoDesabilitado,
                ]}
                onPress={cancelar}
                disabled={ocupado}
                accessibilityRole="button"
                accessibilityState={{ disabled: ocupado }}
                testID="cancelar-retirada"
              >
                <Text style={styles.textoCancelar}>
                  Cancelar
                </Text>
              </Pressable>

              <Pressable
                style={[
                  styles.botaoConfirmar,
                  ocupado && styles.botaoDesabilitado,
                ]}
                onPress={confirmar}
                disabled={ocupado}
                accessibilityRole="button"
                accessibilityState={{
                  disabled: ocupado,
                  busy: ocupado,
                }}
                testID="confirmar-retirada"
              >
                {ocupado ? (
                  <ActivityIndicator
                    size="small"
                    color="#FFFFFF"
                  />
                ) : (
                  <Text style={styles.textoConfirmar}>
                    Confirmar solicitação
                  </Text>
                )}
              </Pressable>
            </View>
          </ScrollView>
        </View>
      </KeyboardAvoidingView>
    </Modal>
  );
}

const styles = StyleSheet.create({
  overlay: {
    flex: 1,
    backgroundColor: 'rgba(15, 23, 42, 0.55)',
    justifyContent: 'center',
    alignItems: 'center',
    padding: 20,
  },

  modal: {
    width: '100%',
    maxWidth: 480,
    maxHeight: '90%',
    backgroundColor: '#FFFFFF',
    borderRadius: 20,
    overflow: 'hidden',
  },

  conteudo: {
    padding: 24,
    gap: 14,
  },

  header: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
  },

  iconeHeader: {
    width: 48,
    height: 48,
    borderRadius: 24,
    backgroundColor: '#FEE2E2',
    alignItems: 'center',
    justifyContent: 'center',
  },

  titulo: {
    fontSize: 20,
    fontWeight: 'bold',
    color: '#1E293B',
  },

  descricao: {
    fontSize: 14,
    lineHeight: 21,
    color: '#64748B',
  },

  nomeEstudo: {
    fontWeight: '600',
    color: '#1E293B',
  },

  aviso: {
    flexDirection: 'row',
    alignItems: 'flex-start',
    gap: 10,
    padding: 12,
    backgroundColor: '#FEF2F2',
    borderWidth: 1,
    borderColor: '#FECACA',
    borderRadius: 10,
  },

  avisoConteudo: {
    flex: 1,
    gap: 4,
  },

  avisoTitulo: {
    fontSize: 13,
    fontWeight: 'bold',
    color: '#B91C1C',
  },

  avisoTexto: {
    fontSize: 12,
    lineHeight: 18,
    color: '#B91C1C',
  },

  campo: {
    gap: 8,
  },

  label: {
    fontSize: 14,
    fontWeight: '600',
    color: '#1E293B',
  },

  opcional: {
    fontSize: 12,
    fontWeight: 'normal',
    color: '#64748B',
  },

  input: {
    minHeight: 100,
    borderWidth: 1,
    borderColor: '#CBD5E1',
    borderRadius: 10,
    padding: 12,
    fontSize: 14,
    color: '#1E293B',
    backgroundColor: '#FFFFFF',
  },

  inputDesabilitado: {
    backgroundColor: '#F1F5F9',
  },

  contador: {
    fontSize: 11,
    color: '#64748B',
    textAlign: 'right',
  },

  erroBox: {
    flexDirection: 'row',
    alignItems: 'flex-start',
    gap: 8,
    padding: 12,
    backgroundColor: '#FEF2F2',
    borderWidth: 1,
    borderColor: '#FECACA',
    borderRadius: 10,
  },

  erroTexto: {
    flex: 1,
    fontSize: 12,
    lineHeight: 18,
    color: '#B91C1C',
  },

  acoes: {
    flexDirection: 'row',
    gap: 10,
    marginTop: 4,
  },

  botaoCancelar: {
    flex: 1,
    minHeight: 46,
    padding: 12,
    borderWidth: 1,
    borderColor: '#CBD5E1',
    borderRadius: 10,
    alignItems: 'center',
    justifyContent: 'center',
  },

  textoCancelar: {
    fontSize: 13,
    fontWeight: '600',
    color: '#475569',
    textAlign: 'center',
  },

  botaoConfirmar: {
    flex: 1.6,
    minHeight: 46,
    padding: 12,
    borderRadius: 10,
    backgroundColor: '#DC2626',
    alignItems: 'center',
    justifyContent: 'center',
  },

  textoConfirmar: {
    fontSize: 13,
    fontWeight: '600',
    color: '#FFFFFF',
    textAlign: 'center',
  },

  botaoDesabilitado: {
    opacity: 0.6,
  },
});