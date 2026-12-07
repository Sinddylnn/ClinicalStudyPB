package br.edu.uepb.clinicalstudypb.recrutamento.api;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
/**
 * Mostra as condições atuais; a inclusão confere todas elas novamente na gravação.
 *
 * @param candidato dados do candidato e das situações atuais
 * @param avaliadoEm data e hora da avaliação, quando existente
 * @param consentimentoEm instante do consentimento registrado, quando existente
 * @param incluidos quantidade histórica de participações incluídas no estudo
 * @param contas contas de participante disponíveis para associação ao candidato
 * @author Georis
 * @version 1.0
 * @since 04/11/2026
 */
public record DadosInclusaoResposta(CandidatoResposta candidato, LocalDateTime avaliadoEm,
        Instant consentimentoEm, long incluidos, List<ContaParticipanteResposta> contas) { }
