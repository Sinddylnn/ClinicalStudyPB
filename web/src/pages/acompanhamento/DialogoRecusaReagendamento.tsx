import { useEffect, useRef, useState } from 'react';
import { ErroRequisicao } from '../../api/erros';
import type { SolicitacaoReagendamento } from '../../api/pedidos';
import DialogoConfirmacao, { type ItemConsequencia } from '../../components/DialogoConfirmacao';
import { formatarDataHora } from '../recrutamento/formatacao';
import { LIMITE_JUSTIFICATIVA_RECUSA, erroJustificativaRecusa } from './pedidos';

type Props = {
  pedido: SolicitacaoReagendamento;
  /** Envia a justificativa aparada; se rejeitar, a mensagem aparece no diálogo. */
  aoRecusar: (justificativa: string) => Promise<void>;
  aoCancelar: () => void;
};

const CONSEQUENCIAS: ItemConsequencia[] = [
  { texto: 'A visita continua na data atual, e a confirmação de presença não muda.', tipo: 'mantem' },
  { texto: 'O participante vê a justificativa no aplicativo e pode fazer um novo pedido.', tipo: 'mantem' },
  { texto: 'O pedido é encerrado e não pode ser respondido outra vez.', tipo: 'perde' },
];

// <-------------------RECUSA DO PEDIDO DE REAGENDAMENTO------------------->
// RF19: a justificativa é obrigatória, de 1 a 500 caracteres depois de aparar, como no backend
export default function DialogoRecusaReagendamento({ pedido, aoRecusar, aoCancelar }: Props) {
  const [justificativa, setJustificativa] = useState('');
  const [erroCampo, setErroCampo] = useState<string>();
  const [erro, setErro] = useState<string>();
  const [enviando, setEnviando] = useState(false);
  const campo = useRef<HTMLTextAreaElement>(null);
  const focarCampo = useRef(false);

  // O campo fica desativado durante o envio: o foco só volta a ele depois de reativado
  useEffect(() => {
    if (enviando || !focarCampo.current) return;
    focarCampo.current = false;
    campo.current?.focus();
  }, [enviando]);

  const confirmar = async () => {
    setErro(undefined);
    const erroLocal = erroJustificativaRecusa(justificativa);
    if (erroLocal) {
      setErroCampo(erroLocal);
      campo.current?.focus();
      return;
    }

    setEnviando(true);
    try {
      await aoRecusar(justificativa.trim());
    } catch (falha) {
      if (falha instanceof ErroRequisicao && falha.codigo === 'JUSTIFICATIVA_RECUSA_INVALIDA') {
        setErroCampo(falha.message);
        focarCampo.current = true;
      } else {
        setErro(falha instanceof ErroRequisicao ? falha.message : 'Não foi possível recusar o pedido.');
      }
      setEnviando(false);
    }
  };

  return (
    <DialogoConfirmacao
      titulo="Recusar o reagendamento?"
      descricao={`${pedido.participanteNome} pediu para mudar a ${pedido.visitaNome} para ${formatarDataHora(pedido.dataHoraDesejada)}.`}
      icone="fechar"
      tom="perigo"
      consequencias={CONSEQUENCIAS}
      textoConfirmar="Recusar"
      erro={erro}
      enviando={enviando}
      aoConfirmar={confirmar}
      aoCancelar={aoCancelar}
    >
      <div className="campo">
        <label htmlFor="justificativa-recusa">Justificativa da recusa (obrigatória)</label>
        <textarea
          ref={campo}
          id="justificativa-recusa"
          value={justificativa}
          required
          aria-invalid={Boolean(erroCampo)}
          aria-describedby={erroCampo ? 'erro-justificativa-recusa' : 'ajuda-justificativa-recusa'}
          disabled={enviando}
          onChange={(e) => {
            setJustificativa(e.target.value);
            setErroCampo(undefined);
          }}
          placeholder="Ex.: não há disponibilidade na data solicitada."
        />
        <span className="campo-rodape">
          {erroCampo ? (
            <span id="erro-justificativa-recusa" className="campo-erro">
              {erroCampo}
            </span>
          ) : (
            <span id="ajuda-justificativa-recusa" className="campo-ajuda">
              O participante vê esta justificativa. Até {LIMITE_JUSTIFICATIVA_RECUSA} caracteres.
            </span>
          )}
          <span className="campo-contador">
            {justificativa.trim().length}/{LIMITE_JUSTIFICATIVA_RECUSA}
          </span>
        </span>
      </div>
    </DialogoConfirmacao>
  );
}
