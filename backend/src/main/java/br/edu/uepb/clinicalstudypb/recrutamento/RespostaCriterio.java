package br.edu.uepb.clinicalstudypb.recrutamento;

/**
 * Respostas permitidas conforme o tipo de critério de elegibilidade.
 *
 * <ul>
 * <li>{@code ATENDIDO}: critério de inclusão atendido</li>
 * <li>{@code NAO_ATENDIDO}: critério de inclusão não atendido</li>
 * <li>{@code PRESENTE}: critério de exclusão presente</li>
 * <li>{@code AUSENTE}: critério de exclusão ausente</li>
 * </ul>
 *
 * @author Luiz
 * @version 1.0
 * @since 04/11/2026
 */
public enum RespostaCriterio {
    ATENDIDO,
    NAO_ATENDIDO,
    PRESENTE,
    AUSENTE
}
