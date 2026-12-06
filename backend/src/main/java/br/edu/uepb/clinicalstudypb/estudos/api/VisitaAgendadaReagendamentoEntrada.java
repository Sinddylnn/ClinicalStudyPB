package br.edu.uepb.clinicalstudypb.estudos.api;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

// Nova data e hora da visita
/**
 * Informa a nova data e hora de uma visita agendada.
 *
 * @param dataHora nova data e hora obrigatórias da visita
 * @author Luiz
 * @version 2.0
 * @since 13/11/2026
 */
public record VisitaAgendadaReagendamentoEntrada(

        @NotNull(message = "Informe a nova data e hora.")
        Instant dataHora
) {
}
