package br.edu.uepb.clinicalstudypb.estudos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import br.edu.uepb.clinicalstudypb.compartilhado.erro.RegraNegocioException;
import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.UsuarioAutenticado;
import br.edu.uepb.clinicalstudypb.estudos.EstadoEstudo;
import br.edu.uepb.clinicalstudypb.estudos.Estudo;
import br.edu.uepb.clinicalstudypb.estudos.Participacao;
import br.edu.uepb.clinicalstudypb.estudos.Protocolo;
import br.edu.uepb.clinicalstudypb.estudos.SituacaoParticipacao;
import br.edu.uepb.clinicalstudypb.estudos.SituacaoSolicitacao;
import br.edu.uepb.clinicalstudypb.estudos.SituacaoVisita;
import br.edu.uepb.clinicalstudypb.estudos.SolicitacaoRetirada;
import br.edu.uepb.clinicalstudypb.estudos.VisitaAgendada;
import br.edu.uepb.clinicalstudypb.estudos.VisitaPrevista;
import br.edu.uepb.clinicalstudypb.estudos.api.RetiradaEntrada;
import br.edu.uepb.clinicalstudypb.estudos.api.RetiradaResposta;
import br.edu.uepb.clinicalstudypb.estudos.api.SolicitacaoRetiradaResposta;
import br.edu.uepb.clinicalstudypb.estudos.repository.EstudoRepository;
import br.edu.uepb.clinicalstudypb.estudos.repository.ParticipacaoRepository;
import br.edu.uepb.clinicalstudypb.estudos.repository.SolicitacaoReagendamentoRepository;
import br.edu.uepb.clinicalstudypb.estudos.repository.SolicitacaoRetiradaRepository;
import br.edu.uepb.clinicalstudypb.estudos.repository.VisitaAgendadaRepository;
import br.edu.uepb.clinicalstudypb.usuarios.PerfilUsuario;
import br.edu.uepb.clinicalstudypb.usuarios.Usuario;

// <-------------------REGRAS DA RETIRADA------------------->
/**
 * Testa as regras do registro de retirada de participantes.
 *
 * @author Georis
 * @version 2.0
 * @since 16/11/2026
 */
@ExtendWith(MockitoExtension.class)
class RetiradaParticipanteServiceTest {

    @Mock private EstudoRepository estudos;
    @Mock private ParticipacaoRepository participacoes;
    @Mock private VisitaAgendadaRepository visitasAgendadas;
    @Mock private SolicitacaoRetiradaRepository solicitacoesRetirada;
    @Mock private SolicitacaoReagendamentoRepository solicitacoesReagendamento;

    @InjectMocks private RetiradaParticipanteService servico;

    private Estudo estudo;
    private Participacao participacao;
    private VisitaPrevista visitaPrevista;
    private Usuario usuarioCoordenador;
    private UsuarioAutenticado coordenador;

    // <-------------------PREPARAÇÃO DOS CENÁRIOS------------------->
    /**
     * Verifica o cenário de preparar Dados e o resultado esperado.
     *
     * @since 2.0
     */
    @BeforeEach
    void prepararDados() {
        LocalDate hoje = LocalDate.now();

        Usuario pesquisador = new Usuario("Pesquisador", "pesq@teste.com",
                "senha", PerfilUsuario.PESQUISADOR);
        usuarioCoordenador = new Usuario("Coordenador", "coord@teste.com",
                "senha", PerfilUsuario.COORDENADOR);
        ReflectionTestUtils.setField(usuarioCoordenador, "id", 1L);
        Usuario participante = new Usuario("Participante", "part@teste.com",
                "senha", PerfilUsuario.PARTICIPANTE);

        coordenador = new UsuarioAutenticado(usuarioCoordenador);

        estudo = new Estudo("Estudo", "Objetivo", pesquisador,
                hoje.minusDays(10), hoje.plusDays(90), 20);
        ReflectionTestUtils.setField(estudo, "id", 10L);
        estudo.alterarEstado(EstadoEstudo.RECRUTAMENTO, null);
        estudo.atribuirCoordenador(usuarioCoordenador);

        participacao = new Participacao(estudo, participante, Instant.now());
        ReflectionTestUtils.setField(participacao, "id", 20L);

        visitaPrevista = new VisitaPrevista(
                new Protocolo(estudo, false), "Visita inicial", null, 1);
        ReflectionTestUtils.setField(visitaPrevista, "id", 30L);
    }

    // <-------------------CASOS DE SUCESSO------------------->

    /**
     * Verifica o cenário de registra Retirada Em Recrutamento Ou Execucao e o resultado esperado.
     *
     * @param estado valor de estado
     * @since 2.0
     */
    @ParameterizedTest
    @EnumSource(value = EstadoEstudo.class, names = {"RECRUTAMENTO", "EXECUCAO"})
    void registraRetiradaEmRecrutamentoOuExecucao(EstadoEstudo estado) {
        ReflectionTestUtils.setField(estudo, "estado", estado);
        prepararVinculos();
        when(visitasAgendadas.findByParticipacao_IdAndSituacao(
                20L, SituacaoVisita.AGENDADA)).thenReturn(List.of());
        when(solicitacoesReagendamento
                .findByVisitaAgendada_Participacao_IdAndSituacaoOrderByIdAsc(
                        20L, br.edu.uepb.clinicalstudypb.estudos.SituacaoSolicitacao.PENDENTE))
                .thenReturn(List.of());
        when(participacoes.save(participacao)).thenReturn(participacao);

        RetiradaResposta resposta = servico.registrar(
                10L, 20L, new RetiradaEntrada("Participante desistiu"), coordenador);

        assertThat(resposta.participacaoId()).isEqualTo(20L);
        assertThat(resposta.situacao()).isEqualTo(SituacaoParticipacao.RETIRADA);
        assertThat(resposta.motivoRetirada()).isEqualTo("Participante desistiu");
        assertThat(resposta.retiradaPorId()).isEqualTo(1L);
        assertThat(resposta.dataRetirada()).isNotNull();
        assertThat(participacao.getSituacao()).isEqualTo(SituacaoParticipacao.RETIRADA);
    }

    /**
     * Verifica o cenário de cancela Visitas Pendentes E Preserva Visita Finalizada e o resultado esperado.
     *
     * @since 2.0
     */
    @Test
    void cancelaVisitasPendentesEPreservaVisitaFinalizada() {
        prepararVinculos();
        Instant agora = Instant.now();
        VisitaAgendada finalizada = visita(39L, agora.minus(2, ChronoUnit.DAYS));
        finalizada.registrarSituacao(
                SituacaoVisita.REALIZADA, null, usuarioCoordenador, agora);
        VisitaAgendada pendente = visita(40L, agora.plus(2, ChronoUnit.DAYS));
        when(visitasAgendadas.findByParticipacao_IdAndSituacao(
                20L, SituacaoVisita.AGENDADA)).thenReturn(List.of(pendente));
        when(solicitacoesReagendamento
                .findByVisitaAgendada_Participacao_IdAndSituacaoOrderByIdAsc(
                        20L, br.edu.uepb.clinicalstudypb.estudos.SituacaoSolicitacao.PENDENTE))
                .thenReturn(List.of());
        when(participacoes.save(participacao)).thenReturn(participacao);

        servico.registrar(10L, 20L, new RetiradaEntrada("Motivo"), coordenador);

        assertThat(pendente.getSituacao()).isEqualTo(SituacaoVisita.CANCELADA);
        assertThat(pendente.getMotivo())
                .isEqualTo("Retirada do participante");
        assertThat(pendente.getRegistradoPor()).isSameAs(usuarioCoordenador);
        assertThat(pendente.getRegistradoEm()).isNotNull();
        assertThat(finalizada.getSituacao()).isEqualTo(SituacaoVisita.REALIZADA);
        verify(visitasAgendadas).saveAll(List.of(pendente));
    }

    /**
     * Verifica o cenário de conclusao Do Pedido Usa Motivo Do Pedido E Registra Retirada Completa e o resultado esperado.
     *
     * @param estado valor de estado
     * @since 2.0
     */
    @ParameterizedTest
    @EnumSource(value = EstadoEstudo.class, names = {"RECRUTAMENTO", "EXECUCAO"})
    void conclusaoDoPedidoUsaMotivoDoPedidoERegistraRetiradaCompleta(EstadoEstudo estado) {
        if (estudo.getEstado() != estado) {
            estudo.alterarEstado(estado, null);
        }
        SolicitacaoRetirada pedido = prepararConclusao("Mudança de cidade");
        Instant agora = Instant.now();
        VisitaAgendada finalizada = visita(39L, agora.minus(2, ChronoUnit.DAYS));
        finalizada.registrarSituacao(
                SituacaoVisita.REALIZADA, null, usuarioCoordenador, agora);
        VisitaAgendada pendente = visita(40L, agora.plus(2, ChronoUnit.DAYS));
        when(visitasAgendadas.findByParticipacao_IdAndSituacao(
                20L, SituacaoVisita.AGENDADA)).thenReturn(List.of(pendente));
        when(solicitacoesReagendamento
                .findByVisitaAgendada_Participacao_IdAndSituacaoOrderByIdAsc(
                        20L, SituacaoSolicitacao.PENDENTE)).thenReturn(List.of());
        when(participacoes.save(participacao)).thenReturn(participacao);

        SolicitacaoRetiradaResposta resposta =
                servico.concluirSolicitacao(10L, 70L, coordenador);

        assertThat(resposta.situacao()).isEqualTo(SituacaoSolicitacao.CONCLUIDA);
        assertThat(resposta.respondidaPorId()).isEqualTo(1L);
        assertThat(resposta.encerradaEm()).isNotNull();
        assertThat(participacao.getSituacao()).isEqualTo(SituacaoParticipacao.RETIRADA);
        assertThat(participacao.getMotivoRetirada()).isEqualTo("Mudança de cidade");
        assertThat(participacao.getRetiradaPor()).isSameAs(usuarioCoordenador);
        assertThat(pendente.getSituacao()).isEqualTo(SituacaoVisita.CANCELADA);
        assertThat(pendente.getMotivo()).isEqualTo("Retirada do participante");
        assertThat(finalizada.getSituacao()).isEqualTo(SituacaoVisita.REALIZADA);
        assertThat(pedido.getSituacao()).isEqualTo(SituacaoSolicitacao.CONCLUIDA);
        assertThat(pedido.getRespondidaPor()).isSameAs(usuarioCoordenador);
        assertThat(pedido.getEncerradaEm()).isNotNull();
        assertThat(pedido.getEncerradaEm()).isEqualTo(participacao.getDataRetirada());
        assertThat(pendente.getRegistradoEm()).isEqualTo(pedido.getEncerradaEm());
        assertThat(pendente.getRegistradoPor()).isSameAs(usuarioCoordenador);
        assertThat(resposta.encerradaEm()).isEqualTo(pedido.getEncerradaEm());
        verify(visitasAgendadas).saveAll(List.of(pendente));
        verify(participacoes).save(participacao);
    }

    /**
     * Verifica o cenário de conclusao Sem Motivo Usa Texto Automatico Do Rf20 e o resultado esperado.
     *
     * @since 2.0
     */
    @Test
    void conclusaoSemMotivoUsaTextoAutomaticoDoRf20() {
        prepararConclusao(null);
        when(visitasAgendadas.findByParticipacao_IdAndSituacao(
                20L, SituacaoVisita.AGENDADA)).thenReturn(List.of());
        when(solicitacoesReagendamento
                .findByVisitaAgendada_Participacao_IdAndSituacaoOrderByIdAsc(
                        20L, SituacaoSolicitacao.PENDENTE)).thenReturn(List.of());
        when(participacoes.save(participacao)).thenReturn(participacao);

        servico.concluirSolicitacao(10L, 70L, coordenador);

        assertThat(participacao.getMotivoRetirada())
                .isEqualTo("Retirada voluntária solicitada pelo participante");
    }

    /**
     * Verifica o cenário de conclusao Cancela Pedidos De Reagendamento Pendente Conforme Modelagem e o resultado esperado.
     *
     * @since 2.0
     */
    @Test
    void conclusaoCancelaPedidosDeReagendamentoPendenteConformeModelagem() {
        prepararConclusao(null);
        when(visitasAgendadas.findByParticipacao_IdAndSituacao(
                20L, SituacaoVisita.AGENDADA)).thenReturn(List.of());
        var reagendamento = new br.edu.uepb.clinicalstudypb.estudos.SolicitacaoReagendamento(
                visita(50L, Instant.now().plus(3, ChronoUnit.DAYS)),
                Instant.now().plus(4, ChronoUnit.DAYS), null, Instant.now());
        when(solicitacoesReagendamento
                .findByVisitaAgendada_Participacao_IdAndSituacaoOrderByIdAsc(
                        20L, SituacaoSolicitacao.PENDENTE)).thenReturn(List.of(reagendamento));
        when(participacoes.save(participacao)).thenReturn(participacao);

        servico.concluirSolicitacao(10L, 70L, coordenador);

        assertThat(reagendamento.getSituacao()).isEqualTo(SituacaoSolicitacao.CANCELADA);
        assertThat(reagendamento.getRespondidaPor()).isNull();
        assertThat(reagendamento.getEncerradaEm()).isNotNull();
    }

    /**
     * Verifica o cenário de perfil Nao Coordenador Nao Acessa Repositorios Na Conclusao e o resultado esperado.
     *
     * @param perfil valor de perfil
     * @since 2.0
     */
    @ParameterizedTest
    @EnumSource(value = PerfilUsuario.class,
            names = {"ADMINISTRADOR", "PESQUISADOR", "PARTICIPANTE"})
    void perfilNaoCoordenadorNaoAcessaRepositoriosNaConclusao(PerfilUsuario perfil) {
        UsuarioAutenticado outro = new UsuarioAutenticado(new Usuario(
                "Sem permissao", "outro@teste.com", "senha", perfil));

        assertThatThrownBy(() -> servico.concluirSolicitacao(10L, 70L, outro))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(estudos, participacoes, visitasAgendadas,
                solicitacoesRetirada, solicitacoesReagendamento);
    }

    /**
     * Verifica o cenário de autenticacao Ausente Nao Pode Concluir Solicitacao e o resultado esperado.
     *
     * @since 2.0
     */
    @Test
    void autenticacaoAusenteNaoPodeConcluirSolicitacao() {
        assertThatThrownBy(() -> servico.concluirSolicitacao(10L, 70L, null))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(estudos, participacoes, visitasAgendadas,
                solicitacoesRetirada, solicitacoesReagendamento);
    }

    /**
     * Verifica o cenário de pedido De Outro Estudo Recebe404 e o resultado esperado.
     *
     * @since 2.0
     */
    @Test
    void pedidoDeOutroEstudoRecebe404() {
        when(estudos.bloquearPorIdECoordenadorId(10L, 1L))
                .thenReturn(Optional.of(estudo));
        when(solicitacoesRetirada.buscarPorIdEEstudoId(70L, 10L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> servico.concluirSolicitacao(10L, 70L, coordenador))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        erro -> assertThat(erro.getStatusCode().value()).isEqualTo(404));

        verifyNoInteractions(participacoes, visitasAgendadas, solicitacoesReagendamento);
    }

    /**
     * Verifica o cenário de coordenador Nao Vinculado Recebe404 Na Conclusao e o resultado esperado.
     *
     * @since 2.0
     */
    @Test
    void coordenadorNaoVinculadoRecebe404NaConclusao() {
        when(estudos.bloquearPorIdECoordenadorId(10L, 1L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> servico.concluirSolicitacao(10L, 70L, coordenador))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        erro -> assertThat(erro.getStatusCode().value()).isEqualTo(404));

        verifyNoInteractions(solicitacoesRetirada, participacoes, visitasAgendadas,
                solicitacoesReagendamento);
    }

    /**
     * Verifica o cenário de pedido Ja Concluido Nao Altera Participacao e o resultado esperado.
     *
     * @since 2.0
     */
    @Test
    void pedidoJaConcluidoNaoAlteraParticipacao() {
        SolicitacaoRetirada pedido = prepararConclusao(null);
        pedido.concluir(usuarioCoordenador, Instant.now());

        assertThatThrownBy(() -> servico.concluirSolicitacao(10L, 70L, coordenador))
                .isInstanceOfSatisfying(RegraNegocioException.class,
                        erro -> assertThat(erro.getCodigo())
                                .isEqualTo("SOLICITACAO_NAO_PENDENTE"));

        assertThat(participacao.getSituacao()).isEqualTo(SituacaoParticipacao.ATIVA);
        verifyNoInteractions(participacoes, visitasAgendadas, solicitacoesReagendamento);
    }

    /**
     * Verifica o cenário de conclusao Com Participacao Ja Retirada Nao Altera Pedido Visitas Nem Reagendamentos e o resultado esperado.
     *
     * @since 2.0
     */
    @Test
    void conclusaoComParticipacaoJaRetiradaNaoAlteraPedidoVisitasNemReagendamentos() {
        SolicitacaoRetirada pedido = prepararConclusao("Mudança de cidade");
        participacao.registrarRetirada(
                "Retirada anterior",
                Instant.now().minus(1, ChronoUnit.DAYS),
                usuarioCoordenador);

        assertThatThrownBy(() -> servico.concluirSolicitacao(10L, 70L, coordenador))
                .isInstanceOfSatisfying(RegraNegocioException.class,
                        erro -> assertThat(erro.getCodigo())
                                .isEqualTo("PARTICIPACAO_JA_RETIRADA"));

        assertThat(pedido.getSituacao()).isEqualTo(SituacaoSolicitacao.PENDENTE);
        assertThat(pedido.getRespondidaPor()).isNull();
        assertThat(pedido.getEncerradaEm()).isNull();
        assertThat(participacao.getMotivoRetirada()).isEqualTo("Retirada anterior");
        verifyNoInteractions(visitasAgendadas, solicitacoesReagendamento);
        verify(participacoes, never()).save(any());
    }

    /**
     * Verifica o cenário de estudo Em Estado Invalido Impede Conclusao e o resultado esperado.
     *
     * @param estado valor de estado
     * @since 2.0
     */
    @ParameterizedTest
    @EnumSource(value = EstadoEstudo.class, names = {"PLANEJAMENTO", "ENCERRADO"})
    void estudoEmEstadoInvalidoImpedeConclusao(EstadoEstudo estado) {
        ReflectionTestUtils.setField(estudo, "estado", estado);
        prepararConclusao(null);

        assertThatThrownBy(() -> servico.concluirSolicitacao(10L, 70L, coordenador))
                .isInstanceOfSatisfying(RegraNegocioException.class,
                        erro -> assertThat(erro.getCodigo())
                                .isEqualTo("ESTADO_ESTUDO_INVALIDO"));

        assertThat(participacao.getSituacao()).isEqualTo(SituacaoParticipacao.ATIVA);
        verifyNoInteractions(participacoes, visitasAgendadas, solicitacoesReagendamento);
    }

    /**
     * Verifica o cenário de retirada Direta Conclui Pedido Pendente e o resultado esperado.
     *
     * @since 2.0
     */
    @Test
    void retiradaDiretaConcluiPedidoPendente() {
        prepararVinculos();
        SolicitacaoRetirada pedido = pedido("Motivo");
        when(visitasAgendadas.findByParticipacao_IdAndSituacao(
                20L, SituacaoVisita.AGENDADA)).thenReturn(List.of());
        when(solicitacoesReagendamento
                .findByVisitaAgendada_Participacao_IdAndSituacaoOrderByIdAsc(
                        20L, SituacaoSolicitacao.PENDENTE)).thenReturn(List.of());
        when(solicitacoesRetirada.buscarPendentePorParticipacao(20L))
                .thenReturn(Optional.of(pedido));
        when(participacoes.save(participacao)).thenReturn(participacao);

        servico.registrar(10L, 20L, new RetiradaEntrada("Retirada"), coordenador);

        assertThat(pedido.getSituacao()).isEqualTo(SituacaoSolicitacao.CONCLUIDA);
        assertThat(pedido.getRespondidaPor()).isSameAs(usuarioCoordenador);
        assertThat(pedido.getEncerradaEm()).isNotNull();
    }

    /**
     * Verifica o cenário de aceita Motivo Nos Limites Permitidos e o resultado esperado.
     *
     * @param tamanho valor de tamanho
     * @since 2.0
     */
    @ParameterizedTest
    @ValueSource(ints = {1, 500})
    void aceitaMotivoNosLimitesPermitidos(int tamanho) {
        prepararVinculos();
        when(visitasAgendadas.findByParticipacao_IdAndSituacao(
                20L, SituacaoVisita.AGENDADA)).thenReturn(List.of());
        when(solicitacoesReagendamento
                .findByVisitaAgendada_Participacao_IdAndSituacaoOrderByIdAsc(
                        20L, br.edu.uepb.clinicalstudypb.estudos.SituacaoSolicitacao.PENDENTE))
                .thenReturn(List.of());
        when(participacoes.save(participacao)).thenReturn(participacao);

        RetiradaResposta resposta = servico.registrar(
                10L, 20L, new RetiradaEntrada("x".repeat(tamanho)), coordenador);

        assertThat(resposta.motivoRetirada()).hasSize(tamanho);
    }

    // <-------------------REJEIÇÕES------------------->

    /**
     * Verifica o cenário de impede Retirada Em Estado Invalido e o resultado esperado.
     *
     * @param estado valor de estado
     * @since 2.0
     */
    @ParameterizedTest
    @EnumSource(value = EstadoEstudo.class, names = {"PLANEJAMENTO", "ENCERRADO"})
    void impedeRetiradaEmEstadoInvalido(EstadoEstudo estado) {
        ReflectionTestUtils.setField(estudo, "estado", estado);
        when(estudos.bloquearPorIdECoordenadorId(10L, 1L))
                .thenReturn(Optional.of(estudo));

        assertThatThrownBy(() -> servico.registrar(
                10L, 20L, new RetiradaEntrada("Motivo"), coordenador))
                .isInstanceOfSatisfying(RegraNegocioException.class,
                        erro -> assertThat(erro.getCodigo())
                                .isEqualTo("ESTADO_ESTUDO_INVALIDO"));

        verifyNoInteractions(participacoes, visitasAgendadas);
    }

    /**
     * Verifica o cenário de perfil Sem Permissao Nao Pode Registrar Retirada e o resultado esperado.
     *
     * @param perfil valor de perfil
     * @since 2.0
     */
    @ParameterizedTest
    @EnumSource(value = PerfilUsuario.class,
            names = {"ADMINISTRADOR", "PESQUISADOR", "PARTICIPANTE"})
    void perfilSemPermissaoNaoPodeRegistrarRetirada(PerfilUsuario perfil) {
        UsuarioAutenticado autenticado = new UsuarioAutenticado(
                new Usuario("Sem permissao", "x@teste.com", "senha", perfil));

        assertThatThrownBy(() -> servico.registrar(
                10L, 20L, new RetiradaEntrada("Motivo"), autenticado))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(estudos, participacoes, visitasAgendadas);
    }

    /**
     * Verifica o cenário de autenticacao Ausente Nao Pode Registrar Retirada e o resultado esperado.
     *
     * @since 2.0
     */
    @Test
    void autenticacaoAusenteNaoPodeRegistrarRetirada() {
        assertThatThrownBy(() -> servico.registrar(
                10L, 20L, new RetiradaEntrada("Motivo"), null))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(estudos, participacoes, visitasAgendadas);
    }

    /**
     * Verifica o cenário de coordenador Nao Vinculado Recebe404 e o resultado esperado.
     *
     * @since 2.0
     */
    @Test
    void coordenadorNaoVinculadoRecebe404() {
        when(estudos.bloquearPorIdECoordenadorId(10L, 1L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> servico.registrar(
                10L, 20L, new RetiradaEntrada("Motivo"), coordenador))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        erro -> assertThat(erro.getStatusCode().value())
                                .isEqualTo(404));

        verifyNoInteractions(participacoes, visitasAgendadas);
    }

    /**
     * Verifica o cenário de participacao De Outro Estudo Recebe404 e o resultado esperado.
     *
     * @since 2.0
     */
    @Test
    void participacaoDeOutroEstudoRecebe404() {
        when(estudos.bloquearPorIdECoordenadorId(10L, 1L))
                .thenReturn(Optional.of(estudo));
        Estudo outro = new Estudo("Outro", "Objetivo", estudo.getResponsavel(),
                LocalDate.now(), LocalDate.now().plusDays(5), 5);
        ReflectionTestUtils.setField(outro, "id", 99L);
        Participacao alheia = new Participacao(outro,
                new Usuario("P", "p@teste.com", "senha", PerfilUsuario.PARTICIPANTE),
                Instant.now());
        when(participacoes.findById(20L)).thenReturn(Optional.of(alheia));

        assertThatThrownBy(() -> servico.registrar(
                10L, 20L, new RetiradaEntrada("Motivo"), coordenador))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        erro -> assertThat(erro.getStatusCode().value())
                                .isEqualTo(404));

        verifyNoInteractions(visitasAgendadas);
    }

    /**
     * Verifica o cenário de participacao Inexistente Recebe404 e o resultado esperado.
     *
     * @since 2.0
     */
    @Test
    void participacaoInexistenteRecebe404() {
        when(estudos.bloquearPorIdECoordenadorId(10L, 1L))
                .thenReturn(Optional.of(estudo));
        when(participacoes.findById(20L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servico.registrar(
                10L, 20L, new RetiradaEntrada("Motivo"), coordenador))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        erro -> assertThat(erro.getStatusCode().value())
                                .isEqualTo(404));

        verifyNoInteractions(visitasAgendadas);
    }

    /**
     * Verifica o cenário de retirada Eh Irreversivel E Impede Segundo Registro e o resultado esperado.
     *
     * @since 2.0
     */
    @Test
    void retiradaEhIrreversivelEImpedeSegundoRegistro() {
        prepararVinculos();
        participacao.registrarRetirada(
                "Primeira", Instant.now(), usuarioCoordenador);

        assertThatThrownBy(() -> servico.registrar(
                10L, 20L, new RetiradaEntrada("Segunda"), coordenador))
                .isInstanceOfSatisfying(RegraNegocioException.class,
                        erro -> assertThat(erro.getCodigo())
                                .isEqualTo("PARTICIPACAO_JA_RETIRADA"));

        assertThat(participacao.getMotivoRetirada()).isEqualTo("Primeira");
        verifyNoInteractions(visitasAgendadas);
        verify(participacoes, never()).save(any());
    }

    /**
     * Verifica o cenário de rejeita Motivo Vazio Sem Alterar Participacao e o resultado esperado.
     *
     * @param motivo motivo informado para a operação
     * @since 2.0
     */
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void rejeitaMotivoVazioSemAlterarParticipacao(String motivo) {
        prepararVinculos();

        assertThatThrownBy(() -> servico.registrar(
                10L, 20L, new RetiradaEntrada(motivo), coordenador))
                .isInstanceOfSatisfying(RegraNegocioException.class,
                        erro -> assertThat(erro.getCodigo())
                                .isEqualTo("MOTIVO_RETIRADA_INVALIDO"));

        assertThat(participacao.getSituacao()).isEqualTo(SituacaoParticipacao.ATIVA);
        verifyNoInteractions(visitasAgendadas);
        verify(participacoes, never()).save(any());
    }

    /**
     * Verifica o cenário de rejeita Motivo Acima Do Limite e o resultado esperado.
     *
     * @since 2.0
     */
    @Test
    void rejeitaMotivoAcimaDoLimite() {
        prepararVinculos();

        assertThatThrownBy(() -> servico.registrar(
                10L, 20L, new RetiradaEntrada("x".repeat(501)), coordenador))
                .isInstanceOfSatisfying(RegraNegocioException.class,
                        erro -> assertThat(erro.getCodigo())
                                .isEqualTo("MOTIVO_RETIRADA_INVALIDO"));

        assertThat(participacao.getSituacao()).isEqualTo(SituacaoParticipacao.ATIVA);
        verifyNoInteractions(visitasAgendadas);
    }

    // <-------------------APOIO AOS CENÁRIOS------------------->

    /**
     * Verifica o cenário de preparar Vinculos e o resultado esperado.
     *
     * @since 2.0
     */
    private void prepararVinculos() {
        when(estudos.bloquearPorIdECoordenadorId(10L, 1L))
                .thenReturn(Optional.of(estudo));
        when(participacoes.findById(20L)).thenReturn(Optional.of(participacao));
    }

    /**
     * Verifica o cenário de preparar Conclusao e o resultado esperado.
     *
     * @param motivo motivo informado para a operação
     * @return resultado da operação
     * @since 2.0
     */
    private SolicitacaoRetirada prepararConclusao(String motivo) {
        when(estudos.bloquearPorIdECoordenadorId(10L, 1L))
                .thenReturn(Optional.of(estudo));
        SolicitacaoRetirada pedido = pedido(motivo);
        when(solicitacoesRetirada.buscarPorIdEEstudoId(70L, 10L))
                .thenReturn(Optional.of(pedido));
        return pedido;
    }

    /**
     * Verifica o cenário de pedido e o resultado esperado.
     *
     * @param motivo motivo informado para a operação
     * @return resultado da operação
     * @since 2.0
     */
    private SolicitacaoRetirada pedido(String motivo) {
        SolicitacaoRetirada pedido = new SolicitacaoRetirada(
                participacao, motivo, Instant.now());
        ReflectionTestUtils.setField(pedido, "id", 70L);
        return pedido;
    }

    /**
     * Verifica o cenário de visita e o resultado esperado.
     *
     * @param id identificador do registro
     * @param dataHora data e hora relacionadas à operação
     * @return resultado da operação
     * @since 2.0
     */
    private VisitaAgendada visita(Long id, Instant dataHora) {
        VisitaAgendada visita = new VisitaAgendada(
                participacao, visitaPrevista, dataHora);
        ReflectionTestUtils.setField(visita, "id", id);
        return visita;
    }
}
