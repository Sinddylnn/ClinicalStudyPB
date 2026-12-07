package br.edu.uepb.clinicalstudypb.estudos.service;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.UsuarioAutenticado;
import br.edu.uepb.clinicalstudypb.compartilhado.erro.RegraNegocioException;
import br.edu.uepb.clinicalstudypb.estudos.EstadoEstudo;
import br.edu.uepb.clinicalstudypb.estudos.Estudo;
import br.edu.uepb.clinicalstudypb.estudos.Participacao;
import br.edu.uepb.clinicalstudypb.estudos.SituacaoSolicitacao;
import br.edu.uepb.clinicalstudypb.estudos.SituacaoVisita;
import br.edu.uepb.clinicalstudypb.estudos.SolicitacaoReagendamento;
import br.edu.uepb.clinicalstudypb.estudos.SolicitacaoRetirada;
import br.edu.uepb.clinicalstudypb.estudos.VisitaAgendada;
import br.edu.uepb.clinicalstudypb.estudos.api.RetiradaEntrada;
import br.edu.uepb.clinicalstudypb.estudos.api.RetiradaResposta;
import br.edu.uepb.clinicalstudypb.estudos.api.SolicitacaoRetiradaResposta;
import br.edu.uepb.clinicalstudypb.estudos.repository.EstudoRepository;
import br.edu.uepb.clinicalstudypb.estudos.repository.ParticipacaoRepository;
import br.edu.uepb.clinicalstudypb.estudos.repository.SolicitacaoReagendamentoRepository;
import br.edu.uepb.clinicalstudypb.estudos.repository.SolicitacaoRetiradaRepository;
import br.edu.uepb.clinicalstudypb.estudos.repository.VisitaAgendadaRepository;
import br.edu.uepb.clinicalstudypb.usuarios.PerfilUsuario;
import br.edu.uepb.clinicalstudypb.usuarios.Usuario;

// <-------------------RETIRADA DE PARTICIPANTES------------------->
/**
 * Registra a retirada irreversível de um participante e cancela suas visitas pendentes.
 *
 * <p>A participação é preservada como inclusão histórica. A retirada não libera vaga
 * nem apaga visitas já registradas ou seus resultados.</p>
 *
 * @author Georis
 * @version 2.0
 * @since 28/11/2026
 */
@Service
public class RetiradaParticipanteService {

    // Motivo gravado nas visitas canceladas automaticamente, conforme a modelagem do RF16
    static final String MOTIVO_CANCELAMENTO_AUTOMATICO = "Retirada do participante";
    static final String MOTIVO_RETIRADA_VOLUNTARIA =
            "Retirada voluntária solicitada pelo participante";

    private final EstudoRepository estudos;
    private final ParticipacaoRepository participacoes;
    private final VisitaAgendadaRepository visitasAgendadas;
    private final SolicitacaoRetiradaRepository solicitacoesRetirada;
    private final SolicitacaoReagendamentoRepository solicitacoesReagendamento;

    /**
     * Recebe os repositórios utilizados na retirada.
     *
     * @param estudos repositório de estudos, usado para o vínculo e o bloqueio
     * @param participacoes repositório de participações
     * @param visitasAgendadas repositório das visitas que serão canceladas
     * @param solicitacoesRetirada repositório de pedidos de retirada
     * @param solicitacoesReagendamento repositório de pedidos de reagendamento
     */
    public RetiradaParticipanteService(
            EstudoRepository estudos,
            ParticipacaoRepository participacoes,
            VisitaAgendadaRepository visitasAgendadas,
            SolicitacaoRetiradaRepository solicitacoesRetirada,
            SolicitacaoReagendamentoRepository solicitacoesReagendamento) {
        this.estudos = estudos;
        this.participacoes = participacoes;
        this.visitasAgendadas = visitasAgendadas;
        this.solicitacoesRetirada = solicitacoesRetirada;
        this.solicitacoesReagendamento = solicitacoesReagendamento;
    }

    // <-------------------REGISTRO DA RETIRADA------------------->
    /**
     * Marca a participação como RETIRADA e cancela as visitas AGENDADA na mesma transação.
     *
     * @param estudoId identificador do estudo
     * @param participacaoId identificador da participação
     * @param entrada motivo da retirada
     * @param autenticado coordenador conectado
     * @return dados da retirada registrada
     * @throws AccessDeniedException se o usuário não for coordenador
     * @throws ResponseStatusException se o estudo ou a participação não forem encontrados
     * @throws RegraNegocioException se o estado do estudo ou a situação da participação forem inválidos
     * @since 2.0
     */
    @Transactional
    public RetiradaResposta registrar(
            Long estudoId,
            Long participacaoId,
            RetiradaEntrada entrada,
            UsuarioAutenticado autenticado) {

        if (autenticado == null
                || autenticado.getPerfil() != PerfilUsuario.COORDENADOR) {
            throw new AccessDeniedException(
                    "Apenas coordenadores podem registrar retiradas.");
        }

        // Confere o vínculo do coordenador e bloqueia o estudo até o fim da transação
        Estudo estudo = estudos.bloquearPorIdECoordenadorId(
                estudoId, autenticado.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Estudo não encontrado."));

        // Confere o estado depois do bloqueio, para não decidir com um dado antigo
        if (estudo.getEstado() != EstadoEstudo.RECRUTAMENTO
                && estudo.getEstado() != EstadoEstudo.EXECUCAO) {
            throw new RegraNegocioException(
                    "ESTADO_ESTUDO_INVALIDO",
                    "O estudo não permite registrar retiradas.");
        }

        // A participação precisa pertencer ao estudo da rota
        Participacao participacao = participacoes.findById(participacaoId)
                .filter(p -> Objects.equals(p.getEstudo().getId(), estudoId))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Participação não encontrada."));

        Usuario responsavel = estudo.getCoordenador();
        Instant agora = Instant.now();

        efetivarRetirada(participacao, entrada.motivo(), responsavel, agora);
        solicitacoesRetirada.buscarPendentePorParticipacao(participacaoId)
                .ifPresent(pedido -> pedido.concluir(responsavel, agora));

        return RetiradaResposta.de(participacoes.save(participacao));
    }

    /**
     * Conclui o pedido efetivando a retirada compartilhada com o fluxo do RF16.
     *
     * @param estudoId identificador do estudo
     * @param solicitacaoId identificador do pedido
     * @param autenticado coordenador conectado
     * @return pedido concluído com os dados do participante
     * @throws AccessDeniedException se o perfil não for coordenador
     * @throws ResponseStatusException se o estudo ou pedido não pertencer ao vínculo da rota
     * @throws RegraNegocioException se o pedido, estudo ou participação não permitirem conclusão
     * @since 2.0
     */
    @Transactional
    public SolicitacaoRetiradaResposta concluirSolicitacao(
            Long estudoId,
            Long solicitacaoId,
            UsuarioAutenticado autenticado) {
        if (autenticado == null
                || autenticado.getPerfil() != PerfilUsuario.COORDENADOR) {
            throw new AccessDeniedException(
                    "Apenas coordenadores podem concluir pedidos de retirada.");
        }

        Estudo estudo = estudos.bloquearPorIdECoordenadorId(
                estudoId, autenticado.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Estudo não encontrado."));
        SolicitacaoRetirada pedido = solicitacoesRetirada
                .buscarPorIdEEstudoId(solicitacaoId, estudoId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Pedido de retirada não encontrado."));
        if (pedido.getSituacao() != SituacaoSolicitacao.PENDENTE) {
            throw new RegraNegocioException(
                    "SOLICITACAO_NAO_PENDENTE", "O pedido já foi concluído.");
        }
        if (estudo.getEstado() != EstadoEstudo.RECRUTAMENTO
                && estudo.getEstado() != EstadoEstudo.EXECUCAO) {
            throw new RegraNegocioException(
                    "ESTADO_ESTUDO_INVALIDO",
                    "O estudo não permite registrar retiradas.");
        }

        String motivo = pedido.getMotivo() != null
                ? pedido.getMotivo()
                : MOTIVO_RETIRADA_VOLUNTARIA;
        Usuario responsavel = estudo.getCoordenador();
        Instant agora = Instant.now();
        Participacao participacao = pedido.getParticipacao();
        efetivarRetirada(participacao, motivo, responsavel, agora);
        pedido.concluir(responsavel, agora);
        participacoes.save(participacao);
        return SolicitacaoRetiradaResposta.de(pedido);
    }

    /**
     * Registra a retirada e cancela visitas agendadas e pedidos de reagendamento pendentes.
     *
     * @param participacao participação que será retirada
     * @param motivo motivo registrado para a retirada
     * @param responsavel coordenador que efetiva a retirada
     * @param agora instante usado nos registros de retirada e cancelamento
     * @since 2.0
     */
    private void efetivarRetirada(
            Participacao participacao,
            String motivo,
            Usuario responsavel,
            Instant agora) {
        participacao.registrarRetirada(motivo, agora, responsavel);

        List<VisitaAgendada> pendentes = visitasAgendadas
                .findByParticipacao_IdAndSituacao(
                        participacao.getId(), SituacaoVisita.AGENDADA);
        for (VisitaAgendada visita : pendentes) {
            visita.registrarSituacao(
                    SituacaoVisita.CANCELADA,
                    MOTIVO_CANCELAMENTO_AUTOMATICO,
                    responsavel,
                    agora);
        }
        visitasAgendadas.saveAll(pendentes);

        // A modelagem RF20 também encerra pedidos pendentes das visitas retiradas
        List<SolicitacaoReagendamento> pedidosPendentes =
                solicitacoesReagendamento
                        .findByVisitaAgendada_Participacao_IdAndSituacaoOrderByIdAsc(
                                participacao.getId(), SituacaoSolicitacao.PENDENTE);
        pedidosPendentes.forEach(pedido -> pedido.cancelar(agora));
    }
}
