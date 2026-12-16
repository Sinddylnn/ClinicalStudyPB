package br.edu.uepb.clinicalstudypb.estudos;

/**
 * Define o papel de uma conta dentro de um estudo (RF31).
 *
 * <p>Diferente de {@code PerfilUsuario}, que é global, o papel vale só para o
 * estudo do vínculo: a mesma conta pode ser pesquisadora em um estudo e
 * participante em outro.</p>
 *
 * <ul>
 * <li>{@code PESQUISADOR}: pesquisador responsável pelo estudo</li>
 * <li>{@code COORDENADOR}: coordenador vinculado ao estudo</li>
 * <li>{@code PARTICIPANTE}: conta incluída como participante do estudo</li>
 * </ul>
 *
 * @version 1.0
 * @since 16/12/2026
 */
public enum PapelEstudo {
    PESQUISADOR,
    COORDENADOR,
    PARTICIPANTE
}
