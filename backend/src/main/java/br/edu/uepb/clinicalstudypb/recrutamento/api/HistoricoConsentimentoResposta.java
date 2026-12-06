package br.edu.uepb.clinicalstudypb.recrutamento.api;

import br.edu.uepb.clinicalstudypb.recrutamento.Consentimento;
import br.edu.uepb.clinicalstudypb.recrutamento.RespostaConsentimento;
import java.time.Instant;
/**
 * Identifica a resposta, o autor e o instante de cada registro preservado.
 *
 * @param id identificador do registro de consentimento
 * @param resposta resposta registrada, ACEITOU ou RECUSOU
 * @param observacao observação opcional registrada junto à resposta
 * @param registradoPorId identificador do usuário que registrou a resposta
 * @param registradoPor nome do usuário que registrou a resposta
 * @param registradoEm instante do registro
 * @author Georis
 * @version 1.0
 * @since 04/11/2026
 */
public record HistoricoConsentimentoResposta(Long id, RespostaConsentimento resposta, String observacao,
        Long registradoPorId, String registradoPor, Instant registradoEm) {
    /**
     * Converte um registro de consentimento para a resposta do histórico.
     *
     * @param registro registro de consentimento a apresentar
     * @return dados preservados do registro
     * @since 1.0
     */
    public static HistoricoConsentimentoResposta de(Consentimento registro) {
        return new HistoricoConsentimentoResposta(registro.getId(), registro.getResposta(),
                registro.getObservacao(), registro.getRegistradoPor().getId(),
                registro.getRegistradoPor().getNome(), registro.getRegistradoEm());
    }
}
