package br.edu.uepb.clinicalstudypb.recrutamento.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

// Dados enviados para salvar uma avaliação.
/**
 * Transporta uma resposta para cada critério da avaliação de elegibilidade.
 *
 * @param respostas lista obrigatória de respostas, sem elementos nulos
 * @author Luiz
 * @version 1.0
 * @since 04/11/2026
 */
public record AvaliacaoElegibilidadeEntrada(

        @NotEmpty(message = "Informe os critérios da avaliação.")
        List<@NotNull @Valid RespostaCriterioEntrada> respostas

) {
}
