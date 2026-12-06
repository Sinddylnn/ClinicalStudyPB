package br.edu.uepb.clinicalstudypb.usuarios;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifica o controle da pendência de troca de senha na entidade de usuário.
 *
 * @author Luiz
 * @version 2.0
 * @since 05/12/2026
 */
class UsuarioTest {

    /**
     * Confirma que a conta começa sem pendência de troca obrigatória.
     *
     * @since 2.0
     */
    @Test
    void iniciaSemPendenciaDeTrocaDeSenha() {
        Usuario usuario = new Usuario("Participante", "participante@example.com",
                "hashInicial", PerfilUsuario.PARTICIPANTE);

        assertThat(usuario.isDeveTrocarSenha()).isFalse();
    }

    /**
     * Confirma que exigir a troca não modifica o hash atual.
     *
     * @since 2.0
     */
    @Test
    void exigeTrocaDeSenhaSemAlterarHash() {
        Usuario usuario = new Usuario("Participante", "participante@example.com",
                "hashInicial", PerfilUsuario.PARTICIPANTE);

        usuario.exigirTrocaDeSenha();

        assertThat(usuario.isDeveTrocarSenha()).isTrue();
        assertThat(usuario.getSenhaHash()).isEqualTo("hashInicial");
    }

    /**
     * Confirma que alterar a senha atualiza o hash e encerra a pendência.
     *
     * @since 2.0
     */
    @Test
    void alteraHashELimpaPendencia() {
        Usuario usuario = new Usuario("Participante", "participante@example.com",
                "hashInicial", PerfilUsuario.PARTICIPANTE);
        usuario.exigirTrocaDeSenha();

        usuario.alterarSenha("novoHash");

        assertThat(usuario.getSenhaHash()).isEqualTo("novoHash");
        assertThat(usuario.isDeveTrocarSenha()).isFalse();
    }
}
