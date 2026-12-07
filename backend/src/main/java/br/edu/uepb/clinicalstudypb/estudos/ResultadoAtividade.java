package br.edu.uepb.clinicalstudypb.estudos;

import br.edu.uepb.clinicalstudypb.usuarios.Usuario;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;

// <-------------------RESULTADO DE ATIVIDADE PREVISTA------------------->
/**
 * Registra o resultado fictício de uma atividade realizada em uma visita.
 *
 * @author Georis
 * @version 2.0
 * @since 11/11/2026
 */
@Entity
@Table(name = "resultados_atividades")
public class ResultadoAtividade {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "visita_agendada_id", nullable = false)
    private VisitaAgendada visitaAgendada;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "atividade_prevista_id", nullable = false)
    private AtividadePrevista atividadePrevista;

    @Column(nullable = false, length = 1000)
    private String texto;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "registrado_por_id", nullable = false)
    private Usuario registradoPor;

    @Column(name = "registrado_em", nullable = false)
    private Instant registradoEm;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "atualizado_por_id")
    private Usuario atualizadoPor;

    @Column(name = "atualizado_em")
    private Instant atualizadoEm;

    /**
     * Inicializa a entidade de resultado para uso pelo JPA.
     */
    protected ResultadoAtividade() {
    }

    /**
     * Cria um resultado para uma atividade prevista da visita agendada.
     *
     * @param visitaAgendada visita em que a atividade foi realizada
     * @param atividadePrevista atividade avaliada
     * @param texto resultado fictício informado
     * @param registradoPor usuário que registrou o resultado
     * @param registradoEm instante do registro
     */
    public ResultadoAtividade(
            VisitaAgendada visitaAgendada,
            AtividadePrevista atividadePrevista,
            String texto,
            Usuario registradoPor,
            Instant registradoEm) {
        this.visitaAgendada = visitaAgendada;
        this.atividadePrevista = atividadePrevista;
        this.texto = texto == null ? null : texto.strip();
        this.registradoPor = registradoPor;
        this.registradoEm = registradoEm;
    }

    // <-------------------CONSULTA DOS DADOS------------------->

    /**
     * Obtém id.
     *
     * @return resultado da operação
     * @since 2.0
     */
    public Long getId() {
        return id;
    }

    /**
     * Obtém visita agendada.
     *
     * @return resultado da operação
     * @since 2.0
     */
    public VisitaAgendada getVisitaAgendada() {
        return visitaAgendada;
    }

    /**
     * Obtém atividade prevista.
     *
     * @return resultado da operação
     * @since 2.0
     */
    public AtividadePrevista getAtividadePrevista() {
        return atividadePrevista;
    }

    /**
     * Obtém texto.
     *
     * @return resultado da operação
     * @since 2.0
     */
    public String getTexto() {
        return texto;
    }

    /**
     * Obtém registrado por.
     *
     * @return resultado da operação
     * @since 2.0
     */
    public Usuario getRegistradoPor() {
        return registradoPor;
    }

    /**
     * Obtém registrado em.
     *
     * @return resultado da operação
     * @since 2.0
     */
    public Instant getRegistradoEm() {
        return registradoEm;
    }

    /**
     * Obtém atualizado por.
     *
     * @return resultado da operação
     * @since 2.0
     */
    public Usuario getAtualizadoPor() {
        return atualizadoPor;
    }

    /**
     * Obtém atualizado em.
     *
     * @return resultado da operação
     * @since 2.0
     */
    public Instant getAtualizadoEm() {
        return atualizadoEm;
    }

    /**
     * Atualiza o resultado preservando os dados do registro original.
     *
     * @param texto texto atualizado, previamente validado pelo serviço
     * @param atualizadoPor usuário que realizou a atualização
     * @param atualizadoEm instante da atualização
     * @since 2.0
     */
    public void atualizar(String texto, Usuario atualizadoPor, Instant atualizadoEm) {
        this.texto = texto == null ? null : texto.strip();
        this.atualizadoPor = atualizadoPor;
        this.atualizadoEm = atualizadoEm;
    }
}
