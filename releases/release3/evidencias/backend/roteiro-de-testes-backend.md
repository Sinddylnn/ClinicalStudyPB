# Evidências de testes do backend — Release 3 / Sprint 4

Task 4064 — RF19, RF20, RF21 e RF22.
Commit executado: `3a86d544a3b56403c7753c420e9b0caa4c1580c1`.

## Testes automatizados

| Requisito | Execução específica | Evidência |
|---|---:|---|
| RF19 | 202 | [Spring](spring/rf19-testes-spring.png) · [Swagger](swagger/rf19/roteiro.md) |
| RF20 | 146 | [Spring](spring/rf20-testes-spring.png) · [Swagger](swagger/rf20/roteiro.md) |
| RF21 | 43 | [Spring](spring/rf21-testes-spring.png) · [Swagger](swagger/rf21/roteiro.md) |
| RF22 | 37 | [Spring](spring/rf22-testes-spring.png) · [Swagger](swagger/rf22/roteiro.md) |

As execuções específicas compartilham classes; não somar seus totais.

## Regressão

| Suíte | Aprovados | Falhas | Erros | Ignorados | Evidência |
|---|---:|---:|---:|---:|---|
| Padrão | 886 | 0 | 0 | 0 | [Spring](spring/testes-spring-suite-completa.png) |
| Integração | 115 | 0 | 0 | 0 | [Spring](spring/testes-spring-integracao.png) |
| Total | 1001 | 0 | 0 | 0 | |

## JaCoCo

Relatório acumulado da suíte padrão e de integração.

| Métrica | Cobertura |
|---|---:|
| Instruções | 98.11% |
| Branches | 89.96% |
| Linhas | 98.59% |
| Métodos | 98.18% |
| Classes | 100.00% |
| Linhas em services | 98.47% |

[Relatório JaCoCo](jacoco/cobertura-jacoco.png) · [Verificação Maven](jacoco/resumo-cobertura-terminal.png).

Os limites configurados foram aprovados pelo Maven. A cobertura indica código executado, não ausência de defeitos. Não há comparação histórica de cobertura anterior à tarefa neste relatório.

## Observações

Os prints do Spring são capturas nativas do CMD; os do Swagger mostram a seção Responses após requisições reais, com ocultação de tokens. Os logs completos e XMLs permanecem fora do repositório. Nenhum dado de produção foi usado.
