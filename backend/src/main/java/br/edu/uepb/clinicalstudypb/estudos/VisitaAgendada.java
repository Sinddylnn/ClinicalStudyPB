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
import java.util.Objects;

// <-------------------VISITA AGENDADA DO PARTICIPANTE------------------->
/**
 * Registra uma ocorrência de visita prevista para uma participação.
 *
 * <p>A confirmação de presença (RF19) guarda apenas a data em que o participante confirmou;
 * a visita continua {@code AGENDADA} e só vira {@code REALIZADA} pelo registro do coordenador.</p>
 *
 * @author Georis
 * @version 2.0
 * @since 29/11/2026
 */
@Entity
@Table(name = "visitas_agendadas")
public class VisitaAgendada {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "participacao_id", nullable = false)
    private Participacao participacao;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "visita_prevista_id", nullable = false)
    private VisitaPrevista visitaPrevista;

    @Column(name = "data_hora", nullable = false)
    private Instant dataHora;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SituacaoVisita situacao = SituacaoVisita.AGENDADA;

    @Column(length = 500)
    private String motivo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "registrado_por_id")
    private Usuario registradoPor;

    @Column(name = "registrado_em")
    private Instant registradoEm;

    // nulo enquanto o participante não confirmou a data atual
    @Column(name = "presenca_confirmada_em")
    private Instant presencaConfirmadaEm;

    /**
     * Inicializa a entidade de visita agendada para uso pelo JPA.
     */
    protected VisitaAgendada() {
    }

    /**
     * Cria uma ocorrência agendada de uma visita prevista para uma participação.
     *
     * @param participacao participação incluída no estudo
     * @param visitaPrevista modelo da visita no protocolo do estudo
     * @param dataHora data e hora planejadas
     */
    public VisitaAgendada(Participacao participacao, VisitaPrevista visitaPrevista, Instant dataHora) {
        this.participacao = participacao;
        this.visitaPrevista = visitaPrevista;
        this.dataHora = dataHora;
        this.situacao = SituacaoVisita.AGENDADA;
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
     * Obtém participacao.
     *
     * @return resultado da operação
     * @since 2.0
     */
    public Participacao getParticipacao() {
        return participacao;
    }

    /**
     * Obtém visita prevista.
     *
     * @return resultado da operação
     * @since 2.0
     */
    public VisitaPrevista getVisitaPrevista() {
        return visitaPrevista;
    }

    /**
     * Obtém data hora.
     *
     * @return resultado da operação
     * @since 2.0
     */
    public Instant getDataHora() {
        return dataHora;
    }

    /**
     * Obtém situacao.
     *
     * @return resultado da operação
     * @since 2.0
     */
    public SituacaoVisita getSituacao() {
        return situacao;
    }

    /**
     * Obtém motivo.
     *
     * @return resultado da operação
     * @since 2.0
     */
    public String getMotivo() {
        return motivo;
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
     * Obtém presenca confirmada em.
     *
     * @return resultado da operação
     * @since 2.0
     */
    public Instant getPresencaConfirmadaEm() {
        return presencaConfirmadaEm;
    }

    /**
     * Atualiza a data e hora de uma visita agendada.
     *
     * @param dataHora nova data e hora, previamente validada pelo serviço
     * @since 2.0
     */
    public void reagendar(Instant dataHora) {
        if (!Objects.equals(this.dataHora, dataHora)) {
            // A confirmação vale somente para a data confirmada
            limparConfirmacaoPresenca();
        }
        this.dataHora = dataHora;
    }

    /**
     * Registra a situação final da visita e os dados de auditoria.
     *
     * @param situacao situação registrada
     * @param motivo motivo do cancelamento ou da ausência, quando aplicável
     * @param registradoPor usuário que registrou a situação
     * @param registradoEm instante do registro
     * @since 2.0
     */
    public void registrarSituacao(
            SituacaoVisita situacao, String motivo, Usuario registradoPor, Instant registradoEm) {
        this.situacao = situacao;
        this.motivo = motivo == null ? null : motivo.strip();
        this.registradoPor = registradoPor;
        this.registradoEm = registradoEm;
    }

    // <-------------------CONFIRMAÇÃO DE PRESENÇA------------------->

    /**
     * Guarda a confirmação de presença do participante sem alterar a situação da visita.
     *
     * @param confirmadaEm instante da confirmação, após o serviço validar visita futura e AGENDADA
     * @since 2.0
     */
    public void confirmarPresenca(Instant confirmadaEm) {
        this.presencaConfirmadaEm = confirmadaEm;
    }

    /**
     * Remove a confirmação quando a data da visita muda, para o participante confirmar de novo.
     *
     * @since 2.0
     */
    public void limparConfirmacaoPresenca() {
        this.presencaConfirmadaEm = null;
    }
}
