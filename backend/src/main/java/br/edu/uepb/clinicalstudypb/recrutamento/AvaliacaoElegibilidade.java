package br.edu.uepb.clinicalstudypb.recrutamento;

import br.edu.uepb.clinicalstudypb.usuarios.Usuario;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

// <-------------------AVALIAÇÃO DE ELEGIBILIDADE------------------->
/**
 * Registra a avaliação de um candidato e o usuário responsável por realizá-la.
 *
 * @author Luiz
 * @version 1.0
 * @since 04/11/2026
 */
@Entity
@Table(name = "avaliacoes_elegibilidade")
public class AvaliacaoElegibilidade {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "candidato_id", nullable = false, unique = true)
    private Candidato candidato;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "avaliado_por_id", nullable = false)
    private Usuario avaliadoPor;

    @Column(name = "avaliado_em", nullable = false)
    private LocalDateTime avaliadoEm;

    /**
     * Inicializa a entidade de avaliação de elegibilidade para uso pelo JPA.
     */
    protected AvaliacaoElegibilidade() {
    }

    /**
     * Cria uma avaliação vinculada ao candidato e registra responsável e instante atual.
     *
     * @param candidato candidato cuja elegibilidade será avaliada
     * @param avaliadoPor usuário que iniciou a avaliação
     */
    public AvaliacaoElegibilidade(Candidato candidato, Usuario avaliadoPor) {
        this.candidato = candidato;
        this.avaliadoPor = avaliadoPor;
        this.avaliadoEm = LocalDateTime.now();
    }

    // Atualiza quem realizou a última avaliação.
    /**
     * Atualiza o responsável e o instante da avaliação.
     *
     * @param avaliadoPor usuário que realizou a atualização da avaliação
     * @since 1.0
     */
    public void atualizarRegistro(Usuario avaliadoPor) {
        this.avaliadoPor = avaliadoPor;
        this.avaliadoEm = LocalDateTime.now();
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
     * Obtém candidato.
     *
     * @return resultado da operação
     * @since 1.0
     */
    public Candidato getCandidato() {
        return candidato;
    }

    /**
     * Obtém avaliado por.
     *
     * @return resultado da operação
     * @since 1.0
     */
    public Usuario getAvaliadoPor() {
        return avaliadoPor;
    }

    /**
     * Obtém avaliado em.
     *
     * @return resultado da operação
     * @since 1.0
     */
    public LocalDateTime getAvaliadoEm() {
        return avaliadoEm;
    }
}
