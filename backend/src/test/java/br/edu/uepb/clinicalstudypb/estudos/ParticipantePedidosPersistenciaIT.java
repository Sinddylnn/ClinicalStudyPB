package br.edu.uepb.clinicalstudypb.estudos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.edu.uepb.clinicalstudypb.compartilhado.erro.ConflitoException;
import br.edu.uepb.clinicalstudypb.compartilhado.erro.RegraNegocioException;
import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.UsuarioAutenticado;
import br.edu.uepb.clinicalstudypb.estudos.api.PedidoReagendamentoEntrada;
import br.edu.uepb.clinicalstudypb.estudos.api.PedidoRetiradaEntrada;
import br.edu.uepb.clinicalstudypb.estudos.api.RetiradaEntrada;
import br.edu.uepb.clinicalstudypb.estudos.api.AlteracaoEstadoEntrada;
import br.edu.uepb.clinicalstudypb.estudos.api.VisitaAgendadaReagendamentoEntrada;
import br.edu.uepb.clinicalstudypb.estudos.api.VisitaAgendadaSituacaoEntrada;
import br.edu.uepb.clinicalstudypb.estudos.service.EstudoService;
import br.edu.uepb.clinicalstudypb.estudos.service.HistoricoParticipacaoService;
import br.edu.uepb.clinicalstudypb.estudos.service.VisitaAgendadaService;
import br.edu.uepb.clinicalstudypb.estudos.SituacaoParticipacao;
import br.edu.uepb.clinicalstudypb.estudos.SolicitacaoRetirada;
import br.edu.uepb.clinicalstudypb.estudos.repository.SolicitacaoReagendamentoRepository;
import br.edu.uepb.clinicalstudypb.estudos.repository.SolicitacaoRetiradaRepository;
import br.edu.uepb.clinicalstudypb.estudos.repository.VisitaAgendadaRepository;
import br.edu.uepb.clinicalstudypb.estudos.service.ParticipanteConsultaService;
import br.edu.uepb.clinicalstudypb.estudos.service.RetiradaParticipanteService;
import br.edu.uepb.clinicalstudypb.estudos.service.SolicitacaoRetiradaService;
import br.edu.uepb.clinicalstudypb.estudos.service.VisitaParticipanteService;
import br.edu.uepb.clinicalstudypb.usuarios.PerfilUsuario;
import br.edu.uepb.clinicalstudypb.usuarios.Usuario;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

// <-------------------PERSISTÊNCIA DOS PEDIDOS DO PARTICIPANTE------------------->
/**
 * Confere confirmação e pedidos de reagendamento no PostgreSQL real.
 *
 * @author Georis
 * @version 2.0
 * @since 01/12/2026
 */
@SpringBootTest
@Transactional
@EnabledIfEnvironmentVariable(named = "CLINICALSTUDYPB_TEST_DB_URL", matches = ".+")
class ParticipantePedidosPersistenciaIT {

    private static final ZoneId ZONA = ZoneId.of("America/Recife");

    @Autowired private VisitaParticipanteService visitasParticipante;
    @Autowired private VisitaAgendadaRepository visitasAgendadas;
    @Autowired private SolicitacaoReagendamentoRepository reagendamentos;
    @Autowired private SolicitacaoRetiradaRepository solicitacoesRetirada;
    @Autowired private ParticipanteConsultaService consultasParticipante;
    @Autowired private SolicitacaoRetiradaService pedidosRetirada;
    @Autowired private RetiradaParticipanteService retiradas;
    @Autowired private EstudoService estudos;
    @Autowired private VisitaAgendadaService visitasCoordenador;
    @Autowired private HistoricoParticipacaoService historico;
    @Autowired private EntityManager entidades;

    /**
     * Configura a conexão e o schema do banco utilizados pelo teste de persistência.
     *
     * @param propriedades propriedades de configuração
     * @since 2.0
     */
    @DynamicPropertySource
    static void configurarBanco(DynamicPropertyRegistry propriedades) {
        propriedades.add("spring.datasource.url",
                () -> System.getenv("CLINICALSTUDYPB_TEST_DB_URL"));
        propriedades.add("spring.datasource.username",
                () -> System.getenv("CLINICALSTUDYPB_TEST_DB_USER"));
        propriedades.add("spring.datasource.password",
                () -> System.getenv("CLINICALSTUDYPB_TEST_DB_PASSWORD"));
    }

    /**
     * Confirma duas vezes grava confirmação sem alterar a visita.
     *
     * @since 2.0
     */
    @Test
    void confirmaDuasVezesGravaConfirmacaoSemAlterarAVisita() {
        Cenario cenario = criarCenario();
        Instant dataOriginal = cenario.visita().getDataHora();

        visitasParticipante.confirmarPresenca(
                cenario.visita().getId(),
                new UsuarioAutenticado(cenario.participante()));
        entidades.flush();
        entidades.clear();

        VisitaAgendada confirmada =
                entidades.find(VisitaAgendada.class, cenario.visita().getId());
        assertThat(confirmada.getPresencaConfirmadaEm()).isNotNull();
        assertThat(confirmada.getSituacao()).isEqualTo(SituacaoVisita.AGENDADA);
        assertThat(confirmada.getDataHora()).isEqualTo(dataOriginal);

        visitasParticipante.confirmarPresenca(
                confirmada.getId(),
                new UsuarioAutenticado(cenario.participante()));
        entidades.flush();
        entidades.clear();

        VisitaAgendada atualizada =
                entidades.find(VisitaAgendada.class, cenario.visita().getId());
        assertThat(atualizada.getPresencaConfirmadaEm()).isNotNull();
    }

    /**
     * Impede um segundo pedido enquanto há um pedido pendente e permite nova solicitação após a resposta.
     *
     * @since 2.0
     */
    @Test
    void gravaPedidoPendenteImpedeSegundoERespostaPermiteNovoPedido() {
        Cenario cenario = criarCenario();
        VisitaAgendada visita = cenario.visita();
        visita.confirmarPresenca(Instant.now().truncatedTo(ChronoUnit.SECONDS));
        entidades.flush();
        entidades.clear();

        Instant desejada = LocalDate.now(ZONA).plusDays(3)
                .atTime(14, 0).atZone(ZONA).toInstant();
        visitasParticipante.pedirReagendamento(
                visita.getId(),
                new PedidoReagendamentoEntrada(desejada, "Consulta médica"),
                new UsuarioAutenticado(cenario.participante()));
        entidades.flush();
        entidades.clear();

        SolicitacaoReagendamento pedido = reagendamentos
                .buscarPendentePorVisita(visita.getId()).orElseThrow();
        assertThat(pedido.getSituacao()).isEqualTo(SituacaoSolicitacao.PENDENTE);
        assertThat(pedido.getDataHoraOriginal()).isEqualTo(visita.getDataHora());
        assertThat(pedido.getDataHoraDesejada()).isEqualTo(desejada);
        assertThat(pedido.getMotivo()).isEqualTo("Consulta médica");

        VisitaAgendada persistida =
                entidades.find(VisitaAgendada.class, visita.getId());
        assertThat(persistida.getDataHora()).isEqualTo(visita.getDataHora());
        assertThat(persistida.getPresencaConfirmadaEm()).isNotNull();

        assertThatThrownBy(() -> visitasParticipante.pedirReagendamento(
                visita.getId(),
                new PedidoReagendamentoEntrada(desejada.plusSeconds(3600), null),
                new UsuarioAutenticado(cenario.participante())))
                .isInstanceOf(ConflitoException.class);

        pedido = entidades.find(SolicitacaoReagendamento.class, pedido.getId());
        pedido.recusar(
                cenario.coordenador(),
                "Não há disponibilidade nesse horário",
                Instant.now().truncatedTo(ChronoUnit.SECONDS));
        entidades.flush();
        entidades.clear();

        visitasParticipante.pedirReagendamento(
                visita.getId(),
                new PedidoReagendamentoEntrada(desejada.plusSeconds(7200), null),
                new UsuarioAutenticado(cenario.participante()));
        entidades.flush();
        entidades.clear();

        assertThat(reagendamentos
                .findByVisitaAgendadaIdInOrderBySolicitadaEmDescIdDesc(
                        List.of(visita.getId())))
                .hasSize(2);
    }

    /**
     * Consultas persistidas isolam conta e mapeiam pedidos por visita.
     *
     * @since 2.0
     */
    @Test
    void consultasPersistidasIsolamContaEMapeiamPedidosPorVisita() {
        Cenario cenario = criarCenario();
        Instant agora = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        Instant confirmadaEm = agora.minusSeconds(30);
        Instant solicitadaMaisAntiga = agora.minusSeconds(7200);
        Instant solicitadaMaisRecente = agora.minusSeconds(3600);
        Instant encerradaRecusada = agora.minusSeconds(1800);
        Instant encerradaCancelada = agora.minusSeconds(900);

        VisitaAgendada futura = cenario.visita();
        futura.confirmarPresenca(confirmadaEm);
        VisitaPrevista previstaSemPedido = new VisitaPrevista(
                cenario.visita().getVisitaPrevista().getProtocolo(),
                "Visita sem pedido", null, 2);
        entidades.persist(previstaSemPedido);
        VisitaAgendada futuraSemPedido = new VisitaAgendada(
                cenario.participacao(),
                previstaSemPedido,
                LocalDate.now(ZONA).plusDays(3).atTime(14, 0).atZone(ZONA).toInstant());
        entidades.persist(futuraSemPedido);

        VisitaAgendada realizada = new VisitaAgendada(
                cenario.participacao(),
                futura.getVisitaPrevista(),
                LocalDate.now(ZONA).minusDays(2).atTime(14, 0).atZone(ZONA).toInstant());
        realizada.registrarSituacao(
                SituacaoVisita.REALIZADA, null, cenario.coordenador(), agora);
        entidades.persist(realizada);

        Usuario outroParticipante = conta(PerfilUsuario.PARTICIPANTE);
        Participacao participacaoDeOutro =
                new Participacao(cenario.visita().getParticipacao().getEstudo(),
                        outroParticipante, agora);
        entidades.persist(participacaoDeOutro);
        VisitaAgendada visitaDeOutro = new VisitaAgendada(
                participacaoDeOutro,
                futura.getVisitaPrevista(),
                LocalDate.now(ZONA).plusDays(4).atTime(14, 0).atZone(ZONA).toInstant());
        entidades.persist(visitaDeOutro);

        SolicitacaoReagendamento recusada = new SolicitacaoReagendamento(
                futura, futura.getDataHora().plusSeconds(3600),
                "Consulta médica", solicitadaMaisAntiga);
        recusada.recusar(
                cenario.coordenador(), "Não há disponibilidade",
                encerradaRecusada);
        entidades.persist(recusada);
        entidades.persist(new SolicitacaoReagendamento(
                futura, futura.getDataHora().plusSeconds(7200),
                "Compromisso de trabalho", solicitadaMaisRecente));
        SolicitacaoReagendamento cancelada = new SolicitacaoReagendamento(
                realizada, realizada.getDataHora().plusSeconds(3600),
                null, solicitadaMaisAntiga);
        cancelada.cancelar(encerradaCancelada);
        entidades.persist(cancelada);
        entidades.persist(new SolicitacaoReagendamento(
                visitaDeOutro, visitaDeOutro.getDataHora().plusSeconds(3600),
                "Pedido de outra conta", solicitadaMaisRecente));
        entidades.flush();
        Long estudoId = cenario.participacao().getEstudo().getId();
        Long visitaFuturaId = futura.getId();
        Long visitaSemPedidoId = futuraSemPedido.getId();
        Long visitaRealizadaId = realizada.getId();
        entidades.clear();

        UsuarioAutenticado autenticado =
                new UsuarioAutenticado(cenario.participante());
        var proximas = consultasParticipante.listarProximasVisitas(estudoId, autenticado);
        var historico = consultasParticipante.listarHistorico(estudoId, autenticado);

        assertThat(proximas)
                .extracting(resposta -> resposta.visitaAgendadaId())
                .containsExactly(visitaFuturaId, visitaSemPedidoId);
        var respostaFutura = proximas.get(0);
        assertThat(respostaFutura.presencaConfirmadaEm()).isEqualTo(confirmadaEm);
        assertThat(respostaFutura.solicitacoesReagendamento())
                .extracting(resposta -> resposta.situacao())
                .containsExactly(SituacaoSolicitacao.PENDENTE, SituacaoSolicitacao.RECUSADA);
        assertThat(respostaFutura.solicitacoesReagendamento().get(0).motivo())
                .isEqualTo("Compromisso de trabalho");
        assertThat(respostaFutura.solicitacoesReagendamento().get(1).motivo())
                .isEqualTo("Consulta médica");
        assertThat(respostaFutura.solicitacoesReagendamento().get(1).justificativaRecusa())
                .isEqualTo("Não há disponibilidade");
        assertThat(respostaFutura.solicitacoesReagendamento().get(1).encerradaEm())
                .isEqualTo(encerradaRecusada);
        assertThat(proximas.get(1).solicitacoesReagendamento()).isEmpty();
        assertThat(proximas.get(1).presencaConfirmadaEm()).isNull();

        assertThat(historico).hasSize(1);
        assertThat(historico.get(0).visitaAgendadaId()).isEqualTo(visitaRealizadaId);
        assertThat(historico.get(0).solicitacoesReagendamento())
                .extracting(resposta -> resposta.situacao())
                .containsExactly(SituacaoSolicitacao.CANCELADA);
        assertThat(historico.get(0).solicitacoesReagendamento().get(0).encerradaEm())
                .isEqualTo(encerradaCancelada);
        SolicitacaoReagendamento pedidoCancelado = reagendamentos
                .findByVisitaAgendadaIdInOrderBySolicitadaEmDescIdDesc(
                        List.of(visitaRealizadaId))
                .get(0);
        assertThat(pedidoCancelado.getRespondidaPor()).isNull();
        assertThat(proximas).noneMatch(resposta ->
                resposta.solicitacoesReagendamento().stream()
                        .anyMatch(pedido -> "Pedido de outra conta".equals(pedido.motivo())));
        assertThat(historico).noneMatch(resposta ->
                resposta.solicitacoesReagendamento().stream()
                        .anyMatch(pedido -> "Pedido de outra conta".equals(pedido.motivo())));
    }

    /**
     * Rejeita pedidos e cancelamentos feitos por outro participante sem persistir alterações.
     *
     * @since 2.0
     */
    @Test
    void outroParticipanteERetiradaOuCancelamentoNaoGravam() {
        Cenario cenario = criarCenario();
        Usuario outro = conta(PerfilUsuario.PARTICIPANTE);

        assertThatThrownBy(() -> visitasParticipante.confirmarPresenca(
                cenario.visita().getId(), new UsuarioAutenticado(outro)))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        erro -> assertThat(erro.getStatusCode().value()).isEqualTo(404));
        assertThatThrownBy(() -> visitasParticipante.pedirReagendamento(
                cenario.visita().getId(),
                new PedidoReagendamentoEntrada(
                        LocalDate.now(ZONA).plusDays(3)
                                .atTime(14, 0).atZone(ZONA).toInstant(),
                        null),
                new UsuarioAutenticado(outro)))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        erro -> assertThat(erro.getStatusCode().value()).isEqualTo(404));

        cenario.participacao().registrarRetirada(
                "Retirada", Instant.now().truncatedTo(ChronoUnit.SECONDS), cenario.coordenador());
        cenario.visita().registrarSituacao(
                SituacaoVisita.CANCELADA, "Cancelada", cenario.coordenador(),
                Instant.now().truncatedTo(ChronoUnit.SECONDS));
        entidades.flush();
        entidades.clear();

        assertThatThrownBy(() -> visitasParticipante.confirmarPresenca(
                cenario.visita().getId(),
                new UsuarioAutenticado(cenario.participante())))
                .isInstanceOfSatisfying(RegraNegocioException.class,
                        erro -> assertThat(erro.getCodigo())
                                .isEqualTo("PARTICIPACAO_INVALIDA"));
    }

    /**
     * Índice parcial rejeita segundo pedido pendente.
     *
     * @since 2.0
     */
    @Test
    void indiceParcialRejeitaSegundoPedidoPendente() {
        Cenario cenario = criarCenario();
        reagendamentos.saveAndFlush(new SolicitacaoReagendamento(
                cenario.visita(),
                cenario.visita().getDataHora().plusSeconds(3600),
                null,
                Instant.now().truncatedTo(ChronoUnit.SECONDS)));

        SolicitacaoReagendamento segundo = new SolicitacaoReagendamento(
                cenario.visita(),
                cenario.visita().getDataHora().plusSeconds(7200),
                null,
                Instant.now().truncatedTo(ChronoUnit.SECONDS));

        // O INSERT ocorre dentro do saveAndFlush (IDENTITY), por isso a chamada fica no lambda
        assertThatThrownBy(() -> reagendamentos.saveAndFlush(segundo))
                .isInstanceOf(DataIntegrityViolationException.class)
                .satisfies(erro -> assertThat(nomeDaRestricao(erro))
                        .isEqualTo("uk_solicitacoes_reagendamento_pendente"));
    }

    /**
     * Conclui a retirada voluntária, cancela visitas e reagendamentos pendentes e impede novos pedidos.
     *
     * @since 2.0
     */
    @Test
    void pedidoVoluntarioConcluiRetiradaCancelaVisitasEReagendamentosEImpedeNovoPedido() {
        Cenario cenario = criarCenario();
        Long estudoId = cenario.participacao().getEstudo().getId();
        Long visitaId = cenario.visita().getId();
        PedidosDeReagendamento criados = criarReagendamentos(cenario);
        var pedido = pedidosRetirada.pedir(
                estudoId,
                new PedidoRetiradaEntrada("Mudança de cidade"),
                new UsuarioAutenticado(cenario.participante()));
        assertThat(pedido.situacao()).isEqualTo(SituacaoSolicitacao.PENDENTE);

        assertThatThrownBy(() -> pedidosRetirada.pedir(
                estudoId, null, new UsuarioAutenticado(cenario.participante())))
                .isInstanceOf(ConflitoException.class)
                .satisfies(erro -> assertThat(((ConflitoException) erro).getCodigo())
                        .isEqualTo("SOLICITACAO_JA_PENDENTE"));

        var resposta = retiradas.concluirSolicitacao(
                estudoId, pedido.id(), new UsuarioAutenticado(cenario.coordenador()));
        assertThat(resposta.situacao()).isEqualTo(SituacaoSolicitacao.CONCLUIDA);
        entidades.flush();
        entidades.clear();

        Participacao participacao = entidades.find(
                Participacao.class, cenario.participacao().getId());
        VisitaAgendada visita = entidades.find(VisitaAgendada.class, visitaId);
        SolicitacaoRetirada persistido =
                entidades.find(SolicitacaoRetirada.class, pedido.id());
        assertThat(participacao.getSituacao()).isEqualTo(SituacaoParticipacao.RETIRADA);
        assertThat(visita.getSituacao()).isEqualTo(SituacaoVisita.CANCELADA);
        assertThat(persistido.getSituacao()).isEqualTo(SituacaoSolicitacao.CONCLUIDA);
        assertThat(persistido.getRespondidaPor()).isNotNull();
        assertThat(persistido.getEncerradaEm()).isNotNull();
        conferirReagendamentosAposRetirada(criados);

        assertThatThrownBy(() -> pedidosRetirada.pedir(
                estudoId, null, new UsuarioAutenticado(cenario.participante())))
                .isInstanceOfSatisfying(RegraNegocioException.class,
                        erro -> assertThat(erro.getCodigo()).isEqualTo("PARTICIPACAO_INVALIDA"));
    }

    /**
     * Confere a retirada sem motivo e o isolamento entre estudos da mesma conta.
     *
     * @since 2.0
     */
    @Test
    void retiradaSemMotivoPreservaContaHistoricoEOutroEstudo() {
        Cenario primeiro = criarCenario();
        Cenario segundo = criarCenario(primeiro.participante());
        Long estudoId = primeiro.participacao().getEstudo().getId();
        Long outroEstudoId = segundo.participacao().getEstudo().getId();
        UsuarioAutenticado participante = new UsuarioAutenticado(primeiro.participante());

        var pedido = pedidosRetirada.pedir(estudoId, null, participante);
        var outroPedido = pedidosRetirada.pedir(outroEstudoId, null, participante);
        assertThat(pedido.situacao()).isEqualTo(SituacaoSolicitacao.PENDENTE);
        assertThat(outroPedido.situacao()).isEqualTo(SituacaoSolicitacao.PENDENTE);

        retiradas.concluirSolicitacao(estudoId, pedido.id(),
                new UsuarioAutenticado(primeiro.coordenador()));
        entidades.flush();
        entidades.clear();

        Participacao retirada = entidades.find(Participacao.class, primeiro.participacao().getId());
        SolicitacaoRetirada concluido = entidades.find(SolicitacaoRetirada.class, pedido.id());
        assertThat(retirada.getSituacao()).isEqualTo(SituacaoParticipacao.RETIRADA);
        assertThat(retirada.getMotivoRetirada())
                .isEqualTo("Retirada voluntária solicitada pelo participante");
        assertThat(concluido.getMotivo()).isNull();
        assertThat(concluido.getSituacao()).isEqualTo(SituacaoSolicitacao.CONCLUIDA);
        assertThat(concluido.getRespondidaPor().getId()).isEqualTo(primeiro.coordenador().getId());
        assertThat(retirada.getDataRetirada()).isNotNull().isEqualTo(concluido.getEncerradaEm());
        assertThat(retirada.getRetiradaPor().getId()).isEqualTo(primeiro.coordenador().getId());
        assertThat(entidades.find(VisitaAgendada.class, primeiro.visita().getId()).getSituacao())
                .isEqualTo(SituacaoVisita.CANCELADA);

        Participacao preservada = entidades.find(Participacao.class, segundo.participacao().getId());
        SolicitacaoRetirada pendente = entidades.find(SolicitacaoRetirada.class, outroPedido.id());
        assertThat(preservada.getSituacao()).isEqualTo(SituacaoParticipacao.ATIVA);
        assertThat(preservada.getDataRetirada()).isNull();
        assertThat(pendente.getSituacao()).isEqualTo(SituacaoSolicitacao.PENDENTE);
        assertThat(pendente.getEncerradaEm()).isNull();
        assertThat(pendente.getRespondidaPor()).isNull();
        assertThat(entidades.find(VisitaAgendada.class, segundo.visita().getId()).getSituacao())
                .isEqualTo(SituacaoVisita.AGENDADA);
        assertThat(entidades.find(Usuario.class, primeiro.participante().getId()).isAtivo()).isTrue();

        var meusEstudos = consultasParticipante.listarEstudos(participante);
        assertThat(meusEstudos).hasSize(2);
        assertThat(meusEstudos).filteredOn(item -> item.estudoId().equals(estudoId))
                .singleElement().satisfies(item -> {
                    assertThat(item.situacaoParticipacao()).isEqualTo(SituacaoParticipacao.RETIRADA);
                    assertThat(item.solicitacoesRetirada()).singleElement().satisfies(registro -> {
                        assertThat(registro.id()).isEqualTo(pedido.id());
                        assertThat(registro.situacao()).isEqualTo(SituacaoSolicitacao.CONCLUIDA);
                        assertThat(registro.motivo()).isNull();
                        assertThat(registro.encerradaEm()).isEqualTo(concluido.getEncerradaEm());
                    });
                });
        assertThat(meusEstudos).filteredOn(item -> item.estudoId().equals(outroEstudoId))
                .singleElement().satisfies(item -> {
                    assertThat(item.situacaoParticipacao()).isEqualTo(SituacaoParticipacao.ATIVA);
                    assertThat(item.solicitacoesRetirada()).singleElement().satisfies(registro -> {
                        assertThat(registro.id()).isEqualTo(outroPedido.id());
                        assertThat(registro.situacao()).isEqualTo(SituacaoSolicitacao.PENDENTE);
                    });
                });
    }

    /**
     * Retirada direta conclui pedido pendente e cancela reagendamentos.
     *
     * @since 2.0
     */
    @Test
    void retiradaDiretaConcluiPedidoPendenteECancelaReagendamentos() {
        Cenario cenario = criarCenario();
        Long estudoId = cenario.participacao().getEstudo().getId();
        PedidosDeReagendamento criados = criarReagendamentos(cenario);
        var pedido = pedidosRetirada.pedir(
                estudoId, new PedidoRetiradaEntrada("Motivo"),
                new UsuarioAutenticado(cenario.participante()));

        retiradas.registrar(
                estudoId,
                cenario.participacao().getId(),
                new RetiradaEntrada("Retirada direta"),
                new UsuarioAutenticado(cenario.coordenador()));
        entidades.flush();
        entidades.clear();

        SolicitacaoRetirada persistido =
                entidades.find(SolicitacaoRetirada.class, pedido.id());
        assertThat(persistido.getSituacao()).isEqualTo(SituacaoSolicitacao.CONCLUIDA);
        assertThat(persistido.getRespondidaPor()).isNotNull();
        assertThat(persistido.getEncerradaEm()).isNotNull();
        conferirReagendamentosAposRetirada(criados);
    }

    /**
     * Consultas de retirada isolam estudos e participantes e mapeiam pedidos concluídos.
     *
     * @since 2.0
     */
    @Test
    void consultasDeRetiradaIsolamEstudosEParticipantesEMapeiamPedidosConcluidos() {
        Cenario primeiro = criarCenario();
        Cenario segundo = criarCenario();
        Instant dataInclusao = primeiro.participacao().getDataInclusao();
        Estudo estudoPrimeiro = primeiro.participacao().getEstudo();
        Long estudoPrimeiroId = estudoPrimeiro.getId();
        Long estudoSegundoId = segundo.participacao().getEstudo().getId();
        Long participacaoPrimeiraId = primeiro.participacao().getId();

        // outro participante no mesmo estudo do primeiro cenário
        Usuario outroParticipante = conta(PerfilUsuario.PARTICIPANTE);
        Participacao outraParticipacao =
                new Participacao(estudoPrimeiro, outroParticipante,
                        Instant.now().truncatedTo(ChronoUnit.SECONDS));
        entidades.persist(outraParticipacao);

        Instant base = Instant.now().minus(1, ChronoUnit.HOURS);
        SolicitacaoRetirada concluido =
                new SolicitacaoRetirada(primeiro.participacao(), "Primeiro pedido", base);
        entidades.persist(concluido);
        concluido.concluir(primeiro.coordenador(), base.plusSeconds(60));
        // o índice parcial só admite um pendente por participação: grava a conclusão antes
        entidades.flush();
        SolicitacaoRetirada pendente = new SolicitacaoRetirada(
                primeiro.participacao(), "Segundo pedido", base.plusSeconds(120));
        entidades.persist(pendente);
        SolicitacaoRetirada deOutroParticipante =
                new SolicitacaoRetirada(outraParticipacao, null, base.plusSeconds(90));
        entidades.persist(deOutroParticipante);
        SolicitacaoRetirada deOutroEstudo = new SolicitacaoRetirada(
                segundo.participacao(), "Outro estudo", base.plusSeconds(30));
        entidades.persist(deOutroEstudo);
        Long concluidoId = concluido.getId();
        Long pendenteId = pendente.getId();
        Long outroParticipanteId = deOutroParticipante.getId();
        Long outroEstudoId = deOutroEstudo.getId();
        entidades.flush();
        entidades.clear();

        // consulta do participante: só os próprios pedidos, no estudo certo, do mais recente ao mais antigo
        var meusEstudos = consultasParticipante.listarEstudos(
                new UsuarioAutenticado(primeiro.participante()));
        assertThat(meusEstudos).hasSize(1);
        assertThat(meusEstudos.get(0).estudoId()).isEqualTo(estudoPrimeiroId);
        assertThat(meusEstudos.get(0).dataInclusao()).isEqualTo(dataInclusao);
        List<String> motivos = meusEstudos.get(0).solicitacoesRetirada().stream()
                .map(pedido -> pedido.motivo()).toList();
        List<SituacaoSolicitacao> situacoes = meusEstudos.get(0).solicitacoesRetirada().stream()
                .map(pedido -> pedido.situacao()).toList();
        assertThat(motivos).containsExactly("Segundo pedido", "Primeiro pedido");
        assertThat(situacoes).containsExactly(
                SituacaoSolicitacao.PENDENTE, SituacaoSolicitacao.CONCLUIDA);

        // listagem do coordenador: todos os pedidos do estudo, sem os de outro estudo
        List<SolicitacaoRetirada> doEstudo = solicitacoesRetirada
                .findByParticipacao_Estudo_IdOrderBySolicitadaEmDescIdDesc(estudoPrimeiroId);
        assertThat(idsDos(doEstudo))
                .containsExactly(pendenteId, outroParticipanteId, concluidoId);
        List<Long> participantes = doEstudo.stream()
                .map(pedido -> pedido.getParticipacao().getParticipante().getId()).toList();
        assertThat(participantes).containsExactly(
                primeiro.participante().getId(),
                outroParticipante.getId(),
                primeiro.participante().getId());

        // filtros por situação, inclusive os pedidos concluídos
        assertThat(idsDos(solicitacoesRetirada
                .findByParticipacao_Estudo_IdAndSituacaoOrderBySolicitadaEmDescIdDesc(
                        estudoPrimeiroId, SituacaoSolicitacao.PENDENTE)))
                .containsExactly(pendenteId, outroParticipanteId);
        List<SolicitacaoRetirada> concluidos = solicitacoesRetirada
                .findByParticipacao_Estudo_IdAndSituacaoOrderBySolicitadaEmDescIdDesc(
                        estudoPrimeiroId, SituacaoSolicitacao.CONCLUIDA);
        assertThat(idsDos(concluidos)).containsExactly(concluidoId);
        assertThat(concluidos.get(0).getRespondidaPor().getId())
                .isEqualTo(primeiro.coordenador().getId());
        assertThat(concluidos.get(0).getEncerradaEm()).isNotNull();

        // isolamento entre estudos
        assertThat(idsDos(solicitacoesRetirada
                .findByParticipacao_Estudo_IdOrderBySolicitadaEmDescIdDesc(estudoSegundoId)))
                .containsExactly(outroEstudoId);
        assertThat(solicitacoesRetirada.buscarPorIdEEstudoId(concluidoId, estudoPrimeiroId))
                .isPresent();
        assertThat(solicitacoesRetirada.buscarPorIdEEstudoId(concluidoId, estudoSegundoId))
                .isEmpty();

        // o pedido pendente é buscado por participação
        assertThat(solicitacoesRetirada.buscarPendentePorParticipacao(participacaoPrimeiraId)
                .map(pedido -> pedido.getId()).orElseThrow()).isEqualTo(pendenteId);
    }

    /**
     * Registrar visita cancela pedido pendente e libera encerramento.
     *
     * @since 2.0
     */
    @Test
    void registrarVisitaCancelaPedidoPendenteELiberaEncerramento() {
        Cenario cenario = criarCenario();
        Estudo estudo = cenario.participacao().getEstudo();
        ReflectionTestUtils.setField(estudo, "estado", EstadoEstudo.EXECUCAO);
        SolicitacaoReagendamento pedido = reagendamentos.saveAndFlush(
                new SolicitacaoReagendamento(
                        cenario.visita(),
                        cenario.visita().getDataHora().plus(1, ChronoUnit.DAYS),
                        "Compromisso", Instant.now().truncatedTo(ChronoUnit.SECONDS)));
        UsuarioAutenticado pesquisador = new UsuarioAutenticado(cenario.pesquisador());

        assertThatThrownBy(() -> estudos.alterarEstado(
                estudo.getId(),
                new AlteracaoEstadoEntrada(EstadoEstudo.ENCERRADO, null),
                pesquisador))
                .isInstanceOfSatisfying(RegraNegocioException.class,
                        erro -> assertThat(erro.getCodigo()).isEqualTo("SOLICITACOES_PENDENTES"));

        visitasCoordenador.registrarSituacao(
                estudo.getId(),
                cenario.participacao().getId(),
                cenario.visita().getId(),
                new VisitaAgendadaSituacaoEntrada(SituacaoVisita.CANCELADA, "Cancelada"),
                new UsuarioAutenticado(cenario.coordenador()));
        entidades.flush();
        entidades.clear();

        SolicitacaoReagendamento cancelado =
                entidades.find(SolicitacaoReagendamento.class, pedido.getId());
        assertThat(cancelado.getSituacao()).isEqualTo(SituacaoSolicitacao.CANCELADA);
        assertThat(cancelado.getRespondidaPor()).isNull();
        assertThat(cancelado.getEncerradaEm()).isNotNull();
        assertThat(estudos.alterarEstado(
                estudo.getId(),
                new AlteracaoEstadoEntrada(EstadoEstudo.ENCERRADO, null),
                pesquisador).estado()).isEqualTo(EstadoEstudo.ENCERRADO);
    }

    /**
     * Pedido de retirada pendente bloqueia até conclusão.
     *
     * @since 2.0
     */
    @Test
    void pedidoDeRetiradaPendenteBloqueiaAteConclusao() {
        Cenario cenario = criarCenario();
        Estudo estudo = cenario.participacao().getEstudo();
        ReflectionTestUtils.setField(estudo, "estado", EstadoEstudo.EXECUCAO);
        var pedido = pedidosRetirada.pedir(
                estudo.getId(),
                new PedidoRetiradaEntrada("Motivo da retirada"),
                new UsuarioAutenticado(cenario.participante()));
        UsuarioAutenticado pesquisador = new UsuarioAutenticado(cenario.pesquisador());

        assertThatThrownBy(() -> estudos.alterarEstado(
                estudo.getId(),
                new AlteracaoEstadoEntrada(EstadoEstudo.ENCERRADO, null),
                pesquisador))
                .isInstanceOfSatisfying(RegraNegocioException.class,
                        erro -> assertThat(erro.getCodigo()).isEqualTo("SOLICITACOES_PENDENTES"));

        retiradas.concluirSolicitacao(
                estudo.getId(), pedido.id(),
                new UsuarioAutenticado(cenario.coordenador()));
        entidades.flush();
        entidades.clear();

        assertThat(solicitacoesRetirada.findById(pedido.id()).orElseThrow().getSituacao())
                .isEqualTo(SituacaoSolicitacao.CONCLUIDA);
        assertThat(estudos.alterarEstado(
                estudo.getId(),
                new AlteracaoEstadoEntrada(EstadoEstudo.ENCERRADO, null),
                pesquisador).estado()).isEqualTo(EstadoEstudo.ENCERRADO);
    }

    /**
     * Pendências de outro estudo e pedidos encerrados não bloqueiam encerramento.
     *
     * @since 2.0
     */
    @Test
    void pendenciasDeOutroEstudoEPedidosEncerradosNaoBloqueiamEncerramento() {
        Cenario cenario = criarCenario();
        Cenario outroCenario = criarCenario();
        Estudo estudo = cenario.participacao().getEstudo();
        Estudo outroEstudo = outroCenario.participacao().getEstudo();
        ReflectionTestUtils.setField(estudo, "estado", EstadoEstudo.EXECUCAO);
        ReflectionTestUtils.setField(outroEstudo, "estado", EstadoEstudo.EXECUCAO);

        Instant agora = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        cenario.visita().registrarSituacao(
                SituacaoVisita.CANCELADA,
                "Cancelada para o teste de encerramento",
                cenario.coordenador(),
                agora);
        SolicitacaoReagendamento reagendamentoEncerrado =
                new SolicitacaoReagendamento(
                        cenario.visita(),
                        cenario.visita().getDataHora().plus(1, ChronoUnit.DAYS),
                        null,
                        agora);
        entidades.persist(reagendamentoEncerrado);
        reagendamentoEncerrado.cancelar(agora.plusSeconds(60));

        var retiradaEncerrada = pedidosRetirada.pedir(
                estudo.getId(),
                new PedidoRetiradaEntrada("Pedido concluído"),
                new UsuarioAutenticado(cenario.participante()));
        retiradas.concluirSolicitacao(
                estudo.getId(),
                retiradaEncerrada.id(),
                new UsuarioAutenticado(cenario.coordenador()));

        pedidosRetirada.pedir(
                outroEstudo.getId(),
                new PedidoRetiradaEntrada("Pedido de outro estudo"),
                new UsuarioAutenticado(outroCenario.participante()));
        reagendamentos.saveAndFlush(new SolicitacaoReagendamento(
                outroCenario.visita(),
                outroCenario.visita().getDataHora().plus(1, ChronoUnit.DAYS),
                "Pedido de outro estudo",
                agora));
        entidades.flush();
        entidades.clear();

        assertThat(estudos.alterarEstado(
                estudo.getId(),
                new AlteracaoEstadoEntrada(EstadoEstudo.ENCERRADO, null),
                new UsuarioAutenticado(cenario.pesquisador())).estado())
                .isEqualTo(EstadoEstudo.ENCERRADO);
        assertThat(solicitacoesRetirada.countByParticipacao_Estudo_IdAndSituacao(
                estudo.getId(), SituacaoSolicitacao.PENDENTE)).isZero();
        assertThat(reagendamentos
                .countByVisitaAgendada_Participacao_Estudo_IdAndSituacao(
                        estudo.getId(), SituacaoSolicitacao.PENDENTE)).isZero();
        assertThat(solicitacoesRetirada.countByParticipacao_Estudo_IdAndSituacao(
                outroEstudo.getId(), SituacaoSolicitacao.PENDENTE)).isEqualTo(1);
        assertThat(reagendamentos
                .countByVisitaAgendada_Participacao_Estudo_IdAndSituacao(
                        outroEstudo.getId(), SituacaoSolicitacao.PENDENTE)).isEqualTo(1);
    }

    /**
     * Exibe a confirmação de presença e limpa a informação de reagendamento na resposta do coordenador.
     *
     * @since 2.0
     */
    @Test
    void respostasDoCoordenadorExibemConfirmacaoEReagendamentoALimpa() {
        Cenario cenario = criarCenario();
        Long estudoId = cenario.participacao().getEstudo().getId();
        Long participacaoId = cenario.participacao().getId();
        Long visitaId = cenario.visita().getId();
        visitasParticipante.confirmarPresenca(
                visitaId, new UsuarioAutenticado(cenario.participante()));
        entidades.flush();
        entidades.clear();

        Instant confirmada = entidades.find(VisitaAgendada.class, visitaId)
                .getPresencaConfirmadaEm();
        var respostaVisita = visitasCoordenador.consultarVisita(
                estudoId, participacaoId, visitaId,
                new UsuarioAutenticado(cenario.coordenador()));
        var itemHistorico = historico.consultar(
                estudoId, participacaoId, new UsuarioAutenticado(cenario.coordenador()))
                .itens().stream()
                .filter(item -> item instanceof br.edu.uepb.clinicalstudypb.estudos.api.ItemHistoricoVisitaResposta)
                .map(item -> (br.edu.uepb.clinicalstudypb.estudos.api.ItemHistoricoVisitaResposta) item)
                .findFirst().orElseThrow();

        assertThat(respostaVisita.presencaConfirmadaEm()).isEqualTo(confirmada);
        assertThat(itemHistorico.presencaConfirmadaEm()).isEqualTo(confirmada);

        visitasCoordenador.reagendar(
                estudoId, participacaoId, visitaId,
                new VisitaAgendadaReagendamentoEntrada(
                        entidades.find(VisitaAgendada.class, visitaId).getDataHora()
                                .plus(1, ChronoUnit.DAYS)),
                new UsuarioAutenticado(cenario.coordenador()));
        entidades.flush();
        entidades.clear();

        assertThat(visitasCoordenador.consultarVisita(
                estudoId, participacaoId, visitaId,
                new UsuarioAutenticado(cenario.coordenador())).presencaConfirmadaEm())
                .isNull();
        var itemHistoricoAtualizado = historico.consultar(
                estudoId, participacaoId, new UsuarioAutenticado(cenario.coordenador()))
                .itens().stream()
                .filter(item -> item instanceof br.edu.uepb.clinicalstudypb.estudos.api.ItemHistoricoVisitaResposta)
                .map(item -> (br.edu.uepb.clinicalstudypb.estudos.api.ItemHistoricoVisitaResposta) item)
                .findFirst().orElseThrow();
        assertThat(itemHistoricoAtualizado.presencaConfirmadaEm()).isNull();
    }

    // cria um pedido de reagendamento já recusado e outro pendente na mesma visita
    /**
     * Cria solicitações de reagendamento em diferentes situações para o cenário de persistência.
     *
     * @param cenario dados preparados para o cenário de persistência
     * @return identificadores dos pedidos recusado e pendente criados para a visita
     * @since 2.0
     */
    private PedidosDeReagendamento criarReagendamentos(Cenario cenario) {
        VisitaAgendada visita = cenario.visita();
        Instant base = Instant.now().minus(1, ChronoUnit.HOURS);
        SolicitacaoReagendamento recusado = new SolicitacaoReagendamento(
                visita, visita.getDataHora().plusSeconds(3600), "Pedido antigo", base);
        entidades.persist(recusado);
        recusado.recusar(cenario.coordenador(), "Sem disponibilidade", base.plusSeconds(60));
        // o índice parcial só admite um pendente por visita: grava a recusa antes do próximo pedido
        entidades.flush();
        SolicitacaoReagendamento pendente = new SolicitacaoReagendamento(
                visita, visita.getDataHora().plusSeconds(7200), "Pedido atual",
                base.plusSeconds(120));
        entidades.persist(pendente);
        entidades.flush();
        return new PedidosDeReagendamento(recusado.getId(), pendente.getId());
    }

    // chamar depois de flush() e clear(): o pendente vira CANCELADA e o recusado fica intacto
    /**
     * Verifica que a retirada cancela os pedidos de reagendamento pendentes e preserva os encerrados.
     *
     * @param criados identificadores dos pedidos criados no cenário
     * @since 2.0
     */
    private void conferirReagendamentosAposRetirada(PedidosDeReagendamento criados) {
        SolicitacaoReagendamento cancelado =
                entidades.find(SolicitacaoReagendamento.class, criados.pendenteId());
        assertThat(cancelado.getSituacao()).isEqualTo(SituacaoSolicitacao.CANCELADA);
        assertThat(cancelado.getEncerradaEm()).isNotNull();
        assertThat(cancelado.getRespondidaPor()).isNull();

        SolicitacaoReagendamento preservado =
                entidades.find(SolicitacaoReagendamento.class, criados.recusadoId());
        assertThat(preservado.getSituacao()).isEqualTo(SituacaoSolicitacao.RECUSADA);
        assertThat(preservado.getJustificativaRecusa()).isEqualTo("Sem disponibilidade");
        assertThat(preservado.getRespondidaPor()).isNotNull();
    }

    /**
     * Extrai os identificadores das solicitações de retirada informadas.
     *
     * @param pedidos pedidos de retirada cujos identificadores serão extraídos
     * @return identificadores dos pedidos de retirada recebidos
     * @since 2.0
     */
    private static List<Long> idsDos(List<SolicitacaoRetirada> pedidos) {
        return pedidos.stream().map(pedido -> pedido.getId()).toList();
    }

    /**
     * Armazena os identificadores dos pedidos de reagendamento recusado e pendente.
     *
     * @param recusadoId identificador do pedido de reagendamento recusado
     * @param pendenteId identificador do pedido de reagendamento pendente
     *
     * @author Georis
     * @version 2.0
     * @since 28/11/2026
     */
    private record PedidosDeReagendamento(Long recusadoId, Long pendenteId) {
    }

    // procura na cadeia a violação do Hibernate; a causa raiz é o erro do driver, não ela
    /**
     * Obtém o nome da restrição de banco presente na cadeia de causas da exceção.
     *
     * @param erro exceção de persistência cuja restrição violada será identificada
     * @return nome da restrição violada, ou {@code null} quando não identificada
     * @since 2.0
     */
    private static String nomeDaRestricao(Throwable erro) {
        for (Throwable causa = erro; causa != null; causa = causa.getCause()) {
            if (causa instanceof ConstraintViolationException violacao) {
                return violacao.getConstraintName();
            }
        }
        return null;
    }

    /**
     * Cria os usuários e registros necessários para o cenário de persistência.
     *
     * @return cenário persistido com estudo, contas vinculadas, participação e visita
     * @since 2.0
     */
    private Cenario criarCenario() {
        return criarCenario(conta(PerfilUsuario.PARTICIPANTE));
    }

    /**
     * Cria os usuários e registros necessários para o cenário de persistência.
     *
     * @param participante conta do participante usada no cenário
     * @return cenário persistido com estudo, contas vinculadas, participação e visita
     * @since 2.0
     */
    private Cenario criarCenario(Usuario participante) {
        LocalDate hoje = LocalDate.now(ZONA);
        Usuario pesquisador = conta(PerfilUsuario.PESQUISADOR);
        Usuario coordenador = conta(PerfilUsuario.COORDENADOR);

        Estudo estudo = new Estudo(
                "Estudo de pedidos",
                "Objetivo fictício",
                pesquisador,
                hoje.minusDays(10),
                hoje.plusDays(90),
                20);
        ReflectionTestUtils.setField(estudo, "estado", EstadoEstudo.RECRUTAMENTO);
        estudo.atribuirCoordenador(coordenador);
        entidades.persist(estudo);

        Protocolo protocolo = new Protocolo(estudo, false);
        entidades.persist(protocolo);
        VisitaPrevista prevista =
                new VisitaPrevista(protocolo, "Visita inicial", null, 1);
        entidades.persist(prevista);

        Participacao participacao =
                new Participacao(estudo, participante,
                        Instant.now().truncatedTo(ChronoUnit.SECONDS));
        entidades.persist(participacao);

        VisitaAgendada visita = new VisitaAgendada(
                participacao,
                prevista,
                hoje.plusDays(2).atTime(14, 0).atZone(ZONA).toInstant());
        entidades.persist(visita);
        entidades.flush();

        return new Cenario(pesquisador, coordenador, participante, participacao, visita);
    }

    /**
     * Cria uma conta de teste com o perfil informado.
     *
     * @param perfil perfil atribuído à conta usada no cenário
     * @return conta persistida com o perfil informado para o teste
     * @since 2.0
     */
    private Usuario conta(PerfilUsuario perfil) {
        Usuario usuario = new Usuario(
                "Teste " + perfil,
                UUID.randomUUID() + "@example.test",
                "hash-ficticio",
                perfil);
        entidades.persist(usuario);
        return usuario;
    }

    /**
     * Reúne as contas, o estudo, a participação e a visita preparados para os testes de persistência.
     *
     * @param pesquisador conta do pesquisador responsável pelo estudo de teste
     * @param coordenador conta do coordenador usada no cenário
     * @param participante conta do participante usada no cenário
     * @param participacao participação criada para o cenário
     * @param visita visita agendada criada para o cenário
     *
     * @author Georis
     * @version 2.0
     * @since 28/11/2026
     */
    private record Cenario(
            Usuario pesquisador,
            Usuario coordenador,
            Usuario participante,
            Participacao participacao,
            VisitaAgendada visita) {
    }
}
