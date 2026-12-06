package br.edu.uepb.clinicalstudypb.compartilhado.seguranca;

import br.edu.uepb.clinicalstudypb.usuarios.PerfilUsuario;
import br.edu.uepb.clinicalstudypb.usuarios.Usuario;
import java.io.Serial;
import java.util.List;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;

// <-------------------IDENTIDADE DA SESSÃO------------------->
/**
 * Adapta os dados da conta ao usuário reconhecido pelo Spring Security.
 *
 * <p>A entidade JPA não fica armazenada na sessão. O Spring apaga o hash
 * desta cópia após autenticar; o hash persistido no banco não é alterado.</p>
 *
 * @author Georis
 * @version 2.0
 * @since 21/10/2026
 */
public class UsuarioAutenticado extends User {

    @Serial
    private static final long serialVersionUID = 1L;

    private final Long id;
    private final String nome;
    private final PerfilUsuario perfil;
    private final boolean deveTrocarSenha;

    /**
     * Prepara a identidade e a permissão correspondente ao perfil da conta.
     *
     * @param usuario conta recuperada do banco
     */
    public UsuarioAutenticado(Usuario usuario) {
        super(usuario.getEmail(), usuario.getSenhaHash(), usuario.isAtivo(), true, true, true,
                List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getPerfil().name())));
        this.id = usuario.getId();
        this.nome = usuario.getNome();
        this.perfil = usuario.getPerfil();
        this.deveTrocarSenha = usuario.isDeveTrocarSenha();
    }

    /**
     * Obtém id.
     *
     * @return resultado da operação
     * @since 1.0
     */
    public Long getId() {
        return id;
    }

    /**
     * Obtém nome.
     *
     * @return resultado da operação
     * @since 1.0
     */
    public String getNome() {
        return nome;
    }

    /**
     * Obtém perfil.
     *
     * @return resultado da operação
     * @since 1.0
     */
    public PerfilUsuario getPerfil() {
        return perfil;
    }

    /**
     * Indica se a conta precisa alterar a senha antes de acessar o sistema.
     *
     * @return true quando a troca de senha está pendente
     * @since 2.0
     */
    public boolean isDeveTrocarSenha() {
        return deveTrocarSenha;
    }
}
