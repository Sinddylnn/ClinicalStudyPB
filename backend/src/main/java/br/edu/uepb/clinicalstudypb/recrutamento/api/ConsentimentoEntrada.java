package br.edu.uepb.clinicalstudypb.recrutamento.api;

import br.edu.uepb.clinicalstudypb.recrutamento.RespostaConsentimento;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
/**
 * Recebe uma resposta explícita e uma observação opcional.
 *
 * @param resposta resposta obrigatória, ACEITOU ou RECUSOU
 * @param observacao observação opcional, limitada a 500 caracteres
 * @author Georis
 * @version 1.0
 * @since 04/11/2026
 */
public record ConsentimentoEntrada(
        @NotNull(message = "Informe ACEITOU ou RECUSOU.") RespostaConsentimento resposta,
        @Size(max = 500, message = "A observação deve ter no máximo 500 caracteres.") String observacao) {
    /**
     * Normaliza a observação e converte texto em branco para ausência de valor.
     *
     * @param resposta resposta obrigatória, ACEITOU ou RECUSOU
     * @param observacao observação opcional, limitada a 500 caracteres
     */
    public ConsentimentoEntrada {
        if (observacao != null) {
            observacao = observacao.strip();
            if (observacao.isEmpty()) observacao = null;
        }
    }
}
