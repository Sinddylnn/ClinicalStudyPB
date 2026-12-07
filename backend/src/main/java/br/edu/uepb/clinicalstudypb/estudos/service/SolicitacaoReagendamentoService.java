package br.edu.uepb.clinicalstudypb.estudos.service;

import br.edu.uepb.clinicalstudypb.compartilhado.erro.RegraNegocioException;
import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.UsuarioAutenticado;
import br.edu.uepb.clinicalstudypb.estudos.EstadoEstudo;
import br.edu.uepb.clinicalstudypb.estudos.Estudo;
import br.edu.uepb.clinicalstudypb.estudos.SituacaoParticipacao;
import br.edu.uepb.clinicalstudypb.estudos.SituacaoSolicitacao;
import br.edu.uepb.clinicalstudypb.estudos.SituacaoVisita;
import br.edu.uepb.clinicalstudypb.estudos.SolicitacaoReagendamento;
import br.edu.uepb.clinicalstudypb.estudos.VisitaAgendada;
import br.edu.uepb.clinicalstudypb.estudos.api.AprovacaoReagendamentoEntrada;
import br.edu.uepb.clinicalstudypb.estudos.api.RecusaReagendamentoEntrada;
import br.edu.uepb.clinicalstudypb.estudos.api.SolicitacaoReagendamentoResposta;
import br.edu.uepb.clinicalstudypb.estudos.repository.EstudoRepository;
import br.edu.uepb.clinicalstudypb.estudos.repository.SolicitacaoReagendamentoRepository;
import br.edu.uepb.clinicalstudypb.usuarios.PerfilUsuario;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

// <-------------------RESPOSTA AOS PEDIDOS DE REAGENDAMENTO------------------->
/**
 * Lista e responde aos pedidos de reagendamento pelo coordenador vinculado ao estudo.
 *
 * @author Luiz
 * @version 2.0
 * @since 28/11/2026
 */
@Service
public class SolicitacaoReagendamentoService {

    private final EstudoRepository estudos;
    private final SolicitacaoReagendamentoRepository pedidos;

    /**
     * Recebe os repositórios utilizados na gestão dos pedidos de reagendamento.
     *
     * @param estudos repositório de estudos
     * @param pedidos repositório de pedidos de reagendamento
     */
    public SolicitacaoReagendamentoService(
            EstudoRepository estudos,
            SolicitacaoReagendamentoRepository pedidos) {
        this.estudos = estudos;
        this.pedidos = pedidos;
    }

    // <-------------------LISTAGEM DOS PEDIDOS------------------->

    /**
     * Lista os pedidos de reagendamento de um estudo autorizado ao coordenador.
     *
     * @param estudoId identificador do estudo
     * @param situacao filtro opcional de situação
     * @param autenticado coordenador conectado
     * @return pedidos do mais recente para o mais antigo
     * @throws AccessDeniedException se o perfil não for coordenador
     * @throws ResponseStatusException se o coordenador não estiver vinculado ao estudo
     * @since 2.0
     */
    @Transactional(readOnly = true)
    public List<SolicitacaoReagendamentoResposta> listar(
            Long estudoId,
            SituacaoSolicitacao situacao,
            UsuarioAutenticado autenticado) {
        exigirCoordenador(autenticado);

        estudos.findByIdAndCoordenadorId(estudoId, autenticado.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Estudo não encontrado."));

        List<SolicitacaoReagendamento> resultado = situacao == null
                ? pedidos.findByVisitaAgendada_Participacao_Estudo_IdOrderBySolicitadaEmDescIdDesc(
                        estudoId)
                : pedidos.findByVisitaAgendada_Participacao_Estudo_IdAndSituacaoOrderBySolicitadaEmDescIdDesc(
                        estudoId, situacao);

        return resultado.stream()
                .map(SolicitacaoReagendamentoResposta::de)
                .toList();
    }

    // <-------------------APROVAÇÃO DO PEDIDO------------------->

    /**
     * Aprova o pedido, atualiza a mesma visita e limpa sua confirmação de presença.
     *
     * @param estudoId identificador do estudo
     * @param solicitacaoId identificador do pedido
     * @param entrada nova data e hora aprovada
     * @param autenticado coordenador conectado
     * @return dados do pedido aprovado
     * @throws AccessDeniedException se o perfil não for coordenador
     * @throws ResponseStatusException se o estudo ou pedido estiver fora do vínculo autorizado
     * @throws RegraNegocioException se o pedido, a visita, a participação,
     * o estudo ou a data não permitirem a aprovação
     * @since 2.0
     */
    @Transactional
    public SolicitacaoReagendamentoResposta aprovar(
            Long estudoId,
            Long solicitacaoId,
            AprovacaoReagendamentoEntrada entrada,
            UsuarioAutenticado autenticado) {
        exigirCoordenador(autenticado);

        Estudo estudo = bloquearEstudo(estudoId, autenticado);
        SolicitacaoReagendamento pedido = buscarPedido(estudoId, solicitacaoId);

        validarResposta(estudo, pedido);

        Instant dataHora = entrada == null ? null : entrada.dataHoraAprovada();
        RegraDataVisita.validar(estudo, dataHora);

        VisitaAgendada visita = pedido.getVisitaAgendada();

        pedido.aprovar(estudo.getCoordenador(), dataHora, Instant.now());
        visita.reagendar(dataHora);
        visita.limparConfirmacaoPresenca();

        return SolicitacaoReagendamentoResposta.de(pedido);
    }

    // <-------------------RECUSA DO PEDIDO------------------->

    /**
     * Recusa o pedido com justificativa, mantendo os dados atuais da visita.
     *
     * @param estudoId identificador do estudo
     * @param solicitacaoId identificador do pedido
     * @param entrada justificativa da recusa
     * @param autenticado coordenador conectado
     * @return dados do pedido recusado
     * @throws AccessDeniedException se o perfil não for coordenador
     * @throws ResponseStatusException se o estudo ou pedido estiver fora do vínculo autorizado
     * @throws RegraNegocioException se o pedido, a visita, a participação,
     * o estudo ou a justificativa não permitirem a recusa
     * @since 2.0
     */
    @Transactional
    public SolicitacaoReagendamentoResposta recusar(
            Long estudoId,
            Long solicitacaoId,
            RecusaReagendamentoEntrada entrada,
            UsuarioAutenticado autenticado) {
        exigirCoordenador(autenticado);

        Estudo estudo = bloquearEstudo(estudoId, autenticado);
        SolicitacaoReagendamento pedido = buscarPedido(estudoId, solicitacaoId);

        validarResposta(estudo, pedido);

        String justificativa = entrada == null ? null : entrada.justificativaRecusa();

        pedido.recusar(estudo.getCoordenador(), justificativa, Instant.now());

        return SolicitacaoReagendamentoResposta.de(pedido);
    }

    // <-------------------REGRAS INTERNAS------------------->

    /**
     * Exige que o usuário autenticado tenha perfil de coordenador.
     *
     * @param autenticado usuário que tenta gerenciar os pedidos
     * @throws AccessDeniedException se o usuário não estiver autenticado como coordenador
     * @since 2.0
     */
    private void exigirCoordenador(UsuarioAutenticado autenticado) {
        if (autenticado == null
                || autenticado.getPerfil() != PerfilUsuario.COORDENADOR) {
            throw new AccessDeniedException(
                    "Apenas coordenadores podem gerir pedidos de reagendamento.");
        }
    }

    /**
     * Localiza e bloqueia o estudo vinculado ao coordenador autenticado.
     *
     * @param estudoId identificador do estudo
     * @param autenticado coordenador que deve estar vinculado ao estudo
     * @return estudo bloqueado para escrita
     * @throws ResponseStatusException se o estudo não existir ou não estiver vinculado ao coordenador
     * @since 2.0
     */
    private Estudo bloquearEstudo(
            Long estudoId, UsuarioAutenticado autenticado) {
        return estudos.bloquearPorIdECoordenadorId(estudoId, autenticado.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Estudo não encontrado."));
    }

    /**
     * Localiza o pedido de reagendamento pertencente ao estudo informado.
     *
     * @param estudoId identificador do estudo
     * @param solicitacaoId identificador do pedido
     * @return pedido associado ao estudo
     * @throws ResponseStatusException se o pedido não existir ou pertencer a outro estudo
     * @since 2.0
     */
    private SolicitacaoReagendamento buscarPedido(
            Long estudoId, Long solicitacaoId) {
        return pedidos.buscarPorIdEEstudoId(solicitacaoId, estudoId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Pedido de reagendamento não encontrado."));
    }

    /**
     * Confere se o pedido, a visita, a participação e o estudo permitem uma resposta.
     *
     * @param estudo estudo ao qual pertence a visita
     * @param pedido pedido que será aprovado ou recusado
     * @throws RegraNegocioException se o pedido não estiver pendente,
     * a visita não estiver agendada, a participação não estiver ativa
     * ou o estudo não estiver em recrutamento ou execução
     * @since 2.0
     */
    private void validarResposta(
            Estudo estudo, SolicitacaoReagendamento pedido) {
        if (pedido.getSituacao() != SituacaoSolicitacao.PENDENTE) {
            throw new RegraNegocioException(
                    "SOLICITACAO_NAO_PENDENTE",
                    "O pedido já foi respondido ou cancelado.");
        }

        VisitaAgendada visita = pedido.getVisitaAgendada();

        if (visita.getSituacao() != SituacaoVisita.AGENDADA) {
            throw new RegraNegocioException(
                    "TRANSICAO_VISITA_INVALIDA",
                    "A visita não está agendada.");
        }

        if (visita.getParticipacao().getSituacao() != SituacaoParticipacao.ATIVA) {
            throw new RegraNegocioException(
                    "PARTICIPACAO_INVALIDA",
                    "A participação não está ativa.");
        }

        if (estudo.getEstado() != EstadoEstudo.RECRUTAMENTO
                && estudo.getEstado() != EstadoEstudo.EXECUCAO) {
            throw new RegraNegocioException(
                    "ESTADO_ESTUDO_INVALIDO",
                    "O estudo não permite responder pedidos de reagendamento.");
        }
    }
}
