package br.edu.uepb.clinicalstudypb.estudos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.UsuarioAutenticado;
import br.edu.uepb.clinicalstudypb.estudos.EstadoEstudo;
import br.edu.uepb.clinicalstudypb.estudos.api.IndicadoresPainelResposta;
import br.edu.uepb.clinicalstudypb.estudos.service.IndicadoresPainelService.DadosPainel;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.server.ResponseStatusException;

/**
 * Testa a geração do PDF e o reaproveitamento das regras de acesso do painel.
 *
 * @author Luiz
 * @version 2.0
 * @since 30/11/2026
 */
@ExtendWith(MockitoExtension.class)
class RelatorioEstudoServiceTest {

    @Mock private IndicadoresPainelService painel;
    @Mock private UsuarioAutenticado autenticado;
    @InjectMocks private RelatorioEstudoService servico;

    /**
     * Confere o conteúdo real do PDF, incluindo acentos e todas as contagens.
     *
     * @throws IOException quando ocorrer uma falha do tipo IOException
     * @since 2.0
     */
    @Test
    void geraPdfComDadosDoPainel() throws IOException {
        when(painel.consultarDados(10L, autenticado)).thenReturn(new DadosPainel(
                "Avaliação clínica de coração", EstadoEstudo.EXECUCAO,
                new IndicadoresPainelResposta(10L, 8, 5, 3, 2, 7, 4)));

        Instant antes = Instant.now();
        String texto = extrairTexto(servico.gerar(10L, autenticado));
        Instant depois = Instant.now();

        assertThat(texto).contains("ClinicalStudyPB - Relatório do estudo",
                "Identificador do estudo: 10", "Título: Avaliação clínica de coração",
                "Estado: Execução", "Total de candidatos: 8", "Total de incluídos: 5",
                "Participantes ativos: 3", "Participantes retirados: 2",
                "Visitas realizadas: 7", "Visitas pendentes: 4");
        String prefixo = "Data de geração: ";
        String linhaData = texto.lines().filter(linha -> linha.startsWith(prefixo))
                .findFirst().orElseThrow();
        var formato = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm '(UTC)'", Locale.ROOT)
                .withResolverStyle(ResolverStyle.STRICT);
        Instant data = LocalDateTime.parse(linhaData.substring(prefixo.length()).strip(), formato)
                .toInstant(ZoneOffset.UTC);
        assertThat(data).isBetween(antes.truncatedTo(ChronoUnit.MINUTES),
                depois.truncatedTo(ChronoUnit.MINUTES));
        verify(painel).consultarDados(10L, autenticado);
    }

    /**
     * Confere o relatório de estudo encerrado sem registros.
     *
     * @throws IOException quando ocorrer uma falha do tipo IOException
     * @since 2.0
     */
    @Test
    void geraPdfComIndicadoresZerados() throws IOException {
        when(painel.consultarDados(10L, autenticado)).thenReturn(new DadosPainel(
                "Estudo encerrado", EstadoEstudo.ENCERRADO,
                new IndicadoresPainelResposta(10L, 0, 0, 0, 0, 0, 0)));

        assertThat(extrairTexto(servico.gerar(10L, autenticado))).contains(
                "Estado: Encerrado", "Total de candidatos: 0", "Total de incluídos: 0",
                "Participantes ativos: 0", "Participantes retirados: 0",
                "Visitas realizadas: 0", "Visitas pendentes: 0");
    }

    /**
     * Confere que o título com 150 caracteres não perde conteúdo.
     *
     * @throws IOException quando ocorrer uma falha do tipo IOException
     * @since 2.0
     */
    @Test
    void preservaTituloLongo() throws IOException {
        String titulo = "W".repeat(150);
        when(painel.consultarDados(10L, autenticado)).thenReturn(new DadosPainel(
                titulo, EstadoEstudo.PLANEJAMENTO,
                new IndicadoresPainelResposta(10L, 0, 0, 0, 0, 0, 0)));

        String texto = extrairTexto(servico.gerar(10L, autenticado));
        assertThat(texto.replaceAll("\\s+", "")).contains("Título:" + titulo);
        assertThat(texto).contains("Estado: Planejamento");
    }

    /**
     * Confere que caracteres fora da fonte não impedem a geração do arquivo.
     *
     * @throws IOException quando ocorrer uma falha do tipo IOException
     * @since 2.0
     */
    @Test
    void representaCaractereNaoSuportado() throws IOException {
        when(painel.consultarDados(10L, autenticado)).thenReturn(new DadosPainel(
                "Estudo 🧪", EstadoEstudo.RECRUTAMENTO,
                new IndicadoresPainelResposta(10L, 0, 0, 0, 0, 0, 0)));

        assertThat(extrairTexto(servico.gerar(10L, autenticado)))
                .contains("Título: Estudo [U+1F9EA]", "Estado: Recrutamento");
    }

    /**
     * Confere a normalização de acentos e espaços no título.
     *
     * @throws IOException quando ocorrer uma falha do tipo IOException
     * @since 2.0
     */
    @Test
    void normalizaAcentosEEspacosDoTitulo() throws IOException {
        when(painel.consultarDados(10L, autenticado)).thenReturn(new DadosPainel(
                "Avaliac\u0327a\u0303o\tcli\u0301nica\ncardiovascular\u00A0em adultos",
                EstadoEstudo.RECRUTAMENTO,
                new IndicadoresPainelResposta(10L, 4, 0, 0, 0, 0, 0)));

        assertThat(extrairTexto(servico.gerar(10L, autenticado))).contains(
                "Título: Avaliação clínica cardiovascular em adultos",
                "Estado: Recrutamento", "Total de candidatos: 4", "Total de incluídos: 0");
    }

    /**
     * Confere a quebra de linhas de um título longo sem perder palavras.
     *
     * @throws IOException quando ocorrer uma falha do tipo IOException
     * @since 2.0
     */
    @Test
    void preservaPalavrasDoTituloAoQuebrarLinhas() throws IOException {
        String titulo = "Avaliação clínica e acompanhamento dos participantes ".repeat(2)
                + "durante o estudo";
        when(painel.consultarDados(10L, autenticado)).thenReturn(new DadosPainel(
                titulo, EstadoEstudo.RECRUTAMENTO,
                new IndicadoresPainelResposta(10L, 4, 0, 0, 0, 0, 0)));

        String texto = extrairTexto(servico.gerar(10L, autenticado));
        assertThat(texto).doesNotContain(titulo);
        assertThat(texto.replaceAll("\\s+", " "))
                .contains("Título: " + titulo + " Estado: Recrutamento");
    }

    /**
     * Preserva a recusa de acesso por perfil.
     *
     * @throws AccessDeniedException quando o usuário não tiver autorização para a operação
     * @since 2.0
     */
    @Test
    void propagaAcessoNegado() {
        when(painel.consultarDados(10L, autenticado))
                .thenThrow(new AccessDeniedException("Acesso negado"));

        assertThatThrownBy(() -> servico.gerar(10L, autenticado))
                .isInstanceOf(AccessDeniedException.class);
    }

    /**
     * Preserva o 404 de estudo inexistente ou fora do vínculo.
     *
     * @throws ResponseStatusException quando o recurso solicitado não puder ser localizado ou acessado
     * @since 2.0
     */
    @Test
    void propagaEstudoNaoEncontrado() {
        when(painel.consultarDados(10L, autenticado))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));

        assertThatThrownBy(() -> servico.gerar(10L, autenticado))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        exception -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    /**
     * Abre o PDF gerado e extrai seu texto.
     *
     * @param pdf conteúdo do documento
     * @return texto extraído
     * @throws IOException quando o arquivo não puder ser lido
     * @since 2.0
     */
    private String extrairTexto(byte[] pdf) throws IOException {
        try (PDDocument documento = Loader.loadPDF(pdf)) {
            assertThat(documento.getNumberOfPages()).isPositive();
            for (var pagina : documento.getPages()) {
                assertThat(pagina.getMediaBox().getWidth()).isEqualTo(PDRectangle.A4.getWidth());
                assertThat(pagina.getMediaBox().getHeight()).isEqualTo(PDRectangle.A4.getHeight());
            }
            return new PDFTextStripper().getText(documento);
        }
    }
}
