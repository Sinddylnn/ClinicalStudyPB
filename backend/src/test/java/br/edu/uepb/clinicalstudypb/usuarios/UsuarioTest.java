package br.edu.uepb.clinicalstudypb.usuarios;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifica o controle da pendência de troca de senha na entidade de usuário.
 *
 * @author Luiz
 * @version 1.0
 * @since 05/12/2026
 */
class UsuarioTest {

    /** Confere que o construtor não exige a troca de senha automaticamente. */
    @Test
    void iniciaSemPendenciaDeTrocaDeSenha() {
        Usuario usuario = new Usuario("Participante", "participante@example.com",
                "hashInicial", PerfilUsuario.PARTICIPANTE);

        assertThat(usuario.isDeveTrocarSenha()).isFalse();
    }

    /** Confere que a exigência de troca não modifica o hash atual. */
    @Test
    void exigeTrocaDeSenhaSemAlterarHash() {
        Usuario usuario = new Usuario("Participante", "participante@example.com",
                "hashInicial", PerfilUsuario.PARTICIPANTE);

        usuario.exigirTrocaDeSenha();

        assertThat(usuario.isDeveTrocarSenha()).isTrue();
        assertThat(usuario.getSenhaHash()).isEqualTo("hashInicial");
    }

    /** Confere que a troca substitui o hash e encerra a pendência. */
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
