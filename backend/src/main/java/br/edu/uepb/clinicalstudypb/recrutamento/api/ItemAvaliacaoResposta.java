package br.edu.uepb.clinicalstudypb.recrutamento.api;

import br.edu.uepb.clinicalstudypb.estudos.TipoCriterio;
import br.edu.uepb.clinicalstudypb.recrutamento.RespostaCriterio;

// Representa um critério e sua resposta.
/**
 * Apresenta o critério e a resposta registrada na avaliação.
 *
 * @param criterioId identificador do critério avaliado
 * @param tipo tipo do critério, inclusão ou exclusão
 * @param descricao descrição do critério do protocolo
 * @param resposta resposta registrada para o critério
 * @author Luiz
 * @version 1.0
 * @since 04/11/2026
 */
public record ItemAvaliacaoResposta(
        Long criterioId,
        TipoCriterio tipo,
        String descricao,
        RespostaCriterio resposta
) {
}
