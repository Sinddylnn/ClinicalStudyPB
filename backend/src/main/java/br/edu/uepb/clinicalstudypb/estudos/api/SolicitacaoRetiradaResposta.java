package br.edu.uepb.clinicalstudypb.estudos.api;

import br.edu.uepb.clinicalstudypb.estudos.SituacaoSolicitacao;
import br.edu.uepb.clinicalstudypb.estudos.SolicitacaoRetirada;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

// <-------------------RESPOSTA DO PEDIDO DE RETIRADA AO COORDENADOR------------------->
/**
 * Dados do pedido de retirada exibidos ao coordenador vinculado.
 *
 * @param id identificador do pedido
 * @param participacaoId identificador da participação
 * @param participanteId identificador do participante
 * @param participanteNome nome do participante
 * @param motivo motivo opcional informado no pedido
 * @param situacao situação atual
 * @param solicitadaEm instante em que o pedido foi feito
 * @param respondidaPorId coordenador que efetivou a retirada, ou {@code null}
 * @param encerradaEm instante de conclusão, ou {@code null}
 * @author Georis
 * @version 2.0
 * @since 28/11/2026
 */
public record SolicitacaoRetiradaResposta(
        @Schema(description = "Identificador do pedido.", example = "701")
        Long id,
        @Schema(description = "Identificador da participação.", example = "120")
        Long participacaoId,
        @Schema(description = "Identificador do participante.", example = "9")
        Long participanteId,
        @Schema(description = "Nome do participante.", example = "Participante Fictício")
        String participanteNome,
        @Schema(description = "Motivo opcional informado pelo participante.",
                example = "Mudança de cidade", nullable = true)
        String motivo,
        @Schema(description = "Situação atual do pedido.", example = "PENDENTE")
        SituacaoSolicitacao situacao,
        @Schema(description = "Instante em que o pedido foi registrado.",
                example = "2026-11-28T13:30:00Z")
        Instant solicitadaEm,
        @Schema(description = "Identificador do coordenador que concluiu o pedido, ou null enquanto pendente.",
                example = "12", nullable = true)
        Long respondidaPorId,
        @Schema(description = "Instante de conclusão, ou null enquanto pendente.",
                example = "2026-11-28T15:00:00Z", nullable = true)
        Instant encerradaEm
) {
    /**
     * Converte o pedido aos dados de gestão do coordenador.
     *
     * @param pedido pedido de retirada
     * @return dados do pedido e do participante
     * @since 2.0
     */
    public static SolicitacaoRetiradaResposta de(SolicitacaoRetirada pedido) {
        return new SolicitacaoRetiradaResposta(
                pedido.getId(),
                pedido.getParticipacao().getId(),
                pedido.getParticipacao().getParticipante().getId(),
                pedido.getParticipacao().getParticipante().getNome(),
                pedido.getMotivo(),
                pedido.getSituacao(),
                pedido.getSolicitadaEm(),
                pedido.getRespondidaPor() == null ? null : pedido.getRespondidaPor().getId(),
                pedido.getEncerradaEm());
    }
}
