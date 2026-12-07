package br.edu.uepb.clinicalstudypb.estudos.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.hamcrest.Matchers.nullValue;

import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.ConfiguracaoSeguranca;
import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.RespostaErroSeguranca;
import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.UsuarioAutenticado;
import br.edu.uepb.clinicalstudypb.estudos.EstadoEstudo;
import br.edu.uepb.clinicalstudypb.estudos.SituacaoParticipacao;
import br.edu.uepb.clinicalstudypb.estudos.SituacaoVisita;
import br.edu.uepb.clinicalstudypb.estudos.SituacaoSolicitacao;
import br.edu.uepb.clinicalstudypb.estudos.service.ParticipanteConsultaService;
import br.edu.uepb.clinicalstudypb.usuarios.PerfilUsuario;
import br.edu.uepb.clinicalstudypb.usuarios.Usuario;
import br.edu.uepb.clinicalstudypb.usuarios.repository.UsuarioRepository;
import br.edu.uepb.clinicalstudypb.usuarios.service.AutenticacaoService;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

// <-------------------CONTRATO HTTP DAS CONSULTAS DO PARTICIPANTE------------------->
/**
 * Testa permissões por perfil, sessão e o formato das respostas das rotas do aplicativo.
 *
 * @author Georis
 * @version 2.0
 * @since 29/11/2026
 */
@WebMvcTest(ParticipanteConsultaController.class)
@Import({
        ConfiguracaoSeguranca.class,
        RespostaErroSeguranca.class,
        AutenticacaoService.class
})
class ParticipanteConsultaControllerTest {

    private static final String[] ROTAS = {
        "/participante/estudos",
        "/participante/visitas/proximas",
        "/participante/visitas/historico"
    };

    @Autowired private MockMvc mvc;
    @MockitoBean private UsuarioRepository usuarios;
    @MockitoBean private ParticipanteConsultaService consultas;

    private Usuario participante;

    /**
     * Prepara os dados, usuários e vínculos necessários ao cenário de teste.
     *
     * @since 2.0
     */
    @BeforeEach
    void preparar() {
        participante = conta(5L, PerfilUsuario.PARTICIPANTE);
        when(usuarios.findById(5L)).thenReturn(Optional.of(participante));
    }

    /**
     * Participante consulta estudos sem expor campos de gestão.
     *
     * @since 2.0
     */
    @Test
    void participanteConsultaEstudosSemExporCamposDeGestao() throws Exception {
        when(consultas.listarEstudos(any(UsuarioAutenticado.class)))
                .thenReturn(List.of(new ParticipanteEstudoResposta(30L, "Estudo", "Objetivo",
                        EstadoEstudo.EXECUCAO, LocalDate.parse("2026-11-01"),
                        LocalDate.parse("2026-12-01"), SituacaoParticipacao.RETIRADA,
                        Instant.parse("2026-11-10T12:00:00Z"),
                        Instant.parse("2026-11-20T14:00:00Z"), List.of())));

        mvc.perform(get("/participante/estudos").with(user(new UsuarioAutenticado(participante))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].estudoId").value(30))
                .andExpect(jsonPath("$[0].situacaoParticipacao").value("RETIRADA"))
                .andExpect(jsonPath("$[0].dataInclusao").value("2026-11-10T12:00:00Z"))
                .andExpect(jsonPath("$[0].dataRetirada").value("2026-11-20T14:00:00Z"))
                .andExpect(jsonPath("$[0].solicitacoesRetirada").isArray())
                .andExpect(jsonPath("$[0].solicitacoesRetirada").isEmpty())
                .andExpect(jsonPath("$[0].limiteParticipantes").doesNotExist())
                .andExpect(jsonPath("$[0].responsavel").doesNotExist());
    }

    /**
     * Participante consulta próximas visitas sem expor motivo.
     *
     * @since 2.0
     */
    @Test
    void participanteConsultaProximasVisitasSemExporMotivo() throws Exception {
        Instant confirmada = Instant.parse("2026-11-20T12:30:00Z");
        SolicitacaoReagendamentoParticipanteResposta pedidoAprovado =
                new SolicitacaoReagendamentoParticipanteResposta(
                        601L, SituacaoSolicitacao.APROVADA,
                        Instant.parse("2026-11-20T13:30:00Z"),
                        Instant.parse("2026-11-22T13:30:00Z"),
                        "Consulta", Instant.parse("2026-11-20T12:30:00Z"),
                        Instant.parse("2026-11-21T13:30:00Z"), null,
                        Instant.parse("2026-11-20T14:30:00Z"));
        SolicitacaoReagendamentoParticipanteResposta pedidoPendente =
                new SolicitacaoReagendamentoParticipanteResposta(
                        602L, SituacaoSolicitacao.PENDENTE,
                        Instant.parse("2026-11-20T13:30:00Z"),
                        Instant.parse("2026-11-23T13:30:00Z"),
                        "Compromisso de trabalho", Instant.parse("2026-11-20T13:30:00Z"),
                        null, null, null);
        when(consultas.listarProximasVisitas(eq(null), any(UsuarioAutenticado.class)))
                .thenReturn(List.of(new ProximaVisitaParticipanteResposta(
                        501L, 30L, "Estudo", "Visita inicial",
                        Instant.parse("2026-11-20T13:30:00Z"),
                        confirmada, List.of(pedidoAprovado, pedidoPendente))));

        mvc.perform(get("/participante/visitas/proximas")
                        .with(user(new UsuarioAutenticado(participante))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].visitaAgendadaId").value(501))
                .andExpect(jsonPath("$[0].nomeVisita").value("Visita inicial"))
                .andExpect(jsonPath("$[0].dataHora").value("2026-11-20T13:30:00Z"))
                .andExpect(jsonPath("$[0].motivo").doesNotExist())
                .andExpect(jsonPath("$[0].resultados").doesNotExist())
                .andExpect(jsonPath("$[0].presencaConfirmadaEm").value(
                        "2026-11-20T12:30:00Z"))
                .andExpect(jsonPath("$[0].solicitacoesReagendamento[0].situacao")
                        .value("APROVADA"))
                .andExpect(jsonPath("$[0].solicitacoesReagendamento[0].motivo")
                        .value("Consulta"))
                .andExpect(jsonPath("$[0].solicitacoesReagendamento[0].dataHoraAprovada")
                        .value("2026-11-21T13:30:00Z"))
                .andExpect(jsonPath("$[0].solicitacoesReagendamento[0].respondidaPor")
                        .doesNotExist())
                .andExpect(jsonPath("$[0].solicitacoesReagendamento[0].respondidaPorId")
                        .doesNotExist())
                .andExpect(jsonPath("$[0].solicitacoesReagendamento[1].situacao")
                        .value("PENDENTE"))
                .andExpect(jsonPath("$[0].solicitacoesReagendamento[1].respondidaPor")
                        .doesNotExist())
                .andExpect(jsonPath("$[0].solicitacoesReagendamento[1].respondidaPorId")
                        .doesNotExist());
    }

    /**
     * Participante consulta histórico filtrando por estudo sem expor dados internos.
     *
     * @since 2.0
     */
    @Test
    void participanteConsultaHistoricoFiltrandoPorEstudoSemExporDadosInternos() throws Exception {
        Instant confirmada = Instant.parse("2026-11-09T12:30:00Z");
        SolicitacaoReagendamentoParticipanteResposta recusada =
                new SolicitacaoReagendamentoParticipanteResposta(
                        701L, SituacaoSolicitacao.RECUSADA,
                        Instant.parse("2026-11-10T13:30:00Z"),
                        Instant.parse("2026-11-12T13:30:00Z"),
                        "Consulta médica", Instant.parse("2026-11-08T12:30:00Z"),
                        null, "Não há disponibilidade nesse horário.",
                        Instant.parse("2026-11-08T14:30:00Z"));
        SolicitacaoReagendamentoParticipanteResposta cancelada =
                new SolicitacaoReagendamentoParticipanteResposta(
                        702L, SituacaoSolicitacao.CANCELADA,
                        Instant.parse("2026-11-10T13:30:00Z"),
                        Instant.parse("2026-11-13T13:30:00Z"),
                        null, Instant.parse("2026-11-07T12:30:00Z"),
                        null, null, Instant.parse("2026-11-07T14:30:00Z"));
        when(consultas.listarHistorico(eq(30L), any(UsuarioAutenticado.class)))
                .thenReturn(List.of(
                        new HistoricoVisitaParticipanteResposta(
                                499L, 30L, "Estudo", "Visita anterior",
                                Instant.parse("2026-11-10T13:30:00Z"),
                                SituacaoVisita.AUSENTE,
                                confirmada, List.of(recusada, cancelada)),
                        new HistoricoVisitaParticipanteResposta(
                                498L, 30L, "Estudo", "Visita cancelada",
                                Instant.parse("2026-11-09T13:30:00Z"),
                                SituacaoVisita.CANCELADA, null, List.of())));

        mvc.perform(get("/participante/visitas/historico").param("estudoId", "30")
                        .with(user(new UsuarioAutenticado(participante))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].situacao").value("AUSENTE"))
                .andExpect(jsonPath("$[0].presencaConfirmadaEm")
                        .value("2026-11-09T12:30:00Z"))
                .andExpect(jsonPath("$[0].resultados").doesNotExist())
                .andExpect(jsonPath("$[0].motivo").doesNotExist())
                .andExpect(jsonPath("$[0].registradoPor").doesNotExist())
                .andExpect(jsonPath("$[0].solicitacoesReagendamento[0].situacao")
                        .value("RECUSADA"))
                .andExpect(jsonPath("$[0].solicitacoesReagendamento[0].justificativaRecusa")
                        .value("Não há disponibilidade nesse horário."))
                .andExpect(jsonPath("$[0].solicitacoesReagendamento[0].dataHoraAprovada")
                        .value(nullValue()))
                .andExpect(jsonPath("$[0].solicitacoesReagendamento[0].encerradaEm")
                        .value("2026-11-08T14:30:00Z"))
                .andExpect(jsonPath("$[0].solicitacoesReagendamento[0].respondidaPor")
                        .doesNotExist())
                .andExpect(jsonPath("$[0].solicitacoesReagendamento[0].respondidaPorId")
                        .doesNotExist())
                .andExpect(jsonPath("$[0].solicitacoesReagendamento[1].situacao")
                        .value("CANCELADA"))
                .andExpect(jsonPath("$[0].solicitacoesReagendamento[1].encerradaEm")
                        .value("2026-11-07T14:30:00Z"))
                .andExpect(jsonPath("$[0].solicitacoesReagendamento[1].respondidaPor")
                        .doesNotExist())
                .andExpect(jsonPath("$[0].solicitacoesReagendamento[1].respondidaPorId")
                        .doesNotExist())
                .andExpect(jsonPath("$[1].solicitacoesReagendamento").isArray())
                .andExpect(jsonPath("$[1].solicitacoesReagendamento").isEmpty())
                .andExpect(jsonPath("$[1].presencaConfirmadaEm").value(nullValue()));

        verify(consultas).listarHistorico(eq(30L), any(UsuarioAutenticado.class));
    }

    /**
     * Estudo sem vínculo recebe HTTP 404.
     *
     * @since 2.0
     */
    @Test
    void estudoSemVinculoRecebe404() throws Exception {
        when(consultas.listarProximasVisitas(eq(99L), any(UsuarioAutenticado.class)))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Estudo não encontrado."));

        mvc.perform(get("/participante/visitas/proximas").param("estudoId", "99")
                        .with(user(new UsuarioAutenticado(participante))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("RECURSO_NAO_ENCONTRADO"));
    }

    /**
     * Estudo ID não numérico recebe HTTP 400.
     *
     * @since 2.0
     */
    @Test
    void estudoIdNaoNumericoRecebe400() throws Exception {
        mvc.perform(get("/participante/visitas/historico").param("estudoId", "abc")
                        .with(user(new UsuarioAutenticado(participante))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("REQUISICAO_INVALIDA"));
    }

    /**
     * Outros perfis recebem HTTP 403.
     *
     * @param perfil perfil atribuído à conta usada no cenário
     * @since 2.0
     */
    @ParameterizedTest
    @EnumSource(value = PerfilUsuario.class,
            names = {"ADMINISTRADOR", "PESQUISADOR", "COORDENADOR"})
    void outrosPerfisRecebem403(PerfilUsuario perfil) throws Exception {
        Usuario outro = conta(50L, perfil);
        when(usuarios.findById(50L)).thenReturn(Optional.of(outro));

        for (String rota : ROTAS) {
            mvc.perform(get(rota).with(user(new UsuarioAutenticado(outro))))
                    .andExpect(status().isForbidden());
        }

        verify(consultas, never()).listarEstudos(any());
    }

    /**
     * Sem login recebe HTTP 401.
     *
     * @since 2.0
     */
    @Test
    void semLoginRecebe401() throws Exception {
        for (String rota : ROTAS) {
            mvc.perform(get(rota)).andExpect(status().isUnauthorized());
        }
    }

    /**
     * Cria uma conta de teste com o perfil informado.
     *
     * @param id identificador atribuído à conta de teste
     * @param perfil perfil atribuído à conta usada no cenário
     * @return conta persistida com o perfil informado para o teste
     * @since 2.0
     */
    private Usuario conta(Long id, PerfilUsuario perfil) {
        Usuario usuario = new Usuario("Usuario " + id, "usuario" + id + "@teste.com",
                "senha-ficticia", perfil);
        ReflectionTestUtils.setField(usuario, "id", id);
        return usuario;
    }
}
