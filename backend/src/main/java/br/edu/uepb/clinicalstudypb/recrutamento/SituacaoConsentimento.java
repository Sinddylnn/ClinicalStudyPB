package br.edu.uepb.clinicalstudypb.recrutamento;

/**
 * Situação do consentimento registrado para um candidato.
 *
 * <ul>
 * <li>{@code PENDENTE}: ainda não há resposta de consentimento registrada</li>
 * <li>{@code ACEITOU}: consentimento aceito</li>
 * <li>{@code RECUSOU}: consentimento recusado</li>
 * </ul>
 *
 * @author Luiz
 * @version 1.0
 * @since 04/11/2026
 */
public enum SituacaoConsentimento {
    PENDENTE,
    ACEITOU,
    RECUSOU
}
