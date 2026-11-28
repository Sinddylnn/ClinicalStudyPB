package br.edu.uepb.clinicalstudypb.estudos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.edu.uepb.clinicalstudypb.compartilhado.erro.ConflitoException;
import br.edu.uepb.clinicalstudypb.compartilhado.erro.RegraNegocioException;
import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.UsuarioAutenticado;
import br.edu.uepb.clinicalstudypb.estudos.api.PedidoReagendamentoEntrada;
import br.edu.uepb.clinicalstudypb.estudos.api.PedidoRetiradaEntrada;
import br.edu.uepb.clinicalstudypb.estudos.api.RetiradaEntrada;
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
 * @version 1.0
 * @since 28/11/2026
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
    @Autowired private EntityManager entidades;

    @DynamicPropertySource
    static void configurarBanco(DynamicPropertyRegistry propriedades) {
        propriedades.add("spring.datasource.url",
                () -> System.getenv("CLINICALSTUDYPB_TEST_DB_URL"));
        propriedades.add("spring.datasource.username",
                () -> System.getenv("CLINICALSTUDYPB_TEST_DB_USER"));
        propriedades.add("spring.datasource.password",
                () -> System.getenv("CLINICALSTUDYPB_TEST_DB_PASSWORD"));
    }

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

    @Test
    void gravaPedidoPendenteImpedeSegundoERespostaPermiteNovoPedido() {
        Cenario cenario = criarCenario();
        VisitaAgendada visita = cenario.visita();
        visita.confirmarPresenca(Instant.now());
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
                Instant.now());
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
                "Retirada", Instant.now(), cenario.coordenador());
        cenario.visita().registrarSituacao(
                SituacaoVisita.CANCELADA, "Cancelada", cenario.coordenador(), Instant.now());
        entidades.flush();
        entidades.clear();

        assertThatThrownBy(() -> visitasParticipante.confirmarPresenca(
                cenario.visita().getId(),
                new UsuarioAutenticado(cenario.participante())))
                .isInstanceOfSatisfying(RegraNegocioException.class,
                        erro -> assertThat(erro.getCodigo())
                                .isEqualTo("PARTICIPACAO_INVALIDA"));
    }

    @Test
    void indiceParcialRejeitaSegundoPedidoPendente() {
        Cenario cenario = criarCenario();
        reagendamentos.saveAndFlush(new SolicitacaoReagendamento(
                cenario.visita(),
                cenario.visita().getDataHora().plusSeconds(3600),
                null,
                Instant.now()));

        SolicitacaoReagendamento segundo = new SolicitacaoReagendamento(
                cenario.visita(),
                cenario.visita().getDataHora().plusSeconds(7200),
                null,
                Instant.now());

        // O INSERT ocorre dentro do saveAndFlush (IDENTITY), por isso a chamada fica no lambda
        assertThatThrownBy(() -> reagendamentos.saveAndFlush(segundo))
                .isInstanceOf(DataIntegrityViolationException.class)
                .satisfies(erro -> assertThat(nomeDaRestricao(erro))
                        .isEqualTo("uk_solicitacoes_reagendamento_pendente"));
    }

    @Test
    void pedidoVoluntarioConcluiRetiradaCancelaVisitasEImpedeNovoPedido() {
        Cenario cenario = criarCenario();
        Long estudoId = cenario.participacao().getEstudo().getId();
        Long visitaId = cenario.visita().getId();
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

        assertThatThrownBy(() -> pedidosRetirada.pedir(
                estudoId, null, new UsuarioAutenticado(cenario.participante())))
                .isInstanceOfSatisfying(RegraNegocioException.class,
                        erro -> assertThat(erro.getCodigo()).isEqualTo("PARTICIPACAO_INVALIDA"));
    }

    @Test
    void retiradaDiretaConcluiPedidoPendente() {
        Cenario cenario = criarCenario();
        Long estudoId = cenario.participacao().getEstudo().getId();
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
    }

    // procura na cadeia a violação do Hibernate; a causa raiz é o erro do driver, não ela
    private static String nomeDaRestricao(Throwable erro) {
        for (Throwable causa = erro; causa != null; causa = causa.getCause()) {
            if (causa instanceof ConstraintViolationException violacao) {
                return violacao.getConstraintName();
            }
        }
        return null;
    }

    private Cenario criarCenario() {
        LocalDate hoje = LocalDate.now(ZONA);
        Usuario pesquisador = conta(PerfilUsuario.PESQUISADOR);
        Usuario coordenador = conta(PerfilUsuario.COORDENADOR);
        Usuario participante = conta(PerfilUsuario.PARTICIPANTE);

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
                new Participacao(estudo, participante, Instant.now());
        entidades.persist(participacao);

        VisitaAgendada visita = new VisitaAgendada(
                participacao,
                prevista,
                hoje.plusDays(2).atTime(14, 0).atZone(ZONA).toInstant());
        entidades.persist(visita);
        entidades.flush();

        return new Cenario(coordenador, participante, participacao, visita);
    }

    private Usuario conta(PerfilUsuario perfil) {
        Usuario usuario = new Usuario(
                "Teste " + perfil,
                UUID.randomUUID() + "@example.test",
                "hash-ficticio",
                perfil);
        entidades.persist(usuario);
        return usuario;
    }

    private record Cenario(
            Usuario coordenador,
            Usuario participante,
            Participacao participacao,
            VisitaAgendada visita) {
    }
}
