package br.edu.uepb.clinicalstudypb.estudos;

import br.edu.uepb.clinicalstudypb.compartilhado.erro.RegraNegocioException;
import br.edu.uepb.clinicalstudypb.recrutamento.Candidato;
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

// <-------------------PARTICIPACAO: BASE DE PERSISTÊNCIA------------------->
/**
 * Preserva a inclusão histórica de uma conta de participante em um estudo.
 *
 * <p>Base para RF11: a criação pela aplicação deverá validar elegibilidade, consentimento,
 * conta ativa, vagas e estado. A retirada preserva este registro para a contagem histórica.</p>
 *
 * @author Georis
 * @version 2.0
 * @since 11/11/2026
 */
@Entity
@Table(name = "participacoes")
public class Participacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "estudo_id", nullable = false)
    private Estudo estudo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "participante_id", nullable = false)
    private Usuario participante;

    // Registros anteriores à V9 podem não ter candidato associado
    @jakarta.persistence.OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "candidato_id", unique = true)
    private Candidato candidato;

    @Column(name = "data_inclusao", nullable = false)
    private Instant dataInclusao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SituacaoParticipacao situacao = SituacaoParticipacao.ATIVA;

    @Column(name = "data_retirada")
    private Instant dataRetirada;

    @Column(name = "motivo_retirada", length = 500)
    private String motivoRetirada;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "retirada_por_id")
    private Usuario retiradaPor;

    /**
     * Construtor protegido utilizado pelo JPA.
     */
    protected Participacao() {
    }

    /**
     * Mantém a construção de registros legados, anteriores ao vínculo com candidato.
     * Novas inclusões do RF11 devem usar o construtor que recebe Candidato.
     *
     * @param estudo estudo da inclusão
     * @param participante conta de participante vinculada
     * @param dataInclusao instante da inclusão
     */
    public Participacao(Estudo estudo, Usuario participante, Instant dataInclusao) {
        this.estudo = estudo;
        this.participante = participante;
        this.dataInclusao = dataInclusao;
    }

    // <-------------------CONSULTA DOS DADOS------------------->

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
     * Obtém estudo.
     *
     * @return resultado da operação
     * @since 1.0
     */
    public Estudo getEstudo() {
        return estudo;
    }

    /**
     * Obtém participante.
     *
     * @return resultado da operação
     * @since 1.0
     */
    public Usuario getParticipante() {
        return participante;
    }

    /**
     * Obtém data inclusao.
     *
     * @return resultado da operação
     * @since 1.0
     */
    public Instant getDataInclusao() {
        return dataInclusao;
    }

    // <-------------------VÍNCULO COM O RECRUTAMENTO------------------->

    /**
     * Vincula a inclusão ao candidato cuja avaliação deve ser preservada.
     * O serviço do RF11 precisa validar consentimento, elegibilidade, conta e vagas.
     *
     * @param candidato candidato incluído, já validado pelo serviço
     * @param participante conta associada à inclusão
     * @param dataInclusao instante do registro
     */
    public Participacao(Candidato candidato, Usuario participante, Instant dataInclusao) {
        this(java.util.Objects.requireNonNull(candidato).getEstudo(), participante, dataInclusao);
        this.candidato = candidato;
        candidato.registrarParticipacao(this);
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
     * Obtém situacao.
     *
     * @return resultado da operação
     * @since 2.0
     */
    public SituacaoParticipacao getSituacao() {
        return situacao;
    }

    /**
     * Obtém data retirada.
     *
     * @return resultado da operação
     * @since 2.0
     */
    public Instant getDataRetirada() {
        return dataRetirada;
    }

    /**
     * Obtém motivo retirada.
     *
     * @return resultado da operação
     * @since 2.0
     */
    public String getMotivoRetirada() {
        return motivoRetirada;
    }

    /**
     * Obtém retirada por.
     *
     * @return resultado da operação
     * @since 2.0
     */
    public Usuario getRetiradaPor() {
        return retiradaPor;
    }

    // <-------------------RETIRADA DO PARTICIPANTE------------------->

    /**
     * Registra a retirada sem excluir a participação histórica.
     *
     * @param motivo motivo informado para a retirada
     * @param dataRetirada instante em que a retirada foi registrada
     * @param responsavel usuário que registrou a retirada
     * @throws RegraNegocioException quando uma regra de negócio da operação não for atendida
     * @since 2.0
     */
    public void registrarRetirada(String motivo, Instant dataRetirada, Usuario responsavel) {
        String motivoNormalizado = motivo == null ? null : motivo.strip();
        if (situacao != SituacaoParticipacao.ATIVA) {
            throw new RegraNegocioException("PARTICIPACAO_JA_RETIRADA", "A participação já foi retirada.");
        }
        if (motivoNormalizado == null || motivoNormalizado.isEmpty() || motivoNormalizado.length() > 500) {
            throw new RegraNegocioException("MOTIVO_RETIRADA_INVALIDO",
                    "O motivo deve ter entre 1 e 500 caracteres.");
        }
        Instant instante = Objects.requireNonNull(dataRetirada);
        Usuario autor = Objects.requireNonNull(responsavel);
        this.situacao = SituacaoParticipacao.RETIRADA;
        this.motivoRetirada = motivoNormalizado;
        this.dataRetirada = instante;
        this.retiradaPor = autor;
    }
}
