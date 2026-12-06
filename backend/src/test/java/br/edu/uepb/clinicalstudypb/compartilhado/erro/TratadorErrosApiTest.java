package br.edu.uepb.clinicalstudypb.compartilhado.erro;

import br.edu.uepb.clinicalstudypb.estudos.repository.EstudoRepository;
import br.edu.uepb.clinicalstudypb.estudos.repository.ProtocoloRepository;
import br.edu.uepb.clinicalstudypb.estudos.repository.ResultadoAtividadeRepository;
import br.edu.uepb.clinicalstudypb.estudos.repository.SolicitacaoReagendamentoRepository;
import br.edu.uepb.clinicalstudypb.estudos.repository.SolicitacaoRetiradaRepository;
import br.edu.uepb.clinicalstudypb.estudos.repository.VisitaAgendadaRepository;
import br.edu.uepb.clinicalstudypb.estudos.repository.CriterioRepository;
import br.edu.uepb.clinicalstudypb.estudos.repository.VisitaPrevistaRepository;
import br.edu.uepb.clinicalstudypb.estudos.repository.ParticipacaoRepository;
import br.edu.uepb.clinicalstudypb.usuarios.repository.UsuarioRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.dao.DataIntegrityViolationException;
import org.hibernate.exception.ConstraintViolationException;
import br.edu.uepb.clinicalstudypb.estudos.repository.AtividadePrevistaRepository;
import br.edu.uepb.clinicalstudypb.estudos.repository.CorrecaoVisitaRepository;
import br.edu.uepb.clinicalstudypb.recrutamento.repository.CandidatoRepository;
import br.edu.uepb.clinicalstudypb.recrutamento.repository.AvaliacaoElegibilidadeRepository;
import br.edu.uepb.clinicalstudypb.recrutamento.repository.RespostaElegibilidadeRepository;
import br.edu.uepb.clinicalstudypb.estudos.repository.CorrecaoVisitaRepository;
import br.edu.uepb.clinicalstudypb.estudos.repository.ResultadoAtividadeRepository;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// <-------------------TESTES DO CONTRATO HTTP DE ERROS------------------->
/**
 * Verifica o contrato de erros usando a aplicação real e requisições simuladas.
 *
 * <p>Os cenários não precisam de PostgreSQL nem de uma porta HTTP aberta.</p>
 *
 * @see TratadorErrosApi
 * @author Georis
 * @version 2.0
 * @since 20/10/2026
 */
@SpringBootTest(properties =
        "spring.autoconfigure.exclude=" +
        "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration," +
        "org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration," +
        "org.springframework.boot.flyway.autoconfigure.FlywayAutoConfiguration")
// Os filtros são verificados nos testes de autenticação; aqui o foco é o contrato MVC
@AutoConfigureMockMvc(addFilters = false)
@Import(TratadorErrosApiTest.ControllerDeTeste.class)
class TratadorErrosApiTest {

    @MockitoBean
    private br.edu.uepb.clinicalstudypb.recrutamento.repository.ConsentimentoRepository consentimentoRepository;

    @MockitoBean
    private UsuarioRepository usuarios;

    @MockitoBean
    private EstudoRepository estudos;

    @MockitoBean
    private CandidatoRepository candidatoRepository;

    @MockitoBean
    private AvaliacaoElegibilidadeRepository avaliacaoElegibilidadeRepository;

    @MockitoBean
    private RespostaElegibilidadeRepository respostaElegibilidadeRepository;

    @MockitoBean
    private VisitaAgendadaRepository visitaAgendadaRepository;

    @MockitoBean private ProtocoloRepository protocoloRepository;
    @MockitoBean private CriterioRepository criterioRepository;
    @MockitoBean private VisitaPrevistaRepository visitaPrevistaRepository;
    @MockitoBean private AtividadePrevistaRepository atividadePrevistaRepository;
    @MockitoBean private ParticipacaoRepository participacaoRepository;
    @MockitoBean
    private CorrecaoVisitaRepository correcaoVisitaRepository;
    @MockitoBean
    private ResultadoAtividadeRepository resultadoAtividadeRepository;
    @MockitoBean
    private SolicitacaoReagendamentoRepository solicitacaoReagendamentoRepository;
    @MockitoBean
    private SolicitacaoRetiradaRepository solicitacaoRetiradaRepository;

    @Autowired
    private MockMvc mockMvc;

    /**
     * Confere a rejeição de um campo obrigatório preenchido apenas com espaços.
     *
     * @throws Exception se ocorrer uma falha ao executar a requisição simulada
     * @since 1.0
     */
    @Test
    void rejeitaCampoObrigatorioVazioComMensagemDoCampo() throws Exception {
        mockMvc.perform(post("/__teste/validacao")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("VALIDACAO_INVALIDA"))
                .andExpect(jsonPath("$.errosCampos.nome").value("Informe o nome."));
    }

    /**
     * Confere que dados válidos são aceitos sem acionar o tratamento de erros.
     *
     * @throws Exception se ocorrer uma falha ao executar a requisição simulada
     * @since 1.0
     */
    @Test
    void aceitaEntradaValidaSemAcionarTratamentoDeErro() throws Exception {
        mockMvc.perform(post("/__teste/validacao")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Pessoa fictícia\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Pessoa fictícia"));
    }

    /**
     * Confere a resposta para JSON malformado sem divulgar detalhes de sua leitura.
     *
     * @throws Exception se ocorrer uma falha ao executar a requisição simulada
     * @since 1.0
     */
    @Test
    void padronizaJsonMalformadoSemExporDetalhesDoParser() throws Exception {
        mockMvc.perform(post("/__teste/validacao")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("REQUISICAO_INVALIDA"))
                .andExpect(jsonPath("$.mensagem").value("Confira o formato e os dados da requisição."))
                .andExpect(jsonPath("$.errosCampos").doesNotExist())
                .andExpect(jsonPath("$.trace").doesNotExist());
    }

    /**
     * Confere a preservação do código e da mensagem de uma regra de negócio.
     *
     * @throws Exception se ocorrer uma falha ao executar a requisição simulada
     * @since 1.0
     */
    @Test
    void preservaCodigoEMensagemDeRegraDeNegocio() throws Exception {
        mockMvc.perform(get("/__teste/regra"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("REGRA_DE_TESTE"))
                .andExpect(jsonPath("$.mensagem").value("Operação recusada no cenário de teste."));
    }

    /**
     * Confere a resposta HTTP 404 no formato de erro da API.
     *
     * @throws Exception se ocorrer uma falha ao executar a requisição simulada
     * @since 1.0
     */
    @Test
    void padronizaEnderecoInexistente() throws Exception {
        mockMvc.perform(get("/rota-inexistente"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("RECURSO_NAO_ENCONTRADO"));
    }

    /**
     * Confere a resposta HTTP 405 para um método não aceito pelo endereço.
     *
     * @throws Exception se ocorrer uma falha ao executar a requisição simulada
     * @since 1.0
     */
    @Test
    void preservaStatusDeMetodoNaoPermitido() throws Exception {
        mockMvc.perform(get("/__teste/validacao"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.codigo").value("METODO_NAO_PERMITIDO"));
    }

    /**
     * Confere a rejeição de conteúdo em texto quando a entrada esperada é JSON.
     *
     * @throws Exception se ocorrer uma falha ao executar a requisição simulada
     * @since 1.0
     */
    @Test
    void rejeitaTipoDeConteudoNaoSuportado() throws Exception {
        mockMvc.perform(post("/__teste/validacao")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("Pessoa fictícia"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.codigo").value("CONTEUDO_NAO_SUPORTADO"));
    }

    /**
     * Confere que a resposta HTTP 500 não expõe a mensagem interna da exceção.
     *
     * @throws Exception se ocorrer uma falha ao executar a requisição simulada
     * @since 1.0
     */
    @Test
    void naoExpoeMensagemInternaEmFalhaInesperada() throws Exception {
        mockMvc.perform(get("/__teste/falha"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.codigo").value("ERRO_INTERNO"))
                .andExpect(jsonPath("$.mensagem").value("Ocorreu um erro interno. Tente novamente."))
                .andExpect(jsonPath("$.trace").doesNotExist());
    }

    /**
     * Verifica o cenário de reagendamento Pendente Em Concorrencia Recebe409 e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @Test
    void reagendamentoPendenteEmConcorrenciaRecebe409() throws Exception {
        mockMvc.perform(get("/__teste/integridade/reagendamento"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("SOLICITACAO_JA_PENDENTE"));
    }

    /**
     * Verifica o cenário de retirada Pendente Em Concorrencia Recebe409 e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @Test
    void retiradaPendenteEmConcorrenciaRecebe409() throws Exception {
        mockMvc.perform(get("/__teste/integridade/retirada"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("SOLICITACAO_JA_PENDENTE"));
    }

    /**
     * Verifica o cenário de email Duplicado Continua409 e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @Test
    void emailDuplicadoContinua409() throws Exception {
        mockMvc.perform(get("/__teste/integridade/email"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("EMAIL_JA_CADASTRADO"));
    }

    /**
     * Verifica o cenário de restricao Desconhecida Continua500 e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @Test
    void restricaoDesconhecidaContinua500() throws Exception {
        mockMvc.perform(get("/__teste/integridade/desconhecida"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.codigo").value("ERRO_INTERNO"))
                .andExpect(jsonPath("$.mensagem").value("Ocorreu um erro interno. Tente novamente."));
    }

    // <-------------------CENÁRIOS EXCLUSIVOS DOS TESTES------------------->
    /**
     * Disponibiliza rotas exclusivas para provocar os cenários dos testes.
     *
     * <p>Estas rotas não entram no JAR nem são funcionalidades do sistema.</p>
     *
     * @author Georis
     * @version 2.0
     * @since 20/10/2026
     */
    @RestController
    static class ControllerDeTeste {

        /**
         * Devolve a entrada recebida após a validação executada pelo Spring.
         *
         * @param entrada dados enviados na requisição de teste
         * @return os mesmos dados quando a validação é bem-sucedida
         * @see EntradaDeTeste
         * @since 1.0
         */
        @PostMapping("/__teste/validacao")
        EntradaDeTeste validar(@Valid @RequestBody EntradaDeTeste entrada) {
            return entrada;
        }

        /**
         * Provoca uma recusa de regra de negócio para verificar o tratamento HTTP.
         *
         * @throws RegraNegocioException sempre, para produzir o cenário de teste
         * @since 1.0
         */
        @GetMapping("/__teste/regra")
        void recusarRegra() {
            throw new RegraNegocioException(
                    "REGRA_DE_TESTE", "Operação recusada no cenário de teste.");
        }

        /**
         * Provoca uma falha interna para verificar a proteção da resposta.
         *
         * @throws IllegalStateException sempre, para produzir o cenário de teste
         * @since 1.0
         */
        @GetMapping("/__teste/falha")
        void provocarFalha() {
            throw new IllegalStateException("Detalhe interno que não deve chegar ao cliente.");
        }

        /**
         * Verifica o cenário de provocar Reagendamento Pendente e o resultado esperado.
         *
         * @since 2.0
         */
        @GetMapping("/__teste/integridade/reagendamento")
        void provocarReagendamentoPendente() {
            throw new DataIntegrityViolationException("x",
                    new ConstraintViolationException(
                            "x", null, "uk_solicitacoes_reagendamento_pendente"));
        }

        /**
         * Verifica o cenário de provocar Retirada Pendente e o resultado esperado.
         *
         * @since 2.0
         */
        @GetMapping("/__teste/integridade/retirada")
        void provocarRetiradaPendente() {
            throw new DataIntegrityViolationException("x",
                    new ConstraintViolationException(
                            "x", null, "uk_solicitacoes_retirada_pendente"));
        }

        /**
         * Verifica o cenário de provocar Email Duplicado e o resultado esperado.
         *
         * @since 2.0
         */
        @GetMapping("/__teste/integridade/email")
        void provocarEmailDuplicado() {
            throw new DataIntegrityViolationException("x",
                    new ConstraintViolationException("x", null, "uk_usuarios_email"));
        }

        /**
         * Verifica o cenário de provocar Restricao Desconhecida e o resultado esperado.
         *
         * @since 2.0
         */
        @GetMapping("/__teste/integridade/desconhecida")
        void provocarRestricaoDesconhecida() {
            throw new DataIntegrityViolationException("x",
                    new ConstraintViolationException("x", null, "restricao_desconhecida"));
        }
    }

    /**
     * Representa uma entrada mínima para verificar a validação dos campos.
     *
     * @param nome campo obrigatório usado nos cenários de validação
     * @author Georis
     * @version 1.0
     * @since 20/10/2026
     */
    record EntradaDeTeste(@NotBlank(message = "Informe o nome.") String nome) {
    }
}
