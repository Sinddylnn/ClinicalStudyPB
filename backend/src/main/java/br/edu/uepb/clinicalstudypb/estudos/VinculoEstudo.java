package br.edu.uepb.clinicalstudypb.estudos;

import br.edu.uepb.clinicalstudypb.usuarios.Usuario;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

// <-------------------VÍNCULO ENTRE CONTA E ESTUDO------------------->
/**
 * Liga uma conta a um estudo com um papel (RF31).
 *
 * <p>Uma conta tem no máximo um papel por estudo, e cada estudo tem um único
 * pesquisador responsável. Nesta versão a tabela é preenchida pela migração V15
 * e mantida pelos gatilhos do banco a partir de {@code estudos} e
 * {@code participacoes}. Por isso a entidade é somente leitura: a aplicação
 * consulta os vínculos, mas ainda não os grava.</p>
 *
 * @version 1.0
 * @since 16/12/2026
 */
@Entity
@Immutable
@Table(name = "vinculos_estudo")
public class VinculoEstudo {

    @Id
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "estudo_id", nullable = false)
    private Estudo estudo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PapelEstudo papel;

    /**
     * Construtor protegido exigido pelo JPA.
     */
    protected VinculoEstudo() {
    }

    // <-------------------Métodos de acesso------------------->

    public Long getId() {
        return id;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public Estudo getEstudo() {
        return estudo;
    }

    public PapelEstudo getPapel() {
        return papel;
    }
}
