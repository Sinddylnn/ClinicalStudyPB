# RF22 — Relatório PDF

## 1. Objetivo

Validar relatório pdf na API e na suíte automatizada.

## 2. Pré-requisitos

- Backend em execução e banco PostgreSQL 17.11 descartável, com migrations V1–V13.
- Contas demonstrativas da V4 e estudo fictício da V13.
- Sessões separadas por perfil; CSRF válido nas operações POST.

## 3. Dados de teste

- Estudo: Estudo de Demonstração do Participante.
- Identificadores descobertos pela API durante a execução.
- As operações usam apenas dados fictícios.

## 4. Cenários executados

### 1. 01-rf22-relatorio-sucesso

- Perfil: PESQUISADOR.
- Endpoint: `GET /estudos/3/relatorio`.
- Resultado esperado: HTTP 200.
- Resultado obtido: HTTP 200; verificações automatizadas aprovadas.

Resposta observada:

```json
{
  "content-type": "application/pdf",
  "content-disposition": "attachment; filename=\"relatorio-estudo-3.pdf\"",
  "bytes": 1216
}
```

Evidência: [01-rf22-relatorio-sucesso.png](01-rf22-relatorio-sucesso.png)

### 2. 02-rf22-relatorio-erro-autenticacao

- Perfil: SEM SESSÃO.
- Endpoint: `GET /estudos/3/relatorio`.
- Resultado esperado: HTTP 401 / `AUTENTICACAO_NECESSARIA`.
- Resultado obtido: HTTP 401; verificações automatizadas aprovadas.

Resposta observada:

```json
{
  "codigo": "AUTENTICACAO_NECESSARIA",
  "mensagem": "Entre no sistema para realizar esta operação."
}
```

Evidência: [02-rf22-relatorio-erro-autenticacao.png](02-rf22-relatorio-erro-autenticacao.png)

## 5. Testes automatizados

Classes:

- `RelatorioEstudoServiceTest`
- `RelatorioEstudoControllerTest`
- `IndicadoresPainelIT`

Comando de execução (Windows):

```cmd
mvnw.cmd -B "-Dtest=RelatorioEstudoServiceTest,RelatorioEstudoControllerTest,IndicadoresPainelIT" test -Dstyle.color=always
```

| Classe | Testes | Falhas | Erros | Ignorados |
|---|---:|---:|---:|---:|
| RelatorioEstudoServiceTest | 8 | 0 | 0 | 0 |
| RelatorioEstudoControllerTest | 14 | 0 | 0 | 0 |
| IndicadoresPainelIT | 15 | 0 | 0 | 0 |
| **Total** | 37 | 0 | 0 | 0 |

Resultado: 37 testes executados; 0 falhas, 0 erros e 0 ignorados.

Evidência: [execução Spring](../../spring/rf22-testes-spring.png).

## 6. Observações

Os cenários compartilham o estudo fictício em sequência. O print Spring é uma captura nativa do CMD ao final da execução Maven. O token CSRF é ocultado nos prints Swagger.
