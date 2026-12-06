package br.edu.uepb.clinicalstudypb.estudos.api;

import br.edu.uepb.clinicalstudypb.estudos.SituacaoSolicitacao;
import br.edu.uepb.clinicalstudypb.estudos.SolicitacaoReagendamento;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

// <-------------------PEDIDO DE REAGENDAMENTO NO APLICATIVO------------------->
/**
 * Dados públicos de um pedido de reagendamento exibido ao participante.
 *
 * @param id identificador do pedido
 * @param situacao situação atual do pedido
 * @param dataHoraOriginal data da visita no momento do pedido
 * @param dataHoraDesejada nova data desejada pelo participante
 * @param motivo motivo opcional informado
 * @param solicitadaEm instante da solicitação
 * @param dataHoraAprovada data aprovada pelo coordenador
 * @param justificativaRecusa justificativa da recusa
 * @param encerradaEm instante de encerramento do pedido
 * @author Georis
 * @version 2.0
 * @since 28/11/2026
 */
public record SolicitacaoReagendamentoParticipanteResposta(
        @Schema(description = "Identificador do pedido.", example = "601")
        Long id,
        @Schema(description = "Situação atual do pedido.", example = "PENDENTE")
        SituacaoSolicitacao situacao,
        @Schema(description = "Data e hora da visita quando o pedido foi feito.",
                example = "2026-11-29T13:30:00Z")
        Instant dataHoraOriginal,
        @Schema(description = "Data e hora desejadas pelo participante.",
                example = "2026-12-03T17:00:00Z")
        Instant dataHoraDesejada,
        @Schema(description = "Motivo opcional informado pelo participante.",
                example = "Consulta médica no mesmo horário", nullable = true)
        String motivo,
        @Schema(description = "Instante em que o pedido foi registrado.",
                example = "2026-11-28T13:30:00Z")
        Instant solicitadaEm,
        @Schema(description = "Data e hora definidas na aprovação, ou null enquanto pendente.",
                example = "2026-12-04T17:00:00Z", nullable = true)
        Instant dataHoraAprovada,
        @Schema(description = "Justificativa da recusa, ou null enquanto pendente.",
                example = "Sem disponibilidade no horário solicitado", nullable = true)
        String justificativaRecusa,
        @Schema(description = "Instante de encerramento, ou null enquanto pendente.",
                example = "2026-11-28T15:00:00Z", nullable = true)
        Instant encerradaEm
) {
    /**
     * Converte um pedido sem expor o usuário que respondeu.
     *
     * @param pedido pedido persistido
     * @return dados públicos do pedido
     * @since 2.0
     */
    public static SolicitacaoReagendamentoParticipanteResposta de(
            SolicitacaoReagendamento pedido) {
        return new SolicitacaoReagendamentoParticipanteResposta(
                pedido.getId(),
                pedido.getSituacao(),
                pedido.getDataHoraOriginal(),
                pedido.getDataHoraDesejada(),
                pedido.getMotivo(),
                pedido.getSolicitadaEm(),
                pedido.getDataHoraAprovada(),
                pedido.getJustificativaRecusa(),
                pedido.getEncerradaEm());
    }
}
