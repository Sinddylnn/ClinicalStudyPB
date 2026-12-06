package br.edu.uepb.clinicalstudypb.estudos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import br.edu.uepb.clinicalstudypb.compartilhado.erro.ConflitoException;
import br.edu.uepb.clinicalstudypb.compartilhado.erro.RegraNegocioException;
import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.UsuarioAutenticado;
import br.edu.uepb.clinicalstudypb.estudos.EstadoEstudo;
import br.edu.uepb.clinicalstudypb.estudos.Estudo;
import br.edu.uepb.clinicalstudypb.estudos.Participacao;
import br.edu.uepb.clinicalstudypb.estudos.Protocolo;
import br.edu.uepb.clinicalstudypb.estudos.SituacaoParticipacao;
import br.edu.uepb.clinicalstudypb.estudos.SituacaoSolicitacao;
import br.edu.uepb.clinicalstudypb.estudos.SituacaoVisita;
import br.edu.uepb.clinicalstudypb.estudos.SolicitacaoReagendamento;
import br.edu.uepb.clinicalstudypb.estudos.VisitaAgendada;
import br.edu.uepb.clinicalstudypb.estudos.VisitaPrevista;
import br.edu.uepb.clinicalstudypb.estudos.api.PedidoReagendamentoEntrada;
import br.edu.uepb.clinicalstudypb.estudos.api.SolicitacaoReagendamentoParticipanteResposta;
import br.edu.uepb.clinicalstudypb.estudos.repository.EstudoRepository;
import br.edu.uepb.clinicalstudypb.estudos.repository.SolicitacaoReagendamentoRepository;
import br.edu.uepb.clinicalstudypb.estudos.repository.VisitaAgendadaRepository;
import br.edu.uepb.clinicalstudypb.usuarios.PerfilUsuario;
import br.edu.uepb.clinicalstudypb.usuarios.Usuario;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

// <-------------------AÇÕES DO PARTICIPANTE NAS VISITAS------------------->
/**
 * Testa confirmação de presença e pedidos de reagendamento.
 *
 * @author Georis
 * @version 2.0
 * @since 28/11/2026
 */
@ExtendWith(MockitoExtension.class)
class VisitaParticipanteServiceTest {

    /**
     * Agrupa verificações automatizadas de acao.
     *
     * <ul>
     * <li>{@code CONFIRMAR}: valor confirmar</li>
     * <li>{@code PEDIR_REAGENDAMENTO}: valor pedir reagendamento</li>
     * </ul>
     *
     * @author Georis
     * @version 2.0
     * @since 28/11/2026
     */
    enum Acao {
        CONFIRMAR,
        PEDIR_REAGENDAMENTO
    }

    private static final ZoneId ZONA = ZoneId.of("America/Recife");

    @Mock private EstudoRepository estudos;
    @Mock private VisitaAgendadaRepository visitasAgendadas;
    @Mock private SolicitacaoReagendamentoRepository solicitacoesReagendamento;

    @InjectMocks private VisitaParticipanteService servico;

    private Estudo estudo;
    private Participacao participacao;
    private VisitaAgendada visita;
    private UsuarioAutenticado participante;

    /**
     * Verifica o cenário de preparar e o resultado esperado.
     *
     * @since 2.0
     */
    @BeforeEach
    void preparar() {
        LocalDate hoje = LocalDate.now(ZONA);
        Usuario conta = new Usuario(
                "Participante", "participante@teste.com", "senha", PerfilUsuario.PARTICIPANTE);
        ReflectionTestUtils.setField(conta, "id", 5L);
        participante = new UsuarioAutenticado(conta);

        Usuario pesquisador = new Usuario(
                "Pesquisador", "pesq@teste.com", "senha", PerfilUsuario.PESQUISADOR);
        estudo = new Estudo(
                "Estudo", "Objetivo", pesquisador,
                hoje.minusDays(10), hoje.plusDays(90), 20);
        ReflectionTestUtils.setField(estudo, "id", 10L);
        estudo.alterarEstado(EstadoEstudo.RECRUTAMENTO, null);

        participacao = new Participacao(estudo, conta, Instant.now());
        ReflectionTestUtils.setField(participacao, "id", 20L);

        VisitaPrevista prevista = new VisitaPrevista(
                new Protocolo(estudo, false), "Visita inicial", null, 1);
        ReflectionTestUtils.setField(prevista, "id", 30L);
        visita = new VisitaAgendada(
                participacao, prevista, Instant.now().plusSeconds(3600));
        ReflectionTestUtils.setField(visita, "id", 40L);
    }

    /**
     * Verifica o cenário de confirma Presenca Em Recrutamento Ou Execucao e o resultado esperado.
     *
     * @param estado valor de estado
     * @since 2.0
     */
    @ParameterizedTest
    @EnumSource(value = EstadoEstudo.class, names = {"RECRUTAMENTO", "EXECUCAO"})
    void confirmaPresencaEmRecrutamentoOuExecucao(EstadoEstudo estado) {
        ReflectionTestUtils.setField(estudo, "estado", estado);
        prepararVinculos();

        var resposta = servico.confirmarPresenca(40L, participante);

        assertThat(resposta.visitaAgendadaId()).isEqualTo(40L);
        assertThat(resposta.estudoId()).isEqualTo(10L);
        assertThat(resposta.situacao()).isEqualTo(SituacaoVisita.AGENDADA);
        assertThat(resposta.presencaConfirmadaEm()).isNotNull();
        assertThat(visita.getPresencaConfirmadaEm()).isNotNull();
        assertThat(visita.getSituacao()).isEqualTo(SituacaoVisita.AGENDADA);
    }

    /**
     * Verifica o cenário de confirmar De Novo Atualiza A Confirmacao Sem Erro e o resultado esperado.
     *
     * @since 2.0
     */
    @Test
    void confirmarDeNovoAtualizaAConfirmacaoSemErro() {
        prepararVinculos();
        servico.confirmarPresenca(40L, participante);
        Instant primeira = visita.getPresencaConfirmadaEm();

        servico.confirmarPresenca(40L, participante);

        assertThat(visita.getPresencaConfirmadaEm()).isNotNull();
        assertThat(visita.getPresencaConfirmadaEm()).isAfterOrEqualTo(primeira);
    }

    /**
     * Verifica o cenário de visita De Outra Conta Retorna404 Sem Bloqueio Ou Salvamento e o resultado esperado.
     *
     * @param acao valor de acao
     * @since 2.0
     */
    @ParameterizedTest
    @MethodSource("acoes")
    void visitaDeOutraContaRetorna404SemBloqueioOuSalvamento(Acao acao) {
        when(visitasAgendadas.buscarEstudoIdDaVisitaDoParticipante(40L, 5L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> executar(acao))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        erro -> assertThat(erro.getStatusCode().value()).isEqualTo(404));

        verify(estudos, never()).bloquearPorId(any());
        verify(visitasAgendadas, never()).findById(any());
        verificarNadaGravado();
    }

    /**
     * Verifica o cenário de visita Inexistente Retorna404 Depois Do Bloqueio e o resultado esperado.
     *
     * @param acao valor de acao
     * @since 2.0
     */
    @ParameterizedTest
    @MethodSource("acoes")
    void visitaInexistenteRetorna404DepoisDoBloqueio(Acao acao) {
        when(visitasAgendadas.buscarEstudoIdDaVisitaDoParticipante(40L, 5L))
                .thenReturn(Optional.of(10L));
        when(estudos.bloquearPorId(10L)).thenReturn(Optional.of(estudo));
        when(visitasAgendadas.findById(40L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> executar(acao))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        erro -> assertThat(erro.getStatusCode().value()).isEqualTo(404));

        verificarNadaGravado();
    }

    /**
     * Verifica o cenário de estudo Inexistente Retorna404 Sem Alterar Visita e o resultado esperado.
     *
     * @param acao valor de acao
     * @since 2.0
     */
    @ParameterizedTest
    @MethodSource("acoes")
    void estudoInexistenteRetorna404SemAlterarVisita(Acao acao) {
        when(visitasAgendadas.buscarEstudoIdDaVisitaDoParticipante(40L, 5L))
                .thenReturn(Optional.of(10L));
        when(estudos.bloquearPorId(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> executar(acao))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        erro -> {
                            assertThat(erro.getStatusCode().value()).isEqualTo(404);
                            assertThat(erro.getReason()).isEqualTo("Estudo não encontrado.");
                        });

        verify(estudos).bloquearPorId(10L);
        verify(visitasAgendadas, never()).findById(any());
        verifyNoInteractions(solicitacoesReagendamento);
        assertThat(visita.getPresencaConfirmadaEm()).isNull();
        assertThat(visita.getSituacao()).isEqualTo(SituacaoVisita.AGENDADA);
    }

    /**
     * Verifica o cenário de perfil Diferente E Nulo Recebem Acesso Negado Sem Interacao e o resultado esperado.
     *
     * @param acao valor de acao
     * @since 2.0
     */
    @ParameterizedTest
    @MethodSource("acoes")
    void perfilDiferenteENuloRecebemAcessoNegadoSemInteracao(Acao acao) {
        Usuario coordenador = new Usuario(
                "Coordenador", "coord@teste.com", "senha", PerfilUsuario.COORDENADOR);
        UsuarioAutenticado autenticado = new UsuarioAutenticado(coordenador);

        assertThatThrownBy(() -> executar(acao, autenticado))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> executar(acao, null))
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(estudos, visitasAgendadas, solicitacoesReagendamento);
    }

    /**
     * Verifica o cenário de participacao Retirada Rejeita e o resultado esperado.
     *
     * @param acao valor de acao
     * @since 2.0
     */
    @ParameterizedTest
    @MethodSource("acoes")
    void participacaoRetiradaRejeita(Acao acao) {
        participacao.registrarRetirada(
                "Retirada", Instant.now(), estudo.getResponsavel());
        prepararVinculos();

        assertCodigo(() -> executar(acao), "PARTICIPACAO_INVALIDA");
        verificarNadaGravado();
    }

    /**
     * Verifica o cenário de estudo Fora Dos Estados Permitidos Rejeita e o resultado esperado.
     *
     * @param acao valor de acao
     * @param estado valor de estado
     * @since 2.0
     */
    @ParameterizedTest
    @MethodSource("acoesEEstadosEstudoInvalidos")
    void estudoForaDosEstadosPermitidosRejeita(Acao acao, EstadoEstudo estado) {
        ReflectionTestUtils.setField(estudo, "estado", estado);
        prepararVinculos();

        assertCodigo(() -> executar(acao), "ESTADO_ESTUDO_INVALIDO");
        verificarNadaGravado();
    }

    /**
     * Verifica o cenário de visita Nao Agendada Rejeita e o resultado esperado.
     *
     * @param acao valor de acao
     * @param situacao situação usada na operação
     * @since 2.0
     */
    @ParameterizedTest
    @MethodSource("acoesESituacoesVisitaInvalidas")
    void visitaNaoAgendadaRejeita(Acao acao, SituacaoVisita situacao) {
        visita.registrarSituacao(situacao, null, estudo.getResponsavel(), Instant.now());
        prepararVinculos();

        assertCodigo(() -> executar(acao), "TRANSICAO_VISITA_INVALIDA");
        verificarNadaGravado();
    }

    /**
     * Verifica o cenário de visita Passada Hoje Ou Ontem Rejeita e o resultado esperado.
     *
     * @param acao valor de acao
     * @param dataHora data e hora relacionadas à operação
     * @since 2.0
     */
    @ParameterizedTest
    @MethodSource("acoesEInstantesPassados")
    void visitaPassadaHojeOuOntemRejeita(Acao acao, Instant dataHora) {
        ReflectionTestUtils.setField(visita, "dataHora", dataHora);
        prepararVinculos();
        assertCodigo(() -> executar(acao), "TRANSICAO_VISITA_INVALIDA");
        verificarNadaGravado();
    }

    /**
     * Verifica o cenário de bloqueia Estudo Antes De Reler Visita e o resultado esperado.
     *
     * @param acao valor de acao
     * @since 2.0
     */
    @ParameterizedTest
    @MethodSource("acoes")
    void bloqueiaEstudoAntesDeRelerVisita(Acao acao) {
        prepararVinculos();
        if (acao == Acao.PEDIR_REAGENDAMENTO) {
            when(solicitacoesReagendamento.saveAndFlush(any(SolicitacaoReagendamento.class)))
                    .thenAnswer(invocacao -> {
                        SolicitacaoReagendamento pedido = invocacao.getArgument(0);
                        ReflectionTestUtils.setField(pedido, "id", 60L);
                        return pedido;
                    });
        }

        executar(acao);

        InOrder ordem = inOrder(estudos, visitasAgendadas);
        ordem.verify(visitasAgendadas).buscarEstudoIdDaVisitaDoParticipante(40L, 5L);
        ordem.verify(estudos).bloquearPorId(10L);
        ordem.verify(visitasAgendadas).findById(40L);
    }

    /**
     * Verifica o cenário de pedido Pendente Mantem Visita Confirmacao E Cria Pedido e o resultado esperado.
     *
     * @since 2.0
     */
    @Test
    void pedidoPendenteMantemVisitaConfirmacaoECriaPedido() {
        prepararVinculos();
        visita.confirmarPresenca(Instant.now());
        Instant confirmada = visita.getPresencaConfirmadaEm();
        Instant dataVisita = visita.getDataHora();
        Instant desejada = LocalDate.now(ZONA).plusDays(3)
                .atTime(14, 0).atZone(ZONA).toInstant();
        when(solicitacoesReagendamento.saveAndFlush(
                org.mockito.ArgumentMatchers.any(SolicitacaoReagendamento.class)))
                .thenAnswer(invocacao -> {
                    SolicitacaoReagendamento pedido = invocacao.getArgument(0);
                    ReflectionTestUtils.setField(pedido, "id", 60L);
                    return pedido;
                });

        SolicitacaoReagendamentoParticipanteResposta resposta =
                servico.pedirReagendamento(
                        40L,
                        new PedidoReagendamentoEntrada(desejada, "Consulta médica"),
                        participante);

        assertThat(resposta.situacao()).isEqualTo(SituacaoSolicitacao.PENDENTE);
        assertThat(resposta.dataHoraOriginal()).isEqualTo(dataVisita);
        assertThat(resposta.motivo()).isEqualTo("Consulta médica");
        assertThat(visita.getDataHora()).isEqualTo(dataVisita);
        assertThat(visita.getPresencaConfirmadaEm()).isEqualTo(confirmada);
    }

    /**
     * Verifica o cenário de pedido Duplicado E Rejeitado Sem Salvar e o resultado esperado.
     *
     * @since 2.0
     */
    @Test
    void pedidoDuplicadoERejeitadoSemSalvar() {
        prepararVinculos();
        when(solicitacoesReagendamento
                .existsByVisitaAgendadaIdAndSituacao(
                        40L, SituacaoSolicitacao.PENDENTE))
                .thenReturn(true);

        assertThatThrownBy(() -> servico.pedirReagendamento(
                40L,
                new PedidoReagendamentoEntrada(
                        LocalDate.now(ZONA).plusDays(3).atTime(14, 0).atZone(ZONA).toInstant(),
                        null),
                participante))
                .isInstanceOfSatisfying(ConflitoException.class,
                        erro -> assertThat(erro.getCodigo())
                                .isEqualTo("SOLICITACAO_JA_PENDENTE"));

        verify(solicitacoesReagendamento, never()).saveAndFlush(
                org.mockito.ArgumentMatchers.any());
    }

    /**
     * Verifica o cenário de data Nula Rejeita No Pedido Antes Da Checagem De Pendente e o resultado esperado.
     *
     * @since 2.0
     */
    @Test
    void dataNulaRejeitaNoPedidoAntesDaChecagemDePendente() {
        prepararVinculos();

        assertCodigo(() -> servico.pedirReagendamento(
                        40L,
                        new PedidoReagendamentoEntrada(null, null),
                        participante),
                "DATA_VISITA_INVALIDA");

        verify(solicitacoesReagendamento, never()).existsByVisitaAgendadaIdAndSituacao(
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any());
        verify(solicitacoesReagendamento, never()).saveAndFlush(
                org.mockito.ArgumentMatchers.any());
    }

    /**
     * Verifica o cenário de participacao Retirada Vence Estado E Visita Invalidos No Pedido e o resultado esperado.
     *
     * @since 2.0
     */
    @Test
    void participacaoRetiradaVenceEstadoEVisitaInvalidosNoPedido() {
        participacao.registrarRetirada(
                "Retirada", Instant.now(), estudo.getResponsavel());
        ReflectionTestUtils.setField(estudo, "estado", EstadoEstudo.PLANEJAMENTO);
        ReflectionTestUtils.setField(visita, "dataHora", Instant.now().minusSeconds(60));
        prepararVinculos();

        assertCodigo(() -> servico.pedirReagendamento(
                        40L,
                        new PedidoReagendamentoEntrada(dataDesejadaInvalida(), null),
                        participante),
                "PARTICIPACAO_INVALIDA");
        verificarNadaGravado();
    }

    /**
     * Verifica o cenário de estado Invalido Vence Data Invalida No Pedido e o resultado esperado.
     *
     * @since 2.0
     */
    @Test
    void estadoInvalidoVenceDataInvalidaNoPedido() {
        ReflectionTestUtils.setField(estudo, "estado", EstadoEstudo.PLANEJAMENTO);
        prepararVinculos();

        assertCodigo(() -> servico.pedirReagendamento(
                        40L,
                        new PedidoReagendamentoEntrada(dataDesejadaInvalida(), null),
                        participante),
                "ESTADO_ESTUDO_INVALIDO");
        verificarNadaGravado();
    }

    /**
     * Verifica o cenário de visita Passada Vence Data Invalida No Pedido e o resultado esperado.
     *
     * @since 2.0
     */
    @Test
    void visitaPassadaVenceDataInvalidaNoPedido() {
        ReflectionTestUtils.setField(visita, "dataHora", Instant.now().minusSeconds(60));
        prepararVinculos();

        assertCodigo(() -> servico.pedirReagendamento(
                        40L,
                        new PedidoReagendamentoEntrada(dataDesejadaInvalida(), null),
                        participante),
                "TRANSICAO_VISITA_INVALIDA");
        verificarNadaGravado();
    }

    /**
     * Verifica o cenário de data Invalida Vence Pedido Pendente No Pedido e o resultado esperado.
     *
     * @since 2.0
     */
    @Test
    void dataInvalidaVencePedidoPendenteNoPedido() {
        prepararVinculos();

        assertCodigo(() -> servico.pedirReagendamento(
                        40L,
                        new PedidoReagendamentoEntrada(dataDesejadaInvalida(), null),
                        participante),
                "DATA_VISITA_INVALIDA");

        verify(solicitacoesReagendamento, never())
                .existsByVisitaAgendadaIdAndSituacao(any(), any());
        verificarNadaGravado();
    }

    /**
     * Verifica o cenário de hoje EO Ultimo Dia Do Estudo Aceitam Pedido e o resultado esperado.
     *
     * @since 2.0
     */
    @Test
    void hojeEOUltimoDiaDoEstudoAceitamPedido() {
        prepararVinculos();
        when(solicitacoesReagendamento.saveAndFlush(
                org.mockito.ArgumentMatchers.any(SolicitacaoReagendamento.class)))
                .thenAnswer(invocacao -> invocacao.getArgument(0));

        Instant hoje = LocalDate.now(ZONA).atTime(14, 0).atZone(ZONA).toInstant();
        servico.pedirReagendamento(
                40L,
                new PedidoReagendamentoEntrada(hoje, null),
                participante);

        Instant ultimoDia = estudo.getDataFim().atTime(22, 0).atZone(ZONA).toInstant();
        servico.pedirReagendamento(
                40L,
                new PedidoReagendamentoEntrada(ultimoDia, "x".repeat(500)),
                participante);

        verify(solicitacoesReagendamento,
                org.mockito.Mockito.times(2)).saveAndFlush(
                        org.mockito.ArgumentMatchers.any(SolicitacaoReagendamento.class));
    }

    /**
     * Verifica o cenário de preparar Vinculos e o resultado esperado.
     *
     * @since 2.0
     */
    private void prepararVinculos() {
        when(visitasAgendadas.buscarEstudoIdDaVisitaDoParticipante(40L, 5L))
                .thenReturn(Optional.of(10L));
        when(estudos.bloquearPorId(10L)).thenReturn(Optional.of(estudo));
        when(visitasAgendadas.findById(40L)).thenReturn(Optional.of(visita));
    }

    /**
     * Verifica o cenário de executar e o resultado esperado.
     *
     * @param acao valor de acao
     * @since 2.0
     */
    private void executar(Acao acao) {
        executar(acao, participante);
    }

    /**
     * Verifica o cenário de executar e o resultado esperado.
     *
     * @param acao valor de acao
     * @param autenticado usuário autenticado que solicita a operação
     * @since 2.0
     */
    private void executar(Acao acao, UsuarioAutenticado autenticado) {
        if (acao == Acao.CONFIRMAR) {
            servico.confirmarPresenca(40L, autenticado);
        } else {
            servico.pedirReagendamento(
                    40L,
                    new PedidoReagendamentoEntrada(dataDesejadaValida(), null),
                    autenticado);
        }
    }

    /**
     * Verifica o cenário de verificar Nada Gravado e o resultado esperado.
     *
     * @since 2.0
     */
    private void verificarNadaGravado() {
        assertThat(visita.getPresencaConfirmadaEm()).isNull();
        verify(solicitacoesReagendamento, never()).saveAndFlush(any());
    }

    /**
     * Verifica o cenário de data Desejada Valida e o resultado esperado.
     *
     * @return resultado da operação
     * @since 2.0
     */
    private Instant dataDesejadaValida() {
        return LocalDate.now(ZONA).plusDays(3)
                .atTime(14, 0).atZone(ZONA).toInstant();
    }

    /**
     * Verifica o cenário de data Desejada Invalida e o resultado esperado.
     *
     * @return resultado da operação
     * @since 2.0
     */
    private Instant dataDesejadaInvalida() {
        return LocalDate.now(ZONA).minusDays(1)
                .atStartOfDay(ZONA).toInstant();
    }

    /**
     * Verifica o cenário de acoes e o resultado esperado.
     *
     * @return resultado da operação
     * @since 2.0
     */
    static Stream<Arguments> acoes() {
        return Stream.of(Acao.values()).map(Arguments::of);
    }

    /**
     * Verifica o cenário de acoes E Estados Estudo Invalidos e o resultado esperado.
     *
     * @return resultado da operação
     * @since 2.0
     */
    static Stream<Arguments> acoesEEstadosEstudoInvalidos() {
        return Stream.of(Acao.values())
                .flatMap(acao -> Stream.of(EstadoEstudo.values())
                        .filter(estado -> estado != EstadoEstudo.RECRUTAMENTO
                                && estado != EstadoEstudo.EXECUCAO)
                        .map(estado -> Arguments.of(acao, estado)));
    }

    /**
     * Verifica o cenário de acoes E Situacoes Visita Invalidas e o resultado esperado.
     *
     * @return resultado da operação
     * @since 2.0
     */
    static Stream<Arguments> acoesESituacoesVisitaInvalidas() {
        return Stream.of(Acao.values())
                .flatMap(acao -> Stream.of(SituacaoVisita.values())
                        .filter(situacao -> situacao != SituacaoVisita.AGENDADA)
                        .map(situacao -> Arguments.of(acao, situacao)));
    }

    /**
     * Verifica o cenário de acoes E Instantes Passados e o resultado esperado.
     *
     * @return resultado da operação
     * @since 2.0
     */
    static Stream<Arguments> acoesEInstantesPassados() {
        return Stream.of(Acao.values())
                .flatMap(acao -> Stream.of(
                                Instant.now().minusSeconds(60),
                                LocalDate.now(ZONA).minusDays(1)
                                        .atStartOfDay(ZONA).toInstant())
                        .map(dataHora -> Arguments.of(acao, dataHora)));
    }

    /**
     * Verifica o cenário de assert Codigo e o resultado esperado.
     *
     * @param acao valor de acao
     * @param codigo valor de codigo
     * @since 2.0
     */
    private void assertCodigo(Runnable acao, String codigo) {
        assertThatThrownBy(acao::run)
                .isInstanceOfSatisfying(RegraNegocioException.class,
                        erro -> assertThat(erro.getCodigo()).isEqualTo(codigo));
    }
}
