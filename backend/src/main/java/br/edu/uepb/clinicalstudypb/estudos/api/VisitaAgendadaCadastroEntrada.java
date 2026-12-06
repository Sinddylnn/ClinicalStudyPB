package br.edu.uepb.clinicalstudypb.estudos.api;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.Instant;

// Dados para agendar uma visita
/**
 * Informa a visita prevista e a data e hora para criar um agendamento.
 *
 * @param visitaPrevistaId identificador da visita prevista
 * @param dataHora data e hora obrigatórias da visita
 * @author Luiz
 * @version 2.0
 * @since 13/11/2026
 */
public record VisitaAgendadaCadastroEntrada(

        @NotNull(message = "Informe a visita prevista.")
        @Positive(message = "A visita prevista deve ser válida.")
        Long visitaPrevistaId,

        @NotNull(message = "Informe a data e hora da visita.")
        Instant dataHora
) {
}
