package br.edu.uepb.clinicalstudypb.estudos.api;

import br.edu.uepb.clinicalstudypb.estudos.SituacaoVisita;
import br.edu.uepb.clinicalstudypb.estudos.VisitaAgendada;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

// <-------------------CONFIRMAÇÃO DE PRESENÇA------------------->
/**
 * Dados devolvidos depois da confirmação de presença.
 *
 * @param visitaAgendadaId identificador da visita
 * @param estudoId identificador do estudo
 * @param tituloEstudo título do estudo
 * @param nomeVisita nome da visita
 * @param dataHora data e hora agendadas
 * @param situacao situação da visita
 * @param presencaConfirmadaEm instante da confirmação
 * @author Georis
 * @version 2.0
 * @since 28/11/2026
 */
public record ConfirmacaoPresencaResposta(
         @Schema(description = "Identificador da visita agendada.", example = "501")
        Long visitaAgendadaId,
         @Schema(description = "Identificador do estudo.", example = "30")
        Long estudoId,
         @Schema(description = "Título do estudo.", example = "Estudo de acompanhamento")
        String tituloEstudo,
         @Schema(description = "Nome da visita prevista.", example = "Visita inicial")
        String nomeVisita,
         @Schema(description = "Data e hora agendadas para a visita.", example = "2026-11-29T13:30:00Z")
        Instant dataHora,
         @Schema(description = "Situação da visita, que permanece AGENDADA após a confirmação.",
                 example = "AGENDADA")
        SituacaoVisita situacao,
         @Schema(description = "Instante em que o participante confirmou a presença.",
                 example = "2026-11-28T13:30:00Z")
        Instant presencaConfirmadaEm
) {
    /**
     * Converte uma visita agendada confirmada para a resposta da API.
     *
     * @param visita visita confirmada
     * @return dados públicos da confirmação
     * @since 2.0
     */
    public static ConfirmacaoPresencaResposta de(VisitaAgendada visita) {
        return new ConfirmacaoPresencaResposta(
                visita.getId(),
                visita.getParticipacao().getEstudo().getId(),
                visita.getParticipacao().getEstudo().getTitulo(),
                visita.getVisitaPrevista().getNome(),
                visita.getDataHora(),
                visita.getSituacao(),
                visita.getPresencaConfirmadaEm());
    }
}
