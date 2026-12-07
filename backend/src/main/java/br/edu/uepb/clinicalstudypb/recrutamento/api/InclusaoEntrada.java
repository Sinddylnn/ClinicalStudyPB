package br.edu.uepb.clinicalstudypb.recrutamento.api;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
/**
 * Identifica a conta de participante escolhida pelo coordenador.
 *
 * @param contaId identificador positivo da conta participante escolhida
 * @author Georis
 * @version 1.0
 * @since 04/11/2026
 */
public record InclusaoEntrada(
        @NotNull(message = "Escolha uma conta de participante.")
        @Positive(message = "Informe um identificador válido.") Long contaId) { }
