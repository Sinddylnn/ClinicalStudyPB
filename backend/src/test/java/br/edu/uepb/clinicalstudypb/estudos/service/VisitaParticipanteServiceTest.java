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
     * Identifica a confirmação de presença ou o pedido de reagendamento exercitado pelo teste.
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
     * Prepara os dados, usuários e vínculos necessários ao cenário de teste.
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
     * Confirma presença em recrutamento ou execução.
     *
     * @param estado estado do estudo usado para parametrizar o teste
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
     * Confirmar de novo atualiza a confirmação sem erro.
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
     * Visita de outra conta retorna HTTP 404 sem bloqueio ou salvamento.
     *
     * @param acao operação do serviço exercitada pelo teste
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
     * Visita inexistente retorna HTTP 404 depois do bloqueio.
     *
     * @param acao operação do serviço exercitada pelo teste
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
     * Estudo inexistente retorna HTTP 404 sem alterar visita.
     *
     * @param acao operação do serviço exercitada pelo teste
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
     * Perfil diferente e nulo recebem acesso negado sem interação.
     *
     * @param acao operação do serviço exercitada pelo teste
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
     * Rejeita a operação quando a participação já foi retirada.
     *
     * @param acao operação do serviço exercitada pelo teste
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
     * Estudo fora dos estados permitidos rejeita.
     *
     * @param acao operação do serviço exercitada pelo teste
     * @param estado estado do estudo usado para parametrizar o teste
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
     * Rejeita a operação quando a visita não está agendada.
     *
     * @param acao operação do serviço exercitada pelo teste
     * @param situacao situação da visita que deve ser rejeitada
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
     * Rejeita visitas com data de hoje ou do dia anterior.
     *
     * @param acao operação do serviço exercitada pelo teste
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
     * Bloqueia estudo antes de reler visita.
     *
     * @param acao operação do serviço exercitada pelo teste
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
     * Mantém a confirmação da visita e registra o pedido de reagendamento pendente.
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
     * Rejeita o pedido duplicado sem persistir um novo registro.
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
     * Rejeita a data ausente antes de verificar se já existe pedido pendente.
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
     * Prioriza a rejeição por participação retirada quando estado e visita também são inválidos.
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
     * Estado inválido vence data inválida no pedido.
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
     * Visita passada vence data inválida no pedido.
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
     * Data inválida vence pedido pendente no pedido.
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
     * Hoje e o último dia do estudo aceitam pedido.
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
     * Configura os vínculos entre estudo, participação, visita e usuário necessários ao cenário.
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
     * Executa a confirmação de presença ou o pedido de reagendamento conforme a ação informada.
     *
     * @param acao operação do serviço exercitada pelo teste
     * @since 2.0
     */
    private void executar(Acao acao) {
        executar(acao, participante);
    }

    /**
     * Executa a confirmação de presença ou o pedido de reagendamento conforme a ação informada.
     *
     * @param acao operação do serviço exercitada pelo teste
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
     * Verifica que a confirmação da visita e o pedido de reagendamento não foram persistidos.
     *
     * @since 2.0
     */
    private void verificarNadaGravado() {
        assertThat(visita.getPresencaConfirmadaEm()).isNull();
        verify(solicitacoesReagendamento, never()).saveAndFlush(any());
    }

    /**
     * Retorna uma data futura dentro do período permitido para o estudo.
     *
     * @return data e hora que atendem ao período permitido para reagendamento
     * @since 2.0
     */
    private Instant dataDesejadaValida() {
        return LocalDate.now(ZONA).plusDays(3)
                .atTime(14, 0).atZone(ZONA).toInstant();
    }

    /**
     * Retorna uma data anterior ao dia atual para exercitar a rejeição da visita.
     *
     * @return data e hora fora do período permitido para reagendamento
     * @since 2.0
     */
    private Instant dataDesejadaInvalida() {
        return LocalDate.now(ZONA).minusDays(1)
                .atStartOfDay(ZONA).toInstant();
    }

    /**
     * Fornece as ações do participante usadas nos testes parametrizados.
     *
     * @return casos parametrizados de ações do participante sobre a visita
     * @since 2.0
     */
    static Stream<Arguments> acoes() {
        return Stream.of(Acao.values()).map(Arguments::of);
    }

    /**
     * Combina as ações com estados do estudo que devem impedir a operação do participante.
     *
     * @return combinações de ação e estado de estudo que devem ser rejeitadas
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
     * Combina as ações com situações de visita diferentes de {@code AGENDADA}.
     *
     * @return combinações de ação e situação da visita que devem ser rejeitadas
     * @since 2.0
     */
    static Stream<Arguments> acoesESituacoesVisitaInvalidas() {
        return Stream.of(Acao.values())
                .flatMap(acao -> Stream.of(SituacaoVisita.values())
                        .filter(situacao -> situacao != SituacaoVisita.AGENDADA)
                        .map(situacao -> Arguments.of(acao, situacao)));
    }

    /**
     * Combina as ações com datas de visita anteriores ao momento atual.
     *
     * @return combinações de ação e instante passado que devem ser rejeitadas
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
     * Verifica que a operação lança uma exceção de regra de negócio com o código informado.
     *
     * @param acao operação do serviço exercitada pelo teste
     * @param codigo código de erro esperado na resposta
     * @since 2.0
     */
    private void assertCodigo(Runnable acao, String codigo) {
        assertThatThrownBy(acao::run)
                .isInstanceOfSatisfying(RegraNegocioException.class,
                        erro -> assertThat(erro.getCodigo()).isEqualTo(codigo));
    }
}
