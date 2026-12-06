package br.edu.uepb.clinicalstudypb.estudos.api;

import br.edu.uepb.clinicalstudypb.estudos.SituacaoSolicitacao;
import br.edu.uepb.clinicalstudypb.estudos.SolicitacaoReagendamento;
import java.time.Instant;

// <-------------------RESPOSTA DO PEDIDO DE REAGENDAMENTO AO COORDENADOR------------------->
/**
 * Dados do pedido de reagendamento exibidos ao coordenador vinculado.
 *
 * @param id identificador do pedido
 * @param visitaAgendadaId identificador da visita agendada
 * @param visitaPrevistaId identificador da visita prevista
 * @param visitaNome nome da visita prevista
 * @param participacaoId identificador da participação
 * @param participanteId identificador do participante
 * @param participanteNome nome do participante
 * @param dataHoraOriginal data da visita no momento do pedido
 * @param dataHoraDesejada nova data desejada pelo participante
 * @param motivo motivo opcional informado no pedido
 * @param situacao situação atual do pedido
 * @param solicitadaEm instante em que o pedido foi feito
 * @param respondidaPorId coordenador que respondeu, ou {@code null}
 * @param encerradaEm instante de encerramento, ou {@code null}
 * @param dataHoraAprovada data aprovada pelo coordenador
 * @param justificativaRecusa justificativa da recusa
 * @author Luiz
 * @version 2.0
 * @since 28/11/2026
 */
public record SolicitacaoReagendamentoResposta(
        Long id,
        Long visitaAgendadaId,
        Long visitaPrevistaId,
        String visitaNome,
        Long participacaoId,
        Long participanteId,
        String participanteNome,
        Instant dataHoraOriginal,
        Instant dataHoraDesejada,
        String motivo,
        SituacaoSolicitacao situacao,
        Instant solicitadaEm,
        Long respondidaPorId,
        Instant encerradaEm,
        Instant dataHoraAprovada,
        String justificativaRecusa
) {
    /**
     * Converte o pedido aos dados de gestão do coordenador.
     *
     * @param pedido pedido de reagendamento
     * @return dados do pedido, da visita e do participante
     * @since 2.0
     */
    public static SolicitacaoReagendamentoResposta de(
            SolicitacaoReagendamento pedido) {
        return new SolicitacaoReagendamentoResposta(
                pedido.getId(),
                pedido.getVisitaAgendada().getId(),
                pedido.getVisitaAgendada().getVisitaPrevista().getId(),
                pedido.getVisitaAgendada().getVisitaPrevista().getNome(),
                pedido.getVisitaAgendada().getParticipacao().getId(),
                pedido.getVisitaAgendada().getParticipacao().getParticipante().getId(),
                pedido.getVisitaAgendada().getParticipacao().getParticipante().getNome(),
                pedido.getDataHoraOriginal(),
                pedido.getDataHoraDesejada(),
                pedido.getMotivo(),
                pedido.getSituacao(),
                pedido.getSolicitadaEm(),
                pedido.getRespondidaPor() == null ? null : pedido.getRespondidaPor().getId(),
                pedido.getEncerradaEm(),
                pedido.getDataHoraAprovada(),
                pedido.getJustificativaRecusa());
    }
}
