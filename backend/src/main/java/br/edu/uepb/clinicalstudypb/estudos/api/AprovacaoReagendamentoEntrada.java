package br.edu.uepb.clinicalstudypb.estudos.api;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

// <-------------------APROVACAO DE REAGENDAMENTO------------------->
/**
 * Dados informados pelo coordenador para aprovar um pedido de reagendamento.
 *
 * @param dataHoraAprovada nova data e hora da visita
 * @author Luiz
 * @version 1.0
 * @since 28/11/2026
 */
public record AprovacaoReagendamentoEntrada(

        @NotNull(message = "Informe a nova data e hora.")
        @Schema(description = "Nova data e hora aprovada pelo coordenador.",
                example = "2026-12-03T14:00:00-03:00")
        Instant dataHoraAprovada
) {
}
