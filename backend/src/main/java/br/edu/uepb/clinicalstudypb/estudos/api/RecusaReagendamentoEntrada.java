package br.edu.uepb.clinicalstudypb.estudos.api;

import io.swagger.v3.oas.annotations.media.Schema;

// <-------------------RECUSA DE REAGENDAMENTO------------------->
/**
 * Dados informados pelo coordenador para recusar um pedido de reagendamento.
 *
 * @param justificativaRecusa justificativa obrigatória, de 1 a 500 caracteres
 * @author Luiz
 * @version 1.0
 * @since 28/11/2026
 */
public record RecusaReagendamentoEntrada(
        @Schema(description = "Justificativa da recusa, de 1 a 500 caracteres.",
                example = "Não há disponibilidade na data solicitada.",
                requiredMode = Schema.RequiredMode.REQUIRED)
        String justificativaRecusa
) {
}
