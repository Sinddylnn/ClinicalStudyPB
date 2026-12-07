package br.edu.uepb.clinicalstudypb.usuarios.api;

import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.UsuarioAutenticado;
import br.edu.uepb.clinicalstudypb.usuarios.PerfilUsuario;
import io.swagger.v3.oas.annotations.media.Schema;

// <-------------------DADOS PÚBLICOS DA SESSÃO------------------->
/**
 * Devolve apenas os dados necessários para identificar quem está conectado.
 *
 * @param id identificador do usuário
 * @param nome nome para apresentação na interface
 * @param email e-mail cadastrado
 * @param perfil perfil da conta autenticada
 * @param deveTrocarSenha indicação de troca obrigatória de senha
 * @author Georis
 * @version 2.0
 * @since 21/10/2026
 */
public record SessaoResposta(
        @Schema(description = "Identificador da conta.", example = "1") Long id,
        @Schema(description = "Nome de apresentação.", example = "Pessoa fictícia") String nome,
        @Schema(description = "E-mail cadastrado.", example = "pesquisador@example.test") String email,
        @Schema(description = "Perfil atual, conferido pelo backend.") PerfilUsuario perfil,
        @Schema(description = "Indica se a troca de senha é obrigatória antes do acesso ao sistema.",
                example = "true", requiredMode = Schema.RequiredMode.REQUIRED) boolean deveTrocarSenha) {

    /**
     * Monta a resposta sem incluir senha, hash ou identificador do cookie de sessão.
     *
     * @param usuario identidade autenticada pelo Spring Security
     * @return dados públicos da sessão
     * @since 1.0
     */
    public static SessaoResposta de(UsuarioAutenticado usuario) {
        return new SessaoResposta(usuario.getId(), usuario.getNome(),
                usuario.getUsername(), usuario.getPerfil(), usuario.isDeveTrocarSenha());
    }
}
