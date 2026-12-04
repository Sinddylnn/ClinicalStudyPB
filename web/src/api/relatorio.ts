import { api } from './cliente';
import { servicoRelatorioSimulado } from './relatorioSimulado';

// <-------------------CONTRATO DO RELATÓRIO EM PDF (RF22)------------------->
// Segue o backend da Task 4062, entregue no PR #79 (RelatorioEstudoController, docs/api/painel-de-indicadores.md):
// GET /estudos/{estudoId}/relatorio devolve os bytes do PDF (application/pdf), com o nome do arquivo em
// Content-Disposition: attachment; filename="relatorio-estudo-{id}.pdf". Mesmas contagens e permissões do
// painel (RF21): pesquisador responsável e coordenador vinculado; estudo fora do vínculo responde 404.

export type RelatorioPdf = {
  arquivo: Blob;
  nomeArquivo: string;
};

export type ServicoRelatorio = {
  gerar(estudoId: number): Promise<RelatorioPdf>;
};

export const nomePadraoRelatorio = (estudoId: number) => `relatorio-estudo-${estudoId}.pdf`;

/** Nome que o backend manda em Content-Disposition; sem ele, o mesmo padrão do backend. */
export function nomeDoArquivo(contentDisposition: unknown, estudoId: number): string {
  if (typeof contentDisposition === 'string') {
    const nome = /filename="?([^";]+)"?/i.exec(contentDisposition)?.[1]?.trim();
    if (nome) return nome;
  }
  return nomePadraoRelatorio(estudoId);
}

// <-------------------SERVIÇO REAL------------------->
// Somente leitura, sem CSRF. O corpo de erro (400, 403, 404, 500) também chega como arquivo:
// o interceptor do cliente lê o JSON de volta (lerErroEmArquivo) e a tela recebe um ErroRequisicao
export const servicoRelatorioApi: ServicoRelatorio = {
  async gerar(estudoId) {
    const resposta = await api.get<Blob>(`/estudos/${estudoId}/relatorio`, {
      responseType: 'blob',
      headers: { Accept: 'application/pdf, application/json' },
      // O PDF é gerado na hora: um pouco mais de folga que as consultas comuns
      timeout: 30_000,
    });
    const arquivo =
      resposta.data.type === 'application/pdf' ? resposta.data : new Blob([resposta.data], { type: 'application/pdf' });
    return { arquivo, nomeArquivo: nomeDoArquivo(resposta.headers['content-disposition'], estudoId) };
  },
};

// <-------------------SERVIÇO EM USO------------------->
// Acompanha o painel: VITE_PAINEL_API=real no web/.env usa o backend para os indicadores e para o relatório
const usaBackend = import.meta.env.VITE_PAINEL_API === 'real';

export const servicoRelatorio: ServicoRelatorio = usaBackend ? servicoRelatorioApi : servicoRelatorioSimulado;
