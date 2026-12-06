package br.edu.uepb.clinicalstudypb.recrutamento;

/**
 * Situação calculada para a avaliação dos critérios de elegibilidade.
 *
 * <ul>
 * <li>{@code NAO_AVALIADO}: candidato ainda sem avaliação</li>
 * <li>{@code INCOMPLETA}: falta resposta para um ou mais critérios</li>
 * <li>{@code ELEGIVEL}: avaliação elegível</li>
 * <li>{@code INELEGIVEL}: avaliação inelegível</li>
 * </ul>
 *
 * @author Luiz
 * @version 1.0
 * @since 04/11/2026
 */
public enum SituacaoElegibilidade {
    NAO_AVALIADO,
    INCOMPLETA,
    ELEGIVEL,
    INELEGIVEL
}
