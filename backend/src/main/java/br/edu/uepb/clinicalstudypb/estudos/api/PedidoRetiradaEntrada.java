package br.edu.uepb.clinicalstudypb.estudos.api;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

// <-------------------PEDIDO DE RETIRADA VOLUNTÁRIA------------------->
/**
 * Dados opcionais informados pelo participante ao pedir retirada.
 *
 * @param motivo motivo opcional, de até 500 caracteres
 * @author Georis
 * @version 2.0
 * @since 28/11/2026
 */
public record PedidoRetiradaEntrada(
        @Size(max = 500, message = "O motivo deve ter no máximo 500 caracteres.")
        @Schema(description = "Motivo opcional, de até 500 caracteres.",
                example = "Mudança de cidade")
        String motivo
) {
    /**
     * Retira espaços das pontas do motivo opcional.
     * @param motivo motivo opcional, de até 500 caracteres
     */
    public PedidoRetiradaEntrada {
        if (motivo != null) {
            motivo = motivo.strip();
        }
    }
}
