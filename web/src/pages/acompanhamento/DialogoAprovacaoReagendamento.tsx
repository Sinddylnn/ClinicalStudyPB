import { useState } from 'react';
import { ErroRequisicao } from '../../api/erros';
import type { Estudo } from '../../api/estudos';
import type { SolicitacaoReagendamento } from '../../api/pedidos';
import DialogoConfirmacao, { type ItemConsequencia } from '../../components/DialogoConfirmacao';
import { formatarDataHora } from '../recrutamento/formatacao';
import {
  hojeRecife,
  limitesData,
  paraCamposLocais,
  paraInstant,
  validarAgendamento,
  type ErrosAgendamento,
} from './agendamento';

type Props = {
  pedido: SolicitacaoReagendamento;
  estudo: Pick<Estudo, 'dataInicio' | 'dataFim'>;
  /** Envia a data aprovada (Instant UTC); se rejeitar, a mensagem aparece no diálogo. */
  aoAprovar: (dataHoraAprovada: string) => Promise<void>;
  aoCancelar: () => void;
};

const CONSEQUENCIAS: ItemConsequencia[] = [
  { texto: 'A visita muda para a data aprovada, sem criar uma nova visita.', tipo: 'mantem' },
  { texto: 'O participante precisa confirmar a presença de novo, para o novo horário.', tipo: 'mantem' },
  { texto: 'O pedido é encerrado e não pode ser respondido outra vez.', tipo: 'perde' },
];

// <-------------------APROVAÇÃO DO PEDIDO DE REAGENDAMENTO------------------->
// RF19: a data e a hora começam com a data desejada pelo participante e podem ser alteradas. Mesmas
// regras do agendamento (RF12): dia em Recife a partir de hoje e dentro do período do estudo
export default function DialogoAprovacaoReagendamento({ pedido, estudo, aoAprovar, aoCancelar }: Props) {
  const [valores, setValores] = useState(() => paraCamposLocais(pedido.dataHoraDesejada));
  const [erros, setErros] = useState<ErrosAgendamento>({});
  const [erro, setErro] = useState<string>();
  const [enviando, setEnviando] = useState(false);
  const hoje = hojeRecife();
  const limites = limitesData(estudo, hoje);

  const alterar = (campo: 'data' | 'hora', valor: string) => {
    setValores((atuais) => ({ ...atuais, [campo]: valor }));
    setErros((atuais) => ({ ...atuais, [campo]: undefined }));
  };

  const confirmar = async () => {
    setErro(undefined);
    const encontrados = validarAgendamento({ visitaPrevistaId: '', ...valores }, estudo, hoje, false);
    setErros(encontrados);
    if (Object.keys(encontrados).length > 0) return;

    setEnviando(true);
    try {
      await aoAprovar(paraInstant(valores.data, valores.hora));
    } catch (falha) {
      if (falha instanceof ErroRequisicao && falha.codigo === 'DATA_VISITA_INVALIDA') {
        setErros({ data: falha.message });
      } else if (falha instanceof ErroRequisicao && falha.errosCampos.dataHoraAprovada) {
        setErros({ data: falha.errosCampos.dataHoraAprovada });
      } else {
        setErro(falha instanceof ErroRequisicao ? falha.message : 'Não foi possível aprovar o pedido.');
      }
      setEnviando(false);
    }
  };

  return (
    <DialogoConfirmacao
      titulo="Aprovar o reagendamento?"
      descricao={`${pedido.visitaNome} de ${pedido.participanteNome}, hoje em ${formatarDataHora(pedido.dataHoraOriginal)}.`}
      icone="calendario"
      tom="positivo"
      consequencias={CONSEQUENCIAS}
      textoConfirmar="Aprovar"
      erro={erro}
      enviando={enviando}
      aoConfirmar={confirmar}
      aoCancelar={aoCancelar}
    >
      <p className="campo-ajuda">
        Data desejada pelo participante: {formatarDataHora(pedido.dataHoraDesejada)}. Horário de Recife.
      </p>
      <div className="agendamento-data-hora">
        <div className="campo">
          <label htmlFor="aprovacao-data" className="obrigatorio">
            Data
          </label>
          <input
            id="aprovacao-data"
            type="date"
            min={limites.min}
            max={limites.max}
            value={valores.data}
            disabled={enviando}
            aria-invalid={Boolean(erros.data)}
            aria-describedby={erros.data ? 'erro-aprovacao-data' : undefined}
            onChange={(e) => alterar('data', e.target.value)}
          />
          {erros.data && (
            <span id="erro-aprovacao-data" className="campo-erro">
              {erros.data}
            </span>
          )}
        </div>
        <div className="campo">
          <label htmlFor="aprovacao-hora" className="obrigatorio">
            Hora
          </label>
          <input
            id="aprovacao-hora"
            type="time"
            value={valores.hora}
            disabled={enviando}
            aria-invalid={Boolean(erros.hora)}
            aria-describedby={erros.hora ? 'erro-aprovacao-hora' : undefined}
            onChange={(e) => alterar('hora', e.target.value)}
          />
          {erros.hora && (
            <span id="erro-aprovacao-hora" className="campo-erro">
              {erros.hora}
            </span>
          )}
        </div>
      </div>
    </DialogoConfirmacao>
  );
}
