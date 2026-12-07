package br.edu.uepb.clinicalstudypb.estudos.api;

import br.edu.uepb.clinicalstudypb.estudos.SituacaoSolicitacao;
import br.edu.uepb.clinicalstudypb.estudos.SolicitacaoReagendamento;
import io.swagger.v3.oas.annotations.media.Schema;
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
        @Schema(description = "Identificador do pedido.", example = "601")
        Long id,
        @Schema(description = "Identificador da visita agendada.", example = "501")
        Long visitaAgendadaId,
        @Schema(description = "Identificador da visita prevista.", example = "18")
        Long visitaPrevistaId,
        @Schema(description = "Nome da visita prevista.", example = "Visita inicial")
        String visitaNome,
        @Schema(description = "Identificador da participação.", example = "120")
        Long participacaoId,
        @Schema(description = "Identificador do participante.", example = "45")
        Long participanteId,
        @Schema(description = "Nome do participante.", example = "Ana Participante")
        String participanteNome,
        @Schema(description = "Data e hora da visita quando o pedido foi feito.",
                example = "2026-11-29T13:30:00Z")
        Instant dataHoraOriginal,
        @Schema(description = "Data e hora desejadas pelo participante.",
                example = "2026-12-03T17:00:00Z")
        Instant dataHoraDesejada,
        @Schema(description = "Motivo opcional informado no pedido.",
                example = "Consulta médica no mesmo horário", nullable = true)
        String motivo,
        @Schema(description = "Situação atual do pedido.", example = "PENDENTE")
        SituacaoSolicitacao situacao,
        @Schema(description = "Instante em que o pedido foi registrado.",
                example = "2026-11-28T13:30:00Z")
        Instant solicitadaEm,
        @Schema(description = "Identificador do coordenador que respondeu, ou null enquanto pendente.",
                example = "12", nullable = true)
        Long respondidaPorId,
        @Schema(description = "Instante de encerramento, ou null enquanto pendente.",
                example = "2026-11-28T15:00:00Z", nullable = true)
        Instant encerradaEm,
        @Schema(description = "Data e hora definidas na aprovação, ou null enquanto pendente.",
                example = "2026-12-04T17:00:00Z", nullable = true)
        Instant dataHoraAprovada,
        @Schema(description = "Justificativa da recusa, ou null enquanto pendente.",
                example = "Sem disponibilidade no horário solicitado", nullable = true)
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
