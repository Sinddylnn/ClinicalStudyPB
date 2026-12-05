import { afterEach, describe, expect, it, vi } from 'vitest';
import { salvarArquivo } from './salvarArquivo';

// <-------------------DOWNLOAD DE ARQUIVO------------------->
describe('salvarArquivo', () => {
  afterEach(() => {
    vi.restoreAllMocks();
    vi.useRealTimers();
  });

  it('clica num link temporário com o nome do arquivo e libera o endereço depois', () => {
    vi.useFakeTimers();
    const criar = vi.fn(() => 'blob:relatorio');
    const liberar = vi.fn();
    Object.assign(URL, { createObjectURL: criar, revokeObjectURL: liberar });
    const clique = vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(function (this: HTMLAnchorElement) {
      // No clique, o link ainda está na página
      expect(document.body.contains(this)).toBe(true);
    });
    const arquivo = new Blob(['%PDF'], { type: 'application/pdf' });

    salvarArquivo(arquivo, 'relatorio-estudo-3.pdf');

    expect(criar).toHaveBeenCalledWith(arquivo);
    expect(clique).toHaveBeenCalledTimes(1);
    const clicado = clique.mock.contexts[0] as HTMLAnchorElement;
    expect(clicado.download).toBe('relatorio-estudo-3.pdf');
    expect(clicado.getAttribute('href')).toBe('blob:relatorio');
    expect(document.body.contains(clicado)).toBe(false);
    expect(liberar).not.toHaveBeenCalled();

    vi.runAllTimers();
    expect(liberar).toHaveBeenCalledWith('blob:relatorio');
  });
});
