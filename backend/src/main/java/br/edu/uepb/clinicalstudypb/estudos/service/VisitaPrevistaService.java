package br.edu.uepb.clinicalstudypb.estudos.service;

import br.edu.uepb.clinicalstudypb.compartilhado.erro.RegraNegocioException;
import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.UsuarioAutenticado;
import br.edu.uepb.clinicalstudypb.estudos.AtividadePrevista;
import br.edu.uepb.clinicalstudypb.estudos.EstadoEstudo;
import br.edu.uepb.clinicalstudypb.estudos.Estudo;
import br.edu.uepb.clinicalstudypb.estudos.Protocolo;
import br.edu.uepb.clinicalstudypb.estudos.VisitaPrevista;
import br.edu.uepb.clinicalstudypb.estudos.api.AtividadePrevistaCadastroEntrada;
import br.edu.uepb.clinicalstudypb.estudos.api.AtividadePrevistaResposta;
import br.edu.uepb.clinicalstudypb.estudos.api.VisitaPrevistaCadastroEntrada;
import br.edu.uepb.clinicalstudypb.estudos.api.VisitaPrevistaResposta;
import br.edu.uepb.clinicalstudypb.estudos.repository.AtividadePrevistaRepository;
import br.edu.uepb.clinicalstudypb.estudos.repository.EstudoRepository;
import br.edu.uepb.clinicalstudypb.estudos.repository.ProtocoloRepository;
import br.edu.uepb.clinicalstudypb.estudos.repository.VisitaPrevistaRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

// <-------------------GESTÃO DE VISITAS PREVISTAS------------------->
/**
 * Implementa as operações das visitas previstas e suas atividades.
 *
 * @author Luiz
 * @version 1.0
 * @since 03/11/2026
 */
@Service
public class VisitaPrevistaService {

    private final EstudoRepository estudos;
    private final ProtocoloRepository protocolos;
    private final VisitaPrevistaRepository visitas;
    private final AtividadePrevistaRepository atividades;

    /**
     * Inicializa o serviço com os repositórios dos estudos, protocolos e itens previstos.
     *
     * @param estudos repositório para localizar e bloquear estudos
     * @param protocolos repositório dos protocolos
     * @param visitas repositório das visitas previstas
     * @param atividades repositório das atividades previstas
     */
    public VisitaPrevistaService(
            EstudoRepository estudos,
            ProtocoloRepository protocolos,
            VisitaPrevistaRepository visitas,
            AtividadePrevistaRepository atividades) {
        this.estudos = estudos;
        this.protocolos = protocolos;
        this.visitas = visitas;
        this.atividades = atividades;
    }

    // <-------------------CADASTRO DE VISITA------------------->

    /**
     * Cadastra uma visita prevista no protocolo de um estudo em planejamento.
     *
     * @param estudoId identificador do estudo
     * @param entrada nome, descrição e ordem da visita prevista
     * @param autenticado pesquisador responsável pelo estudo
     * @return visita prevista cadastrada, sem atividades associadas
     * @throws RegraNegocioException se o estudo não estiver em planejamento
     * ou a ordem já estiver em uso no protocolo
     * @since 1.0
     */
    @Transactional
    public VisitaPrevistaResposta cadastrarVisita(
            Long estudoId,
            VisitaPrevistaCadastroEntrada entrada,
            UsuarioAutenticado autenticado) {

        Estudo estudo = bloquearEstudoProprio(estudoId, autenticado);
        validarPlanejamento(estudo);

        Protocolo protocolo = protocolos.findByEstudoId(estudoId)
                .orElseGet(() -> protocolos.save(new Protocolo(estudo, false)));

        if (visitas.existsByProtocoloIdAndOrdem(
                protocolo.getId(),
                entrada.ordem())) {

            throw new RegraNegocioException(
                    "ORDEM_VISITA_DUPLICADA",
                    "Já existe uma visita prevista com essa ordem."
            );
        }

        VisitaPrevista visita = new VisitaPrevista(
                protocolo,
                entrada.nome(),
                entrada.descricao(),
                entrada.ordem()
        );

        visita = visitas.save(visita);

        return VisitaPrevistaResposta.de(visita, List.of());
    }

    // <-------------------CADASTRO DE ATIVIDADE------------------->

    /**
     * Cadastra uma atividade na visita prevista do protocolo do estudo.
     *
     * @param estudoId identificador do estudo
     * @param visitaId identificador da visita
     * @param entrada descrição da atividade prevista
     * @param autenticado pesquisador responsável pelo estudo
     * @return atividade prevista cadastrada
     * @throws ResponseStatusException se o estudo, o protocolo ou a visita não forem encontrados
     * @throws RegraNegocioException se o estudo não estiver em planejamento
     * @since 1.0
     */
    @Transactional
    public AtividadePrevistaResposta cadastrarAtividade(
            Long estudoId,
            Long visitaId,
            AtividadePrevistaCadastroEntrada entrada,
            UsuarioAutenticado autenticado) {

        Estudo estudo = bloquearEstudoProprio(estudoId, autenticado);
        validarPlanejamento(estudo);

        Protocolo protocolo = protocolos.findByEstudoId(estudoId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Visita prevista não encontrada."
                ));

        VisitaPrevista visita = visitas
                .findByIdAndProtocoloId(visitaId, protocolo.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Visita prevista não encontrada."
                ));

        AtividadePrevista atividade = new AtividadePrevista(
                visita,
                entrada.descricao()
        );

        return AtividadePrevistaResposta.de(
                atividades.save(atividade)
        );
    }

    // <-------------------LISTAGEM------------------->

    /**
     * Lista as visitas previstas e suas atividades para um estudo acessível ao usuário.
     *
     * @param estudoId identificador do estudo
     * @param autenticado pesquisador responsável ou coordenador vinculado
     * @return visitas ordenadas por ordem, com suas atividades, ou lista vazia
     * @throws ResponseStatusException se o estudo não existir ou não estiver acessível ao usuário
     * @since 1.0
     */
    @Transactional(readOnly = true)
    public List<VisitaPrevistaResposta> listar(
            Long estudoId,
            UsuarioAutenticado autenticado) {

        consultaPermitida(estudoId, autenticado)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Estudo não encontrado."
                ));

        return protocolos.findByEstudoId(estudoId)
                .map(protocolo -> visitas
                        .findByProtocoloIdOrderByOrdemAsc(protocolo.getId())
                        .stream()
                        .map(visita -> VisitaPrevistaResposta.de(
                                visita,
                                atividades
                                        .findByVisitaPrevistaIdOrderByIdAsc(visita.getId())
                                        .stream()
                                        .map(AtividadePrevistaResposta::de)
                                        .toList()
                        ))
                        .toList())
                .orElseGet(List::of);
    }

    // <-------------------REGRAS AUXILIARES------------------->

    /**
     * Localiza e bloqueia para escrita um estudo do pesquisador autenticado.
     *
     * @param estudoId identificador do estudo
     * @param autenticado pesquisador responsável pelo estudo
     * @return estudo bloqueado para escrita
     * @throws ResponseStatusException se o estudo não existir ou pertencer a outro pesquisador
     * @since 1.0
     */
    private Estudo bloquearEstudoProprio(
            Long estudoId,
            UsuarioAutenticado autenticado) {

        return estudos
                .bloquearPorIdEResponsavelId(estudoId, autenticado.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Estudo não encontrado."
                ));
    }

    /**
     * Exige que o estudo esteja em planejamento para alterar visitas ou atividades.
     *
     * @param estudo estudo cujo estado será verificado antes de alterar visitas ou atividades
     * @throws RegraNegocioException se o estudo estiver em outro estado
     * @since 1.0
     */
    private void validarPlanejamento(Estudo estudo) {
        if (estudo.getEstado() != EstadoEstudo.PLANEJAMENTO) {
            throw new RegraNegocioException(
                    "ESTUDO_FORA_PLANEJAMENTO",
                    "As visitas previstas só podem ser alteradas enquanto o estudo estiver em planejamento."
            );
        }
    }

    /**
     * Restringe a consulta ao responsável ou ao coordenador vinculado.
     *
     * @param estudoId identificador do estudo
     * @param autenticado usuário que consulta o protocolo
     * @return estudo quando o usuário for pesquisador responsável ou coordenador vinculado
     * @since 1.0
     */
    private java.util.Optional<Estudo> consultaPermitida(Long estudoId, UsuarioAutenticado autenticado) {
        return switch (autenticado.getPerfil()) {
            case PESQUISADOR -> estudos.findByIdAndResponsavelId(estudoId, autenticado.getId());
            case COORDENADOR -> estudos.findByIdAndCoordenadorId(estudoId, autenticado.getId());
            default -> java.util.Optional.empty();
        };
    }

    // <-------------------EDIÇÃO E REMOÇÃO------------------->

    /**
     * Edita uma visita sem trocar seu vínculo ou suas atividades.
     *
     * @param estudoId identificador do estudo
     * @param visitaId identificador da visita
     * @param entrada novos dados da visita, incluindo nome, descrição e ordem
     * @param autenticado pesquisador responsável pelo estudo
     * @return visita atualizada e atividades atualmente vinculadas
     * @throws RegraNegocioException se o estudo não estiver em planejamento
     * ou a nova ordem já pertencer a outra visita
     * @since 1.0
     */
    @Transactional
    public VisitaPrevistaResposta editarVisita(Long estudoId, Long visitaId,
            VisitaPrevistaCadastroEntrada entrada, UsuarioAutenticado autenticado) {
        validarPlanejamento(bloquearEstudoProprio(estudoId, autenticado));
        VisitaPrevista visita = localizarVisita(estudoId, visitaId);
        // A própria visita pode continuar usando a ordem atual
        if (visitas.existsByProtocoloIdAndOrdemAndIdNot(visita.getProtocolo().getId(), entrada.ordem(), visitaId)) {
            throw new RegraNegocioException("ORDEM_VISITA_DUPLICADA", "Já existe uma visita prevista com essa ordem.");
        }
        visita.editar(entrada.nome(), entrada.descricao(), entrada.ordem());
        return VisitaPrevistaResposta.de(visita, atividades.findByVisitaPrevistaIdOrderByIdAsc(visitaId)
                .stream().map(AtividadePrevistaResposta::de).toList());
    }

    /**
     * Remove a visita e suas atividades na mesma transação.
     *
     * @param estudoId identificador do estudo
     * @param visitaId identificador da visita
     * @param autenticado pesquisador responsável pelo estudo
     * @since 1.0
     */
    @Transactional
    public void removerVisita(Long estudoId, Long visitaId, UsuarioAutenticado autenticado) {
        validarPlanejamento(bloquearEstudoProprio(estudoId, autenticado));
        // A chave estrangeira da V6 remove as atividades junto com a visita
        visitas.delete(localizarVisita(estudoId, visitaId));
    }

    /**
     * Edita a atividade apenas dentro da visita e do estudo informados.
     *
     * @param estudoId identificador do estudo
     * @param visitaId identificador da visita
     * @param atividadeId identificador da atividade prevista
     * @param entrada nova descrição da atividade
     * @param autenticado pesquisador responsável pelo estudo
     * @return atividade prevista atualizada
     * @throws ResponseStatusException se o estudo, a visita ou a atividade não forem encontrados
     * @throws RegraNegocioException se o estudo não estiver em planejamento
     * @since 1.0
     */
    @Transactional
    public AtividadePrevistaResposta editarAtividade(Long estudoId, Long visitaId, Long atividadeId,
            AtividadePrevistaCadastroEntrada entrada, UsuarioAutenticado autenticado) {
        validarPlanejamento(bloquearEstudoProprio(estudoId, autenticado));
        localizarVisita(estudoId, visitaId);
        AtividadePrevista atividade = localizarAtividade(visitaId, atividadeId);
        atividade.editar(entrada.descricao());
        return AtividadePrevistaResposta.de(atividade);
    }

    /**
     * Remove a atividade após conferir toda a cadeia de vínculos.
     *
     * @param estudoId identificador do estudo
     * @param visitaId identificador da visita
     * @param atividadeId identificador da atividade prevista
     * @param autenticado pesquisador responsável pelo estudo
     * @throws ResponseStatusException se o estudo, a visita ou a atividade não forem encontrados
     * @throws RegraNegocioException se o estudo não estiver em planejamento
     * @since 1.0
     */
    @Transactional
    public void removerAtividade(Long estudoId, Long visitaId, Long atividadeId, UsuarioAutenticado autenticado) {
        validarPlanejamento(bloquearEstudoProprio(estudoId, autenticado));
        localizarVisita(estudoId, visitaId);
        atividades.delete(localizarAtividade(visitaId, atividadeId));
    }

    /**
     * Localiza uma visita prevista no protocolo do estudo informado.
     *
     * @param estudoId identificador do estudo
     * @param visitaId identificador da visita
     * @return visita pertencente ao protocolo do estudo
     * @throws ResponseStatusException se o protocolo ou a visita não existir nesse estudo
     * @since 1.0
     */
    private VisitaPrevista localizarVisita(Long estudoId, Long visitaId) {
        return protocolos.findByEstudoId(estudoId)
                .flatMap(p -> visitas.findByIdAndProtocoloId(visitaId, p.getId()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Visita prevista não encontrada."));
    }

    /**
     * Localiza uma atividade vinculada à visita prevista informada.
     *
     * @param visitaId identificador da visita
     * @param atividadeId identificador da atividade prevista
     * @return atividade pertencente à visita
     * @throws ResponseStatusException se a atividade não existir nessa visita
     * @since 1.0
     */
    private AtividadePrevista localizarAtividade(Long visitaId, Long atividadeId) {
        return atividades.findByIdAndVisitaPrevistaId(atividadeId, visitaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Atividade prevista não encontrada."));
    }
}
