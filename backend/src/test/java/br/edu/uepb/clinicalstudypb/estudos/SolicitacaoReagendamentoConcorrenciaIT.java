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
     * Prepara os dados, usuários e vínculos necessários ao cenário de teste.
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
     * Encerra o executor e remove os registros criados pelo teste.
     *
     * @throws InterruptedException se a thread for interrompida durante a espera pelo encerramento do executor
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
     * Somente uma aprovação simultânea altera a visita.
     *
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
     * Aprovação e recusa simultâneas não sobrescrevem resposta.
     *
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
     * Preserva o estado final quando a resposta ao pedido concorre com a retirada.
     *
     * @param aprovar indica se a operação concorrente deve aprovar ou recusar o pedido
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
     * Aprova o pedido de reagendamento do cenário e devolve a situação resultante.
     *
     * @param data data e hora aprovadas para a visita reagendada
     * @return situação retornada após a tentativa concorrente de aprovação
     * @since 2.0
     */
    private String aprovar(Instant data) {
        return reagendamentos.aprovar(ids.estudoId, ids.pedidoId,
                new AprovacaoReagendamentoEntrada(data), autenticado).situacao().name();
    }

    /**
     * Recusa o pedido de reagendamento do cenário e devolve a situação resultante.
     *
     * @return situação retornada após a tentativa concorrente de recusa
     * @since 2.0
     */
    private String recusar() {
        return reagendamentos.recusar(ids.estudoId, ids.pedidoId,
                new RecusaReagendamentoEntrada("Sem disponibilidade"), autenticado).situacao().name();
    }

    // Cada chamada ocorre em uma thread própria e usa a transação do serviço.
    /**
     * Sincroniza e executa duas operações concorrentes, devolvendo os resultados de ambas.
     *
     * @param primeira primeira operação submetida à disputa concorrente
     * @param segunda segunda operação submetida à disputa concorrente
     * @return resultados das operações submetidas à disputa concorrente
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
     * Aguarda a barreira e executa a operação concorrente, devolvendo o código da regra de negócio quando lançada.
     *
     * @param barreira barreira usada para iniciar as operações concorrentes juntas
     * @param operacao operação executada pela thread concorrente
     * @return valor devolvido pela operação concorrente ou código da {@link RegraNegocioException} capturada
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
     * Verifica a situação persistida do pedido de reagendamento após as operações concorrentes.
     *
     * @param situacao situação esperada para a solicitação de reagendamento
     * @return pedido persistido após a transição para a situação informada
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
     * Verifica a data, a situação e a confirmação de presença persistidas na visita.
     *
     * @param pedido solicitação de reagendamento cuja visita será conferida
     * @param data data e hora esperadas para a visita
     * @param situacao situação esperada para a visita
     * @param presenca instante em que a presença foi confirmada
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
     * Remove do banco a conta identificada, quando o identificador está disponível.
     *
     * @param usuarioId identificador da conta a remover do banco de teste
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
     * Interrompe o executor de operações concorrentes e aguarda seu encerramento.
     *
     * @throws InterruptedException se a thread for interrompida durante a espera pelo encerramento do executor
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
     * Armazena os identificadores do estudo, do coordenador, da participação, da visita e do pedido concorrente.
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
