package br.edu.uepb.clinicalstudypb.estudos.api;

import br.edu.uepb.clinicalstudypb.estudos.SituacaoVisita;
import br.edu.uepb.clinicalstudypb.estudos.VisitaAgendada;
import java.time.Instant;

/**
 * Representa a visita agendada devolvida pela API ao coordenador.
 *
 * @param id identificador da visita
 * @param participacaoId identificador da participação
 * @param visitaPrevistaId identificador da visita prevista
 * @param nomeVisita nome da visita prevista
 * @param dataHora data e hora atuais da visita
 * @param situacao situação da visita
 * @param motivo motivo da ausência ou cancelamento
 * @param registradoPorId identificador de quem registrou a situação
 * @param registradoEm instante do registro da situação
 * @param presencaConfirmadaEm instante da confirmação de presença, quando houver
 * @author Georis
 * @version 2.0
 * @since 29/11/2026
 */
public record VisitaAgendadaResposta(
        Long id,
        Long participacaoId,
        Long visitaPrevistaId,
        String nomeVisita,
        Instant dataHora,
        SituacaoVisita situacao,
        String motivo,
        Long registradoPorId,
        Instant registradoEm,
        Instant presencaConfirmadaEm
) {

    /**
     * Executa a operação de de.
     *
     * @param visita visita relacionada à operação
     * @return resultado da operação
     * @since 2.0
     */
    public static VisitaAgendadaResposta de(VisitaAgendada visita) {
        return new VisitaAgendadaResposta(
                visita.getId(),
                visita.getParticipacao().getId(),
                visita.getVisitaPrevista().getId(),
                visita.getVisitaPrevista().getNome(),
                visita.getDataHora(),
                visita.getSituacao(),
                visita.getMotivo(),
                visita.getRegistradoPor() == null
                        ? null : visita.getRegistradoPor().getId(),
                visita.getRegistradoEm(),
                visita.getPresencaConfirmadaEm()
        );
    }
}
