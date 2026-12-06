package br.edu.uepb.clinicalstudypb.usuarios;

/**
 * Perfis de acesso disponíveis no sistema.
 *
 *
 * <ul>
 * <li>{@code ADMINISTRADOR}: perfil de administração das contas</li>
 * <li>{@code PESQUISADOR}: perfil responsável por seus estudos</li>
 * <li>{@code COORDENADOR}: perfil vinculado para gerir atividades do estudo</li>
 * <li>{@code PARTICIPANTE}: perfil de usuário incluído em um estudo</li>
 * </ul>
 * @author Luiz
 * @version 1.0
 * @since 21/10/2026
 */
public enum PerfilUsuario {

    ADMINISTRADOR,
    PESQUISADOR,
    COORDENADOR,
    PARTICIPANTE
}
