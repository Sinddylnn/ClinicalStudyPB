// <-------------------PDF SIMPLES (RELATÓRIO SIMULADO)------------------->
// Monta um PDF de uma página A4, só com texto, para o relatório simulado (RF22) baixar um arquivo de verdade
// sem o backend. O relatório real é gerado pelo backend (RelatorioEstudoService, Task 4062).
// Usa as fontes padrão Helvetica com WinAnsiEncoding: cada caractere vira um byte, como no Latin-1.

export type LinhaPdf = { texto: string; negrito?: boolean; tamanho?: number };

const LARGURA_PAGINA = 595;
const ALTURA_PAGINA = 842;
const MARGEM = 50;
/** Caracteres por linha antes de quebrar: cabe na largura útil com Helvetica 12. */
const MAXIMO_CARACTERES = 85;

/** Caracteres fora do Latin-1 aparecem pelo código, como no backend: "[U+1F600]". */
function paraLatin1(texto: string): string {
  return Array.from(texto)
    .map((caractere) => {
      const codigo = caractere.codePointAt(0) ?? 0;
      return codigo <= 0xff ? caractere : `[U+${codigo.toString(16).toUpperCase().padStart(4, '0')}]`;
    })
    .join('');
}

/** Parênteses e barra invertida têm significado nas strings do PDF. */
const escapar = (texto: string) => texto.replace(/[\\()]/g, '\\$&');

/** Quebra pelas palavras; uma palavra maior que a linha é cortada. */
export function quebrarLinha(texto: string, maximo = MAXIMO_CARACTERES): string[] {
  const linhas: string[] = [];
  let atual = '';
  for (const palavra of texto.split(' ')) {
    let resto = palavra;
    while (resto.length > maximo) {
      if (atual) linhas.push(atual);
      linhas.push(resto.slice(0, maximo));
      resto = resto.slice(maximo);
      atual = '';
    }
    if (!atual) atual = resto;
    else if (atual.length + 1 + resto.length <= maximo) atual += ` ${resto}`;
    else {
      linhas.push(atual);
      atual = resto;
    }
  }
  // Linha vazia continua como uma linha em branco; sobra vazia depois de um corte não
  if (atual || linhas.length === 0) linhas.push(atual);
  return linhas;
}

function conteudoDaPagina(linhas: LinhaPdf[]): string {
  const comandos: string[] = [];
  let y = ALTURA_PAGINA - MARGEM;
  for (const linha of linhas) {
    const tamanho = linha.tamanho ?? 12;
    for (const parte of quebrarLinha(paraLatin1(linha.texto))) {
      y -= tamanho + 8;
      if (parte) {
        comandos.push(`BT /${linha.negrito ? 'F2' : 'F1'} ${tamanho} Tf ${MARGEM} ${y} Td (${escapar(parte)}) Tj ET`);
      }
    }
  }
  return comandos.join('\n');
}

/** Bytes do PDF; o texto que passa de uma página não é desenhado (o relatório tem poucas linhas). */
export function montarPdf(linhas: LinhaPdf[]): Uint8Array<ArrayBuffer> {
  const conteudo = conteudoDaPagina(linhas);
  const objetos = [
    '<< /Type /Catalog /Pages 2 0 R >>',
    '<< /Type /Pages /Kids [3 0 R] /Count 1 >>',
    `<< /Type /Page /Parent 2 0 R /MediaBox [0 0 ${LARGURA_PAGINA} ${ALTURA_PAGINA}] ` +
      '/Resources << /Font << /F1 4 0 R /F2 5 0 R >> >> /Contents 6 0 R >>',
    '<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>',
    '<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>',
    `<< /Length ${conteudo.length} >>\nstream\n${conteudo}\nendstream`,
  ];

  // Cada caractere ocupa um byte, então a posição na string é a posição em bytes (tabela xref)
  let pdf = '%PDF-1.4\n';
  const posicoes = objetos.map((objeto, indice) => {
    const posicao = pdf.length;
    pdf += `${indice + 1} 0 obj\n${objeto}\nendobj\n`;
    return posicao;
  });
  const inicioXref = pdf.length;
  pdf += `xref\n0 ${objetos.length + 1}\n0000000000 65535 f \n`;
  pdf += posicoes.map((posicao) => `${String(posicao).padStart(10, '0')} 00000 n \n`).join('');
  pdf += `trailer\n<< /Size ${objetos.length + 1} /Root 1 0 R >>\nstartxref\n${inicioXref}\n%%EOF\n`;

  return Uint8Array.from(pdf, (caractere) => caractere.charCodeAt(0));
}
