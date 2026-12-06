package br.edu.uepb.clinicalstudypb.recrutamento;

import br.edu.uepb.clinicalstudypb.estudos.Criterio;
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

// <-------------------RESPOSTA DE ELEGIBILIDADE------------------->
/**
 * Vincula um critério do protocolo à resposta registrada na avaliação.
 *
 * @author Luiz
 * @version 1.0
 * @since 04/11/2026
 */
@Entity
@Table(name = "respostas_elegibilidade")
public class RespostaElegibilidade {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "avaliacao_id", nullable = false)
    private AvaliacaoElegibilidade avaliacao;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "criterio_id", nullable = false)
    private Criterio criterio;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private RespostaCriterio resposta;

    /**
     * Executa a operação de resposta elegibilidade.
     */
    protected RespostaElegibilidade() {
    }

    /**
     * Executa a operação de resposta elegibilidade.
     *
     * @param avaliacao valor de avaliacao
     * @param criterio valor de criterio
     * @param resposta valor de resposta
     */
    public RespostaElegibilidade(
            AvaliacaoElegibilidade avaliacao,
            Criterio criterio,
            RespostaCriterio resposta) {

        this.avaliacao = avaliacao;
        this.criterio = criterio;
        this.resposta = resposta;
    }

    /**
     * Atualiza resposta.
     *
     * @param resposta valor de resposta
     * @since 1.0
     */
    public void atualizarResposta(RespostaCriterio resposta) {
        this.resposta = resposta;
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
     * Obtém avaliacao.
     *
     * @return resultado da operação
     * @since 1.0
     */
    public AvaliacaoElegibilidade getAvaliacao() {
        return avaliacao;
    }

    /**
     * Obtém criterio.
     *
     * @return resultado da operação
     * @since 1.0
     */
    public Criterio getCriterio() {
        return criterio;
    }

    /**
     * Obtém resposta.
     *
     * @return resultado da operação
     * @since 1.0
     */
    public RespostaCriterio getResposta() {
        return resposta;
    }
}
