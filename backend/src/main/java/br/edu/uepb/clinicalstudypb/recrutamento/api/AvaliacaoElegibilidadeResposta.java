package br.edu.uepb.clinicalstudypb.recrutamento.api;

import br.edu.uepb.clinicalstudypb.recrutamento.SituacaoElegibilidade;
import java.time.LocalDateTime;
import java.util.List;

// Resultado completo da avaliação do candidato.
/**
 * Apresenta a situação calculada e as respostas dos critérios do candidato.
 *
 * @param candidato dados do candidato avaliado
 * @param situacao situação calculada para a elegibilidade
 * @param itens respostas dos critérios do protocolo
 * @param avaliadoPor nome do usuário que realizou a avaliação, quando existente
 * @param avaliadoEm data e hora da avaliação, quando existente
 * @author Luiz
 * @version 1.0
 * @since 04/11/2026
 */
public record AvaliacaoElegibilidadeResposta(
        CandidatoResposta candidato,
        SituacaoElegibilidade situacao,
        List<ItemAvaliacaoResposta> itens,
        String avaliadoPor,
        LocalDateTime avaliadoEm
) {
}
