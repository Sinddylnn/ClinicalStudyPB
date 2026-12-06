package br.edu.uepb.clinicalstudypb.estudos.api;

import br.edu.uepb.clinicalstudypb.estudos.SituacaoSolicitacao;
import br.edu.uepb.clinicalstudypb.estudos.SolicitacaoRetirada;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

// <-------------------RESPOSTA DO PEDIDO DE RETIRADA AO PARTICIPANTE------------------->
/**
 * Dados do pedido de retirada visíveis à conta participante.
 *
 * @param id identificador do pedido
 * @param situacao situação atual
 * @param motivo motivo opcional informado no pedido
 * @param solicitadaEm instante em que o pedido foi feito
 * @param encerradaEm instante em que o pedido foi concluído, ou {@code null}
 * @author Georis
 * @version 2.0
 * @since 28/11/2026
 */
public record SolicitacaoRetiradaParticipanteResposta(
        @Schema(description = "Identificador do pedido.", example = "701")
        Long id,
        @Schema(description = "Situação atual do pedido.", example = "PENDENTE")
        SituacaoSolicitacao situacao,
        @Schema(description = "Motivo opcional informado pelo participante.",
                example = "Mudança de cidade", nullable = true)
        String motivo,
        @Schema(description = "Instante em que o pedido foi registrado.",
                example = "2026-11-28T13:30:00Z")
        Instant solicitadaEm,
        @Schema(description = "Instante de conclusão, ou null enquanto pendente.",
                example = "2026-11-28T15:00:00Z", nullable = true)
        Instant encerradaEm
) {
    /**
     * Converte o pedido aos dados permitidos na resposta do participante.
     *
     * @param pedido pedido de retirada
     * @return dados públicos do pedido
     * @since 2.0
     */
    public static SolicitacaoRetiradaParticipanteResposta de(SolicitacaoRetirada pedido) {
        return new SolicitacaoRetiradaParticipanteResposta(
                pedido.getId(),
                pedido.getSituacao(),
                pedido.getMotivo(),
                pedido.getSolicitadaEm(),
                pedido.getEncerradaEm());
    }
}
