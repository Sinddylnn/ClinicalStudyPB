package br.edu.uepb.clinicalstudypb.estudos.service;

import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.UsuarioAutenticado;
import br.edu.uepb.clinicalstudypb.estudos.service.IndicadoresPainelService.DadosPainel;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.text.Normalizer;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/**
 * Gera o relatório PDF de um estudo a partir dos dados e permissões do painel.
 *
 * @author Luiz
 * @version 1.0
 * @since 30/11/2026
 */
@Service
public class RelatorioEstudoService {

    private static final float MARGEM = 50;
    private static final float TAMANHO_FONTE = 12;
    private static final float ALTURA_LINHA = 18;

    private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter
            .ofPattern("dd/MM/uuuu HH:mm '(UTC)'", Locale.ROOT)
            .withZone(ZoneOffset.UTC);

    private final IndicadoresPainelService painel;

    /**
     * Inicializa o serviço com a fonte de dados do painel.
     *
     * @param painel serviço de indicadores do estudo
     */
    public RelatorioEstudoService(IndicadoresPainelService painel) {
        this.painel = painel;
    }

    /**
     * Consulta os dados autorizados e gera o relatório em memória.
     * A data de geração é apresentada em UTC no formato dia/mês/ano hora:minuto.
     *
     * @param estudoId identificador do estudo
     * @param autenticado usuário autenticado
     * @return conteúdo do arquivo PDF
     * @throws AccessDeniedException quando o perfil não permite a consulta
     * @throws ResponseStatusException quando o estudo não existe ou não está vinculado
     * @throws UncheckedIOException quando não for possível gerar o PDF
     * @since 1.0
     */
    public byte[] gerar(Long estudoId, UsuarioAutenticado autenticado) {
        DadosPainel dados = painel.consultarDados(estudoId, autenticado);
        Instant geradoEm = Instant.now();

        try (PDDocument documento = new PDDocument();
             ByteArrayOutputStream saida = new ByteArrayOutputStream()) {
            PDFont fonte = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            PDFont fonteTitulo = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            float largura = PDRectangle.A4.getWidth() - 2 * MARGEM;
            List<String> linhas = montarLinhas(dados, geradoEm, fonte, largura);
            int indice = 0;
            while (indice < linhas.size()) {
                PDPage pagina = new PDPage(PDRectangle.A4);
                documento.addPage(pagina);
                try (PDPageContentStream conteudo = new PDPageContentStream(documento, pagina)) {
                    float y = pagina.getMediaBox().getHeight() - MARGEM;
                    escreverLinha(conteudo, fonteTitulo, 18, y, "ClinicalStudyPB - Relatório do estudo");
                    y -= 36;
                    while (indice < linhas.size() && y >= MARGEM) {
                        escreverLinha(conteudo, fonte, TAMANHO_FONTE, y, linhas.get(indice++));
                        y -= ALTURA_LINHA;
                    }
                }
            }
            documento.save(saida);
            return saida.toByteArray();
        } catch (IOException exception) {
            throw new UncheckedIOException("Não foi possível gerar o relatório PDF.", exception);
        }
    }

    /**
     * Organiza as informações e as contagens sem recalcular os indicadores.
     *
     * @param dados dados autorizados do painel
     * @param geradoEm instante de geração
     * @param fonte fonte utilizada no texto
     * @param largura largura disponível para o texto
     * @return linhas do relatório
     * @throws IOException quando não for possível medir o texto
     * @since 1.0
     */
    private List<String> montarLinhas(DadosPainel dados, Instant geradoEm,
                                      PDFont fonte, float largura) throws IOException {
        var indicadores = dados.indicadores();
        List<String> linhas = new ArrayList<>();
        linhas.add("Identificador do estudo: " + indicadores.estudoId());
        linhas.addAll(quebrarLinhas("Título: " + textoCompativel(dados.titulo(), fonte), fonte, largura));
        String estado = switch (dados.estado()) {
            case PLANEJAMENTO -> "Planejamento";
            case RECRUTAMENTO -> "Recrutamento";
            case EXECUCAO -> "Execução";
            case ENCERRADO -> "Encerrado";
        };
        linhas.add("Estado: " + estado);
        linhas.add("Data de geração: " + FORMATO_DATA.format(geradoEm));
        linhas.add("");
        linhas.add("Recrutamento e participantes");
        linhas.add("Total de candidatos: " + indicadores.totalCandidatos());
        linhas.add("Total de incluídos: " + indicadores.totalIncluidos());
        linhas.add("Participantes ativos: " + indicadores.participantesAtivos());
        linhas.add("Participantes retirados: " + indicadores.participantesRetirados());
        linhas.add("");
        linhas.add("Situação das visitas");
        linhas.add("Visitas realizadas: " + indicadores.visitasRealizadas());
        linhas.add("Visitas pendentes: " + indicadores.visitasPendentes());
        return linhas;
    }

    /**
     * Normaliza espaços e representa caracteres não disponíveis na fonte pelo código Unicode.
     *
     * @param texto texto original
     * @param fonte fonte utilizada no relatório
     * @return texto compatível com a fonte PDF
     * @throws IOException quando houver falha na codificação
     * @since 1.0
     */
    private String textoCompativel(String texto, PDFont fonte) throws IOException {
        String normalizado = Normalizer.normalize(texto, Normalizer.Form.NFC);
        StringBuilder resultado = new StringBuilder();
        for (int codigo : normalizado.codePoints().toArray()) {
            if (Character.isWhitespace(codigo) || Character.isSpaceChar(codigo)) {
                resultado.append(' ');
                continue;
            }
            String caractere = new String(Character.toChars(codigo));
            try {
                fonte.encode(caractere);
                resultado.append(caractere);
            } catch (IllegalArgumentException exception) {
                resultado.append(String.format("[U+%04X]", codigo));
            }
        }
        return resultado.toString();
    }

    /**
     * Divide o texto pela largura disponível, inclusive palavras longas.
     *
     * @param texto texto a dividir
     * @param fonte fonte utilizada
     * @param largura largura máxima da linha
     * @return linhas ajustadas à página
     * @throws IOException quando não for possível medir o texto
     * @since 1.0
     */
    private List<String> quebrarLinhas(String texto, PDFont fonte, float largura) throws IOException {
        List<String> linhas = new ArrayList<>();
        String restante = texto;
        while (!restante.isEmpty()) {
            int limite = 0;
            while (limite < restante.length()
                    && fonte.getStringWidth(restante.substring(0, limite + 1))
                    * TAMANHO_FONTE / 1000 <= largura) {
                limite++;
            }
            if (limite == restante.length()) {
                linhas.add(restante);
                break;
            }
            int espaco = restante.lastIndexOf(' ', limite);
            int corte = espaco > 0 ? espaco : Math.max(1, limite);
            linhas.add(restante.substring(0, corte));
            restante = restante.substring(corte).stripLeading();
        }
        return linhas;
    }

    /**
     * Escreve uma linha na posição indicada da página.
     *
     * @param conteudo fluxo de conteúdo da página
     * @param fonte fonte utilizada
     * @param tamanho tamanho da fonte
     * @param y posição vertical
     * @param texto texto da linha
     * @throws IOException quando não for possível escrever a linha
     * @since 1.0
     */
    private void escreverLinha(PDPageContentStream conteudo, PDFont fonte,
                               float tamanho, float y, String texto) throws IOException {
        if (texto.isEmpty()) {
            return;
        }
        conteudo.beginText();
        conteudo.setFont(fonte, tamanho);
        conteudo.newLineAtOffset(MARGEM, y);
        conteudo.showText(texto);
        conteudo.endText();
    }
}
