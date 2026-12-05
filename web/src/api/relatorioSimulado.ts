import { ErroRequisicao } from './erros';
import type { EstadoEstudo, ServicoEstudos } from './estudos';
import { servicoEstudosSimulado } from './estudosSimulado';
import type { ServicoPainel } from './painel';
import { servicoPainelSimulado } from './painelSimulado';
import { montarPdf, type LinhaPdf } from './pdfSimples';
import type { RelatorioPdf, ServicoRelatorio } from './relatorio';

// <-------------------RELATÓRIO SIMULADO------------------->
// Gera um PDF com o mesmo conteúdo do relatório do backend (RelatorioEstudoService): identificação, estado,
// data de geração em UTC e as contagens do painel simulado. Estudo fora da lista responde 404, como o backend.

const NOMES_ESTADO_RELATORIO: Record<EstadoEstudo, string> = {
  PLANEJAMENTO: 'Planejamento',
  RECRUTAMENTO: 'Recrutamento',
  EXECUCAO: 'Execução',
  ENCERRADO: 'Encerrado',
};

/** dd/MM/aaaa HH:mm (UTC), o formato do backend. */
export function formatarGeracao(data: Date): string {
  const dois = (n: number) => String(n).padStart(2, '0');
  return (
    `${dois(data.getUTCDate())}/${dois(data.getUTCMonth() + 1)}/${data.getUTCFullYear()} ` +
    `${dois(data.getUTCHours())}:${dois(data.getUTCMinutes())} (UTC)`
  );
}

export function criarServicoRelatorioSimulado(
  estudos: ServicoEstudos,
  painel: ServicoPainel,
  agora: () => Date = () => new Date(),
): ServicoRelatorio {
  return {
    async gerar(estudoId): Promise<RelatorioPdf> {
      const estudo = (await estudos.listar()).find((e) => e.id === estudoId);
      if (!estudo) {
        throw new ErroRequisicao(404, { codigo: 'RECURSO_NAO_ENCONTRADO', mensagem: 'Estudo não encontrado.' });
      }
      const indicadores = await painel.consultar(estudoId);

      const linhas: LinhaPdf[] = [
        { texto: 'ClinicalStudyPB - Relatório do estudo', negrito: true, tamanho: 18 },
        { texto: '' },
        { texto: `Identificador do estudo: ${estudoId}` },
        { texto: `Título: ${estudo.titulo}` },
        { texto: `Estado: ${NOMES_ESTADO_RELATORIO[estudo.estado]}` },
        { texto: `Data de geração: ${formatarGeracao(agora())}` },
        { texto: '' },
        { texto: 'Recrutamento e participantes', negrito: true },
        { texto: `Total de candidatos: ${indicadores.totalCandidatos}` },
        { texto: `Total de incluídos: ${indicadores.totalIncluidos}` },
        { texto: `Participantes ativos: ${indicadores.participantesAtivos}` },
        { texto: `Participantes retirados: ${indicadores.participantesRetirados}` },
        { texto: '' },
        { texto: 'Situação das visitas', negrito: true },
        { texto: `Visitas realizadas: ${indicadores.visitasRealizadas}` },
        { texto: `Visitas pendentes: ${indicadores.visitasPendentes}` },
      ];

      return {
        arquivo: new Blob([montarPdf(linhas)], { type: 'application/pdf' }),
        // Mesmo nome que o backend manda em Content-Disposition
        nomeArquivo: `relatorio-estudo-${estudoId}.pdf`,
      };
    },
  };
}

export const servicoRelatorioSimulado = criarServicoRelatorioSimulado(servicoEstudosSimulado, servicoPainelSimulado);
