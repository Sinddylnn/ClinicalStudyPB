package br.edu.uepb.clinicalstudypb.estudos;

import static org.assertj.core.api.Assertions.assertThat;

import br.edu.uepb.clinicalstudypb.compartilhado.erro.RegraNegocioException;
import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.UsuarioAutenticado;
import br.edu.uepb.clinicalstudypb.estudos.api.AprovacaoReagendamentoEntrada;
import br.edu.uepb.clinicalstudypb.estudos.api.RecusaReagendamentoEntrada;
import br.edu.uepb.clinicalstudypb.estudos.api.RetiradaEntrada;
import br.edu.uepb.clinicalstudypb.estudos.service.RetiradaParticipanteService;
import br.edu.uepb.clinicalstudypb.estudos.service.SolicitacaoReagendamentoService;
import br.edu.uepb.clinicalstudypb.usuarios.PerfilUsuario;
import br.edu.uepb.clinicalstudypb.usuarios.Usuario;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

// <-------------------CONCORRÊNCIA DAS RESPOSTAS AO REAGENDAMENTO------------------->
/**
 * Confere a concorrência entre respostas ao reagendamento e a retirada no PostgreSQL.
 *
 * @author Luiz
 * @version 2.0
 * @since 28/11/2026
 */
@SpringBootTest
@EnabledIfEnvironmentVariable(named = "CLINICALSTUDYPB_TEST_DB_URL", matches = ".+")
@Timeout(90)
class SolicitacaoReagendamentoConcorrenciaIT {

    private static final ZoneId ZONA = ZoneId.of("America/Recife");

    @Autowired private SolicitacaoReagendamentoService reagendamentos;
    @Autowired private RetiradaParticipanteService retiradas;
    @Autowired private EntityManager entidades;
    @Autowired private PlatformTransactionManager gerenteDeTransacao;

    private TransactionTemplate transacao;
    private CenarioIds ids;
    private UsuarioAutenticado autenticado;
    private ExecutorService executor;
    private Instant dataOriginal;
    private Instant dataDesejada;
    private Instant dataAprovada;
    private Instant outraData;
    private Instant confirmacao;

    /**
     * Verifica o cenário de configurar Banco e o resultado esperado.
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
     * Verifica o cenário de preparar e o resultado esperado.
     *
     * @since 2.0
     */
    @BeforeEach
    void preparar() {
        transacao = new TransactionTemplate(gerenteDeTransacao);
        ids = new CenarioIds();
        transacao.execute(status -> {
            LocalDate hoje = LocalDate.now(ZONA);
            Instant agora = Instant.now();
            Usuario pesquisador = conta(PerfilUsuario.PESQUISADOR);
            ids.pesquisadorId = pesquisador.getId();
            Usuario coordenador = conta(PerfilUsuario.COORDENADOR);
            ids.coordenadorId = coordenador.getId();
            Usuario participante = conta(PerfilUsuario.PARTICIPANTE);
            ids.participanteId = participante.getId();

            Estudo estudo = new Estudo(
                    "Estudo de concorrência",
                    "Objetivo fictício",
                    pesquisador,
                    hoje.minusDays(10),
                    hoje.plusDays(90),
                    10);
            ReflectionTestUtils.setField(estudo, "estado", EstadoEstudo.RECRUTAMENTO);
            estudo.atribuirCoordenador(coordenador);
            entidades.persist(estudo);
            ids.estudoId = estudo.getId();

            Protocolo protocolo = new Protocolo(estudo, false);
            entidades.persist(protocolo);
            ids.protocoloId = protocolo.getId();

            VisitaPrevista prevista =
                    new VisitaPrevista(protocolo, "Visita inicial", null, 1);
            entidades.persist(prevista);
            ids.visitaPrevistaId = prevista.getId();

            Participacao participacao =
                    new Participacao(estudo, participante, agora);
            entidades.persist(participacao);
            ids.participacaoId = participacao.getId();

            dataOriginal = hoje.plusDays(2).atTime(14, 0).atZone(ZONA).toInstant();
            dataDesejada = hoje.plusDays(3).atTime(14, 0).atZone(ZONA).toInstant();
            dataAprovada = hoje.plusDays(4).atTime(14, 0).atZone(ZONA).toInstant();
            outraData = hoje.plusDays(5).atTime(14, 0).atZone(ZONA).toInstant();
            confirmacao = agora.truncatedTo(ChronoUnit.SECONDS);
            VisitaAgendada visita = new VisitaAgendada(participacao, prevista, dataOriginal);
            visita.confirmarPresenca(confirmacao);
            entidades.persist(visita);
            ids.visitaId = visita.getId();
            SolicitacaoReagendamento pedido = new SolicitacaoReagendamento(
                    visita, dataDesejada, "Conflito de horário", agora);
            entidades.persist(pedido);
            ids.pedidoId = pedido.getId();
            autenticado = new UsuarioAutenticado(coordenador);
            entidades.flush();
            return null;
        });
    }

    /**
     * Verifica o cenário de limpar e o resultado esperado.
     *
     * @throws InterruptedException quando ocorrer uma falha do tipo InterruptedException
     * @since 2.0
     */
    @AfterEach
    void limpar() throws InterruptedException {
        encerrarExecutor();
        if (ids == null) {
            return;
        }

        transacao.executeWithoutResult(status -> {
            if (ids.visitaId != null) {
                entidades.createNativeQuery(
                                "DELETE FROM solicitacoes_reagendamento "
                                        + "WHERE visita_agendada_id = :id")
                        .setParameter("id", ids.visitaId)
                        .executeUpdate();
                entidades.createNativeQuery(
                                "DELETE FROM visitas_agendadas WHERE id = :id")
                        .setParameter("id", ids.visitaId)
                        .executeUpdate();
            }
            if (ids.participacaoId != null) {
                entidades.createNativeQuery(
                                "DELETE FROM solicitacoes_retirada WHERE participacao_id = :id")
                        .setParameter("id", ids.participacaoId)
                        .executeUpdate();
                entidades.createNativeQuery(
                                "DELETE FROM participacoes WHERE id = :id")
                        .setParameter("id", ids.participacaoId)
                        .executeUpdate();
            }
            if (ids.visitaPrevistaId != null) {
                entidades.createNativeQuery(
                                "DELETE FROM visitas_previstas WHERE id = :id")
                        .setParameter("id", ids.visitaPrevistaId)
                        .executeUpdate();
            }
            if (ids.protocoloId != null) {
                entidades.createNativeQuery("DELETE FROM protocolos WHERE id = :id")
                        .setParameter("id", ids.protocoloId)
                        .executeUpdate();
            }
            if (ids.estudoId != null) {
                entidades.createNativeQuery("DELETE FROM estudos WHERE id = :id")
                        .setParameter("id", ids.estudoId)
                        .executeUpdate();
            }
            apagarUsuario(ids.pesquisadorId);
            apagarUsuario(ids.coordenadorId);
            apagarUsuario(ids.participanteId);
        });
        ids = null;
    }

    /**
     * Verifica o cenário de somente Uma Aprovacao Simultanea Altera A Visita e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @Test
    void somenteUmaAprovacaoSimultaneaAlteraAVisita() throws Exception {
        List<String> resultados = disputar(
                () -> aprovar(dataAprovada), () -> aprovar(outraData));

        assertThat(resultados).containsExactlyInAnyOrder(
                "APROVADA", "SOLICITACAO_NAO_PENDENTE");

        Instant vencedora = resultados.getFirst().equals("APROVADA")
                ? dataAprovada : outraData;
        transacao.executeWithoutResult(status -> {
            SolicitacaoReagendamento pedido = conferirPedido(SituacaoSolicitacao.APROVADA);
            assertThat(pedido.getDataHoraAprovada()).isEqualTo(vencedora);
            assertThat(pedido.getJustificativaRecusa()).isNull();
            conferirVisita(pedido, vencedora, SituacaoVisita.AGENDADA, null);
        });
    }

    /**
     * Verifica o cenário de aprovacao E Recusa Simultaneas Nao Sobrescrevem Resposta e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @Test
    void aprovacaoERecusaSimultaneasNaoSobrescrevemResposta() throws Exception {
        List<String> resultados = disputar(
                () -> aprovar(dataAprovada), this::recusar);

        boolean aprovada = resultados.getFirst().equals("APROVADA");
        assertThat(resultados).containsExactly(aprovada ? "APROVADA" : "SOLICITACAO_NAO_PENDENTE",
                aprovada ? "SOLICITACAO_NAO_PENDENTE" : "RECUSADA");

        transacao.executeWithoutResult(status -> {
            SolicitacaoReagendamento pedido = conferirPedido(aprovada
                    ? SituacaoSolicitacao.APROVADA : SituacaoSolicitacao.RECUSADA);
            assertThat(pedido.getDataHoraAprovada()).isEqualTo(aprovada ? dataAprovada : null);
            assertThat(pedido.getJustificativaRecusa()).isEqualTo(aprovada ? null : "Sem disponibilidade");
            conferirVisita(pedido, aprovada ? dataAprovada : dataOriginal,
                    SituacaoVisita.AGENDADA, aprovada ? null : confirmacao);
        });
    }

    /**
     * Verifica o cenário de resposta Concorrente Com Retirada Preserva Estado Final e o resultado esperado.
     *
     * @param aprovar valor de aprovar
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void respostaConcorrenteComRetiradaPreservaEstadoFinal(boolean aprovar) throws Exception {
        List<String> resultados = disputar(
                () -> aprovar ? aprovar(dataAprovada) : recusar(),
                () -> {
                    retiradas.registrar(ids.estudoId, ids.participacaoId,
                            new RetiradaEntrada("Retirada solicitada"), autenticado);
                    return "RETIRADA";
                });

        assertThat(resultados.get(1)).isEqualTo("RETIRADA");
        String resposta = resultados.getFirst();
        String sucesso = aprovar ? "APROVADA" : "RECUSADA";
        assertThat(resposta).isIn(sucesso, "SOLICITACAO_NAO_PENDENTE");
        boolean respondida = resposta.equals(sucesso);
        boolean aprovada = respondida && aprovar;
        SituacaoSolicitacao situacao = respondida
                ? SituacaoSolicitacao.valueOf(sucesso) : SituacaoSolicitacao.CANCELADA;

        transacao.executeWithoutResult(status -> {
            SolicitacaoReagendamento pedido = conferirPedido(situacao);
            assertThat(pedido.getVisitaAgendada().getParticipacao().getSituacao())
                    .isEqualTo(SituacaoParticipacao.RETIRADA);
            assertThat(pedido.getDataHoraAprovada()).isEqualTo(aprovada ? dataAprovada : null);
            assertThat(pedido.getJustificativaRecusa())
                    .isEqualTo(respondida && !aprovar ? "Sem disponibilidade" : null);
            conferirVisita(pedido, aprovada ? dataAprovada : dataOriginal,
                    SituacaoVisita.CANCELADA, aprovada ? null : confirmacao);
        });
    }

    /**
     * Verifica o cenário de aprovar e o resultado esperado.
     *
     * @param data valor de data
     * @return resultado da operação
     * @since 2.0
     */
    private String aprovar(Instant data) {
        return reagendamentos.aprovar(ids.estudoId, ids.pedidoId,
                new AprovacaoReagendamentoEntrada(data), autenticado).situacao().name();
    }

    /**
     * Verifica o cenário de recusar e o resultado esperado.
     *
     * @return resultado da operação
     * @since 2.0
     */
    private String recusar() {
        return reagendamentos.recusar(ids.estudoId, ids.pedidoId,
                new RecusaReagendamentoEntrada("Sem disponibilidade"), autenticado).situacao().name();
    }

    // Cada chamada ocorre em uma thread própria e usa a transação do serviço.
    /**
     * Verifica o cenário de disputar e o resultado esperado.
     *
     * @param primeira valor de primeira
     * @param segunda valor de segunda
     * @return resultado da operação
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    private List<String> disputar(Callable<String> primeira, Callable<String> segunda)
            throws Exception {
        CyclicBarrier barreira = new CyclicBarrier(2);
        executor = Executors.newFixedThreadPool(2);
        try {
            Future<String> a = executor.submit(() -> executar(barreira, primeira));
            Future<String> b = executor.submit(() -> executar(barreira, segunda));
            return List.of(a.get(60, TimeUnit.SECONDS), b.get(60, TimeUnit.SECONDS));
        } finally {
            encerrarExecutor();
        }
    }

    /**
     * Verifica o cenário de executar e o resultado esperado.
     *
     * @param barreira valor de barreira
     * @param operacao valor de operacao
     * @return resultado da operação
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    private String executar(CyclicBarrier barreira, Callable<String> operacao)
            throws Exception {
        barreira.await(30, TimeUnit.SECONDS);
        try {
            return operacao.call();
        } catch (RegraNegocioException erro) {
            return erro.getCodigo();
        }
    }

    /**
     * Verifica o cenário de conferir Pedido e o resultado esperado.
     *
     * @param situacao situação usada na operação
     * @return resultado da operação
     * @since 2.0
     */
    private SolicitacaoReagendamento conferirPedido(SituacaoSolicitacao situacao) {
        SolicitacaoReagendamento pedido = entidades.find(SolicitacaoReagendamento.class, ids.pedidoId);
        assertThat(pedido).isNotNull();
        assertThat(pedido.getSituacao()).isEqualTo(situacao);
        assertThat(pedido.getDataHoraOriginal()).isEqualTo(dataOriginal);
        assertThat(pedido.getDataHoraDesejada()).isEqualTo(dataDesejada);
        assertThat(pedido.getEncerradaEm()).isNotNull();
        if (situacao == SituacaoSolicitacao.CANCELADA) {
            assertThat(pedido.getRespondidaPor()).isNull();
        } else {
            assertThat(pedido.getRespondidaPor().getId()).isEqualTo(ids.coordenadorId);
        }
        Long total = entidades.createQuery(
                "select count(s) from SolicitacaoReagendamento s where s.visitaAgendada.id = :id",
                Long.class).setParameter("id", ids.visitaId).getSingleResult();
        assertThat(total).isEqualTo(1L);
        return pedido;
    }

    /**
     * Verifica o cenário de conferir Visita e o resultado esperado.
     *
     * @param pedido pedido relacionado à operação
     * @param data valor de data
     * @param situacao situação usada na operação
     * @param presenca valor de presenca
     * @since 2.0
     */
    private void conferirVisita(SolicitacaoReagendamento pedido, Instant data,
            SituacaoVisita situacao, Instant presenca) {
        VisitaAgendada visita = pedido.getVisitaAgendada();
        assertThat(visita.getId()).isEqualTo(ids.visitaId);
        assertThat(visita.getDataHora()).isEqualTo(data);
        assertThat(visita.getSituacao()).isEqualTo(situacao);
        assertThat(visita.getPresencaConfirmadaEm()).isEqualTo(presenca);
        Long total = entidades.createQuery(
                "select count(v) from VisitaAgendada v where v.participacao.id = :id",
                Long.class).setParameter("id", ids.participacaoId).getSingleResult();
        assertThat(total).isEqualTo(1L);
    }

    /**
     * Verifica o cenário de conta e o resultado esperado.
     *
     * @param perfil valor de perfil
     * @return resultado da operação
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
     * Verifica o cenário de apagar Usuario e o resultado esperado.
     *
     * @param usuarioId valor de usuario id
     * @since 2.0
     */
    private void apagarUsuario(Long usuarioId) {
        if (usuarioId != null) {
            entidades.createNativeQuery("DELETE FROM usuarios WHERE id = :id")
                    .setParameter("id", usuarioId)
                    .executeUpdate();
        }
    }

    /**
     * Verifica o cenário de encerrar Executor e o resultado esperado.
     *
     * @throws InterruptedException quando ocorrer uma falha do tipo InterruptedException
     * @since 2.0
     */
    private void encerrarExecutor() throws InterruptedException {
        if (executor == null) {
            return;
        }
        executor.shutdownNow();
        if (!executor.awaitTermination(30, TimeUnit.SECONDS)) {
            throw new IllegalStateException("O executor de concorrência não encerrou.");
        }
        executor = null;
    }

    /**
     * Agrupa verificações automatizadas de cenario ids.
     *
     * @author Luiz
     * @version 2.0
     * @since 28/11/2026
     */
    private static class CenarioIds {
        private Long pesquisadorId;
        private Long coordenadorId;
        private Long participanteId;
        private Long estudoId;
        private Long protocoloId;
        private Long visitaPrevistaId;
        private Long participacaoId;
        private Long visitaId;
        private Long pedidoId;
    }
}
