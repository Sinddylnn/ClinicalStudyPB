package br.edu.uepb.clinicalstudypb.estudos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.times;

import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.UsuarioAutenticado;
import br.edu.uepb.clinicalstudypb.estudos.EstadoEstudo;
import br.edu.uepb.clinicalstudypb.estudos.Estudo;
import br.edu.uepb.clinicalstudypb.estudos.Participacao;
import br.edu.uepb.clinicalstudypb.estudos.Protocolo;
import br.edu.uepb.clinicalstudypb.estudos.SituacaoParticipacao;
import br.edu.uepb.clinicalstudypb.estudos.SituacaoSolicitacao;
import br.edu.uepb.clinicalstudypb.estudos.SituacaoVisita;
import br.edu.uepb.clinicalstudypb.estudos.SolicitacaoReagendamento;
import br.edu.uepb.clinicalstudypb.estudos.SolicitacaoRetirada;
import br.edu.uepb.clinicalstudypb.estudos.VisitaAgendada;
import br.edu.uepb.clinicalstudypb.estudos.VisitaPrevista;
import br.edu.uepb.clinicalstudypb.estudos.api.SolicitacaoReagendamentoParticipanteResposta;
import br.edu.uepb.clinicalstudypb.estudos.repository.ParticipacaoRepository;
import br.edu.uepb.clinicalstudypb.estudos.repository.SolicitacaoReagendamentoRepository;
import br.edu.uepb.clinicalstudypb.estudos.repository.SolicitacaoRetiradaRepository;
import br.edu.uepb.clinicalstudypb.estudos.repository.VisitaAgendadaRepository;
import br.edu.uepb.clinicalstudypb.usuarios.PerfilUsuario;
import br.edu.uepb.clinicalstudypb.usuarios.Usuario;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

// <-------------------REGRAS DAS CONSULTAS DO PARTICIPANTE------------------->
/**
 * Testa o filtro pela conta da sessão, o vínculo do estudo e os dados devolvidos ao aplicativo.
 *
 * @author Georis
 * @version 2.0
 * @since 29/11/2026
 */
@ExtendWith(MockitoExtension.class)
class ParticipanteConsultaServiceTest {

    private static final ZoneId ZONA = ZoneId.of("America/Recife");

    @Mock private ParticipacaoRepository participacoes;
    @Mock private VisitaAgendadaRepository visitasAgendadas;
    @Mock private SolicitacaoReagendamentoRepository solicitacoesReagendamento;
    @Mock private SolicitacaoRetiradaRepository solicitacoesRetirada;

    @InjectMocks private ParticipanteConsultaService servico;

    private UsuarioAutenticado participante;
    private Usuario coordenador;
    private Participacao ativa;
    private Participacao retirada;
    private VisitaPrevista prevista;

    // <-------------------PREPARAÇÃO DOS CENÁRIOS------------------->

    /**
     * Prepara os dados, usuários e vínculos necessários ao cenário de teste.
     *
     * @since 2.0
     */
    @BeforeEach
    void preparar() {
        LocalDate hoje = LocalDate.now(ZONA);

        coordenador = new Usuario("Coordenador", "coord@teste.com",
                "senha", PerfilUsuario.COORDENADOR);
        ReflectionTestUtils.setField(coordenador, "id", 1L);

        Usuario conta = new Usuario("Participante", "part@teste.com",
                "senha", PerfilUsuario.PARTICIPANTE);
        ReflectionTestUtils.setField(conta, "id", 5L);
        participante = new UsuarioAutenticado(conta);

        Estudo estudo = new Estudo("Estudo A", "Objetivo A", coordenador,
                hoje.minusDays(10), hoje.plusDays(60), 10);
        ReflectionTestUtils.setField(estudo, "id", 10L);
        Estudo outroEstudo = new Estudo("Estudo B", "Objetivo B", coordenador,
                hoje.minusDays(10), hoje.plusDays(60), 10);
        ReflectionTestUtils.setField(outroEstudo, "id", 11L);

        ativa = new Participacao(estudo, conta, Instant.now());
        ReflectionTestUtils.setField(ativa, "id", 20L);

        retirada = new Participacao(outroEstudo, conta, Instant.now());
        ReflectionTestUtils.setField(retirada, "id", 21L);
        retirada.registrarRetirada("Desistência", Instant.now(), coordenador);

        prevista = new VisitaPrevista(new Protocolo(estudo, false), "Visita inicial", null, 1);
        ReflectionTestUtils.setField(prevista, "id", 30L);
    }

    // <-------------------ESTUDOS (RF17)------------------->

    /**
     * Lista estudos da conta inclusive os retirados.
     *
     * @since 2.0
     */
    @Test
    void listaEstudosDaContaInclusiveOsRetirados() {
        when(participacoes.findByParticipanteIdOrderByIdAsc(5L))
                .thenReturn(List.of(ativa, retirada));
        when(solicitacoesRetirada.findByParticipacaoIdInOrderBySolicitadaEmDescIdDesc(
                List.of(20L, 21L))).thenReturn(List.of());

        var resposta = servico.listarEstudos(participante);

        assertThat(resposta).hasSize(2);
        assertThat(resposta.get(0).estudoId()).isEqualTo(10L);
        assertThat(resposta.get(0).titulo()).isEqualTo("Estudo A");
        assertThat(resposta.get(0).estado()).isEqualTo(EstadoEstudo.PLANEJAMENTO);
        assertThat(resposta.get(0).situacaoParticipacao()).isEqualTo(SituacaoParticipacao.ATIVA);
        assertThat(resposta.get(0).dataInclusao()).isEqualTo(ativa.getDataInclusao());
        assertThat(resposta.get(0).dataRetirada()).isNull();
        assertThat(resposta.get(1).estudoId()).isEqualTo(11L);
        assertThat(resposta.get(1).situacaoParticipacao()).isEqualTo(SituacaoParticipacao.RETIRADA);
        assertThat(resposta.get(1).dataInclusao()).isEqualTo(retirada.getDataInclusao());
        assertThat(resposta.get(1).dataRetirada()).isEqualTo(retirada.getDataRetirada());
    }

    /**
     * Conta sem participação recebe lista vazia.
     *
     * @since 2.0
     */
    @Test
    void contaSemParticipacaoRecebeListaVazia() {
        when(participacoes.findByParticipanteIdOrderByIdAsc(5L)).thenReturn(List.of());

        assertThat(servico.listarEstudos(participante)).isEmpty();
        verifyNoInteractions(solicitacoesRetirada);
    }

    /**
     * Estudos incluem pedidos de retirada recentes e encerrados.
     *
     * @since 2.0
     */
    @Test
    void estudosIncluemPedidosDeRetiradaRecentesEEncerrados() {
        when(participacoes.findByParticipanteIdOrderByIdAsc(5L))
                .thenReturn(List.of(ativa));
        Instant agora = Instant.now();
        SolicitacaoRetirada recente =
                new SolicitacaoRetirada(ativa, "Motivo recente", agora);
        org.springframework.test.util.ReflectionTestUtils.setField(recente, "id", 42L);
        SolicitacaoRetirada encerrada =
                new SolicitacaoRetirada(ativa, null, agora.minusSeconds(60));
        encerrada.concluir(coordenador, agora);
        org.springframework.test.util.ReflectionTestUtils.setField(encerrada, "id", 41L);
        when(solicitacoesRetirada.findByParticipacaoIdInOrderBySolicitadaEmDescIdDesc(
                List.of(20L))).thenReturn(List.of(recente, encerrada));

        var resposta = servico.listarEstudos(participante);

        assertThat(resposta.get(0).solicitacoesRetirada())
                .extracting(pedido -> pedido.id())
                .containsExactly(42L, 41L);
        assertThat(resposta.get(0).solicitacoesRetirada().get(0).situacao())
                .isEqualTo(SituacaoSolicitacao.PENDENTE);
        assertThat(resposta.get(0).solicitacoesRetirada().get(1).situacao())
                .isEqualTo(SituacaoSolicitacao.CONCLUIDA);
        assertThat(resposta.get(0).solicitacoesRetirada().get(1).encerradaEm())
                .isEqualTo(agora);
        assertThat(resposta.get(0).solicitacoesRetirada().get(0).toString())
                .doesNotContain("respondidaPor");
        verify(solicitacoesRetirada)
                .findByParticipacaoIdInOrderBySolicitadaEmDescIdDesc(List.of(20L));
    }

    /**
     * Estudo sem pedidos de retirada devolve lista vazia.
     *
     * @since 2.0
     */
    @Test
    void estudoSemPedidosDeRetiradaDevolveListaVazia() {
        when(participacoes.findByParticipanteIdOrderByIdAsc(5L))
                .thenReturn(List.of(ativa));
        when(solicitacoesRetirada.findByParticipacaoIdInOrderBySolicitadaEmDescIdDesc(
                List.of(20L))).thenReturn(List.of());

        assertThat(servico.listarEstudos(participante).get(0).solicitacoesRetirada())
                .isEmpty();
    }

    // <-------------------PRÓXIMAS VISITAS (RF18)------------------->

    /**
     * Inclui visitas das participações ativa e retirada a partir do início do dia atual.
     *
     * @since 2.0
     */
    @Test
    void proximasUsaTodasAsParticipacoesEOInicioDoDiaDeHoje() {
        when(participacoes.findByParticipanteIdOrderByIdAsc(5L))
                .thenReturn(List.of(ativa, retirada));
        VisitaAgendada visita = visita(40L, ativa, Instant.now().plus(1, ChronoUnit.DAYS));
        when(visitasAgendadas.buscarProximasDasParticipacoes(
                eq(List.of(20L, 21L)), eq(SituacaoVisita.AGENDADA), any(Instant.class)))
                .thenReturn(List.of(visita));

        var resposta = servico.listarProximasVisitas(null, participante);

        assertThat(resposta).hasSize(1);
        assertThat(resposta.get(0).visitaAgendadaId()).isEqualTo(40L);
        assertThat(resposta.get(0).estudoId()).isEqualTo(10L);
        assertThat(resposta.get(0).tituloEstudo()).isEqualTo("Estudo A");
        assertThat(resposta.get(0).nomeVisita()).isEqualTo("Visita inicial");

        ArgumentCaptor<Instant> inicio = ArgumentCaptor.forClass(Instant.class);
        verify(visitasAgendadas).buscarProximasDasParticipacoes(
                any(), eq(SituacaoVisita.AGENDADA), inicio.capture());
        assertThat(inicio.getValue())
                .isEqualTo(LocalDate.now(ZONA).atStartOfDay(ZONA).toInstant());
    }

    /**
     * Filtra as próximas visitas pela participação vinculada ao estudo informado.
     *
     * @since 2.0
     */
    @Test
    void proximasComEstudoIdFiltraSomenteAquelaParticipacao() {
        when(participacoes.findByParticipanteIdOrderByIdAsc(5L))
                .thenReturn(List.of(ativa, retirada));
        when(visitasAgendadas.buscarProximasDasParticipacoes(
                eq(List.of(20L)), eq(SituacaoVisita.AGENDADA), any(Instant.class)))
                .thenReturn(List.of());

        assertThat(servico.listarProximasVisitas(10L, participante)).isEmpty();

        verify(visitasAgendadas).buscarProximasDasParticipacoes(
                eq(List.of(20L)), eq(SituacaoVisita.AGENDADA), any(Instant.class));
    }

    /**
     * Próximas sem participações não consulta visitas.
     *
     * @since 2.0
     */
    @Test
    void proximasSemParticipacoesNaoConsultaVisitas() {
        when(participacoes.findByParticipanteIdOrderByIdAsc(5L)).thenReturn(List.of());

        assertThat(servico.listarProximasVisitas(null, participante)).isEmpty();

        verifyNoInteractions(visitasAgendadas);
        verifyNoInteractions(solicitacoesReagendamento);
    }

    /**
     * Próximas com estudo sem vínculo recebe HTTP 404.
     *
     * @since 2.0
     */
    @Test
    void proximasComEstudoSemVinculoRecebe404() {
        when(participacoes.findByParticipanteIdOrderByIdAsc(5L)).thenReturn(List.of(ativa));

        assertThatThrownBy(() -> servico.listarProximasVisitas(99L, participante))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        erro -> assertThat(erro.getStatusCode().value()).isEqualTo(404));

        verifyNoInteractions(visitasAgendadas);
        verifyNoInteractions(solicitacoesReagendamento);
    }

    // <-------------------HISTÓRICO (RF18)------------------->

    /**
     * Histórico consulta somente situações permitidas e sem dados de gestão.
     *
     * @since 2.0
     */
    @Test
    void historicoConsultaSomenteSituacoesPermitidasESemDadosDeGestao() {
        when(participacoes.findByParticipanteIdOrderByIdAsc(5L)).thenReturn(List.of(ativa));
        VisitaAgendada ausente = visita(41L, ativa, Instant.now().minus(1, ChronoUnit.DAYS));
        ausente.registrarSituacao(
                SituacaoVisita.AUSENTE, "Motivo interno", ativa.getEstudo().getResponsavel(), Instant.now());
        when(visitasAgendadas.buscarHistoricoDasParticipacoes(
                eq(List.of(20L)),
                eq(List.of(SituacaoVisita.REALIZADA, SituacaoVisita.AUSENTE, SituacaoVisita.CANCELADA))))
                .thenReturn(List.of(ausente));

        var resposta = servico.listarHistorico(null, participante);

        assertThat(resposta).hasSize(1);
        assertThat(resposta.get(0).situacao()).isEqualTo(SituacaoVisita.AUSENTE);
        assertThat(resposta.get(0).nomeVisita()).isEqualTo("Visita inicial");
        assertThat(resposta.get(0).getClass().getRecordComponents())
                .extracting(componente -> componente.getName())
                .doesNotContain("motivo", "justificativa", "registradoPorId");
    }

    /**
     * Próximas agrupa pedidos ordenados sem misturar visitas e inclui estados encerrados.
     *
     * @since 2.0
     */
    @Test
    void proximasAgrupaPedidosOrdenadosSemMisturarVisitasEIncluiEstadosEncerrados() {
        when(participacoes.findByParticipanteIdOrderByIdAsc(5L))
                .thenReturn(List.of(ativa));
        VisitaAgendada primeira = visita(40L, ativa, Instant.now().plus(2, ChronoUnit.DAYS));
        VisitaAgendada comPedidoProprio = visita(42L, ativa, Instant.now().plus(3, ChronoUnit.DAYS));
        VisitaAgendada semPedidos = visita(43L, ativa, Instant.now().plus(4, ChronoUnit.DAYS));
        Instant confirmada = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        primeira.confirmarPresenca(confirmada);
        List<SolicitacaoReagendamento> pedidos =
                pedidosComTodosOsEstados(primeira, comPedidoProprio);
        when(visitasAgendadas.buscarProximasDasParticipacoes(
                eq(List.of(20L)), eq(SituacaoVisita.AGENDADA), any(Instant.class)))
                .thenReturn(List.of(primeira, comPedidoProprio, semPedidos));
        when(solicitacoesReagendamento
                .findByVisitaAgendadaIdInOrderBySolicitadaEmDescIdDesc(List.of(40L, 42L, 43L)))
                .thenReturn(pedidos);

        var resposta = servico.listarProximasVisitas(10L, participante);

        assertThat(resposta).hasSize(3);
        assertThat(resposta.get(0).presencaConfirmadaEm()).isEqualTo(confirmada);
        assertThat(resposta.get(1).presencaConfirmadaEm()).isNull();
        assertThat(resposta.get(2).presencaConfirmadaEm()).isNull();
        assertThat(resposta.get(0).solicitacoesReagendamento())
                .extracting(SolicitacaoReagendamentoParticipanteResposta::id)
                .containsExactly(104L, 103L, 102L, 101L);
        assertThat(resposta.get(0).solicitacoesReagendamento().get(0).situacao())
                .isEqualTo(SituacaoSolicitacao.PENDENTE);
        assertThat(resposta.get(0).solicitacoesReagendamento().get(0).motivo())
                .isEqualTo("Motivo 104");
        assertThat(resposta.get(0).solicitacoesReagendamento().get(0).dataHoraAprovada())
                .isNull();
        assertThat(resposta.get(0).solicitacoesReagendamento().get(0).justificativaRecusa())
                .isNull();
        assertThat(resposta.get(0).solicitacoesReagendamento().get(0).encerradaEm())
                .isNull();
        assertThat(resposta.get(0).solicitacoesReagendamento().get(1).situacao())
                .isEqualTo(SituacaoSolicitacao.CANCELADA);
        assertThat(resposta.get(0).solicitacoesReagendamento().get(1).encerradaEm())
                .isNotNull();
        var aprovada = resposta.get(0).solicitacoesReagendamento().get(2);
        assertThat(aprovada.situacao()).isEqualTo(SituacaoSolicitacao.APROVADA);
        assertThat(aprovada.dataHoraAprovada()).isNotNull();
        assertThat(aprovada.encerradaEm()).isNotNull();
        var recusada = resposta.get(0).solicitacoesReagendamento().get(3);
        assertThat(recusada.situacao()).isEqualTo(SituacaoSolicitacao.RECUSADA);
        assertThat(recusada.justificativaRecusa()).isEqualTo("Agenda indisponível");
        assertThat(recusada.dataHoraAprovada()).isNull();
        assertThat(resposta.get(1).solicitacoesReagendamento())
                .extracting(SolicitacaoReagendamentoParticipanteResposta::id)
                .containsExactly(201L);
        assertThat(resposta.get(2).solicitacoesReagendamento()).isEmpty();

        ArgumentCaptor<Collection<Long>> visitaIds = ArgumentCaptor.captor();
        verify(solicitacoesReagendamento, times(1))
                .findByVisitaAgendadaIdInOrderBySolicitadaEmDescIdDesc(visitaIds.capture());
        assertThat(visitaIds.getValue()).containsExactly(40L, 42L, 43L);
        assertThat(SolicitacaoReagendamentoParticipanteResposta.class.getRecordComponents())
                .extracting(componente -> componente.getName())
                .doesNotContain("respondidaPor", "respondidaPorId");
    }

    /**
     * Agrupa os pedidos do histórico por visita, mantém a ordenação e inclui solicitações encerradas.
     *
     * @since 2.0
     */
    @Test
    void historicoAgrupaPedidosOrdenadosSemMisturarVisitasEIncluiEstadosEncerrados() {
        when(participacoes.findByParticipanteIdOrderByIdAsc(5L))
                .thenReturn(List.of(ativa));
        VisitaAgendada primeira = visita(40L, ativa, Instant.now().minus(2, ChronoUnit.DAYS));
        primeira.registrarSituacao(
                SituacaoVisita.AUSENTE, "Motivo interno", coordenador, Instant.now());
        VisitaAgendada comPedidoProprio = visita(42L, ativa, Instant.now().minus(3, ChronoUnit.DAYS));
        comPedidoProprio.registrarSituacao(
                SituacaoVisita.REALIZADA, null, coordenador, Instant.now());
        VisitaAgendada semPedidos = visita(43L, ativa, Instant.now().minus(4, ChronoUnit.DAYS));
        semPedidos.registrarSituacao(
                SituacaoVisita.CANCELADA, "Outro motivo", coordenador, Instant.now());
        Instant confirmada = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        primeira.confirmarPresenca(confirmada);
        List<SolicitacaoReagendamento> pedidos =
                pedidosComTodosOsEstados(primeira, comPedidoProprio);
        when(visitasAgendadas.buscarHistoricoDasParticipacoes(
                eq(List.of(20L)),
                eq(List.of(SituacaoVisita.REALIZADA, SituacaoVisita.AUSENTE, SituacaoVisita.CANCELADA))))
                .thenReturn(List.of(primeira, comPedidoProprio, semPedidos));
        when(solicitacoesReagendamento
                .findByVisitaAgendadaIdInOrderBySolicitadaEmDescIdDesc(List.of(40L, 42L, 43L)))
                .thenReturn(pedidos);

        var resposta = servico.listarHistorico(10L, participante);

        assertThat(resposta).hasSize(3);
        assertThat(resposta.get(0).presencaConfirmadaEm()).isEqualTo(confirmada);
        assertThat(resposta.get(1).presencaConfirmadaEm()).isNull();
        assertThat(resposta.get(2).presencaConfirmadaEm()).isNull();
        assertThat(resposta.get(0).solicitacoesReagendamento())
                .extracting(SolicitacaoReagendamentoParticipanteResposta::id)
                .containsExactly(104L, 103L, 102L, 101L);
        assertThat(resposta.get(0).solicitacoesReagendamento().get(0).situacao())
                .isEqualTo(SituacaoSolicitacao.PENDENTE);
        assertThat(resposta.get(0).solicitacoesReagendamento().get(0).motivo())
                .isEqualTo("Motivo 104");
        assertThat(resposta.get(0).solicitacoesReagendamento().get(1).situacao())
                .isEqualTo(SituacaoSolicitacao.CANCELADA);
        assertThat(resposta.get(0).solicitacoesReagendamento().get(1).encerradaEm())
                .isNotNull();
        var aprovada = resposta.get(0).solicitacoesReagendamento().get(2);
        assertThat(aprovada.situacao()).isEqualTo(SituacaoSolicitacao.APROVADA);
        assertThat(aprovada.dataHoraAprovada()).isNotNull();
        assertThat(aprovada.encerradaEm()).isNotNull();
        var recusada = resposta.get(0).solicitacoesReagendamento().get(3);
        assertThat(recusada.situacao()).isEqualTo(SituacaoSolicitacao.RECUSADA);
        assertThat(recusada.justificativaRecusa()).isEqualTo("Agenda indisponível");
        assertThat(recusada.dataHoraAprovada()).isNull();
        assertThat(resposta.get(1).solicitacoesReagendamento())
                .extracting(SolicitacaoReagendamentoParticipanteResposta::id)
                .containsExactly(201L);
        assertThat(resposta.get(2).solicitacoesReagendamento()).isEmpty();

        ArgumentCaptor<Collection<Long>> visitaIds = ArgumentCaptor.captor();
        verify(solicitacoesReagendamento, times(1))
                .findByVisitaAgendadaIdInOrderBySolicitadaEmDescIdDesc(visitaIds.capture());
        assertThat(visitaIds.getValue()).containsExactly(40L, 42L, 43L);
        assertThat(SolicitacaoReagendamentoParticipanteResposta.class.getRecordComponents())
                .extracting(componente -> componente.getName())
                .doesNotContain("respondidaPor", "respondidaPorId");
    }

    /**
     * Consultas sem visitas não consultam pedidos.
     *
     * @since 2.0
     */
    @Test
    void consultasSemVisitasNaoConsultamPedidos() {
        when(participacoes.findByParticipanteIdOrderByIdAsc(5L))
                .thenReturn(List.of(ativa));
        when(visitasAgendadas.buscarProximasDasParticipacoes(
                eq(List.of(20L)), eq(SituacaoVisita.AGENDADA), any(Instant.class)))
                .thenReturn(List.of());
        when(visitasAgendadas.buscarHistoricoDasParticipacoes(
                eq(List.of(20L)),
                eq(List.of(SituacaoVisita.REALIZADA, SituacaoVisita.AUSENTE, SituacaoVisita.CANCELADA))))
                .thenReturn(List.of());

        assertThat(servico.listarProximasVisitas(null, participante)).isEmpty();
        assertThat(servico.listarHistorico(null, participante)).isEmpty();

        verifyNoInteractions(solicitacoesReagendamento);
    }

    /**
     * Histórico com estudo sem vínculo recebe HTTP 404.
     *
     * @since 2.0
     */
    @Test
    void historicoComEstudoSemVinculoRecebe404() {
        when(participacoes.findByParticipanteIdOrderByIdAsc(5L)).thenReturn(List.of(ativa));

        assertThatThrownBy(() -> servico.listarHistorico(99L, participante))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        erro -> assertThat(erro.getStatusCode().value()).isEqualTo(404));

        verifyNoInteractions(visitasAgendadas);
    }

    // <-------------------PERFIS SEM PERMISSÃO------------------->

    /**
     * Outros perfis recebem acesso negado.
     *
     * @param perfil perfil atribuído à conta usada no cenário
     * @since 2.0
     */
    @ParameterizedTest
    @EnumSource(value = PerfilUsuario.class,
            names = {"ADMINISTRADOR", "PESQUISADOR", "COORDENADOR"})
    void outrosPerfisRecebemAcessoNegado(PerfilUsuario perfil) {
        UsuarioAutenticado outro = new UsuarioAutenticado(
                new Usuario("Outro", "outro@teste.com", "senha", perfil));

        assertThatThrownBy(() -> servico.listarEstudos(outro))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.listarProximasVisitas(null, outro))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.listarHistorico(null, outro))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(participacoes, visitasAgendadas, solicitacoesReagendamento);
    }

    /**
     * Autenticação ausente recebe acesso negado.
     *
     * @since 2.0
     */
    @Test
    void autenticacaoAusenteRecebeAcessoNegado() {
        assertThatThrownBy(() -> servico.listarEstudos(null))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(participacoes, visitasAgendadas, solicitacoesReagendamento);
    }

    // <-------------------APOIO AOS CENÁRIOS------------------->

    /**
     * Cria uma visita agendada vinculada à participação, com a data informada.
     *
     * @param id identificador atribuído à visita agendada
     * @param participacao participação criada para o cenário
     * @param dataHora instante de início da visita
     * @return visita agendada vinculada à participação e à visita prevista
     * @since 2.0
     */
    private VisitaAgendada visita(Long id, Participacao participacao, Instant dataHora) {
        VisitaAgendada visita = new VisitaAgendada(participacao, prevista, dataHora);
        ReflectionTestUtils.setField(visita, "id", id);
        return visita;
    }

    /**
     * Monta solicitações de reagendamento que cobrem todas as situações possíveis.
     *
     * @param visita visita agendada criada para o cenário
     * @param outraVisita visita alternativa usada no cenário
     * @return pedidos de reagendamento nos estados exercitados pelo teste
     * @since 2.0
     */
    private List<SolicitacaoReagendamento> pedidosComTodosOsEstados(
            VisitaAgendada visita, VisitaAgendada outraVisita) {
        Instant base = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        SolicitacaoReagendamento recusada = pedido(visita, 101L, base.minusSeconds(14_400));
        recusada.recusar(coordenador, "Agenda indisponível", base.minusSeconds(13_800));

        SolicitacaoReagendamento aprovada = pedido(visita, 102L, base.minusSeconds(10_800));
        aprovada.aprovar(
                coordenador,
                base.plusSeconds(86_400),
                base.minusSeconds(10_200));

        SolicitacaoReagendamento cancelada = pedido(visita, 103L, base.minusSeconds(7_200));
        cancelada.cancelar(base.minusSeconds(6_600));

        SolicitacaoReagendamento pendente = pedido(visita, 104L, base.minusSeconds(3_600));
        SolicitacaoReagendamento outroPedido =
                pedido(outraVisita, 201L, base.minusSeconds(20_000));
        return List.of(pendente, cancelada, aprovada, recusada, outroPedido);
    }

    /**
     * Cria uma solicitação de reagendamento com data, situação e instante de solicitação definidos.
     *
     * @param visita visita agendada criada para o cenário
     * @param id identificador atribuído à solicitação de reagendamento
     * @param solicitadaEm instante em que o pedido foi registrado
     * @return solicitação de reagendamento persistida para o cenário
     * @since 2.0
     */
    private SolicitacaoReagendamento pedido(
            VisitaAgendada visita, Long id, Instant solicitadaEm) {
        SolicitacaoReagendamento pedido = new SolicitacaoReagendamento(
                visita,
                visita.getDataHora().plus(5, ChronoUnit.DAYS),
                "Motivo " + id,
                solicitadaEm);
        ReflectionTestUtils.setField(pedido, "id", id);
        return pedido;
    }
}
