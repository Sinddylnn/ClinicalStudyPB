package br.edu.uepb.clinicalstudypb.recrutamento.api;

/**
 * Expõe somente os dados necessários para escolher a conta correspondente ao candidato.
 *
 * @param id identificador da conta
 * @param nome nome da conta correspondente ao candidato
 * @param email endereço de e-mail da conta
 * @author Georis
 * @version 1.0
 * @since 04/11/2026
 */
public record ContaParticipanteResposta(Long id, String nome, String email) { }
