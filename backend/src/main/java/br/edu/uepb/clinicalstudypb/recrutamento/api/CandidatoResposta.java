package br.edu.uepb.clinicalstudypb.recrutamento.api;

import br.edu.uepb.clinicalstudypb.recrutamento.Candidato;
import br.edu.uepb.clinicalstudypb.recrutamento.SituacaoConsentimento;
import br.edu.uepb.clinicalstudypb.recrutamento.SituacaoElegibilidade;
import java.time.LocalDate;

// <-------------------RESPOSTA DO CANDIDATO------------------->
/**
 * Apresenta os dados do candidato e as situações de elegibilidade e consentimento.
 *
 * @param id identificador do candidato
 * @param estudoId identificador do estudo
 * @param nome nome informado
 * @param email endereço de e-mail do candidato
 * @param elegibilidade situação atual da avaliação de elegibilidade
 * @param consentimento situação atual do consentimento
 * @param dataInclusao data de inclusão no estudo, quando existente
 * @author Luiz
 * @version 1.0
 * @since 04/11/2026
 */
public record CandidatoResposta(
        Long id,
        Long estudoId,
        String nome,
        String email,
        SituacaoElegibilidade elegibilidade,
        SituacaoConsentimento consentimento,
        LocalDate dataInclusao
) {

    /**
     * Converte o candidato para os dados expostos pela API.
     *
     * @param candidato candidato cujos dados serão apresentados
     * @return dados públicos do candidato
     * @since 1.0
     */
    public static CandidatoResposta de(Candidato candidato) {
        return new CandidatoResposta(
                candidato.getId(),
                candidato.getEstudo().getId(),
                candidato.getNome(),
                candidato.getEmail(),
                candidato.getElegibilidade(),
                candidato.getConsentimento(),
                candidato.getParticipacao() == null ? null
                        : candidato.getParticipacao().getDataInclusao()
                                .atZone(java.time.ZoneId.of("America/Recife")).toLocalDate()
        );
    }
}
