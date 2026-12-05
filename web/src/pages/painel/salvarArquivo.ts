// <-------------------DOWNLOAD DE ARQUIVO------------------->
// Entrega ao navegador um arquivo recebido pela API (relatório em PDF, RF22) com o nome indicado,
// por um link temporário. O endereço do arquivo é liberado logo depois do clique.
export function salvarArquivo(arquivo: Blob, nome: string): void {
  const endereco = URL.createObjectURL(arquivo);
  const link = document.createElement('a');
  link.href = endereco;
  link.download = nome;
  link.hidden = true;
  document.body.append(link);
  link.click();
  link.remove();
  setTimeout(() => URL.revokeObjectURL(endereco), 0);
}
