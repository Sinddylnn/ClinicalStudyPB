package br.edu.uepb.clinicalstudypb.recrutamento.api;

import java.time.Instant;
/**
 * Apresenta o registro atual; autor e instante são nulos enquanto estiver pendente.
 *
 * @param candidato dados atuais do candidato
 * @param observacao observação opcional associada ao consentimento
 * @param registradoPor nome do usuário que registrou o consentimento, quando existente
 * @param registradoEm instante do registro, ou {@code null} enquanto pendente
 * @author Georis
 * @version 1.0
 * @since 04/11/2026
 */
public record RegistroConsentimentoResposta(CandidatoResposta candidato, String observacao,
        String registradoPor, Instant registradoEm) { }
