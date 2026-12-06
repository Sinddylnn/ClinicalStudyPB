package br.edu.uepb.clinicalstudypb.estudos;

import static org.assertj.core.api.Assertions.assertThat;

import br.edu.uepb.clinicalstudypb.compartilhado.erro.RegraNegocioException;
import br.edu.uepb.clinicalstudypb.estudos.api.AlteracaoEstadoEntrada;
import br.edu.uepb.clinicalstudypb.estudos.api.RetiradaEntrada;
import br.edu.uepb.clinicalstudypb.estudos.service.RetiradaParticipanteService;
import br.edu.uepb.clinicalstudypb.compartilhado.erro.ConflitoException;
import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.UsuarioAutenticado;
import br.edu.uepb.clinicalstudypb.estudos.api.PedidoReagendamentoEntrada;
import br.edu.uepb.clinicalstudypb.estudos.api.PedidoRetiradaEntrada;
import br.edu.uepb.clinicalstudypb.estudos.service.EstudoService;
import br.edu.uepb.clinicalstudypb.estudos.service.SolicitacaoRetiradaService;
import br.edu.uepb.clinicalstudypb.estudos.service.VisitaParticipanteService;
import br.edu.uepb.clinicalstudypb.usuarios.PerfilUsuario;
import br.edu.uepb.clinicalstudypb.usuarios.Usuario;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

// <-------------------CONCORRÊNCIA DOS PEDIDOS DO PARTICIPANTE------------------->
/**
 * Confere que o bloqueio do estudo serializa pedidos simultâneos no PostgreSQL.
 *
 * @author Georis
 * @version 2.0
 * @since 01/12/2026
 */
@SpringBootTest
@EnabledIfEnvironmentVariable(named = "CLINICALSTUDYPB_TEST_DB_URL", matches = ".+")
@Timeout(90)
class ParticipantePedidosConcorrenciaIT {

    private static final ZoneId ZONA = ZoneId.of("America/Recife");
    private static final int QUANTIDADE_TENTATIVAS = 4;

    @Autowired private VisitaParticipanteService visitasParticipante;
    @Autowired private SolicitacaoRetiradaService pedidosRetirada;
    @Autowired private RetiradaParticipanteService retiradas;
    @Autowired private EstudoService estudos;
    @Autowired private EntityManager entidades;
    @Autowired private PlatformTransactionManager gerenteDeTransacao;

    private TransactionTemplate transacao;
    private CenarioIds ids;
    private UsuarioAutenticado autenticado;
    private UsuarioAutenticado autenticadoCoordenador;
    private UsuarioAutenticado autenticadoPesquisador;
    private ExecutorService executor;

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

            VisitaAgendada visita = new VisitaAgendada(
                    participacao,
                    prevista,
                    hoje.plusDays(2).atTime(14, 0).atZone(ZONA).toInstant());
            entidades.persist(visita);
            ids.visitaId = visita.getId();
            autenticado = new UsuarioAutenticado(participante);
            autenticadoCoordenador = new UsuarioAutenticado(coordenador);
            autenticadoPesquisador = new UsuarioAutenticado(pesquisador);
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
     * Verifica o cenário de bloqueio Do Estudo Permite Somente Um Pedido Simultaneo e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @Test
    void bloqueioDoEstudoPermiteSomenteUmPedidoSimultaneo() throws Exception {
        Instant dataDesejada = LocalDate.now(ZONA).plusDays(3)
                .atTime(14, 0).atZone(ZONA).toInstant();
        CyclicBarrier barreira = new CyclicBarrier(QUANTIDADE_TENTATIVAS);
        executor = Executors.newFixedThreadPool(QUANTIDADE_TENTATIVAS);
        List<Future<?>> tentativas = new ArrayList<>();
        for (int indice = 0; indice < QUANTIDADE_TENTATIVAS; indice++) {
            tentativas.add(executor.submit(() -> {
                barreira.await(30, TimeUnit.SECONDS);
                visitasParticipante.pedirReagendamento(
                        ids.visitaId,
                        new PedidoReagendamentoEntrada(dataDesejada, null),
                        autenticado);
                return null;
            }));
        }

        int sucessos = 0;
        int conflitos = 0;
        List<Throwable> inesperados = new ArrayList<>();
        try {
            for (Future<?> tentativa : tentativas) {
                try {
                    tentativa.get(60, TimeUnit.SECONDS);
                    sucessos++;
                } catch (ExecutionException erro) {
                    Throwable causa = erro.getCause();
                    if (causa instanceof ConflitoException conflito
                            && "SOLICITACAO_JA_PENDENTE".equals(conflito.getCodigo())) {
                        conflitos++;
                    } else {
                        inesperados.add(causa);
                    }
                }
            }
        } finally {
            encerrarExecutor();
        }

        assertThat(inesperados).isEmpty();
        assertThat(sucessos).isEqualTo(1);
        assertThat(conflitos).isEqualTo(3);

        List<Long> contagens = transacao.execute(status -> List.of(
                entidades.createQuery(
                                "select count(s) from SolicitacaoReagendamento s "
                                        + "where s.visitaAgendada.id = :visitaId",
                                Long.class)
                        .setParameter("visitaId", ids.visitaId)
                        .getSingleResult(),
                entidades.createQuery(
                                "select count(s) from SolicitacaoReagendamento s "
                                        + "where s.visitaAgendada.id = :visitaId "
                                        + "and s.situacao = :situacao",
                                Long.class)
                        .setParameter("visitaId", ids.visitaId)
                        .setParameter("situacao", SituacaoSolicitacao.PENDENTE)
                        .getSingleResult()));
        assertThat(contagens).containsExactly(1L, 1L);
    }

    /**
     * Verifica o cenário de bloqueio Do Estudo Permite Somente Um Pedido De Retirada Simultaneo e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @Test
    void bloqueioDoEstudoPermiteSomenteUmPedidoDeRetiradaSimultaneo() throws Exception {
        CyclicBarrier barreira = new CyclicBarrier(QUANTIDADE_TENTATIVAS);
        executor = Executors.newFixedThreadPool(QUANTIDADE_TENTATIVAS);
        List<Future<?>> tentativas = new ArrayList<>();
        for (int indice = 0; indice < QUANTIDADE_TENTATIVAS; indice++) {
            tentativas.add(executor.submit(() -> {
                barreira.await(30, TimeUnit.SECONDS);
                pedidosRetirada.pedir(
                        ids.estudoId, new PedidoRetiradaEntrada(null), autenticado);
                return null;
            }));
        }

        int sucessos = 0;
        int conflitos = 0;
        List<Throwable> inesperados = new ArrayList<>();
        try {
            for (Future<?> tentativa : tentativas) {
                try {
                    tentativa.get(60, TimeUnit.SECONDS);
                    sucessos++;
                } catch (ExecutionException erro) {
                    Throwable causa = erro.getCause();
                    if (causa instanceof ConflitoException conflito
                            && "SOLICITACAO_JA_PENDENTE".equals(conflito.getCodigo())) {
                        conflitos++;
                    } else {
                        inesperados.add(causa);
                    }
                }
            }
        } finally {
            encerrarExecutor();
        }

        assertThat(inesperados).isEmpty();
        assertThat(sucessos).isEqualTo(1);
        assertThat(conflitos).isEqualTo(QUANTIDADE_TENTATIVAS - 1);
        List<Long> contagens = transacao.execute(status -> List.of(
                entidades.createQuery(
                                "select count(s) from SolicitacaoRetirada s "
                                        + "where s.participacao.id = :participacaoId",
                                Long.class)
                        .setParameter("participacaoId", ids.participacaoId)
                        .getSingleResult(),
                entidades.createQuery(
                                "select count(s) from SolicitacaoRetirada s "
                                        + "where s.participacao.id = :participacaoId "
                                        + "and s.situacao = :situacao",
                                Long.class)
                        .setParameter("participacaoId", ids.participacaoId)
                        .setParameter("situacao", SituacaoSolicitacao.PENDENTE)
                        .getSingleResult()));
        assertThat(contagens).containsExactly(1L, 1L);
    }

    /**
     * Verifica o cenário de somente Uma Conclusao Simultanea Efetiva Retirada e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @Test
    void somenteUmaConclusaoSimultaneaEfetivaRetirada() throws Exception {
        Long pedidoId = pedidosRetirada.pedir(
                ids.estudoId, new PedidoRetiradaEntrada("Retirada voluntária"), autenticado)
                .id();
        CyclicBarrier barreira = new CyclicBarrier(2);
        executor = Executors.newFixedThreadPool(2);
        List<Future<String>> tentativas = new ArrayList<>();
        List<String> resultados = new ArrayList<>();
        try {
            for (int indice = 0; indice < 2; indice++) {
                tentativas.add(executor.submit(() -> {
                    barreira.await(30, TimeUnit.SECONDS);
                    try {
                        return retiradas.concluirSolicitacao(
                                ids.estudoId, pedidoId, autenticadoCoordenador)
                                .situacao().name();
                    } catch (RegraNegocioException erro) {
                        return erro.getCodigo();
                    }
                }));
            }
            for (Future<String> tentativa : tentativas) {
                resultados.add(tentativa.get(60, TimeUnit.SECONDS));
            }
        } finally {
            encerrarExecutor();
        }

        assertThat(resultados).containsExactlyInAnyOrder(
                "CONCLUIDA", "SOLICITACAO_NAO_PENDENTE");

        transacao.executeWithoutResult(status -> {
            SolicitacaoRetirada pedido = entidades.find(SolicitacaoRetirada.class, pedidoId);
            Participacao participacao = entidades.find(Participacao.class, ids.participacaoId);
            VisitaAgendada visita = entidades.find(VisitaAgendada.class, ids.visitaId);

            assertThat(pedido.getSituacao()).isEqualTo(SituacaoSolicitacao.CONCLUIDA);
            assertThat(pedido.getRespondidaPor().getId()).isEqualTo(ids.coordenadorId);
            assertThat(pedido.getEncerradaEm()).isNotNull();
            assertThat(participacao.getSituacao()).isEqualTo(SituacaoParticipacao.RETIRADA);
            assertThat(participacao.getMotivoRetirada()).isEqualTo("Retirada voluntária");
            assertThat(participacao.getRetiradaPor().getId()).isEqualTo(ids.coordenadorId);
            assertThat(participacao.getDataRetirada()).isEqualTo(pedido.getEncerradaEm());
            assertThat(visita.getSituacao()).isEqualTo(SituacaoVisita.CANCELADA);
            assertThat(visita.getMotivo()).isEqualTo("Retirada do participante");
            assertThat(visita.getRegistradoPor().getId()).isEqualTo(ids.coordenadorId);
            assertThat(visita.getRegistradoEm()).isEqualTo(pedido.getEncerradaEm());

            Long total = entidades.createQuery(
                            "select count(s) from SolicitacaoRetirada s "
                                    + "where s.participacao.id = :participacaoId",
                            Long.class)
                    .setParameter("participacaoId", ids.participacaoId)
                    .getSingleResult();
            assertThat(total).isEqualTo(1L);
        });
    }

    /**
     * Verifica o cenário de pedido E Retirada Direta Simultaneos Nao Deixam Pedido Pendente Em Participacao Retirada e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @Test
    void pedidoERetiradaDiretaSimultaneosNaoDeixamPedidoPendenteEmParticipacaoRetirada()
            throws Exception {
        CyclicBarrier barreira = new CyclicBarrier(2);
        executor = Executors.newFixedThreadPool(2);
        Future<?> pedido = executor.submit(() -> {
            barreira.await(30, TimeUnit.SECONDS);
            pedidosRetirada.pedir(
                    ids.estudoId, new PedidoRetiradaEntrada(null), autenticado);
            return null;
        });
        Future<?> retirada = executor.submit(() -> {
            barreira.await(30, TimeUnit.SECONDS);
            retiradas.registrar(
                    ids.estudoId,
                    ids.participacaoId,
                    new RetiradaEntrada("Retirada direta"),
                    autenticadoCoordenador);
            return null;
        });

        List<Throwable> inesperados = new ArrayList<>();
        try {
            // a retirada direta sempre conclui; o pedido é aceito (e concluído por ela)
            // ou rejeitado com PARTICIPACAO_INVALIDA, conforme a ordem em que o bloqueio é obtido
            retirada.get(60, TimeUnit.SECONDS);
            try {
                pedido.get(60, TimeUnit.SECONDS);
            } catch (ExecutionException erro) {
                if (!(erro.getCause() instanceof RegraNegocioException regra)
                        || !"PARTICIPACAO_INVALIDA".equals(regra.getCodigo())) {
                    inesperados.add(erro.getCause());
                }
            }
        } finally {
            encerrarExecutor();
        }

        assertThat(inesperados).isEmpty();
        Long pendentes = transacao.execute(status -> entidades.createQuery(
                        "select count(s) from SolicitacaoRetirada s "
                                + "where s.participacao.id = :participacaoId "
                                + "and s.situacao = :situacao",
                        Long.class)
                .setParameter("participacaoId", ids.participacaoId)
                .setParameter("situacao", SituacaoSolicitacao.PENDENTE)
                .getSingleResult());
        SituacaoParticipacao situacao = transacao.execute(status ->
                entidades.find(Participacao.class, ids.participacaoId).getSituacao());
        assertThat(pendentes).isZero();
        assertThat(situacao).isEqualTo(SituacaoParticipacao.RETIRADA);
    }

    /**
     * Verifica o cenário de pedido De Retirada Concorrente Com Encerramento Nao Deixa Pedido Em Estudo Encerrado e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @Test
    void pedidoDeRetiradaConcorrenteComEncerramentoNaoDeixaPedidoEmEstudoEncerrado()
            throws Exception {
        transacao.executeWithoutResult(status -> {
            Estudo estudo = entidades.find(Estudo.class, ids.estudoId);
            ReflectionTestUtils.setField(estudo, "estado", EstadoEstudo.EXECUCAO);
            VisitaAgendada visita = entidades.find(VisitaAgendada.class, ids.visitaId);
            Usuario coordenador = entidades.find(Usuario.class, ids.coordenadorId);
            visita.registrarSituacao(
                    SituacaoVisita.CANCELADA,
                    "Cancelada para o teste de concorrência",
                    coordenador,
                    Instant.now());
        });

        CyclicBarrier barreira = new CyclicBarrier(2);
        executor = Executors.newFixedThreadPool(2);
        Future<String> pedido = executor.submit(() -> {
            barreira.await(30, TimeUnit.SECONDS);
            try {
                pedidosRetirada.pedir(
                        ids.estudoId,
                        new PedidoRetiradaEntrada("Pedido concorrente"),
                        autenticado);
                return "PEDIDO_CRIADO";
            } catch (RegraNegocioException erro) {
                if ("ESTADO_ESTUDO_INVALIDO".equals(erro.getCodigo())) {
                    return "PEDIDO_REJEITADO";
                }
                throw erro;
            }
        });
        Future<String> encerramento = executor.submit(() -> {
            barreira.await(30, TimeUnit.SECONDS);
            try {
                estudos.alterarEstado(
                        ids.estudoId,
                        new AlteracaoEstadoEntrada(EstadoEstudo.ENCERRADO, null),
                        autenticadoPesquisador);
                return "ESTUDO_ENCERRADO";
            } catch (RegraNegocioException erro) {
                if ("SOLICITACOES_PENDENTES".equals(erro.getCodigo())) {
                    return "ENCERRAMENTO_BLOQUEADO";
                }
                throw erro;
            }
        });

        String resultadoPedido;
        String resultadoEncerramento;
        try {
            resultadoPedido = pedido.get(60, TimeUnit.SECONDS);
            resultadoEncerramento = encerramento.get(60, TimeUnit.SECONDS);
        } finally {
            encerrarExecutor();
        }

        assertThat(
                ("PEDIDO_CRIADO".equals(resultadoPedido)
                        && "ENCERRAMENTO_BLOQUEADO".equals(resultadoEncerramento))
                        || ("PEDIDO_REJEITADO".equals(resultadoPedido)
                        && "ESTUDO_ENCERRADO".equals(resultadoEncerramento)))
                .isTrue();

        EstadoEContagem estadoFinal = transacao.execute(status -> {
            Estudo estudo = entidades.find(Estudo.class, ids.estudoId);
            Long pedidosPendentes = entidades.createQuery(
                            "select count(s) from SolicitacaoRetirada s "
                                    + "where s.participacao.estudo.id = :estudoId "
                                    + "and s.situacao = :situacao",
                            Long.class)
                    .setParameter("estudoId", ids.estudoId)
                    .setParameter("situacao", SituacaoSolicitacao.PENDENTE)
                    .getSingleResult();
            return new EstadoEContagem(estudo.getEstado(), pedidosPendentes);
        });
        if (estadoFinal.estado() == EstadoEstudo.ENCERRADO) {
            assertThat(estadoFinal.pedidosPendentes()).isZero();
        } else {
            assertThat(estadoFinal.estado()).isEqualTo(EstadoEstudo.EXECUCAO);
            assertThat(estadoFinal.pedidosPendentes()).isEqualTo(1L);
        }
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
     * @author Georis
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
    }

    /**
     * Agrupa verificações automatizadas de estado e contagem.
     *
     * @param estado valor de estado
     * @param pedidosPendentes valor de pedidos pendentes
     *
     * @author Georis
     * @version 2.0
     * @since 28/11/2026
     */
    private record EstadoEContagem(EstadoEstudo estado, Long pedidosPendentes) {
    }
}
