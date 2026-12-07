# RF21 — Painel de indicadores

## 1. Objetivo

Validar painel de indicadores na API e na suíte automatizada.

## 2. Pré-requisitos

- Backend em execução e banco PostgreSQL 17.11 descartável, com migrations V1–V13.
- Contas demonstrativas da V4 e estudo fictício da V13.
- Sessões separadas por perfil; CSRF válido nas operações POST.

## 3. Dados de teste

- Estudo: Estudo de Demonstração do Participante.
- Identificadores descobertos pela API durante a execução.
- As operações usam apenas dados fictícios.

## 4. Cenários executados

### 1. 01-rf21-indicadores-sucesso

- Perfil: COORDENADOR.
- Endpoint: `GET /estudos/3/indicadores`.
- Resultado esperado: HTTP 200.
- Resultado obtido: HTTP 200; verificações automatizadas aprovadas.

Resposta observada:

```json
{
  "estudoId": 3,
  "totalCandidatos": 1,
  "totalIncluidos": 1,
  "participantesAtivos": 0,
  "participantesRetirados": 1,
  "visitasRealizadas": 1,
  "visitasPendentes": 0
}
```

Evidência: [01-rf21-indicadores-sucesso.png](01-rf21-indicadores-sucesso.png)

### 2. 02-rf21-indicadores-erro-acesso

- Perfil: PARTICIPANTE.
- Endpoint: `GET /estudos/3/indicadores`.
- Resultado esperado: HTTP 403 / `ACESSO_NEGADO`.
- Resultado obtido: HTTP 403; verificações automatizadas aprovadas.

Resposta observada:

```json
{
  "codigo": "ACESSO_NEGADO",
  "mensagem": "Seu perfil não permite esta operação."
}
```

Evidência: [02-rf21-indicadores-erro-acesso.png](02-rf21-indicadores-erro-acesso.png)

## 5. Testes automatizados

Classes:

- `IndicadoresPainelServiceTest`
- `IndicadoresPainelControllerTest`
- `IndicadoresPainelIT`

Comando de execução (Windows):

```cmd
mvnw.cmd -B "-Dtest=IndicadoresPainelServiceTest,IndicadoresPainelControllerTest,IndicadoresPainelIT" test -Dstyle.color=always
```

| Classe | Testes | Falhas | Erros | Ignorados |
|---|---:|---:|---:|---:|
| IndicadoresPainelServiceTest | 15 | 0 | 0 | 0 |
| IndicadoresPainelControllerTest | 13 | 0 | 0 | 0 |
| IndicadoresPainelIT | 15 | 0 | 0 | 0 |
| **Total** | 43 | 0 | 0 | 0 |

Resultado: 43 testes executados; 0 falhas, 0 erros e 0 ignorados.

Evidência: [execução Spring](../../spring/rf21-testes-spring.png).

## 6. Observações

Os cenários compartilham o estudo fictício em sequência. O print Spring é uma captura nativa do CMD ao final da execução Maven. O token CSRF é ocultado nos prints Swagger.
