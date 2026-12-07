package br.edu.uepb.clinicalstudypb.estudos;

import br.edu.uepb.clinicalstudypb.usuarios.Usuario;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;

// <-------------------HISTÓRICO DE CORREÇÕES DA VISITA------------------->
/**
 * Preserva a correção de situação de uma visita já registrada.
 *
 * @author Georis
 * @version 2.0
 * @since 11/11/2026
 */
@Entity
@Table(name = "correcoes_visitas")
public class CorrecaoVisita {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "visita_agendada_id", nullable = false)
    private VisitaAgendada visitaAgendada;

    @Enumerated(EnumType.STRING)
    @Column(name = "situacao_anterior", nullable = false, length = 20)
    private SituacaoVisita situacaoAnterior;

    @Enumerated(EnumType.STRING)
    @Column(name = "situacao_nova", nullable = false, length = 20)
    private SituacaoVisita situacaoNova;

    @Column(nullable = false, length = 500)
    private String justificativa;

    @Column(name = "motivo_anterior", length = 500)
    private String motivoAnterior;

    @Column(name = "motivo_novo", length = 500)
    private String motivoNovo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "corrigida_por_id", nullable = false)
    private Usuario corrigidaPor;

    @Column(name = "corrigida_em", nullable = false)
    private Instant corrigidaEm;

    /**
     * Inicializa a entidade de correção para uso pelo JPA.
     */
    protected CorrecaoVisita() {
    }

    /**
     * Registra a mudança de uma situação final para outra, preservando os motivos.
     *
     * @param visitaAgendada visita corrigida
     * @param situacaoAnterior situação antes da correção
     * @param situacaoNova situação definida pela correção
     * @param justificativa por que o registro anterior estava incorreto
     * @param motivoAnterior motivo que a visita tinha antes, ou null
     * @param motivoNovo motivo da visita após a correção, conforme a situação nova
     * @param corrigidaPor usuário que corrigiu o registro
     * @param corrigidaEm instante da correção
     */
    public CorrecaoVisita(
            VisitaAgendada visitaAgendada,
            SituacaoVisita situacaoAnterior,
            SituacaoVisita situacaoNova,
            String justificativa,
            String motivoAnterior,
            String motivoNovo,
            Usuario corrigidaPor,
            Instant corrigidaEm) {
        this.visitaAgendada = visitaAgendada;
        this.situacaoAnterior = situacaoAnterior;
        this.situacaoNova = situacaoNova;
        this.justificativa = justificativa == null ? null : justificativa.strip();
        this.motivoAnterior = motivoAnterior == null ? null : motivoAnterior.strip();
        this.motivoNovo = motivoNovo == null ? null : motivoNovo.strip();
        this.corrigidaPor = corrigidaPor;
        this.corrigidaEm = corrigidaEm;
    }

    // <-------------------CONSULTA DOS DADOS------------------->

    /**
     * Obtém id.
     *
     * @return resultado da operação
     * @since 2.0
     */
    public Long getId() { return id; }
    /**
     * Obtém visita agendada.
     *
     * @return resultado da operação
     * @since 2.0
     */
    public VisitaAgendada getVisitaAgendada() { return visitaAgendada; }
    /**
     * Obtém situacao anterior.
     *
     * @return resultado da operação
     * @since 2.0
     */
    public SituacaoVisita getSituacaoAnterior() { return situacaoAnterior; }
    /**
     * Obtém situacao nova.
     *
     * @return resultado da operação
     * @since 2.0
     */
    public SituacaoVisita getSituacaoNova() { return situacaoNova; }
    /**
     * Obtém justificativa.
     *
     * @return resultado da operação
     * @since 2.0
     */
    public String getJustificativa() { return justificativa; }
    /**
     * Obtém motivo anterior.
     *
     * @return resultado da operação
     * @since 2.0
     */
    public String getMotivoAnterior() { return motivoAnterior; }
    /**
     * Obtém motivo novo.
     *
     * @return resultado da operação
     * @since 2.0
     */
    public String getMotivoNovo() { return motivoNovo; }
    /**
     * Obtém corrigida por.
     *
     * @return resultado da operação
     * @since 2.0
     */
    public Usuario getCorrigidaPor() { return corrigidaPor; }
    /**
     * Obtém corrigida em.
     *
     * @return resultado da operação
     * @since 2.0
     */
    public Instant getCorrigidaEm() { return corrigidaEm; }
}
