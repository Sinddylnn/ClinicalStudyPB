package br.edu.uepb.clinicalstudypb.recrutamento.api;

import br.edu.uepb.clinicalstudypb.recrutamento.RespostaCriterio;
import jakarta.validation.constraints.NotNull;

// Resposta informada para um critério.
/**
 * Informa o critério avaliado e a resposta correspondente.
 *
 * @param criterioId identificador obrigatório do critério
 * @param resposta resposta compatível com o tipo do critério
 * @author Luiz
 * @version 1.0
 * @since 04/11/2026
 */
public record RespostaCriterioEntrada(
        @NotNull(message = "Informe o critério.")
        Long criterioId,

        RespostaCriterio resposta
) {
}
