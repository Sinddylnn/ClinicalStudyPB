package br.edu.uepb.clinicalstudypb.estudos.service;

import br.edu.uepb.clinicalstudypb.compartilhado.erro.ConflitoException;
import br.edu.uepb.clinicalstudypb.compartilhado.erro.RegraNegocioException;
import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.UsuarioAutenticado;
import br.edu.uepb.clinicalstudypb.estudos.EstadoEstudo;
import br.edu.uepb.clinicalstudypb.estudos.Estudo;
import br.edu.uepb.clinicalstudypb.estudos.Participacao;
import br.edu.uepb.clinicalstudypb.estudos.SituacaoParticipacao;
import br.edu.uepb.clinicalstudypb.estudos.SituacaoSolicitacao;
import br.edu.uepb.clinicalstudypb.estudos.SolicitacaoRetirada;
import br.edu.uepb.clinicalstudypb.estudos.api.PedidoRetiradaEntrada;
import br.edu.uepb.clinicalstudypb.estudos.api.SolicitacaoRetiradaParticipanteResposta;
import br.edu.uepb.clinicalstudypb.estudos.api.SolicitacaoRetiradaResposta;
import br.edu.uepb.clinicalstudypb.estudos.repository.EstudoRepository;
import br.edu.uepb.clinicalstudypb.estudos.repository.ParticipacaoRepository;
import br.edu.uepb.clinicalstudypb.estudos.repository.SolicitacaoRetiradaRepository;
import br.edu.uepb.clinicalstudypb.usuarios.PerfilUsuario;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

// <-------------------PEDIDOS DE RETIRADA VOLUNTÁRIA------------------->
/**
 * Cria pedidos do participante e lista os pedidos do coordenador vinculado.
 *
 * @author Georis
 * @version 2.0
 * @since 28/11/2026
 */
@Service
public class SolicitacaoRetiradaService {

    private final EstudoRepository estudos;
    private final ParticipacaoRepository participacoes;
    private final SolicitacaoRetiradaRepository pedidos;

    /**
     * Recebe os repositórios dos estudos, participações e pedidos de retirada.
     *
     * @param estudos repositório de estudos
     * @param participacoes repositório de participações
     * @param pedidos repositório de pedidos de retirada
     */
    public SolicitacaoRetiradaService(
            EstudoRepository estudos,
            ParticipacaoRepository participacoes,
            SolicitacaoRetiradaRepository pedidos) {
        this.estudos = estudos;
        this.participacoes = participacoes;
        this.pedidos = pedidos;
    }

    /**
     * Registra um pedido Pendente para a participação da conta autenticada.
     *
     * @param estudoId identificador do estudo
     * @param entrada motivo opcional do pedido
     * @param autenticado participante conectado
     * @return dados públicos do pedido criado
     * @throws AccessDeniedException se o perfil não for participante
     * @throws ResponseStatusException se estudo ou participação não forem encontrados
     * @throws RegraNegocioException se a participação ou o estudo não permitirem o pedido
     * @throws ConflitoException se já existir pedido pendente
     * @since 2.0
     */
    @Transactional
    public SolicitacaoRetiradaParticipanteResposta pedir(
            Long estudoId,
            PedidoRetiradaEntrada entrada,
            UsuarioAutenticado autenticado) {
        exigirParticipante(autenticado);

        Long participacaoId = participacoes
                .buscarIdDaParticipacaoDoParticipante(estudoId, autenticado.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Estudo não encontrado."));

        // O bloqueio serializa o pedido com a retirada e com o encerramento do estudo
        Estudo estudo = estudos.bloquearPorId(estudoId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Estudo não encontrado."));
        Participacao participacao = participacoes.findById(participacaoId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Participação não encontrada."));

        if (participacao.getSituacao() != SituacaoParticipacao.ATIVA) {
            throw new RegraNegocioException(
                    "PARTICIPACAO_INVALIDA", "A participação não está ativa.");
        }
        validarEstado(estudo);

        if (pedidos.existsByParticipacaoIdAndSituacao(
                participacaoId, SituacaoSolicitacao.PENDENTE)) {
            throw new ConflitoException(
                    "SOLICITACAO_JA_PENDENTE",
                    "Já existe um pedido de retirada pendente para esta participação.");
        }

        String motivo = entrada == null ? null : entrada.motivo();
        SolicitacaoRetirada pedido = pedidos.saveAndFlush(
                new SolicitacaoRetirada(participacao, motivo, Instant.now()));
        return SolicitacaoRetiradaParticipanteResposta.de(pedido);
    }

    /**
     * Lista os pedidos de retirada de um estudo autorizado ao coordenador.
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
    public List<SolicitacaoRetiradaResposta> listar(
            Long estudoId,
            SituacaoSolicitacao situacao,
            UsuarioAutenticado autenticado) {
        exigirCoordenador(autenticado);
        estudos.findByIdAndCoordenadorId(estudoId, autenticado.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Estudo não encontrado."));

        List<SolicitacaoRetirada> resultado = situacao == null
                ? pedidos.findByParticipacao_Estudo_IdOrderBySolicitadaEmDescIdDesc(estudoId)
                : pedidos.findByParticipacao_Estudo_IdAndSituacaoOrderBySolicitadaEmDescIdDesc(
                        estudoId, situacao);
        return resultado.stream().map(SolicitacaoRetiradaResposta::de).toList();
    }

    /**
     * Exige que o estudo esteja em recrutamento ou execução para aceitar pedidos de retirada.
     *
     * @param estudo estudo em que o participante solicitou a retirada
     * @throws RegraNegocioException se o estudo não estiver em recrutamento nem execução
     * @since 2.0
     */
    private void validarEstado(Estudo estudo) {
        if (estudo.getEstado() != EstadoEstudo.RECRUTAMENTO
                && estudo.getEstado() != EstadoEstudo.EXECUCAO) {
            throw new RegraNegocioException(
                    "ESTADO_ESTUDO_INVALIDO",
                    "O estudo não permite pedidos de retirada.");
        }
    }

    /**
     * Restringe a criação de pedidos de retirada ao perfil participante.
     *
     * @param autenticado usuário que tenta criar o pedido
     * @throws AccessDeniedException se o usuário não estiver autenticado como participante
     * @since 2.0
     */
    private void exigirParticipante(UsuarioAutenticado autenticado) {
        if (autenticado == null || autenticado.getPerfil() != PerfilUsuario.PARTICIPANTE) {
            throw new AccessDeniedException(
                    "Apenas participantes podem pedir retirada.");
        }
    }

    /**
     * Restringe a gestão dos pedidos de retirada ao perfil coordenador.
     *
     * @param autenticado usuário que tenta consultar os pedidos
     * @throws AccessDeniedException se o usuário não estiver autenticado como coordenador
     * @since 2.0
     */
    private void exigirCoordenador(UsuarioAutenticado autenticado) {
        if (autenticado == null || autenticado.getPerfil() != PerfilUsuario.COORDENADOR) {
            throw new AccessDeniedException(
                    "Apenas coordenadores podem listar pedidos de retirada.");
        }
    }
}
