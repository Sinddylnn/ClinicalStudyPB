import { describe, expect, it } from 'vitest';
import { montarPdf, quebrarLinha } from './pdfSimples';

const comoTexto = (bytes: Uint8Array) => Array.from(bytes, (byte) => String.fromCharCode(byte)).join('');

// <-------------------PDF SIMPLES------------------->
describe('montarPdf', () => {
  it('monta uma página A4 com a tabela xref apontando para cada objeto', () => {
    const texto = comoTexto(montarPdf([{ texto: 'Título', negrito: true, tamanho: 18 }, { texto: 'Linha' }]));

    expect(texto).toContain('/MediaBox [0 0 595 842]');
    expect(texto).toContain('BT /F2 18 Tf 50 766 Td (Título) Tj ET');
    expect(texto).toContain('BT /F1 12 Tf 50 746 Td (Linha) Tj ET');

    const posicoes = [...texto.matchAll(/^(\d{10}) 00000 n $/gm)].map((m) => Number(m[1]));
    expect(posicoes).toHaveLength(6);
    posicoes.forEach((posicao, indice) => {
      expect(texto.startsWith(`${indice + 1} 0 obj`, posicao)).toBe(true);
    });
    const inicioXref = Number(/startxref\n(\d+)/.exec(texto)?.[1]);
    expect(texto.startsWith('xref', inicioXref)).toBe(true);
  });

  it('grava os acentos em um byte e mantém o tamanho do conteúdo certo', () => {
    const bytes = montarPdf([{ texto: 'Execução' }]);
    const texto = comoTexto(bytes);

    expect(bytes.includes(0xe7)).toBe(true); // ç
    expect(bytes.includes(0xe3)).toBe(true); // ã
    const tamanho = Number(/\/Length (\d+)/.exec(texto)?.[1]);
    const conteudo = /stream\n([\s\S]*)\nendstream/.exec(texto)?.[1] ?? '';
    expect(conteudo.length).toBe(tamanho);
  });

  it('não desenha as linhas em branco, mas desce o texto seguinte', () => {
    const texto = comoTexto(montarPdf([{ texto: 'A' }, { texto: '' }, { texto: 'B' }]));

    expect(texto).toContain('50 772 Td (A)');
    expect(texto).toContain('50 732 Td (B)');
    expect(texto).not.toContain('()');
  });
});

describe('quebrarLinha', () => {
  it('quebra pelas palavras e corta palavras maiores que a linha', () => {
    expect(quebrarLinha('um dois tres', 7)).toEqual(['um dois', 'tres']);
    expect(quebrarLinha('abcdefghij xy', 4)).toEqual(['abcd', 'efgh', 'ij', 'xy']);
    expect(quebrarLinha('abcdefgh', 4)).toEqual(['abcd', 'efgh']);
    // Palavra longa depois de outra: a anterior fecha a linha antes do corte
    expect(quebrarLinha('xy abcdefghij', 4)).toEqual(['xy', 'abcd', 'efgh', 'ij']);
    expect(quebrarLinha('', 4)).toEqual(['']);
  });
});
