package br.edu.uepb.clinicalstudypb.estudos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.UsuarioAutenticado;
import br.edu.uepb.clinicalstudypb.estudos.api.AprovacaoReagendamentoEntrada;
import br.edu.uepb.clinicalstudypb.estudos.api.PedidoReagendamentoEntrada;
import br.edu.uepb.clinicalstudypb.estudos.api.RecusaReagendamentoEntrada;
import br.edu.uepb.clinicalstudypb.estudos.api.SolicitacaoReagendamentoResposta;
import br.edu.uepb.clinicalstudypb.estudos.repository.SolicitacaoReagendamentoRepository;
import br.edu.uepb.clinicalstudypb.estudos.repository.VisitaAgendadaRepository;
import br.edu.uepb.clinicalstudypb.estudos.service.ParticipanteConsultaService;
import br.edu.uepb.clinicalstudypb.estudos.service.SolicitacaoReagendamentoService;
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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

// <-------------------PERSISTÊNCIA DA RESPOSTA AO REAGENDAMENTO------------------->
/**
 * Confere as consultas e os efeitos das respostas aos pedidos no PostgreSQL real.
 *
 * @author Luiz
 * @version 2.0
 * @since 28/11/2026
 */
@SpringBootTest
@Transactional
@EnabledIfEnvironmentVariable(named = "CLINICALSTUDYPB_TEST_DB_URL", matches = ".+")
class SolicitacaoReagendamentoPersistenciaIT {

    private static final ZoneId ZONA = ZoneId.of("America/Recife");

    @Autowired private SolicitacaoReagendamentoService respostas;
    @Autowired private VisitaParticipanteService visitasParticipante;
    @Autowired private ParticipanteConsultaService consultasParticipante;
    @Autowired private SolicitacaoReagendamentoRepository pedidos;
    @Autowired private VisitaAgendadaRepository visitas;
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
     * Aprovação persiste nova data na mesma visita e limpa confirmação.
     *
     * @since 2.0
     */
    @Test
    void aprovacaoPersisteNovaDataNaMesmaVisitaELimpaConfirmacao() {
        Cenario cenario = criarCenario();
        Long pedidoId = pedir(cenario);
        Instant original = cenario.visita().getDataHora();
        Instant aprovada = original.plusSeconds(7200);
        Long visitaId = cenario.visita().getId();

        var resposta = respostas.aprovar(cenario.estudo().getId(), pedidoId,
                new AprovacaoReagendamentoEntrada(aprovada), coordenador(cenario));
        recarregar();

        SolicitacaoReagendamento pedido = pedidos.findById(pedidoId).orElseThrow();
        VisitaAgendada visita = visitas.findById(visitaId).orElseThrow();
        assertThat(pedido.getSituacao()).isEqualTo(SituacaoSolicitacao.APROVADA);
        assertThat(pedido.getVisitaAgendada().getId()).isEqualTo(visitaId);
        assertThat(pedido.getDataHoraOriginal()).isEqualTo(original);
        assertThat(pedido.getDataHoraDesejada()).isEqualTo(original.plusSeconds(3600));
        assertThat(pedido.getDataHoraAprovada()).isEqualTo(aprovada);
        assertThat(pedido.getJustificativaRecusa()).isNull();
        assertThat(pedido.getRespondidaPor().getId()).isEqualTo(cenario.coordenador().getId());
        assertThat(pedido.getEncerradaEm()).isNotNull();
        assertThat(resposta.situacao()).isEqualTo(SituacaoSolicitacao.APROVADA);
        assertThat(visita.getDataHora()).isEqualTo(aprovada);
        assertThat(visita.getSituacao()).isEqualTo(SituacaoVisita.AGENDADA);
        assertThat(visita.getPresencaConfirmadaEm()).isNull();
        assertThat(visitas.findByParticipacao_IdOrderByDataHoraAsc(cenario.participacao().getId()))
                .extracting(VisitaAgendada::getId).containsExactly(visitaId);
        assertThat(pedidos.buscarPendentePorVisita(visitaId)).isEmpty();

        var proxima = consultasParticipante.listarProximasVisitas(
                cenario.estudo().getId(), participante(cenario)).getFirst();
        assertThat(proxima.visitaAgendadaId()).isEqualTo(visitaId);
        assertThat(proxima.dataHora()).isEqualTo(aprovada);
        assertThat(proxima.presencaConfirmadaEm()).isNull();
        assertThat(proxima.solicitacoesReagendamento()).hasSize(1);
        var pedidoApp = proxima.solicitacoesReagendamento().getFirst();
        assertThat(pedidoApp.id()).isEqualTo(pedidoId);
        assertThat(pedidoApp.situacao()).isEqualTo(SituacaoSolicitacao.APROVADA);
        assertThat(pedidoApp.dataHoraAprovada()).isEqualTo(aprovada);
        assertThat(pedidoApp.encerradaEm()).isNotNull();
    }

    /**
     * Recusa persiste justificativa e mantém visita e confirmação.
     *
     * @since 2.0
     */
    @Test
    void recusaPersisteJustificativaEMantemVisitaEConfirmacao() {
        Cenario cenario = criarCenario();
        Long pedidoId = pedir(cenario);
        Long visitaId = cenario.visita().getId();
        Instant original = cenario.visita().getDataHora();
        Instant confirmacao = cenario.visita().getPresencaConfirmadaEm();

        respostas.recusar(cenario.estudo().getId(), pedidoId,
                new RecusaReagendamentoEntrada("  Sem disponibilidade  "), coordenador(cenario));
        recarregar();

        SolicitacaoReagendamento pedido = pedidos.findById(pedidoId).orElseThrow();
        VisitaAgendada visita = visitas.findById(visitaId).orElseThrow();
        assertThat(pedido.getSituacao()).isEqualTo(SituacaoSolicitacao.RECUSADA);
        assertThat(pedido.getJustificativaRecusa()).isEqualTo("Sem disponibilidade");
        assertThat(pedido.getRespondidaPor().getId()).isEqualTo(cenario.coordenador().getId());
        assertThat(pedido.getEncerradaEm()).isNotNull();
        assertThat(pedido.getDataHoraAprovada()).isNull();
        assertThat(pedido.getDataHoraOriginal()).isEqualTo(original);
        assertThat(pedido.getDataHoraDesejada()).isEqualTo(original.plusSeconds(3600));
        assertThat(visita.getDataHora()).isEqualTo(original);
        assertThat(visita.getSituacao()).isEqualTo(SituacaoVisita.AGENDADA);
        assertThat(visita.getPresencaConfirmadaEm()).isEqualTo(confirmacao);
        assertThat(pedidos.buscarPendentePorVisita(visitaId)).isEmpty();

        var proxima = consultasParticipante.listarProximasVisitas(
                cenario.estudo().getId(), participante(cenario)).getFirst();
        assertThat(proxima.dataHora()).isEqualTo(original);
        assertThat(proxima.presencaConfirmadaEm()).isEqualTo(confirmacao);
        assertThat(proxima.solicitacoesReagendamento()).hasSize(1);
        var pedidoApp = proxima.solicitacoesReagendamento().getFirst();
        assertThat(pedidoApp.id()).isEqualTo(pedidoId);
        assertThat(pedidoApp.situacao()).isEqualTo(SituacaoSolicitacao.RECUSADA);
        assertThat(pedidoApp.justificativaRecusa()).isEqualTo("Sem disponibilidade");
    }

    /**
     * Resposta permite novo pedido para mesma visita.
     *
     * @param aprovar indica se a operação concorrente deve aprovar ou recusar o pedido
     * @since 2.0
     */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void respostaPermiteNovoPedidoParaMesmaVisita(boolean aprovar) {
        Cenario cenario = criarCenario();
        Long primeiroId = pedir(cenario);
        Long estudoId = cenario.estudo().getId();
        Long visitaId = cenario.visita().getId();
        Instant original = cenario.visita().getDataHora();
        Instant novaData = original.plusSeconds(7200);

        if (aprovar) {
            respostas.aprovar(estudoId, primeiroId,
                    new AprovacaoReagendamentoEntrada(novaData), coordenador(cenario));
        } else {
            respostas.recusar(estudoId, primeiroId,
                    new RecusaReagendamentoEntrada("Sem disponibilidade"), coordenador(cenario));
        }
        recarregar();

        var novo = visitasParticipante.pedirReagendamento(visitaId,
                new PedidoReagendamentoEntrada(original.plusSeconds(10800), null),
                participante(cenario));
        recarregar();

        assertThat(novo.id()).isNotEqualTo(primeiroId);
        assertThat(novo.dataHoraOriginal()).isEqualTo(aprovar ? novaData : original);
        assertThat(pedidos.buscarPendentePorVisita(visitaId).orElseThrow().getId())
                .isEqualTo(novo.id());
        assertThat(pedidos.findByVisitaAgendadaIdInOrderBySolicitadaEmDescIdDesc(List.of(visitaId)))
                .extracting(SolicitacaoReagendamento::getSituacao)
                .containsExactly(SituacaoSolicitacao.PENDENTE,
                        aprovar ? SituacaoSolicitacao.APROVADA : SituacaoSolicitacao.RECUSADA);
    }

    /**
     * Listagem filtra ordena e isola estudos no banco.
     *
     * @since 2.0
     */
    @Test
    void listagemFiltraOrdenaEIsolaEstudosNoBanco() {
        Cenario cenario = criarCenario();
        Cenario outro = criarCenario();
        Instant agora = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        Instant desejada = cenario.visita().getDataHora().plusSeconds(3600);

        SolicitacaoReagendamento antiga = new SolicitacaoReagendamento(
                cenario.visita(), desejada, null, agora.minusSeconds(7200));
        antiga.recusar(cenario.coordenador(), "Sem disponibilidade", agora.minusSeconds(7000));
        entidades.persist(antiga);

        SolicitacaoReagendamento recente = new SolicitacaoReagendamento(
                cenario.visita(), desejada, null, agora.minusSeconds(3600));
        recente.recusar(cenario.coordenador(), "Sem disponibilidade", agora.minusSeconds(1800));
        entidades.persist(recente);

        SolicitacaoReagendamento pendente = new SolicitacaoReagendamento(
                cenario.visita(), desejada, null, agora.minusSeconds(3600));
        entidades.persist(pendente);
        entidades.persist(new SolicitacaoReagendamento(outro.visita(),
                outro.visita().getDataHora().plusSeconds(3600), null, agora));
        recarregar();

        Long estudoId = cenario.estudo().getId();
        var lista = respostas.listar(estudoId, null, coordenador(cenario));
        // A data empatada é desempatada pelo ID decrescente.
        assertThat(lista).extracting(SolicitacaoReagendamentoResposta::id)
                .containsExactly(pendente.getId(), recente.getId(), antiga.getId());
        assertThat(lista.getFirst().participanteId()).isEqualTo(cenario.participante().getId());
        assertThat(lista.getFirst().visitaNome()).isEqualTo("Visita inicial");
        assertThat(respostas.listar(estudoId, SituacaoSolicitacao.RECUSADA, coordenador(cenario)))
                .extracting(SolicitacaoReagendamentoResposta::id)
                .containsExactly(recente.getId(), antiga.getId());
        assertThat(respostas.listar(estudoId, SituacaoSolicitacao.PENDENTE, coordenador(cenario)))
                .extracting(SolicitacaoReagendamentoResposta::id).containsExactly(pendente.getId());
        assertThat(respostas.listar(estudoId, SituacaoSolicitacao.APROVADA, coordenador(cenario)))
                .isEmpty();
    }

    /**
     * Rejeita resposta ao pedido de outro estudo.
     *
     * @param aprovar indica se a operação concorrente deve aprovar ou recusar o pedido
     * @since 2.0
     */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void rejeitaRespostaAoPedidoDeOutroEstudo(boolean aprovar) {
        Cenario cenario = criarCenario();
        Cenario outro = criarCenario();
        Long pedidoId = pedir(outro);
        Long estudoId = cenario.estudo().getId();

        assertThatThrownBy(() -> {
            if (aprovar) {
                respostas.aprovar(estudoId, pedidoId,
                        new AprovacaoReagendamentoEntrada(outro.visita().getDataHora()),
                        coordenador(cenario));
            } else {
                respostas.recusar(estudoId, pedidoId,
                        new RecusaReagendamentoEntrada("Sem disponibilidade"), coordenador(cenario));
            }
        }).isInstanceOfSatisfying(ResponseStatusException.class,
                erro -> assertThat(erro.getStatusCode().value()).isEqualTo(404));

        assertThat(pedidos.findById(pedidoId).orElseThrow().getSituacao())
                .isEqualTo(SituacaoSolicitacao.PENDENTE);
    }

    /**
     * Impede que coordenador sem vínculo consulte os pedidos do estudo.
     *
     * @since 2.0
     */
    @Test
    void coordenadorSemVinculoNaoConsultaPedidosDoEstudo() {
        Cenario cenario = criarCenario();
        Cenario outro = criarCenario();
        pedir(cenario);

        assertThatThrownBy(() -> respostas.listar(
                cenario.estudo().getId(), null, coordenador(outro)))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        erro -> assertThat(erro.getStatusCode().value()).isEqualTo(404));
    }

    /**
     * Listagem ignora pedido com protocolo de outro estudo.
     *
     * @since 2.0
     */
    @Test
    void listagemIgnoraPedidoComProtocoloDeOutroEstudo() {
        Cenario cenario = criarCenario();
        Long validoId = pedir(cenario);
        Long invalidoId = criarPedidoComProtocoloDeOutroEstudo(cenario);

        Long estudoId = cenario.estudo().getId();
        assertThat(pedidos.findById(invalidoId)).isPresent();
        assertThat(respostas.listar(estudoId, null, coordenador(cenario)))
                .extracting(SolicitacaoReagendamentoResposta::id)
                .containsExactly(validoId);
        assertThat(respostas.listar(estudoId, SituacaoSolicitacao.PENDENTE, coordenador(cenario)))
                .extracting(SolicitacaoReagendamentoResposta::id)
                .containsExactly(validoId);
    }

    /**
     * Rejeita resposta ao pedido com protocolo de outro estudo.
     *
     * @param aprovar indica se a operação concorrente deve aprovar ou recusar o pedido
     * @since 2.0
     */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void rejeitaRespostaAoPedidoComProtocoloDeOutroEstudo(boolean aprovar) {
        Cenario cenario = criarCenario();
        Long pedidoId = criarPedidoComProtocoloDeOutroEstudo(cenario);
        SolicitacaoReagendamento pedido = pedidos.findById(pedidoId).orElseThrow();
        Long visitaId = pedido.getVisitaAgendada().getId();
        Long previstaId = pedido.getVisitaAgendada().getVisitaPrevista().getId();
        Instant original = pedido.getDataHoraOriginal();
        Instant desejada = pedido.getDataHoraDesejada();
        Instant confirmacao = pedido.getVisitaAgendada().getPresencaConfirmadaEm();
        recarregar();

        assertThatThrownBy(() -> {
            if (aprovar) {
                respostas.aprovar(cenario.estudo().getId(), pedidoId,
                        new AprovacaoReagendamentoEntrada(original.plusSeconds(7200)),
                        coordenador(cenario));
            } else {
                respostas.recusar(cenario.estudo().getId(), pedidoId,
                        new RecusaReagendamentoEntrada("Sem disponibilidade"), coordenador(cenario));
            }
        }).isInstanceOfSatisfying(ResponseStatusException.class,
                erro -> assertThat(erro.getStatusCode().value()).isEqualTo(404));

        recarregar();

        SolicitacaoReagendamento persistido = pedidos.findById(pedidoId).orElseThrow();
        VisitaAgendada visita = visitas.findById(visitaId).orElseThrow();
        assertThat(persistido.getSituacao()).isEqualTo(SituacaoSolicitacao.PENDENTE);
        assertThat(persistido.getRespondidaPor()).isNull();
        assertThat(persistido.getEncerradaEm()).isNull();
        assertThat(persistido.getDataHoraAprovada()).isNull();
        assertThat(persistido.getJustificativaRecusa()).isNull();
        assertThat(persistido.getDataHoraOriginal()).isEqualTo(original);
        assertThat(persistido.getDataHoraDesejada()).isEqualTo(desejada);
        assertThat(persistido.getVisitaAgendada().getId()).isEqualTo(visitaId);
        assertThat(visita.getVisitaPrevista().getId()).isEqualTo(previstaId);
        assertThat(visita.getDataHora()).isEqualTo(original);
        assertThat(visita.getSituacao()).isEqualTo(SituacaoVisita.AGENDADA);
        assertThat(visita.getPresencaConfirmadaEm()).isEqualTo(confirmacao);
    }

    /**
     * Retorna lista vazia quando o filtro não corresponde a pedidos de reagendamento.
     *
     * @since 2.0
     */
    @Test
    void filtroConcluidaRetornaListaVazia() {
        Cenario cenario = criarCenario();
        pedir(cenario);

        assertThat(respostas.listar(cenario.estudo().getId(),
                SituacaoSolicitacao.CONCLUIDA, coordenador(cenario))).isEmpty();
    }

    // <-------------------MÉTODOS AUXILIARES------------------->

    /**
     * Cria solicitação de reagendamento associada a um protocolo pertencente a outro estudo.
     *
     * @param cenario dados preparados para o cenário de persistência
     * @return identificador do pedido criado com protocolo de outro estudo
     * @since 2.0
     */
    private Long criarPedidoComProtocoloDeOutroEstudo(Cenario cenario) {
        Cenario outro = criarCenario();

        // As chaves estrangeiras permitem o vínculo cruzado; não usamos a API
        // de agendamento, que já valida o protocolo do estudo.
        Participacao participacao = entidades.getReference(
                Participacao.class, cenario.participacao().getId());
        VisitaPrevista prevista = outro.visita().getVisitaPrevista();
        Instant original = cenario.visita().getDataHora();
        VisitaAgendada visita = new VisitaAgendada(participacao, prevista, original);
        visita.confirmarPresenca(Instant.now().truncatedTo(ChronoUnit.SECONDS));
        entidades.persist(visita);

        SolicitacaoReagendamento pedido = new SolicitacaoReagendamento(
                visita, original.plusSeconds(3600), null, Instant.now());
        entidades.persist(pedido);
        recarregar();

        return pedido.getId();
    }

    /**
     * Registra pedido de reagendamento para a visita do cenário e devolve seu identificador.
     *
     * @param cenario dados preparados para o cenário de persistência
     * @return identificador do pedido de reagendamento persistido
     * @since 2.0
     */
    private Long pedir(Cenario cenario) {
        recarregar();
        Long id = visitasParticipante.pedirReagendamento(cenario.visita().getId(),
                new PedidoReagendamentoEntrada(cenario.visita().getDataHora().plusSeconds(3600),
                        "Conflito de horário"), participante(cenario)).id();
        recarregar();
        return id;
    }

    /**
     * Sincroniza as alterações e limpa o contexto de persistência para recarregar os registros.
     *
     * @since 2.0
     */
    private void recarregar() {
        entidades.flush();
        entidades.clear();
    }

    /**
     * Cria a identidade autenticada do coordenador vinculado ao cenário.
     *
     * @param cenario dados preparados para o cenário de persistência
     * @return identidade autenticada do coordenador do cenário
     * @since 2.0
     */
    private UsuarioAutenticado coordenador(Cenario cenario) {
        return new UsuarioAutenticado(cenario.coordenador());
    }

    /**
     * Cria a identidade autenticada do participante vinculado ao cenário.
     *
     * @param cenario dados preparados para o cenário de persistência
     * @return identidade autenticada do participante do cenário
     * @since 2.0
     */
    private UsuarioAutenticado participante(Cenario cenario) {
        return new UsuarioAutenticado(cenario.participante());
    }

    /**
     * Cria os usuários e registros necessários para o cenário de persistência.
     *
     * @return cenário persistido com estudo, contas vinculadas, participação e visita
     * @since 2.0
     */
    private Cenario criarCenario() {
        LocalDate hoje = LocalDate.now(ZONA);
        Usuario pesquisador = conta(PerfilUsuario.PESQUISADOR);
        Usuario coordenador = conta(PerfilUsuario.COORDENADOR);
        Usuario participante = conta(PerfilUsuario.PARTICIPANTE);

        Estudo estudo = new Estudo("Estudo de reagendamento", "Objetivo fictício",
                pesquisador, hoje.minusDays(10), hoje.plusDays(90), 20);
        ReflectionTestUtils.setField(estudo, "estado", EstadoEstudo.RECRUTAMENTO);
        estudo.atribuirCoordenador(coordenador);
        entidades.persist(estudo);

        Protocolo protocolo = new Protocolo(estudo, false);
        entidades.persist(protocolo);
        VisitaPrevista prevista = new VisitaPrevista(protocolo, "Visita inicial", null, 1);
        entidades.persist(prevista);

        Participacao participacao = new Participacao(estudo, participante, Instant.now());
        entidades.persist(participacao);
        VisitaAgendada visita = new VisitaAgendada(participacao, prevista,
                hoje.plusDays(2).atTime(14, 0).atZone(ZONA).toInstant());
        visita.confirmarPresenca(Instant.now().truncatedTo(ChronoUnit.SECONDS));
        entidades.persist(visita);
        entidades.flush();

        return new Cenario(estudo, coordenador, participante, participacao, visita);
    }

    /**
     * Cria uma conta de teste com o perfil informado.
     *
     * @param perfil perfil atribuído à conta usada no cenário
     * @return conta persistida com o perfil informado para o teste
     * @since 2.0
     */
    private Usuario conta(PerfilUsuario perfil) {
        Usuario usuario = new Usuario("Teste " + perfil,
                UUID.randomUUID() + "@example.test", "hash-ficticio", perfil);
        entidades.persist(usuario);
        return usuario;
    }

    /**
     * Reúne as contas, o estudo, a participação e a visita preparados para os testes de persistência.
     *
     * @param estudo estudo relacionado à operação
     * @param coordenador conta do coordenador usada no cenário
     * @param participante conta do participante usada no cenário
     * @param participacao participação criada para o cenário
     * @param visita visita agendada criada para o cenário
     *
     * @author Luiz
     * @version 2.0
     * @since 28/11/2026
     */
    private record Cenario(Estudo estudo, Usuario coordenador, Usuario participante,
                           Participacao participacao, VisitaAgendada visita) {
    }
}
