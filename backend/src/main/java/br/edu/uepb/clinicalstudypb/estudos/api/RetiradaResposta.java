package br.edu.uepb.clinicalstudypb.estudos.api;

import java.time.Instant;

import br.edu.uepb.clinicalstudypb.estudos.Participacao;
import br.edu.uepb.clinicalstudypb.estudos.SituacaoParticipacao;
import io.swagger.v3.oas.annotations.media.Schema;

// <-------------------RESULTADO DA RETIRADA------------------->
/**
 * Representa a participação após o registro da retirada.
 *
 * @param participacaoId identificador da participação
 * @param situacao situação atual da participação
 * @param dataRetirada instante registrado pelo backend
 * @param motivoRetirada motivo normalizado
 * @param retiradaPorId coordenador que registrou a retirada
 * @author Georis
 * @version 2.0
 * @since 16/11/2026
 */
public record RetiradaResposta(
        @Schema(description = "Identificador da participação.", example = "120")
        Long participacaoId,
        @Schema(description = "Situação da participação após a retirada.", example = "RETIRADA")
        SituacaoParticipacao situacao,
        @Schema(description = "Instante em que a retirada foi registrada.",
                example = "2026-11-16T16:00:00Z")
        Instant dataRetirada,
        @Schema(description = "Motivo registrado para a retirada.",
                example = "Participante solicitou a retirada do estudo")
        String motivoRetirada,
        @Schema(description = "Identificador do coordenador responsável.", example = "12")
        Long retiradaPorId
) {

    /**
     * Converte a participação retirada para o formato devolvido pela API.
     *
     * @param participacao participação já marcada como retirada
     * @return dados da retirada
     * @since 2.0
     */
    public static RetiradaResposta de(Participacao participacao) {
        return new RetiradaResposta(
                participacao.getId(),
                participacao.getSituacao(),
                participacao.getDataRetirada(),
                participacao.getMotivoRetirada(),
                participacao.getRetiradaPor().getId()
        );
    }
}
