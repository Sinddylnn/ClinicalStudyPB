# Tabela de testes Release 2

Lista dos testes e evidências da Release 2.

## 1. Testes automatizados do backend (Spring)

Cada linha identifica um caso catalogado nesta tabela. O total de linhas do catálogo não corresponde ao total que o Maven reporta, pois o runner contabiliza execuções e inclui as combinações dos testes parametrizados. A captura da regressão completa comprova a seleção conjunta das classes `*Test` e `*IT`; as execuções separadas ajudam a identificar cada grupo.

As evidências por requisito: [RF07](backend/spring/rf07-testes-spring.png), [RF12](backend/spring/rf12-testes-spring.png), [RF13](backend/spring/rf13-testes-spring.png), [RF14](backend/spring/rf14-testes-spring.png), [RF15](backend/spring/rf15-testes-spring.png), [RF16](backend/spring/rf16-testes-spring.png), [RF17](backend/spring/rf17-testes-spring.png), [RF18](backend/spring/rf18-testes-spring.png), [RF19](backend/spring/rf19-testes-spring.png), [RF20](backend/spring/rf20-testes-spring.png), [RF21](backend/spring/rf21-testes-spring.png) e [RF22](backend/spring/rf22-testes-spring.png). As capturas de regressão da Release 2: [verify](backend/spring/testes-spring-verify-release2.png), [integração](backend/spring/testes-spring-integracao-release2.png) e [seleção conjunta](backend/spring/testes-spring-suite-completa-release2.png).

No IntelliJ é possível executar cada classe de Teste diretamente pela tabela, clicando no ícone de 'run'.

| ID | Requisito | Camada | Classe de teste | Cenário | Tipo | Resultado |
|---|---|---|---|---|---|---|
| SPR-001 | RF12 a RF16 | Integração (PostgreSQL) | `AcompanhamentoPersistenciaIT` | Executa todas as migrações desde a V1 em um schema isolado e descartável | Sucesso | Aprovado |
| SPR-002 | RF12 a RF16 | Integração (PostgreSQL) | `AcompanhamentoPersistenciaIT` | Persiste visita, resultado, correção e retirada com seus vínculos e dados de autoria | Sucesso | Aprovado |
| SPR-003 | RF12 a RF16 | Integração (PostgreSQL) | `AcompanhamentoPersistenciaIT` | Confere no PostgreSQL a contagem de visitas por estudo e situação. Também verifica se a consulta de participantes não repete quem tem mais de uma pendência | Sucesso | Aprovado |
| SPR-004 | RF12 a RF16 | Integração (PostgreSQL) | `AcompanhamentoPersistenciaIT` | Registra a retirada no PostgreSQL e confere que somente visitas AGENDADA são canceladas | Sucesso | Aprovado |
| SPR-005 | RF12 a RF16 | Integração (PostgreSQL) | `AcompanhamentoPersistenciaIT` | Confere no PostgreSQL o filtro por conta, situação, ordenação e data de corte | Sucesso | Aprovado |
| SPR-006 | RF12 a RF16 | Integração (PostgreSQL) | `AcompanhamentoPersistenciaIT` | Confere no PostgreSQL a ordem das visitas e o carregamento da visita prevista na mesma consulta, evitando buscas adicionais durante a montagem do histórico | Sucesso | Aprovado |
| SPR-007 | RF12 a RF16 | Integração (PostgreSQL) | `AcompanhamentoPersistenciaIT` | Confere o filtro por participação e a ordem das correções e dos resultados | Sucesso | Aprovado |
| SPR-008 | RF14 | Integração (PostgreSQL) | `ResultadoAtividadePersistenciaIT` | Confere a gravação do resultado e da autoria inicial no banco | Sucesso | Aprovado |
| SPR-009 | RF14 | Integração (PostgreSQL) | `ResultadoAtividadePersistenciaIT` | Confere que a edição preserva o cadastro original e grava a atualização | Sucesso | Aprovado |
| SPR-010 | RF14 | Integração (PostgreSQL) | `ResultadoAtividadePersistenciaIT` | Confere que resultados parciais são aceitos, sem exigir todas as atividades | Sucesso | Aprovado |
| SPR-011 | RF14 | Integração (PostgreSQL) | `ResultadoAtividadePersistenciaIT` | Garante que a constraint única do PostgreSQL rejeita gravação duplicada mesmo quando a validação do serviço não é utilizada | Erro/negativo | Aprovado |
| SPR-012 | RF14 | Integração (PostgreSQL) | `ResultadoAtividadePersistenciaIT` | Confere a consulta por resultado e visita e a unicidade independente entre visitas diferentes | Erro/negativo | Aprovado |
| SPR-013 | RF15 | API (MockMvc) | `HistoricoParticipacaoControllerTest` | Confere os campos de visitas, resultados, correções, retirada e responsáveis no JSON | Sucesso | Aprovado |
| SPR-014 | RF15 | API (MockMvc) | `HistoricoParticipacaoControllerTest` | Confere se os perfis autorizados podem consultar uma participação sem eventos | Sucesso | Aprovado |
| SPR-015 | RF15 | API (MockMvc) | `HistoricoParticipacaoControllerTest` | Confere que administrador e participante não acessam o histórico de gestão | Erro/negativo | Aprovado |
| SPR-016 | RF15 | API (MockMvc) | `HistoricoParticipacaoControllerTest` | Confere o bloqueio de uma consulta sem sessão autenticada | Erro/negativo | Aprovado |
| SPR-017 | RF15 | API (MockMvc) | `HistoricoParticipacaoControllerTest` | Confere o retorno 404 quando o estudo não está no vínculo do usuário | Erro/negativo | Aprovado |
| SPR-018 | RF15 | API (MockMvc) | `HistoricoParticipacaoControllerTest` | Confere o retorno 404 para uma participação fora do estudo informado | Erro/negativo | Aprovado |
| SPR-019 | RF12 (apoio) | API (MockMvc) | `ParticipacaoConsultaControllerTest` | Coordenador pode listar participações | Sucesso | Aprovado |
| SPR-020 | RF12 (apoio) | API (MockMvc) | `ParticipacaoConsultaControllerTest` | Verifica se o pesquisador pode consultar as participações do estudo pelo qual é responsável | Sucesso | Aprovado |
| SPR-021 | RF12 (apoio) | API (MockMvc) | `ParticipacaoConsultaControllerTest` | Perfil sem permissão não pode listar | Erro/negativo | Aprovado |
| SPR-022 | RF12 (apoio) | API (MockMvc) | `ParticipacaoConsultaControllerTest` | Listagem sem login é bloqueada | Erro/negativo | Aprovado |
| SPR-023 | RF12 (apoio) | API (MockMvc) | `ParticipacaoConsultaControllerTest` | Estudo não encontrado retorna 404 | Erro/negativo | Aprovado |
| SPR-024 | RF17, RF18 | API (MockMvc) | `ParticipanteConsultaControllerTest` | Participante consulta estudos sem expor campos de gestão | Sucesso | Aprovado |
| SPR-025 | RF17, RF18 | API (MockMvc) | `ParticipanteConsultaControllerTest` | Participante consulta próximas visitas sem expor motivo | Sucesso | Aprovado |
| SPR-026 | RF17, RF18 | API (MockMvc) | `ParticipanteConsultaControllerTest` | Participante consulta histórico filtrando por estudo sem expor dados internos | Sucesso | Aprovado |
| SPR-027 | RF17, RF18 | API (MockMvc) | `ParticipanteConsultaControllerTest` | Estudo sem vínculo recebe 404 | Erro/negativo | Aprovado |
| SPR-028 | RF17, RF18 | API (MockMvc) | `ParticipanteConsultaControllerTest` | Estudo ID não numérico recebe 400 | Erro/negativo | Aprovado |
| SPR-029 | RF17, RF18 | API (MockMvc) | `ParticipanteConsultaControllerTest` | Outros perfis recebem 403 | Erro/negativo | Aprovado |
| SPR-030 | RF17, RF18 | API (MockMvc) | `ParticipanteConsultaControllerTest` | Sem login recebe 401 | Erro/negativo | Aprovado |
| SPR-031 | RF14 | API (MockMvc) | `ResultadoAtividadeControllerTest` | Confere a listagem e o contrato JSON dos resultados da visita | Sucesso | Aprovado |
| SPR-032 | RF14 | API (MockMvc) | `ResultadoAtividadeControllerTest` | Retorna uma lista vazia quando a visita não possui resultados | Sucesso | Aprovado |
| SPR-033 | RF14 | API (MockMvc) | `ResultadoAtividadeControllerTest` | Recusa consultas sem autenticação | Erro/negativo | Aprovado |
| SPR-034 | RF14 | API (MockMvc) | `ResultadoAtividadeControllerTest` | Recusa consultas por perfis sem permissão | Erro/negativo | Aprovado |
| SPR-035 | RF14 | API (MockMvc) | `ResultadoAtividadeControllerTest` | Retorna HTTP 404 quando a visita não existe no vínculo informado | Erro/negativo | Aprovado |
| SPR-036 | RF14 | API (MockMvc) | `ResultadoAtividadeControllerTest` | Converte uma negação do serviço em HTTP 403 | Erro/negativo | Aprovado |
| SPR-037 | RF14 | API (MockMvc) | `ResultadoAtividadeControllerTest` | Confere status, vínculos, conteúdo da resposta e autoria inicial | Sucesso | Aprovado |
| SPR-038 | RF14 | API (MockMvc) | `ResultadoAtividadeControllerTest` | Confere que o texto é normalizado antes de chegar ao serviço | Sucesso | Aprovado |
| SPR-039 | RF14 | API (MockMvc) | `ResultadoAtividadeControllerTest` | Aceita os limites de tamanho definidos no contrato de cadastro | Sucesso | Aprovado |
| SPR-040 | RF14 | API (MockMvc) | `ResultadoAtividadeControllerTest` | Recusa campos obrigatórios ausentes ou inválidos no cadastro | Erro/negativo | Aprovado |
| SPR-041 | RF14 | API (MockMvc) | `ResultadoAtividadeControllerTest` | Recusa texto maior que o máximo no cadastro | Erro/negativo | Aprovado |
| SPR-042 | RF14 | API (MockMvc) | `ResultadoAtividadeControllerTest` | Converte uma regra de cadastro não atendida em erro HTTP 400 | Erro/negativo | Aprovado |
| SPR-043 | RF14 | API (MockMvc) | `ResultadoAtividadeControllerTest` | Verifica o contrato de duplicidade com HTTP 409 | Erro/negativo | Aprovado |
| SPR-044 | RF14 | API (MockMvc) | `ResultadoAtividadeControllerTest` | Confere erro HTTP 404 para estudo/visita sem vínculo no cadastro | Erro/negativo | Aprovado |
| SPR-045 | RF14 | API (MockMvc) | `ResultadoAtividadeControllerTest` | Confere status HTTP 200 e resposta de edição com campos de autoria | Sucesso | Aprovado |
| SPR-046 | RF14 | API (MockMvc) | `ResultadoAtividadeControllerTest` | Confere que a edição remove espaços das pontas do texto | Sucesso | Aprovado |
| SPR-047 | RF14 | API (MockMvc) | `ResultadoAtividadeControllerTest` | Aceita textos nos limites estabelecidos para edição | Sucesso | Aprovado |
| SPR-048 | RF14 | API (MockMvc) | `ResultadoAtividadeControllerTest` | Recusa ausência, nulidade ou texto vazio na edição | Erro/negativo | Aprovado |
| SPR-049 | RF14 | API (MockMvc) | `ResultadoAtividadeControllerTest` | Recusa texto maior que o limite na edição | Erro/negativo | Aprovado |
| SPR-050 | RF14 | API (MockMvc) | `ResultadoAtividadeControllerTest` | Converte regras impeditivas de edição em HTTP 400 | Erro/negativo | Aprovado |
| SPR-051 | RF14 | API (MockMvc) | `ResultadoAtividadeControllerTest` | Converte resultado ausente ou fora do vínculo em HTTP 404 | Erro/negativo | Aprovado |
| SPR-052 | RF14 | API (MockMvc) | `ResultadoAtividadeControllerTest` | Bloqueia cadastro para perfis que não sejam coordenadores | Erro/negativo | Aprovado |
| SPR-053 | RF14 | API (MockMvc) | `ResultadoAtividadeControllerTest` | Bloqueia edição para perfis que não sejam coordenadores | Erro/negativo | Aprovado |
| SPR-054 | RF14 | API (MockMvc) | `ResultadoAtividadeControllerTest` | Exige autenticação para o cadastro | Erro/negativo | Aprovado |
| SPR-055 | RF14 | API (MockMvc) | `ResultadoAtividadeControllerTest` | Exige autenticação para a edição | Erro/negativo | Aprovado |
| SPR-056 | RF14 | API (MockMvc) | `ResultadoAtividadeControllerTest` | Recusa cadastro sem token CSRF | Erro/negativo | Aprovado |
| SPR-057 | RF14 | API (MockMvc) | `ResultadoAtividadeControllerTest` | Recusa edição sem token CSRF | Erro/negativo | Aprovado |
| SPR-058 | RF14 | API (MockMvc) | `ResultadoAtividadeControllerTest` | Recusa cadastro com token CSRF inválido | Erro/negativo | Aprovado |
| SPR-059 | RF14 | API (MockMvc) | `ResultadoAtividadeControllerTest` | Recusa edição com token CSRF inválido | Erro/negativo | Aprovado |
| SPR-060 | RF14 | API (MockMvc) | `ResultadoAtividadeControllerTest` | Converte negação de acesso do serviço em HTTP 403 | Erro/negativo | Aprovado |
| SPR-061 | RF16 | API (MockMvc) | `RetiradaParticipanteControllerTest` | Coordenador registra retirada e recebe resposta | Sucesso | Aprovado |
| SPR-062 | RF16 | API (MockMvc) | `RetiradaParticipanteControllerTest` | Perfil sem permissão recebe 403 | Erro/negativo | Aprovado |
| SPR-063 | RF16 | API (MockMvc) | `RetiradaParticipanteControllerTest` | Sem login recebe 401 | Erro/negativo | Aprovado |
| SPR-064 | RF16 | API (MockMvc) | `RetiradaParticipanteControllerTest` | Sem CSRF recebe 403 | Erro/negativo | Aprovado |
| SPR-065 | RF16 | API (MockMvc) | `RetiradaParticipanteControllerTest` | Motivo ausente ou em branco recebe 400 | Erro/negativo | Aprovado |
| SPR-066 | RF16 | API (MockMvc) | `RetiradaParticipanteControllerTest` | Motivo acima de 500 caracteres recebe 400 | Erro/negativo | Aprovado |
| SPR-067 | RF16 | API (MockMvc) | `RetiradaParticipanteControllerTest` | Motivo com um caractere é aceito | Sucesso | Aprovado |
| SPR-068 | RF16 | API (MockMvc) | `RetiradaParticipanteControllerTest` | Motivo com espaços nas pontas é normalizado antes do serviço | Sucesso | Aprovado |
| SPR-069 | RF12, RF13 | API (MockMvc) | `VisitaAgendadaControllerTest` | Verifica se coordenadores podem consultar os dados de uma visita | Sucesso | Aprovado |
| SPR-070 | RF12, RF13 | API (MockMvc) | `VisitaAgendadaControllerTest` | Impede que usuários sem perfil de coordenador consultem visitas | Erro/negativo | Aprovado |
| SPR-071 | RF12, RF13 | API (MockMvc) | `VisitaAgendadaControllerTest` | Impede a consulta de visitas sem autenticação | Erro/negativo | Aprovado |
| SPR-072 | RF12, RF13 | API (MockMvc) | `VisitaAgendadaControllerTest` | Retorna HTTP 404 quando a visita não é encontrada pelo serviço | Erro/negativo | Aprovado |
| SPR-073 | RF12, RF13 | API (MockMvc) | `VisitaAgendadaControllerTest` | Verifica se coordenadores podem agendar visitas | Sucesso | Aprovado |
| SPR-074 | RF12, RF13 | API (MockMvc) | `VisitaAgendadaControllerTest` | Verifica se pesquisadores não podem agendar visitas | Erro/negativo | Aprovado |
| SPR-075 | RF12, RF13 | API (MockMvc) | `VisitaAgendadaControllerTest` | Verifica se o agendamento exige autenticação | Erro/negativo | Aprovado |
| SPR-076 | RF12, RF13 | API (MockMvc) | `VisitaAgendadaControllerTest` | Verifica se o agendamento exige um token CSRF válido | Erro/negativo | Aprovado |
| SPR-077 | RF12, RF13 | API (MockMvc) | `VisitaAgendadaControllerTest` | Verifica se coordenadores podem reagendar visitas | Sucesso | Aprovado |
| SPR-078 | RF12, RF13 | API (MockMvc) | `VisitaAgendadaControllerTest` | Verifica se usuários sem permissão não podem reagendar visitas | Erro/negativo | Aprovado |
| SPR-079 | RF12, RF13 | API (MockMvc) | `VisitaAgendadaControllerTest` | Verifica se o reagendamento exige autenticação | Erro/negativo | Aprovado |
| SPR-080 | RF12, RF13 | API (MockMvc) | `VisitaAgendadaControllerTest` | Verifica se o reagendamento exige um token CSRF válido | Erro/negativo | Aprovado |
| SPR-081 | RF12, RF13 | API (MockMvc) | `VisitaAgendadaControllerTest` | Verifica se identificadores inválidos retornam HTTP 400 | Erro/negativo | Aprovado |
| SPR-082 | RF12, RF13 | API (MockMvc) | `VisitaAgendadaControllerTest` | Verifica se uma data nula no agendamento retorna HTTP 400 | Erro/negativo | Aprovado |
| SPR-083 | RF12, RF13 | API (MockMvc) | `VisitaAgendadaControllerTest` | Verifica se uma data nula no reagendamento retorna HTTP 400 | Erro/negativo | Aprovado |
| SPR-084 | RF12, RF13 | API (MockMvc) | `VisitaAgendadaControllerTest` | Verifica se coordenadores podem registrar a situação de visitas | Sucesso | Aprovado |
| SPR-085 | RF12, RF13 | API (MockMvc) | `VisitaAgendadaControllerTest` | Impede o registro de visitas por usuários sem permissão | Erro/negativo | Aprovado |
| SPR-086 | RF12, RF13 | API (MockMvc) | `VisitaAgendadaControllerTest` | Impede o registro de situação sem token CSRF | Erro/negativo | Aprovado |
| SPR-087 | RF12, RF13 | API (MockMvc) | `VisitaAgendadaControllerTest` | Impede o registro de situação sem autenticação | Erro/negativo | Aprovado |
| SPR-088 | RF12, RF13 | API (MockMvc) | `VisitaAgendadaControllerTest` | Impede registrar uma visita sem informar a situação | Erro/negativo | Aprovado |
| SPR-089 | RF12, RF13 | API (MockMvc) | `VisitaAgendadaControllerTest` | Rejeita um motivo com mais de 500 caracteres | Erro/negativo | Aprovado |
| SPR-090 | RF12, RF13 | API (MockMvc) | `VisitaAgendadaControllerTest` | Verifica se o coordenador pode corrigir uma visita | Sucesso | Aprovado |
| SPR-091 | RF12, RF13 | API (MockMvc) | `VisitaAgendadaControllerTest` | Impede correções por usuários sem permissão | Erro/negativo | Aprovado |
| SPR-092 | RF12, RF13 | API (MockMvc) | `VisitaAgendadaControllerTest` | Impede correções sem token CSRF | Erro/negativo | Aprovado |
| SPR-093 | RF12, RF13 | API (MockMvc) | `VisitaAgendadaControllerTest` | Impede a correção de situação quando não há usuário autenticado | Erro/negativo | Aprovado |
| SPR-094 | RF12, RF13 | API (MockMvc) | `VisitaAgendadaControllerTest` | Rejeita a correção quando a justificativa é nula ou vazia | Erro/negativo | Aprovado |
| SPR-095 | RF12, RF13 | API (MockMvc) | `VisitaAgendadaControllerTest` | Rejeita a correção quando a situação de destino não é informada | Erro/negativo | Aprovado |
| SPR-096 | RF15 | Regras de negócio | `HistoricoParticipacaoServiceTest` | Confere a composição do histórico e a posição cronológica da retirada | Sucesso | Aprovado |
| SPR-097 | RF15 | Regras de negócio | `HistoricoParticipacaoServiceTest` | Uma visita agendada não possui registro de realização, resultados nem correções | Sucesso | Aprovado |
| SPR-098 | RF15 | Regras de negócio | `HistoricoParticipacaoServiceTest` | Confirma a leitura pelo coordenador vinculado, inclusive em estudo encerrado | Sucesso | Aprovado |
| SPR-099 | RF15 | Regras de negócio | `HistoricoParticipacaoServiceTest` | A consulta vazia continua válida quando a participação está ativa | Sucesso | Aprovado |
| SPR-100 | RF15 | Regras de negócio | `HistoricoParticipacaoServiceTest` | Um pesquisador não pode descobrir dados de um estudo alheio | Erro/negativo | Aprovado |
| SPR-101 | RF15 | Regras de negócio | `HistoricoParticipacaoServiceTest` | Um coordenador não vinculado também recebe 404 | Erro/negativo | Aprovado |
| SPR-102 | RF15 | Regras de negócio | `HistoricoParticipacaoServiceTest` | A participação precisa pertencer ao estudo indicado na URL | Sucesso | Aprovado |
| SPR-103 | RF15 | Regras de negócio | `HistoricoParticipacaoServiceTest` | Uma participação inexistente não deve iniciar buscas de dados do histórico | Erro/negativo | Aprovado |
| SPR-104 | RF15 | Regras de negócio | `HistoricoParticipacaoServiceTest` | Administradores e participantes não têm acesso ao histórico de gestão | Erro/negativo | Aprovado |
| SPR-105 | RF15 | Regras de negócio | `HistoricoParticipacaoServiceTest` | Uma identidade ausente é rejeitada antes de acessar o banco | Erro/negativo | Aprovado |
| SPR-106 | RF17, RF18 | Regras de negócio | `ParticipanteConsultaServiceTest` | Lista estudos da conta inclusive os retirados | Sucesso | Aprovado |
| SPR-107 | RF17, RF18 | Regras de negócio | `ParticipanteConsultaServiceTest` | Conta sem participação recebe lista vazia | Sucesso | Aprovado |
| SPR-108 | RF17, RF18 | Regras de negócio | `ParticipanteConsultaServiceTest` | Próximas usa todas as participações e o início do dia de hoje | Sucesso | Aprovado |
| SPR-109 | RF17, RF18 | Regras de negócio | `ParticipanteConsultaServiceTest` | Próximas com estudo ID filtra somente aquela participação | Sucesso | Aprovado |
| SPR-110 | RF17, RF18 | Regras de negócio | `ParticipanteConsultaServiceTest` | Próximas sem participações não consulta visitas | Sucesso | Aprovado |
| SPR-111 | RF17, RF18 | Regras de negócio | `ParticipanteConsultaServiceTest` | Próximas com estudo sem vínculo recebe 404 | Erro/negativo | Aprovado |
| SPR-112 | RF17, RF18 | Regras de negócio | `ParticipanteConsultaServiceTest` | Histórico consulta somente situações permitidas e sem dados de gestão | Sucesso | Aprovado |
| SPR-113 | RF17, RF18 | Regras de negócio | `ParticipanteConsultaServiceTest` | Histórico com estudo sem vínculo recebe 404 | Erro/negativo | Aprovado |
| SPR-114 | RF17, RF18 | Regras de negócio | `ParticipanteConsultaServiceTest` | Outros perfis recebem acesso negado | Erro/negativo | Aprovado |
| SPR-115 | RF17, RF18 | Regras de negócio | `ParticipanteConsultaServiceTest` | Autenticação ausente recebe acesso negado | Erro/negativo | Aprovado |
| SPR-116 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Verifica o cadastro de resultado para uma visita realizada | Sucesso | Aprovado |
| SPR-117 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Impede registrar duas vezes a mesma atividade na mesma visita | Erro/negativo | Aprovado |
| SPR-118 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Permite cadastrar resultados parciais de atividades diferentes | Sucesso | Aprovado |
| SPR-119 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Impede que um pesquisador registre resultados | Erro/negativo | Aprovado |
| SPR-120 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Impede o registro pelos demais perfis não autorizados | Erro/negativo | Aprovado |
| SPR-121 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Impede o registro sem uma identidade autenticada | Erro/negativo | Aprovado |
| SPR-122 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Impede o registro por coordenador sem vínculo com o estudo | Erro/negativo | Aprovado |
| SPR-123 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Impede cadastrar resultado em uma visita ainda agendada | Erro/negativo | Aprovado |
| SPR-124 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Impede resultados de visitas ausentes ou canceladas | Erro/negativo | Aprovado |
| SPR-125 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Impede cadastrar resultados de participações retiradas | Erro/negativo | Aprovado |
| SPR-126 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Impede resultados após o encerramento do estudo | Erro/negativo | Aprovado |
| SPR-127 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Impede cadastrar resultados enquanto o estudo está em planejamento | Erro/negativo | Aprovado |
| SPR-128 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Permite cadastrar resultados em estudo em execução | Sucesso | Aprovado |
| SPR-129 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Impede resultado para atividade de outra visita prevista | Erro/negativo | Aprovado |
| SPR-130 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Impede resultado para uma visita que não existe | Erro/negativo | Aprovado |
| SPR-131 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Impede indicar na URL uma participação diferente da visita | Erro/negativo | Aprovado |
| SPR-132 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Impede acessar uma participação pertencente a outro estudo | Erro/negativo | Aprovado |
| SPR-133 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Impede resultados vinculados a protocolo de outro estudo | Erro/negativo | Aprovado |
| SPR-134 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Impede o cadastro sem o corpo obrigatório | Erro/negativo | Aprovado |
| SPR-135 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Impede identificadores ausentes ou não positivos | Erro/negativo | Aprovado |
| SPR-136 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Impede textos nulos, vazios ou compostos só por espaços | Erro/negativo | Aprovado |
| SPR-137 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Impede textos acima do limite de 1.000 caracteres | Erro/negativo | Aprovado |
| SPR-138 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Aceita textos com os tamanhos mínimo e máximo permitidos | Sucesso | Aprovado |
| SPR-139 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Normaliza os espaços das extremidades antes de salvar o texto | Sucesso | Aprovado |
| SPR-140 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Verifica a edição do texto sem modificar autor e instante de criação | Sucesso | Aprovado |
| SPR-141 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Permite editar resultados enquanto o estudo está em execução | Sucesso | Aprovado |
| SPR-142 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Bloqueia a edição para perfis sem permissão | Erro/negativo | Aprovado |
| SPR-143 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Rejeita a edição sem usuário autenticado | Erro/negativo | Aprovado |
| SPR-144 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Impede coordenador sem vínculo com o estudo de editar resultado | Erro/negativo | Aprovado |
| SPR-145 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Bloqueia alterações de resultado em estudo encerrado | Erro/negativo | Aprovado |
| SPR-146 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Impede a edição quando o estudo não saiu do planejamento | Erro/negativo | Aprovado |
| SPR-147 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Impede editar resultados quando a participação está retirada | Erro/negativo | Aprovado |
| SPR-148 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Impede a edição de resultados quando a visita não está realizada | Erro/negativo | Aprovado |
| SPR-149 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Impede editar resultado que não existe | Erro/negativo | Aprovado |
| SPR-150 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Impede editar um resultado existente que pertence a outra visita | Erro/negativo | Aprovado |
| SPR-151 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Impede editar resultado passando outra participação na URL | Erro/negativo | Aprovado |
| SPR-152 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Impede editar resultado de participação pertencente a outro estudo | Erro/negativo | Aprovado |
| SPR-153 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Impede editar com visita prevista de protocolo de outro estudo | Erro/negativo | Aprovado |
| SPR-154 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Rejeita resultado que aponta para atividade de outra visita prevista | Erro/negativo | Aprovado |
| SPR-155 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Impede edição sem o corpo da requisição | Erro/negativo | Aprovado |
| SPR-156 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Impede texto nulo, vazio ou formado somente por espaços na edição | Erro/negativo | Aprovado |
| SPR-157 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Impede que a edição ultrapasse o limite de texto | Erro/negativo | Aprovado |
| SPR-158 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Permite atualizar textos de tamanho mínimo ou máximo | Sucesso | Aprovado |
| SPR-159 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Remove espaços das extremidades do novo texto | Sucesso | Aprovado |
| SPR-160 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Consulta resultados de uma visita, mantendo a ordem retornada pelo repositório | Sucesso | Aprovado |
| SPR-161 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Retorna lista vazia quando a visita não possui resultados registrados | Sucesso | Aprovado |
| SPR-162 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Permite consultar resultados antigos após o encerramento do estudo | Sucesso | Aprovado |
| SPR-163 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Mantém a consulta do histórico para participantes retirados | Sucesso | Aprovado |
| SPR-164 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Permite consultar uma visita ainda agendada, mesmo sem resultados | Sucesso | Aprovado |
| SPR-165 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Impede consultar resultados sem um usuário autenticado | Erro/negativo | Aprovado |
| SPR-166 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Impede a consulta de resultados por perfis diferentes de coordenador | Erro/negativo | Aprovado |
| SPR-167 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Impede a consulta por coordenador não vinculado ao estudo | Erro/negativo | Aprovado |
| SPR-168 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Impede consultar resultados de uma visita inexistente | Erro/negativo | Aprovado |
| SPR-169 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Impede consultar a visita usando o ID de outra participação | Erro/negativo | Aprovado |
| SPR-170 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Impede consultar a visita de uma participação de outro estudo | Erro/negativo | Aprovado |
| SPR-171 | RF14 | Regras de negócio | `ResultadoAtividadeServiceTest` | Impede consultar resultados vinculados ao protocolo de outro estudo | Erro/negativo | Aprovado |
| SPR-172 | RF16 | Regras de negócio | `RetiradaParticipanteServiceTest` | Registra retirada em recrutamento ou execução | Sucesso | Aprovado |
| SPR-173 | RF16 | Regras de negócio | `RetiradaParticipanteServiceTest` | Cancela visitas pendentes e preserva visita finalizada | Sucesso | Aprovado |
| SPR-174 | RF16 | Regras de negócio | `RetiradaParticipanteServiceTest` | Aceita motivo nos limites permitidos | Sucesso | Aprovado |
| SPR-175 | RF16 | Regras de negócio | `RetiradaParticipanteServiceTest` | Impede retirada em estado inválido | Erro/negativo | Aprovado |
| SPR-176 | RF16 | Regras de negócio | `RetiradaParticipanteServiceTest` | Perfil sem permissão não pode registrar retirada | Erro/negativo | Aprovado |
| SPR-177 | RF16 | Regras de negócio | `RetiradaParticipanteServiceTest` | Autenticação ausente não pode registrar retirada | Erro/negativo | Aprovado |
| SPR-178 | RF16 | Regras de negócio | `RetiradaParticipanteServiceTest` | Coordenador não vinculado recebe 404 | Erro/negativo | Aprovado |
| SPR-179 | RF16 | Regras de negócio | `RetiradaParticipanteServiceTest` | Participação de outro estudo recebe 404 | Erro/negativo | Aprovado |
| SPR-180 | RF16 | Regras de negócio | `RetiradaParticipanteServiceTest` | Participação inexistente recebe 404 | Erro/negativo | Aprovado |
| SPR-181 | RF16 | Regras de negócio | `RetiradaParticipanteServiceTest` | Retirada é irreversível e impede segundo registro | Erro/negativo | Aprovado |
| SPR-182 | RF16 | Regras de negócio | `RetiradaParticipanteServiceTest` | Rejeita motivo vazio sem alterar participação | Erro/negativo | Aprovado |
| SPR-183 | RF16 | Regras de negócio | `RetiradaParticipanteServiceTest` | Rejeita motivo acima do limite | Erro/negativo | Aprovado |
| SPR-184 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Verifica o cancelamento de uma visita futura com motivo | Sucesso | Aprovado |
| SPR-185 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Impede o cancelamento de uma visita sem motivo | Erro/negativo | Aprovado |
| SPR-186 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Verifica o registro de uma visita realizada após a data agendada | Sucesso | Aprovado |
| SPR-187 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Impede registrar uma visita futura como realizada | Erro/negativo | Aprovado |
| SPR-188 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Verifica o registro de ausência sem motivo | Sucesso | Aprovado |
| SPR-189 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Impede registrar ausência antes do dia agendado | Erro/negativo | Aprovado |
| SPR-190 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Impede registrar novamente uma visita finalizada | Erro/negativo | Aprovado |
| SPR-191 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Impede o registro de visitas por usuários sem permissão | Erro/negativo | Aprovado |
| SPR-192 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Impede registrar visitas de estudos de outro coordenador | Erro/negativo | Aprovado |
| SPR-193 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Impede registrar uma visita de outra participação | Erro/negativo | Aprovado |
| SPR-194 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Impede registro em estado inválido | Erro/negativo | Aprovado |
| SPR-195 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Impede registrar realizada com motivo | Erro/negativo | Aprovado |
| SPR-196 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Impede registrar agendada como situação final | Erro/negativo | Aprovado |
| SPR-197 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Permite registrar realizada no dia da visita | Sucesso | Aprovado |
| SPR-198 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Impede registro de visita de participante retirado | Erro/negativo | Aprovado |
| SPR-199 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Impede registro de visita de outro estudo | Erro/negativo | Aprovado |
| SPR-200 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Impede registrar uma visita prevista de outro estudo | Erro/negativo | Aprovado |
| SPR-201 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Verifica a correção de ausência para realização, preservando os dados anteriores no histórico | Sucesso | Aprovado |
| SPR-202 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Impede corrigir uma visita que possui resultados registrados | Erro/negativo | Aprovado |
| SPR-203 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Impede que uma correção retorne a visita para AGENDADA | Erro/negativo | Aprovado |
| SPR-204 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Impede corrigir uma visita para a mesma situação | Erro/negativo | Aprovado |
| SPR-205 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Impede correções quando o estudo está encerrado | Erro/negativo | Aprovado |
| SPR-206 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Impede correções para participantes retirados do estudo | Erro/negativo | Aprovado |
| SPR-207 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Exige uma justificativa preenchida para corrigir a visita | Erro/negativo | Aprovado |
| SPR-208 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Exige motivo ao corrigir uma visita para CANCELADA | Erro/negativo | Aprovado |
| SPR-209 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Rejeita motivo na correção para REALIZADA | Erro/negativo | Aprovado |
| SPR-210 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Uma visita ainda AGENDADA deve ser registrada antes de ser corrigida | Erro/negativo | Aprovado |
| SPR-211 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Não permite converter visita futura em REALIZADA ou AUSENTE | Erro/negativo | Aprovado |
| SPR-212 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Coordenadores não podem corrigir visitas de estudos não vinculados | Erro/negativo | Aprovado |
| SPR-213 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Impede que a URL de outra participação acesse uma visita | Erro/negativo | Aprovado |
| SPR-214 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Impede corrigir uma visita cuja participação pertence a outro estudo | Erro/negativo | Aprovado |
| SPR-215 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Impede corrigir uma visita prevista ligada ao protocolo de outro estudo | Erro/negativo | Aprovado |
| SPR-216 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Impede correções por perfis que não são COORDENADOR | Erro/negativo | Aprovado |
| SPR-217 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Confirma que CANCELADA para REALIZADA limpa o motivo da visita, mas conserva o motivo anterior no histórico da correção | Sucesso | Aprovado |
| SPR-218 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Verifica o agendamento de uma visita para participante ativo | Sucesso | Aprovado |
| SPR-219 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Verifica se um agendamento duplicado é impedido | Erro/negativo | Aprovado |
| SPR-220 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Verifica se participantes retirados não podem receber agendamentos | Erro/negativo | Aprovado |
| SPR-221 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Verifica se uma visita finalizada não pode ser reagendada | Erro/negativo | Aprovado |
| SPR-222 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Verifica se datas anteriores ao dia atual são rejeitadas | Erro/negativo | Aprovado |
| SPR-223 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Verifica se a visita prevista deve pertencer ao estudo | Erro/negativo | Aprovado |
| SPR-224 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Verifica se pesquisadores não podem agendar visitas | Erro/negativo | Aprovado |
| SPR-225 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Impede o reagendamento de visitas por pesquisadores | Erro/negativo | Aprovado |
| SPR-226 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Verifica o reagendamento de uma visita pendente | Sucesso | Aprovado |
| SPR-227 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Verifica se o coordenador só pode agendar visitas em seus estudos | Erro/negativo | Aprovado |
| SPR-228 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Verifica se a participação deve pertencer ao estudo informado | Erro/negativo | Aprovado |
| SPR-229 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Verifica se o estado do estudo permite agendamento | Erro/negativo | Aprovado |
| SPR-230 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Verifica se o estado do estudo permite reagendamento | Erro/negativo | Aprovado |
| SPR-231 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Verifica se é possível agendar uma visita para o dia atual | Sucesso | Aprovado |
| SPR-232 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Verifica se uma visita não pode ser agendada para o dia anterior | Erro/negativo | Aprovado |
| SPR-233 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Verifica se a data não pode anteceder o início do estudo | Erro/negativo | Aprovado |
| SPR-234 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Verifica se a data não pode ultrapassar o fim do estudo | Erro/negativo | Aprovado |
| SPR-235 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Verifica se uma data inválida impede o reagendamento | Erro/negativo | Aprovado |
| SPR-236 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Verifica se participantes retirados não podem ter visitas reagendadas | Erro/negativo | Aprovado |
| SPR-237 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Verifica se a visita reagendada pertence à participação informada | Erro/negativo | Aprovado |
| SPR-238 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Verifica se a visita reagendada pertence ao estudo informado | Erro/negativo | Aprovado |
| SPR-239 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Verifica se dois participantes podem agendar a mesma visita prevista | Sucesso | Aprovado |
| SPR-240 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Verifica se o agendamento é permitido às 23h do último dia do estudo | Sucesso | Aprovado |
| SPR-241 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Confere os dados da visita e o uso de consultas sem bloqueio ou escrita | Sucesso | Aprovado |
| SPR-242 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Permite consultar visitas finalizadas e devolve os dados de registro | Sucesso | Aprovado |
| SPR-243 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Mantém a consulta disponível após o encerramento do estudo | Sucesso | Aprovado |
| SPR-244 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Permite consultar uma visita histórica de participação retirada | Sucesso | Aprovado |
| SPR-245 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Bloqueia a consulta quando não existe usuário autenticado | Erro/negativo | Aprovado |
| SPR-246 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Recusa a consulta por perfis diferentes de coordenador | Erro/negativo | Aprovado |
| SPR-247 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Oculta visitas de estudo não vinculado ao coordenador da consulta | Erro/negativo | Aprovado |
| SPR-248 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Devolve HTTP 404 quando a visita solicitada não existe | Erro/negativo | Aprovado |
| SPR-249 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Impede consultar visita vinculada a outra participação da URL | Erro/negativo | Aprovado |
| SPR-250 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Impede consultar visita cuja participação pertence a outro estudo | Erro/negativo | Aprovado |
| SPR-251 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Impede consultar visita prevista ligada ao protocolo de outro estudo | Erro/negativo | Aprovado |
| SPR-252 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Verifica se a listagem utiliza a consulta sem bloqueio pessimista | Sucesso | Aprovado |
| SPR-253 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Verifica se participações retiradas continuam listadas com a data de retirada | Sucesso | Aprovado |
| SPR-254 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Verifica se o pesquisador responsável pode listar as participações do seu estudo | Sucesso | Aprovado |
| SPR-255 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Verifica se o pesquisador não pode consultar participações de outro estudo | Erro/negativo | Aprovado |
| SPR-256 | RF12, RF13 | Regras de negócio | `VisitaAgendadaServiceTest` | Verifica se administradores e participantes não podem consultar a listagem | Erro/negativo | Aprovado |
| SPR-257 | RF12, RF13 | API (MockMvc) | `DocumentacaoApiTest` | Confere rotas, corpos, respostas, segurança e códigos documentados das visitas | Sucesso | Aprovado |
| SPR-258 | RF14 | API (MockMvc) | `DocumentacaoApiTest` | Confere rotas, schemas e erros publicados para cadastro e edição de resultados | Sucesso | Aprovado |
| SPR-259 | RF12 (apoio) | API (MockMvc) | `DocumentacaoApiTest` | Confere a consulta das participações e o schema de seus dados | Sucesso | Aprovado |
| SPR-260 | RF16 | API (MockMvc) | `DocumentacaoApiTest` | Confere que a retirada de participantes está publicada no contrato | Sucesso | Aprovado |
| SPR-261 | RF17, RF18 | API (MockMvc) | `DocumentacaoApiTest` | Confere que as consultas do participante estão publicadas, sem exigir CSRF | Sucesso | Aprovado |
| SPR-262 | RF13, RF14 | API (MockMvc) | `DocumentacaoApiTest` | Confere os contratos GET da visita e de seus resultados para a web | Sucesso | Aprovado |
| SPR-263 | RF15 | API (MockMvc) | `DocumentacaoApiTest` | Confere a publicação da consulta do histórico completo de gestão (RF15) | Sucesso | Aprovado |
| SPR-264 | RF19 | Regras de negócio | `VisitaParticipanteServiceTest` | Confirmação com estudo inexistente durante o bloqueio retorna 404 e preserva a visita | Erro/negativo | Aprovado |
| SPR-265 | RF19 | Regras de negócio | `VisitaParticipanteServiceTest` | Pedido de reagendamento com estudo inexistente durante o bloqueio retorna 404 sem alterar a visita ou criar pedido | Erro/negativo | Aprovado |
| SPR-266 | RF19 | API (MockMvc) | `VisitaParticipanteControllerTest` | Pedido de reagendamento sem motivo é aceito (201) | Sucesso | Aprovado |
| SPR-267 | RF19 | API (MockMvc) | `VisitaParticipanteControllerTest` | Pedido de reagendamento com motivo de 500 caracteres após remover espaços é aceito (201) | Sucesso | Aprovado |
| SPR-268 | RF19 | Regras de negócio | `SolicitacaoReagendamentoServiceTest` | Aprova reagendamento no início do estudo, atualiza data e limpa confirmação de presença | Sucesso | Aprovado |
| SPR-269 | RF19 | Regras de negócio | `SolicitacaoReagendamentoServiceTest` | Recusa com justificativa de 500 caracteres após remover espaços, registrando autoria e preservando visita | Sucesso | Aprovado |
| SPR-270 | RF19 | API (MockMvc) | `SolicitacaoReagendamentoControllerTest` | Aceita filtro CONCLUIDA (HTTP 200), com lista vazia simulada pelo serviço mockado | Sucesso | Aprovado |
| SPR-271 | RF20 | Regras de negócio | `SolicitacaoRetiradaServiceTest` | Estudo inexistente durante bloqueio retorna 404 sem criar pedido | Erro/negativo | Aprovado |
| SPR-272 | RF20 | Regras de negócio | `SolicitacaoRetiradaServiceTest` | Participação inexistente após bloqueio retorna 404 sem criar pedido | Erro/negativo | Aprovado |
| SPR-273 | RF20 | API (MockMvc) | `SolicitacaoRetiradaParticipanteControllerTest` | Motivo composto apenas por espaços é tratado como opcional (201) | Sucesso | Aprovado |
| SPR-274 | RF20 | API (MockMvc) | `SolicitacaoRetiradaControllerTest` | Lista pedidos concluídos com responsável e data de encerramento | Sucesso | Aprovado |
| SPR-275 | RF20 | API (MockMvc) | `SolicitacaoRetiradaControllerTest` | Aceita filtro APROVADA (HTTP 200), com lista vazia simulada pelo serviço mockado | Sucesso | Aprovado |
| SPR-276 | RF20 | API (MockMvc) | `SolicitacaoRetiradaControllerTest` | Aceita filtro RECUSADA (HTTP 200), com lista vazia simulada pelo serviço mockado | Sucesso | Aprovado |
| SPR-277 | RF20 | API (MockMvc) | `SolicitacaoRetiradaControllerTest` | Aceita filtro CANCELADA (HTTP 200), com lista vazia simulada pelo serviço mockado | Sucesso | Aprovado |
| SPR-278 | RF20 | Regras de negócio | `RetiradaParticipanteServiceTest` | Conclui retirada em estudo em EXECUCAO, registrando motivo, responsável, data e cancelamento de visita pendente | Sucesso | Aprovado |
| SPR-279 | RF20 | Regras de negócio | `RetiradaParticipanteServiceTest` | Impede conclusão pelo perfil ADMINISTRADOR sem acesso aos repositórios | Erro/negativo | Aprovado |
| SPR-280 | RF20 | Regras de negócio | `RetiradaParticipanteServiceTest` | Impede conclusão pelo perfil PESQUISADOR sem acesso aos repositórios | Erro/negativo | Aprovado |
| SPR-281 | RF20 | Regras de negócio | `RetiradaParticipanteServiceTest` | Impede conclusão sem autenticação, sem acesso aos repositórios | Erro/negativo | Aprovado |
| SPR-282 | RF20 | Integração (PostgreSQL) | `ParticipantePedidosPersistenciaIT` | Retirada sem motivo preserva conta, histórico e participação em outro estudo | Sucesso | Aprovado |
| SPR-283 | RF20 | Integração (PostgreSQL) | `ParticipantePedidosConcorrenciaIT` | Somente uma tentativa simultânea conclui a retirada; a outra recebe SOLICITACAO_NAO_PENDENTE | Sucesso | Aprovado |
| SPR-284 | RF21 | Regras de negócio | `IndicadoresPainelServiceTest` | PESQUISADOR consulta indicadores no recrutamento, com candidatos e sem inclusões | Sucesso | Aprovado |
| SPR-285 | RF21 | Regras de negócio | `IndicadoresPainelServiceTest` | COORDENADOR consulta indicadores no recrutamento, com candidatos e sem inclusões | Sucesso | Aprovado |
| SPR-286 | RF21 | API (MockMvc) | `IndicadoresPainelControllerTest` | Conta PESQUISADOR desativada após autenticação recebe 401 sem consultar indicadores | Erro/negativo | Aprovado |
| SPR-287 | RF21 | API (MockMvc) | `IndicadoresPainelControllerTest` | Conta PESQUISADOR indisponível após autenticação recebe 401 sem consultar indicadores | Erro/negativo | Aprovado |
| SPR-288 | RF21 | API (MockMvc) | `IndicadoresPainelControllerTest` | Conta COORDENADOR desativada após autenticação recebe 401 sem consultar indicadores | Erro/negativo | Aprovado |
| SPR-289 | RF21 | API (MockMvc) | `IndicadoresPainelControllerTest` | Conta COORDENADOR indisponível após autenticação recebe 401 sem consultar indicadores | Erro/negativo | Aprovado |
| SPR-290 | RF21 | Integração (PostgreSQL) | `IndicadoresPainelIT` | Conta candidatos de todas as situações de elegibilidade no recrutamento sem inclusões, para pesquisador e coordenador | Sucesso | Aprovado |
| SPR-291 | RF21 | Integração (PostgreSQL) | `IndicadoresPainelIT` | Estudo inexistente retorna 404 para pesquisador e coordenador | Erro/negativo | Aprovado |
| SPR-292 | RF22 | Regras de negócio | `RelatorioEstudoServiceTest` | Normaliza acentos e espaços do título no PDF, conferindo texto e indicadores | Sucesso | Aprovado |
| SPR-293 | RF22 | Regras de negócio | `RelatorioEstudoServiceTest` | Quebra linhas de título longo sem perder palavras; confere dimensões A4 | Sucesso | Aprovado |
| SPR-294 | RF22 | API (MockMvc) | `RelatorioEstudoControllerTest` | Conta PESQUISADOR desativada após autenticação recebe 401 sem gerar PDF | Erro/negativo | Aprovado |
| SPR-295 | RF22 | API (MockMvc) | `RelatorioEstudoControllerTest` | Conta PESQUISADOR indisponível após autenticação recebe 401 sem gerar PDF | Erro/negativo | Aprovado |
| SPR-296 | RF22 | API (MockMvc) | `RelatorioEstudoControllerTest` | Conta COORDENADOR desativada após autenticação recebe 401 sem gerar PDF | Erro/negativo | Aprovado |
| SPR-297 | RF22 | API (MockMvc) | `RelatorioEstudoControllerTest` | Conta COORDENADOR indisponível após autenticação recebe 401 sem gerar PDF | Erro/negativo | Aprovado |
| SPR-298 | RF22 | API (MockMvc) | `RelatorioEstudoControllerTest` | Identificador do estudo define nome do PDF; confere tipo, tamanho, conteúdo e Cache-Control no-store | Sucesso | Aprovado |
| SPR-299 | RF22 | Integração (PostgreSQL) | `IndicadoresPainelIT` | Relatório de estudo em recrutamento contabiliza candidatos sem inclusão para os dois perfis autorizados | Sucesso | Aprovado |
| SPR-300 | RF22 | Integração (PostgreSQL) | `IndicadoresPainelIT` | PDF contém indicadores agregados sem expor nomes, e-mails ou motivos individuais de retirada | Sucesso | Aprovado |

**Total:** 300 casos Spring catalogados nesta tabela. Os 24 casos sem captura individual na Sprint 3 foram executados na regressão completa da Release 2 (950 testes padrão, 123 de integração, 1.073 combinados). O total da execução aparece nas capturas de `backend/spring/`, sem que elas comprovem individualmente quais classes foram executadas.

Os IDs SPR-264 a SPR-300 correspondem às novas execuções de teste, incluindo as novas combinações dos testes parametrizados. Em RF20, os cenários já existentes de recrutamento e perfil PARTICIPANTE também foram reforçados, sem contá-los novamente como casos novos.

**Cobertura do backend (JaCoCo) - Sprint 3 (histórico):** execução completa via `./mvnw -B test "-Dtest=*IT"` e `./mvnw -B verify` totalizou **586 testes sem falhas** (`0` erros, `0` falhas), com **97,7%** de cobertura total de linhas (`1891` de `1936`) e **98,1%** nos pacotes de serviço (`1010` de `1030`, meta mínima de `80%`).
Evidências históricas: [relatório JaCoCo](backend/jacoco/cobertura-jacoco-sprint03.png) e [resumo do terminal](backend/jacoco/resumo-cobertura-terminal-sprint03.png).

**Cobertura do backend (JaCoCo): regressão completa da Release 2:** 1.073 testes, sendo 950 padrão e 123 de integração, sem falhas, erros ou ignorados; 98,58% das linhas, 98,42% das linhas dos serviços, 98,12% das instruções, 90,54% dos branches, 98,07% dos métodos e 100,00% das classes. Os limites configurados no JaCoCo foram atendidos. Evidências: [relatório JaCoCo](backend/jacoco/cobertura-jacoco-release2.png) e [resumo do terminal](backend/jacoco/resumo-cobertura-terminal-release2.png). A medição anterior da Sprint 4, com 1.001 testes, fica como histórico: [relatório JaCoCo](backend/jacoco/cobertura-jacoco-sprint04.png) e [resumo do terminal](backend/jacoco/resumo-cobertura-terminal-sprint04.png).

Evidências das execuções: [suíte padrão](backend/spring/testes-spring-verify-release2.png), [integração](backend/spring/testes-spring-integracao-release2.png) e [seleção conjunta](backend/spring/testes-spring-suite-completa-release2.png).

## 2. Testes manuais (Swagger)

Para cada requisito, ao menos um cenário de sucesso e um de erro, com a requisição e a resposta visíveis no print. Procedimento no [roteiro de testes](backend/roteiro-de-testes-backend.md).

| ID | Requisito | Cenário | Endpoint | Esperado | Responsável | Resultado | Evidência |
|---|---|---|---|---|---|---|---|
| SWG-001 | RF12 | Agendamento com sucesso | `POST /estudos/{estudoId}/participacoes/{participacaoId}/visitas` | 201 Created, com o id da visita agendada | Luiz | Aprovado | [01-rf12-agendamento-sucesso.png](backend/swagger/rf12/01-rf12-agendamento-sucesso.png) |
| SWG-002 | RF12 | Agendamento duplicado | `POST /estudos/{estudoId}/participacoes/{participacaoId}/visitas` | 409 Conflict, código VISITA_JA_AGENDADA | Luiz | Aprovado | [02-rf12-agendamento-erro-duplicado.png](backend/swagger/rf12/02-rf12-agendamento-erro-duplicado.png) |
| SWG-003 | RF12 | Reagendamento com sucesso | `PUT /estudos/{estudoId}/participacoes/{participacaoId}/visitas/{visitaAgendadaId}` | 200 OK | Luiz | Aprovado | [03-rf12-reagendamento-sucesso.png](backend/swagger/rf12/03-rf12-reagendamento-sucesso.png) |
| SWG-004 | RF12 | Reagendamento com data inválida | `PUT /estudos/{estudoId}/participacoes/{participacaoId}/visitas/{visitaAgendadaId}` | 400 Bad Request, código DATA_VISITA_INVALIDA | Luiz | Aprovado | [04-rf12-reagendamento-erro.png](backend/swagger/rf12/04-rf12-reagendamento-erro.png) |
| SWG-005 | RF13 | Registrar visita realizada | `PATCH .../visitas/{visitaAgendadaId}/situacao` | 200 OK | Luiz | Aprovado | [01-rf13-registro-realizada.png](backend/swagger/rf13/01-rf13-registro-realizada.png) |
| SWG-006 | RF13 | Registrar visita ausente | `PATCH .../visitas/{visitaAgendadaId}/situacao` | 200 OK | Luiz | Aprovado | [02-rf13-registro-ausente.png](backend/swagger/rf13/02-rf13-registro-ausente.png) |
| SWG-007 | RF13 | Registrar visita cancelada | `PATCH .../visitas/{visitaAgendadaId}/situacao` | 200 OK, com motivo informado | Luiz | Aprovado | [03-rf13-registro-cancelada.png](backend/swagger/rf13/03-rf13-registro-cancelada.png) |
| SWG-008 | RF13 | Tentar registrar novamente visita já finalizada | `PATCH .../visitas/{visitaAgendadaId}/situacao` | 400 Bad Request, código `TRANSICAO_VISITA_INVALIDA` (apenas visitas agendadas podem ser registradas) | Luiz | Aprovado | [04-rf13-registro-erro.png](backend/swagger/rf13/04-rf13-registro-erro.png) |
| SWG-009 | RF13 | Correção de visita | `POST .../visitas/{visitaAgendadaId}/correcoes` | 201 Created | Luiz | Aprovado | [05-rf13-correcao-sucesso.png](backend/swagger/rf13/05-rf13-correcao-sucesso.png) |
| SWG-010 | RF13 | Correção para a mesma situação | `POST .../visitas/{visitaAgendadaId}/correcoes` | 400 Bad Request, código TRANSICAO_VISITA_INVALIDA | Luiz | Aprovado | [06-rf13-correcao-erro.png](backend/swagger/rf13/06-rf13-correcao-erro.png) |
| SWG-011 | RF14 | Registrar resultado fictício | `POST .../visitas/{visitaAgendadaId}/resultados` | 201 Created | Luiz | Aprovado | [01-rf14-resultado-sucesso.png](backend/swagger/rf14/01-rf14-resultado-sucesso.png) |
| SWG-012 | RF14 | Resultado duplicado | `POST /estudos/{estudoId}/participacoes/{participacaoId}/visitas/{visitaAgendadaId}/resultados` | 409 Conflict, código RESULTADO_JA_REGISTRADO | Luiz | Aprovado | [02-rf14-resultado-erro.png](backend/swagger/rf14/02-rf14-resultado-erro.png) |
| SWG-013 | RF15 | Consultar histórico completo | `GET /estudos/{estudoId}/participacoes/{participacaoId}/historico` | 200 OK | Luiz | Aprovado | [01-rf15-historico-sucesso.png](backend/swagger/rf15/01-rf15-historico-sucesso.png) |
| SWG-014 | RF15 | Participante tenta consultar histórico de gestão | `GET /estudos/{estudoId}/participacoes/{participacaoId}/historico` | 403 Forbidden, código `ACESSO_NEGADO` | Luiz | Aprovado | [02-rf15-historico-erro-acesso.png](backend/swagger/rf15/02-rf15-historico-erro-acesso.png) |
| SWG-015 | RF16 | Registrar retirada do participante | `POST /estudos/{estudoId}/participacoes/{participacaoId}/retirada` | 200 OK | Georis | Aprovado | [01-rf16-retirada-sucesso.png](backend/swagger/rf16/01-rf16-retirada-sucesso.png) |
| SWG-016 | RF16 | Tentar retirar novamente a participação | `POST /estudos/{estudoId}/participacoes/{participacaoId}/retirada` | 400 Bad Request, código PARTICIPACAO_JA_RETIRADA | Georis | Aprovado | [03-rf16-retirada-erro-ja-retirada.png](backend/swagger/rf16/03-rf16-retirada-erro-ja-retirada.png) |
| SWG-017 | RF17 | Participante consulta seus estudos | `GET /participante/estudos` | 200 OK, com `dataInclusao`, `dataRetirada` nula enquanto a participação está `ATIVA` e `solicitacoesRetirada` | Georis | Aprovado | [01-rf17-consulta-estudos-sucesso.png](backend/swagger/rf17/01-rf17-consulta-estudos-sucesso.png) |
| SWG-018 | RF17 | Consulta sem sessão autenticada | `GET /participante/estudos` | 401 Unauthorized, código AUTENTICACAO_NECESSARIA | Georis | Aprovado | [02-rf17-estudos-erro-perfil.png](backend/swagger/rf17/02-rf17-estudos-erro-perfil.png) |
| SWG-019 | RF18 | Consultar próximas visitas | `GET /participante/visitas/proximas` | 200 OK | Georis | Aprovado | [01-rf18-proximas-sucesso.png](backend/swagger/rf18/01-rf18-proximas-sucesso.png) |
| SWG-020 | RF18 | Consultar histórico sem visitas finalizadas na resposta | `GET /participante/visitas/historico` | 200 OK, lista vazia (`[]`) | Georis | Aprovado | [02-rf18-historico-sucesso.png](backend/swagger/rf18/02-rf18-historico-sucesso.png) |
| SWG-021 | RF18 | Consultar próximas visitas de estudo sem vínculo | `GET /participante/visitas/proximas?estudoId={estudoId}` | 404 Not Found, código RECURSO_NAO_ENCONTRADO | Georis | Aprovado | [03-rf18-consulta-erro-estudo.png](backend/swagger/rf18/03-rf18-consulta-erro-estudo.png) |
| SWG-022 | RF14 | Editar resultado fictício | `PUT /estudos/{estudoId}/participacoes/{participacaoId}/visitas/{visitaAgendadaId}/resultados/{resultadoId}` | 200 OK, texto atualizado | Luiz | Aprovado | [03-rf14-resultado-edicao.png](backend/swagger/rf14/03-rf14-resultado-edicao.png) |
| SWG-023 | RF14 | Consultar resultados da visita | `GET /estudos/{estudoId}/participacoes/{participacaoId}/visitas/{visitaAgendadaId}/resultados` | 200 OK, com resultado cadastrado | Luiz | Aprovado | [04-rf14-resultado-listagem.png](backend/swagger/rf14/04-rf14-resultado-listagem.png) |
| SWG-024 | RF16 | Confirmar cancelamento das visitas pendentes após retirada | `GET /estudos/{estudoId}/participacoes/{participacaoId}/historico` | 200 OK, visita antes agendada com situação `CANCELADA` e motivo da retirada | Georis | Aprovado | [02-rf16-visitas-pendentes-canceladas.png](backend/swagger/rf16/02-rf16-visitas-pendentes-canceladas.png) |
| SWG-025 | RF19 | Confirmar presença | `POST /participante/visitas/{visitaAgendadaId}/confirmacao` | 200 OK, presença confirmada e visita AGENDADA | Luiz | Aprovado | [01-rf19-confirmacao-sucesso.png](backend/swagger/rf19/01-rf19-confirmacao-sucesso.png) |
| SWG-026 | RF19 | Solicitar reagendamento | `POST /participante/visitas/{visitaAgendadaId}/reagendamentos` | 201 Created, PENDENTE | Luiz | Aprovado | [02-rf19-reagendamento-sucesso.png](backend/swagger/rf19/02-rf19-reagendamento-sucesso.png) |
| SWG-027 | RF19 | Repetir pedido de reagendamento pendente | `POST /participante/visitas/{visitaAgendadaId}/reagendamentos` | 409 Conflict, SOLICITACAO_JA_PENDENTE | Luiz | Aprovado | [03-rf19-reagendamento-erro-duplicado.png](backend/swagger/rf19/03-rf19-reagendamento-erro-duplicado.png) |
| SWG-028 | RF19 | Aprovar reagendamento | `POST /estudos/{estudoId}/solicitacoes-reagendamento/{solicitacaoId}/aprovacao` | 200 OK, APROVADA | Luiz | Aprovado | [04-rf19-aprovacao-sucesso.png](backend/swagger/rf19/04-rf19-aprovacao-sucesso.png) |
| SWG-029 | RF19 | Solicitar reagendamento de outra visita | `POST /participante/visitas/{visitaAgendadaId}/reagendamentos` | 201 Created, PENDENTE | Luiz | Aprovado | [05-rf19-segundo-pedido-sucesso.png](backend/swagger/rf19/05-rf19-segundo-pedido-sucesso.png) |
| SWG-030 | RF19 | Recusar reagendamento | `POST /estudos/{estudoId}/solicitacoes-reagendamento/{solicitacaoId}/recusa` | 200 OK, RECUSADA | Luiz | Aprovado | [06-rf19-recusa-sucesso.png](backend/swagger/rf19/06-rf19-recusa-sucesso.png) |
| SWG-031 | RF20 | Solicitar retirada voluntária | `POST /participante/estudos/{estudoId}/retirada-solicitacoes` | 201 Created, PENDENTE | Luiz | Aprovado | [01-rf20-pedido-sucesso.png](backend/swagger/rf20/01-rf20-pedido-sucesso.png) |
| SWG-032 | RF20 | Repetir solicitação de retirada pendente | `POST /participante/estudos/{estudoId}/retirada-solicitacoes` | 409 Conflict, SOLICITACAO_JA_PENDENTE | Luiz | Aprovado | [02-rf20-pedido-erro-duplicado.png](backend/swagger/rf20/02-rf20-pedido-erro-duplicado.png) |
| SWG-033 | RF20 | Concluir retirada voluntária | `POST /estudos/{estudoId}/solicitacoes-retirada/{solicitacaoId}/conclusao` | 200 OK, CONCLUIDA | Luiz | Aprovado | [03-rf20-conclusao-sucesso.png](backend/swagger/rf20/03-rf20-conclusao-sucesso.png) |
| SWG-034 | RF20 | Tentar concluir novamente a retirada | `POST /estudos/{estudoId}/solicitacoes-retirada/{solicitacaoId}/conclusao` | 400 Bad Request, SOLICITACAO_NAO_PENDENTE | Luiz | Aprovado | [04-rf20-conclusao-erro.png](backend/swagger/rf20/04-rf20-conclusao-erro.png) |
| SWG-035 | RF21 | Coordenador consulta indicadores | `GET /estudos/{estudoId}/indicadores` | 200 OK, indicadores agregados do estudo | Luiz | Aprovado | [01-rf21-indicadores-sucesso.png](backend/swagger/rf21/01-rf21-indicadores-sucesso.png) |
| SWG-036 | RF21 | Participante tenta consultar indicadores | `GET /estudos/{estudoId}/indicadores` | 403 Forbidden, ACESSO_NEGADO | Luiz | Aprovado | [02-rf21-indicadores-erro-acesso.png](backend/swagger/rf21/02-rf21-indicadores-erro-acesso.png) |
| SWG-037 | RF22 | Pesquisador solicita relatório PDF | `GET /estudos/{estudoId}/relatorio` | 200 OK, application/pdf, arquivo para download | Luiz | Aprovado | [01-rf22-relatorio-sucesso.png](backend/swagger/rf22/01-rf22-relatorio-sucesso.png) |
| SWG-038 | RF22 | Solicitar relatório sem autenticação | `GET /estudos/{estudoId}/relatorio` | 401 Unauthorized, AUTENTICACAO_NECESSARIA | Luiz | Aprovado | [02-rf22-relatorio-erro-autenticacao.png](backend/swagger/rf22/02-rf22-relatorio-erro-autenticacao.png) |
| SWG-039 | RF17 | Estudo retirado exibe a data da retirada | `GET /participante/estudos` | 200 OK, situação `RETIRADA` e `dataRetirada` preenchida | Georis | Aprovado | [03-rf17-estudos-retirada-data.png](backend/swagger/rf17/03-rf17-estudos-retirada-data.png) |
| SWG-040 | RF07 | Encerrar estudo com pedido de retirada pendente | `PATCH /estudos/{estudoId}/estado` | 400 Bad Request, código `SOLICITACOES_PENDENTES` | Georis | Aprovado | [01-rf07-encerramento-erro-solicitacao-pendente.png](backend/swagger/rf07/01-rf07-encerramento-erro-solicitacao-pendente.png) |
| SWG-041 | RF07 | Encerrar estudo depois de concluir o pedido | `PATCH /estudos/{estudoId}/estado` | 200 OK, estado `ENCERRADO` | Georis | Aprovado | [02-rf07-encerramento-sucesso.png](backend/swagger/rf07/02-rf07-encerramento-sucesso.png) |

**Total:** 41 cenários Swagger cadastrados (24 da Sprint 3 e 17 da Sprint 4). Os IDs anteriores foram preservados.

**Observações sobre a comprovação Swagger:** a evidência do SWG-020 retorna `200 OK` com `[]`, demonstrando a resposta válida de uma consulta sem itens. No SWG-024, a captura comprova o cancelamento da visita pendente; a preservação de visitas já finalizadas deve ser verificada separadamente (a regra também é coberta por testes de serviço). Os IDs SWG-022 a SWG-024 foram acrescentados sem renumerar os registros anteriores.

## 3. Cenários da API (Postman)

O nome de cada cenário é o da requisição na coleção. Cenários das pastas **8 a 13** da coleção `ClinicalStudyPB API` ([`docs/postman/ClinicalStudyPB.postman_collection.json`](../../../docs/postman/ClinicalStudyPB.postman_collection.json)), que cobrem os requisitos RF12 a RF22 e a sessão do aplicativo móvel. As pastas 1 a 7 e 14 são da Release 1 e continuam na execução completa.

A coleção inteira foi executada no Collection Runner em 09/12/2026, com o ambiente `Local`: **270 requisições, 499 testes, 499 aprovados e 0 falhas** ([print da execução completa](backend/postman/runner/Release2_Postman_Execucao_Completa_499_testes_0_falhas.png) e [relatório de execução](backend/postman/relatorio-execucao.md)). Os cenários sem print individual estão comprovados pelo print da execução completa. Nas rotas, `{estudoId}`, `{participacaoId}`, `{visitaAgendadaId}` e `{resultadoId}` são preenchidos pela própria coleção durante a execução. A coleção faz a troca de senha do primeiro acesso das contas criadas pelo administrador.

| ID | Requisito | Cenário | Endpoint | Esperado | Responsável | Resultado | Evidência |
|---|---|---|---|---|---|---|---|
| PMN-001 | RF12 | Listar participações do estudo - 200 | `GET /estudos/{estudoId}/participacoes` | 200 OK, com a participação ATIVA | Gabriela | Aprovado | [Execução completa](backend/postman/runner/Release2_Postman_Execucao_Completa_499_testes_0_falhas.png) |
| PMN-002 | RF12 | Pesquisador não agenda visita - 403 | `POST /estudos/{estudoId}/participacoes/{participacaoId}/visitas` | 403 Forbidden | Gabriela | Aprovado | [08-rf12-agendamento-erro-perfil.png](backend/postman/rf12/08-rf12-agendamento-erro-perfil.png) |
| PMN-003 | RF12 | Agendar visita - 201 | `POST /estudos/{estudoId}/participacoes/{participacaoId}/visitas` | 201 Created, situação AGENDADA | Gabriela | Aprovado | [01-rf12-agendamento-sucesso.png](backend/postman/rf12/01-rf12-agendamento-sucesso.png) |
| PMN-004 | RF12 | Agendar visita já agendada - 409 | `POST /estudos/{estudoId}/participacoes/{participacaoId}/visitas` | 409 Conflict, código VISITA_JA_AGENDADA | Gabriela | Aprovado | [02-rf12-agendamento-erro-duplicado.png](backend/postman/rf12/02-rf12-agendamento-erro-duplicado.png) |
| PMN-005 | RF12 | Agendar visita com data passada - 400 | `POST /estudos/{estudoId}/participacoes/{participacaoId}/visitas` | 400 Bad Request, código DATA_VISITA_INVALIDA | Gabriela | Aprovado | [05-rf12-agendamento-erro-data-passada.png](backend/postman/rf12/05-rf12-agendamento-erro-data-passada.png) |
| PMN-006 | RF12 | Agendar visita prevista inexistente - 404 | `POST /estudos/{estudoId}/participacoes/{participacaoId}/visitas` | 404 Not Found | Gabriela | Aprovado | [06-rf12-agendamento-erro-visita-inexistente.png](backend/postman/rf12/06-rf12-agendamento-erro-visita-inexistente.png) |
| PMN-007 | RF12 | Agendar visita sem data - 400 | `POST /estudos/{estudoId}/participacoes/{participacaoId}/visitas` | 400 Bad Request, código VALIDACAO_INVALIDA | Gabriela | Aprovado | [07-rf12-agendamento-erro-sem-data.png](backend/postman/rf12/07-rf12-agendamento-erro-sem-data.png) |
| PMN-008 | RF12 | Agendar visita em participação inexistente - 404 | `POST /estudos/{estudoId}/participacoes/999999/visitas` | 404 Not Found | Gabriela | Aprovado | [Execução completa](backend/postman/runner/Release2_Postman_Execucao_Completa_499_testes_0_falhas.png) |
| PMN-009 | RF12 | Reagendar visita - 200 | `PUT /estudos/{estudoId}/participacoes/{participacaoId}/visitas/{visitaAgendadaId}` | 200 OK, continua AGENDADA | Gabriela | Aprovado | [03-rf12-reagendamento-sucesso.png](backend/postman/rf12/03-rf12-reagendamento-sucesso.png) |
| PMN-010 | RF12 | Reagendar visita fora do período - 400 | `PUT /estudos/{estudoId}/participacoes/{participacaoId}/visitas/{visitaAgendadaId}` | 400 Bad Request, código DATA_VISITA_INVALIDA | Gabriela | Aprovado | [04-rf12-reagendamento-erro.png](backend/postman/rf12/04-rf12-reagendamento-erro.png) |
| PMN-011 | RF12 | Consultar visita agendada - 200 | `GET /estudos/{estudoId}/participacoes/{participacaoId}/visitas/{visitaAgendadaId}` | 200 OK | Gabriela | Aprovado | [09-rf12-consulta-visita.png](backend/postman/rf12/09-rf12-consulta-visita.png) |
| PMN-012 | RF13 | Registro realizado - 200 | `PATCH /estudos/{estudoId}/participacoes/{participacaoId}/visitas/{visitaAgendadaId}/situacao` | 200 OK, situação REALIZADA | Gabriela | Aprovado | [01-rf13-registro-realizada.png](backend/postman/rf13/01-rf13-registro-realizada.png) |
| PMN-013 | RF13 | Registro visita ja finalizada - 400 | `PATCH /estudos/{estudoId}/participacoes/{participacaoId}/visitas/{visitaAgendadaId}/situacao` | 400 Bad Request, código TRANSICAO_VISITA_INVALIDA | Gabriela | Aprovado | [04-rf13-registro-erro.png](backend/postman/rf13/04-rf13-registro-erro.png) |
| PMN-014 | RF13 | Registro de ausência - 200 | `PATCH /estudos/{estudoId}/participacoes/{participacaoId}/visitas/{visitaAgendadaId}/situacao` | 200 OK, situação AUSENTE | Gabriela | Aprovado | [02-rf13-registro-ausente.png](backend/postman/rf13/02-rf13-registro-ausente.png) |
| PMN-015 | RF13 | Cancelamento sem motivo - 400 | `PATCH /estudos/{estudoId}/participacoes/{participacaoId}/visitas/{visitaAgendadaId}/situacao` | 400 Bad Request, código VALIDACAO_INVALIDA | Gabriela | Aprovado | [07-rf13-cancelamento-erro-sem-motivo.png](backend/postman/rf13/07-rf13-cancelamento-erro-sem-motivo.png) |
| PMN-016 | RF13 | Registro de cancelamento - 200 | `PATCH /estudos/{estudoId}/participacoes/{participacaoId}/visitas/{visitaAgendadaId}/situacao` | 200 OK, situação CANCELADA | Gabriela | Aprovado | [03-rf13-registro-cancelada.png](backend/postman/rf13/03-rf13-registro-cancelada.png) |
| PMN-017 | RF13 | Correção de ausência para realizada - 201 | `POST /estudos/{estudoId}/participacoes/{participacaoId}/visitas/{visitaAgendadaId}/correcoes` | 201 Created | Gabriela | Aprovado | [05-rf13-correcao-sucesso.png](backend/postman/rf13/05-rf13-correcao-sucesso.png) |
| PMN-018 | RF13 | Correção para a mesma situação - 400 | `POST /estudos/{estudoId}/participacoes/{participacaoId}/visitas/{visitaAgendadaId}/correcoes` | 400 Bad Request, código TRANSICAO_VISITA_INVALIDA | Gabriela | Aprovado | [06-rf13-correcao-erro.png](backend/postman/rf13/06-rf13-correcao-erro.png) |
| PMN-019 | RF13 | Correção sem justificativa - 400 | `POST /estudos/{estudoId}/participacoes/{participacaoId}/visitas/{visitaAgendadaId}/correcoes` | 400 Bad Request, código VALIDACAO_INVALIDA | Gabriela | Aprovado | [08-rf13-correcao-erro-sem-justificativa.png](backend/postman/rf13/08-rf13-correcao-erro-sem-justificativa.png) |
| PMN-020 | RF13 | Correção bloqueada por resultado registrado - 400 | `POST /estudos/{estudoId}/participacoes/{participacaoId}/visitas/{visitaAgendadaId}/correcoes` | 400 Bad Request, código CORRECAO_BLOQUEADA | Gabriela | Aprovado | [09-rf13-correcao-erro-bloqueada.png](backend/postman/rf13/09-rf13-correcao-erro-bloqueada.png) |
| PMN-021 | RF14 | Registrar resultado atividade - 201 | `POST /estudos/{estudoId}/participacoes/{participacaoId}/visitas/{visitaAgendadaId}/resultados` | 201 Created | Gabriela | Aprovado | [01-rf14-resultado-sucesso.png](backend/postman/rf14/01-rf14-resultado-sucesso.png) |
| PMN-022 | RF14 | Erro ao registrar resultado duplicado - 409 | `POST /estudos/{estudoId}/participacoes/{participacaoId}/visitas/{visitaAgendadaId}/resultados` | 409 Conflict, código RESULTADO_JA_REGISTRADO | Gabriela | Aprovado | [02-rf14-resultado-erro.png](backend/postman/rf14/02-rf14-resultado-erro.png) |
| PMN-023 | RF14 | Resultado em visita cancelada - 400 | `POST /estudos/{estudoId}/participacoes/{participacaoId}/visitas/{visitaAgendadaId}/resultados` | 400 Bad Request, código RESULTADO_INVALIDO | Gabriela | Aprovado | [05-rf14-resultado-erro-visita-cancelada.png](backend/postman/rf14/05-rf14-resultado-erro-visita-cancelada.png) |
| PMN-024 | RF14 | Resultado sem texto - 400 | `POST /estudos/{estudoId}/participacoes/{participacaoId}/visitas/{visitaAgendadaId}/resultados` | 400 Bad Request, código VALIDACAO_INVALIDA | Gabriela | Aprovado | [06-rf14-resultado-erro-sem-texto.png](backend/postman/rf14/06-rf14-resultado-erro-sem-texto.png) |
| PMN-025 | RF14 | Editar resultado atividade - 200 | `PUT /estudos/{estudoId}/participacoes/{participacaoId}/visitas/{visitaAgendadaId}/resultados/{resultadoId}` | 200 OK | Gabriela | Aprovado | [03-rf14-resultado-edicao.png](backend/postman/rf14/03-rf14-resultado-edicao.png) |
| PMN-026 | RF14 | Listar resultados atividade - 200 | `GET /estudos/{estudoId}/participacoes/{participacaoId}/visitas/{visitaAgendadaId}/resultados` | 200 OK | Gabriela | Aprovado | [04-rf14-resultado-listagem.png](backend/postman/rf14/04-rf14-resultado-listagem.png) |
| PMN-027 | RF14 | Pesquisador não registra resultado - 403 | `POST /estudos/{estudoId}/participacoes/{participacaoId}/visitas/{visitaAgendadaId}/resultados` | 403 Forbidden | Gabriela | Aprovado | [07-rf14-resultado-erro-perfil.png](backend/postman/rf14/07-rf14-resultado-erro-perfil.png) |
| PMN-028 | RF15 | Consultar historico participacao - 200 | `GET /estudos/{estudoId}/participacoes/{participacaoId}/historico` | 200 OK, com as visitas registradas | Gabriela | Aprovado | [01-rf15-historico-sucesso.png](backend/postman/rf15/01-rf15-historico-sucesso.png) |
| PMN-029 | RF15 | Consultar historico erro - 404 | `GET /estudos/{estudoId}/participacoes/999999/historico` | 404 Not Found | Gabriela | Aprovado | [02-rf15-historico-erro-acesso.png](backend/postman/rf15/02-rf15-historico-erro-acesso.png) |
| PMN-030 | RF15 | Pesquisador consulta histórico da participação - 200 | `GET /estudos/{estudoId}/participacoes/{participacaoId}/historico` | 200 OK, com o registro da retirada | Gabriela | Aprovado | [03-rf15-historico-pesquisador.png](backend/postman/rf15/03-rf15-historico-pesquisador.png) |
| PMN-031 | RF16 | Retirada sem motivo - 400 | `POST /estudos/{estudoId}/participacoes/{participacaoId}/retirada` | 400 Bad Request, código VALIDACAO_INVALIDA | Gabriela | Aprovado | [04-rf16-retirada-erro-sem-motivo.png](backend/postman/rf16/04-rf16-retirada-erro-sem-motivo.png) |
| PMN-032 | RF16 | Registrar retirada participante - 200 | `POST /estudos/{estudoId}/participacoes/{participacaoId}/retirada` | 200 OK, situação RETIRADA | Gabriela | Aprovado | [01-rf16-retirada-sucesso.png](backend/postman/rf16/01-rf16-retirada-sucesso.png) |
| PMN-033 | RF16 | Visita pendente cancelada pela retirada - 200 | `GET /estudos/{estudoId}/participacoes/{participacaoId}/visitas/{visitaAgendadaId}` | 200 OK, situação CANCELADA e motivo "Retirada do participante" | Gabriela | Aprovado | [02-rf16-visitas-pendentes-canceladas.png](backend/postman/rf16/02-rf16-visitas-pendentes-canceladas.png) |
| PMN-034 | RF16 | Registrar retirada ja retirada - 400 | `POST /estudos/{estudoId}/participacoes/{participacaoId}/retirada` | 400 Bad Request, código PARTICIPACAO_JA_RETIRADA | Gabriela | Aprovado | [03-rf16-retirada-erro-ja-retirada.png](backend/postman/rf16/03-rf16-retirada-erro-ja-retirada.png) |
| PMN-035 | RF16 | Agendar visita para participante retirado - 400 | `POST /estudos/{estudoId}/participacoes/{participacaoId}/visitas` | 400 Bad Request, código PARTICIPACAO_INVALIDA | Gabriela | Aprovado | [05-rf16-agendamento-erro-retirado.png](backend/postman/rf16/05-rf16-agendamento-erro-retirado.png) |
| PMN-036 | RF16 | Consultar estudos participacoes - 200 | `GET /estudos/{estudoId}/participacoes` | 200 OK, com a participação `RETIRADA` | Gabriela | Aprovado | [Execução completa](backend/postman/runner/Release2_Postman_Execucao_Completa_499_testes_0_falhas.png) |
| PMN-037 | RF16 | Pesquisador não registra retirada - 403 | `POST /estudos/{estudoId}/participacoes/{participacaoId}/retirada` | 403 Forbidden | Gabriela | Aprovado | [06-rf16-retirada-erro-perfil.png](backend/postman/rf16/06-rf16-retirada-erro-perfil.png) |
| PMN-038 | RF17 | Consultar estudos do participante - 200 | `GET /participante/estudos` | 200 OK, com a participação ATIVA, `dataInclusao` preenchida e `dataRetirada` nula | Gabriela | Aprovado | [01-rf17-consulta-estudos-sucesso.png](backend/postman/rf17/01-rf17-consulta-estudos-sucesso.png) |
| PMN-039 | RF17 | Participante vê retirada nos estudos - 200 | `GET /participante/estudos` | 200 OK, situação RETIRADA, `dataInclusao` e `dataRetirada` preenchidas e pedido de retirada CONCLUIDA | Gabriela | Aprovado | [03-rf17-estudos-apos-retirada.png](backend/postman/rf17/03-rf17-estudos-apos-retirada.png) |
| PMN-040 | RF17 | Consultar estudos erro perfil - 403 | `GET /participante/estudos` | 403 Forbidden (perfil Pesquisador) | Gabriela | Aprovado | [02-rf17-estudos-erro-perfil.png](backend/postman/rf17/02-rf17-estudos-erro-perfil.png) |
| PMN-041 | RF17 | Consultar visitas do participante com perfil errado - 403 | `GET /participante/visitas/proximas` | 403 Forbidden (perfil Pesquisador) | Gabriela | Aprovado | [04-rf17-erro-perfil-visitas.png](backend/postman/rf17/04-rf17-erro-perfil-visitas.png) |
| PMN-042 | RF18 | Próximas visitas do participante - 200 | `GET /participante/visitas/proximas` | 200 OK, sem motivo nem justificativa | Gabriela | Aprovado | [01-rf18-proximas-sucesso.png](backend/postman/rf18/01-rf18-proximas-sucesso.png) |
| PMN-043 | RF18 | Próximas visitas filtradas por estudo - 200 | `GET /participante/visitas/proximas?estudoId={estudoId}` | 200 OK, só do estudo filtrado | Gabriela | Aprovado | [04-rf18-proximas-filtro-estudo.png](backend/postman/rf18/04-rf18-proximas-filtro-estudo.png) |
| PMN-044 | RF18 | Histórico de visitas do participante - 200 | `GET /participante/visitas/historico` | 200 OK | Gabriela | Aprovado | [02-rf18-historico-sucesso.png](backend/postman/rf18/02-rf18-historico-sucesso.png) |
| PMN-045 | RF18 | Próximas visitas de estudo inexistente - 404 | `GET /participante/visitas/proximas?estudoId=999999` | 404 Not Found | Gabriela | Aprovado | [03-rf18-consulta-erro-estudo.png](backend/postman/rf18/03-rf18-consulta-erro-estudo.png) • [05-rf18-proximas-erro-estudo.png](backend/postman/rf18/05-rf18-proximas-erro-estudo.png) |
| PMN-046 | RF18 | Próximas visitas de estudo sem participação - 404 | `GET /participante/visitas/proximas?estudoId={estudoId}` | 404 Not Found | Gabriela | Aprovado | [06-rf18-proximas-erro-sem-vinculo.png](backend/postman/rf18/06-rf18-proximas-erro-sem-vinculo.png) |
| PMN-047 | RF18 | Participante retirado sem próximas visitas - 200 | `GET /participante/visitas/proximas` | 200 OK, lista vazia | Gabriela | Aprovado | [07-rf18-proximas-vazia-apos-retirada.png](backend/postman/rf18/07-rf18-proximas-vazia-apos-retirada.png) |
| PMN-048 | RF18 | Histórico do participante mostra visitas finalizadas - 200 | `GET /participante/visitas/historico` | 200 OK, sem motivo nem justificativa | Gabriela | Aprovado | [08-rf18-historico-sem-dados-internos.png](backend/postman/rf18/08-rf18-historico-sem-dados-internos.png) |
| PMN-049 | RF02, RF03 | Login Participante com senha errada - 401 | `POST /auth/login` | 401 Unauthorized, código CREDENCIAIS_INVALIDAS | Gabriela | Aprovado | [Execução completa](backend/postman/runner/Release2_Postman_Execucao_Completa_499_testes_0_falhas.png) |
| PMN-050 | RF02, RF03 | Login Participante - 200 | `POST /auth/login` | 200 OK | Gabriela | Aprovado | [Execução completa](backend/postman/runner/Release2_Postman_Execucao_Completa_499_testes_0_falhas.png) |
| PMN-051 | RF02, RF03 | Participante sem sessão não vê próximas visitas - 401 | `GET /participante/visitas/proximas` | 401 Unauthorized | Gabriela | Aprovado | [Execução completa](backend/postman/runner/Release2_Postman_Execucao_Completa_499_testes_0_falhas.png) |
| PMN-052 | RF02, RF03 | Participante não agenda visita - 403 | `POST /estudos/{estudoId}/participacoes/{participacaoId}/visitas` | 403 Forbidden | Gabriela | Aprovado | [Execução completa](backend/postman/runner/Release2_Postman_Execucao_Completa_499_testes_0_falhas.png) |
| PMN-053 | RF02, RF03 | Participante não lista participações do estudo - 403 | `GET /estudos/{estudoId}/participacoes` | 403 Forbidden | Gabriela | Aprovado | [Execução completa](backend/postman/runner/Release2_Postman_Execucao_Completa_499_testes_0_falhas.png) |
| PMN-054 | RF02, RF03 | Participante não consulta histórico da participação - 403 | `GET /estudos/{estudoId}/participacoes/{participacaoId}/historico` | 403 Forbidden | Gabriela | Aprovado | [Execução completa](backend/postman/runner/Release2_Postman_Execucao_Completa_499_testes_0_falhas.png) |
| PMN-055 | RF02, RF03 | Participante não acessa usuários - 403 | `GET /usuarios` | 403 Forbidden | Gabriela | Aprovado | [Execução completa](backend/postman/runner/Release2_Postman_Execucao_Completa_499_testes_0_falhas.png) |
| PMN-056 | RF02, RF03 | Sessão encerrada: participante sem acesso - 401 | `GET /participante/estudos` | 401 Unauthorized | Gabriela | Aprovado | [Execução completa](backend/postman/runner/Release2_Postman_Execucao_Completa_499_testes_0_falhas.png) |
| PMN-057 | RF21 | Painel com participação ativa e visita pendente - 200 | `GET /estudos/{estudoId}/indicadores` | 200 OK: 1 candidato, 1 incluído, 1 ativo, 0 retirados, 2 realizadas e 1 pendente | Gabriela | Aprovado | [Captura](backend/postman/rf21/01-rf21-painel-visita-pendente.png) |
| PMN-058 | RF21 | Painel após a retirada: total histórico preservado - 200 | `GET /estudos/{estudoId}/indicadores` | 200 OK: 1 incluído, 0 ativos, 1 retirado e 0 pendentes | Gabriela | Aprovado | [Captura](backend/postman/rf21/02-rf21-painel-apos-retirada.png) |
| PMN-059 | RF21 | Pesquisador consulta indicadores do estudo - 200 | `GET /estudos/{estudoId}/indicadores` | 200 OK com as seis contagens numéricas | Gabriela | Aprovado | [Captura](backend/postman/rf21/03-rf21-pesquisador-consulta.png) |
| PMN-060 | RF21 | Pesquisador consulta indicadores de estudo encerrado sem registros - 200 | `GET /estudos/{estudoId}/indicadores` | 200 OK com todas as contagens em zero | Gabriela | Aprovado | [Captura](backend/postman/rf21/04-rf21-estudo-encerrado-zeros.png) |
| PMN-061 | RF21 | Coordenador vinculado consulta os mesmos indicadores - 200 | `GET /estudos/{estudoId}/indicadores` | 200 OK com as mesmas contagens do pesquisador | Gabriela | Aprovado | [Captura](backend/postman/rf21/05-rf21-coordenador-consulta.png) |
| PMN-062 | RF21 | Indicadores de estudo inexistente - 404 | `GET /estudos/{estudoId}/indicadores` | 404 Not Found, código RECURSO_NAO_ENCONTRADO | Gabriela | Aprovado | [Captura](backend/postman/rf21/06-rf21-erro-estudo-inexistente.png) |
| PMN-063 | RF21 | Indicadores com identificador inválido - 400 | `GET /estudos/{estudoId}/indicadores` | 400 Bad Request, código REQUISICAO_INVALIDA | Gabriela | Aprovado | [Captura](backend/postman/rf21/07-rf21-erro-id-invalido.png) |
| PMN-064 | RF21 | Indicadores sem sessão - 401 | `GET /estudos/{estudoId}/indicadores` | 401 Unauthorized, código AUTENTICACAO_NECESSARIA | Gabriela | Aprovado | [Captura](backend/postman/rf21/08-rf21-erro-sem-sessao.png) |
| PMN-065 | RF21 | Administrador não consulta indicadores - 403 | `GET /estudos/{estudoId}/indicadores` | 403 Forbidden, código ACESSO_NEGADO | Gabriela | Aprovado | [Captura](backend/postman/rf21/09-rf21-erro-administrador.png) |
| PMN-066 | RF21 | Participante não consulta indicadores - 403 | `GET /estudos/{estudoId}/indicadores` | 403 Forbidden, código ACESSO_NEGADO | Gabriela | Aprovado | [Captura](backend/postman/rf21/10-rf21-erro-participante.png) |
| PMN-067 | RF21 | Pesquisador sem vínculo não vê indicadores - 404 | `GET /estudos/{estudoId}/indicadores` | 404 Not Found, código RECURSO_NAO_ENCONTRADO | Gabriela | Aprovado | [Captura](backend/postman/rf21/11-rf21-erro-pesquisador-sem-vinculo.png) |
| PMN-068 | RF21 | Coordenador sem vínculo não vê indicadores - 404 | `GET /estudos/{estudoId}/indicadores` | 404 Not Found, código RECURSO_NAO_ENCONTRADO | Gabriela | Aprovado | [Captura](backend/postman/rf21/12-rf21-erro-coordenador-sem-vinculo.png) |
| PMN-069 | RF22 | Pesquisador gera relatório PDF do estudo - 200 | `GET /estudos/{estudoId}/relatorio` | 200 OK, application/pdf, anexo `relatorio-estudo-{id}.pdf` com o id do estudo e Content-Length maior que zero | Gabriela | Aprovado | [Captura](backend/postman/rf22/01-rf22-relatorio-pesquisador.png) |
| PMN-070 | RF22 | Pesquisador gera relatório de estudo encerrado - 200 | `GET /estudos/{estudoId}/relatorio` | 200 OK, application/pdf, nome completo do arquivo e Content-Length maior que zero | Gabriela | Aprovado | [Captura](backend/postman/rf22/02-rf22-relatorio-estudo-encerrado.png) |
| PMN-071 | RF22 | Coordenador vinculado gera relatório PDF - 200 | `GET /estudos/{estudoId}/relatorio` | 200 OK, application/pdf, nome completo do arquivo e Content-Length maior que zero | Gabriela | Aprovado | [Captura](backend/postman/rf22/03-rf22-relatorio-coordenador.png) |
| PMN-072 | RF22 | Relatório de estudo inexistente - 404 | `GET /estudos/{estudoId}/relatorio` | 404 Not Found, código RECURSO_NAO_ENCONTRADO | Gabriela | Aprovado | [Captura](backend/postman/rf22/04-rf22-erro-estudo-inexistente.png) |
| PMN-073 | RF22 | Relatório com identificador inválido - 400 | `GET /estudos/{estudoId}/relatorio` | 400 Bad Request, código REQUISICAO_INVALIDA | Gabriela | Aprovado | [Captura](backend/postman/rf22/05-rf22-erro-id-invalido.png) |
| PMN-074 | RF22 | Relatório sem sessão - 401 | `GET /estudos/{estudoId}/relatorio` | 401 Unauthorized, código AUTENTICACAO_NECESSARIA | Gabriela | Aprovado | [Captura](backend/postman/rf22/06-rf22-erro-sem-sessao.png) |
| PMN-075 | RF22 | Administrador não gera relatório - 403 | `GET /estudos/{estudoId}/relatorio` | 403 Forbidden, código ACESSO_NEGADO | Gabriela | Aprovado | [Captura](backend/postman/rf22/07-rf22-erro-administrador.png) |
| PMN-076 | RF22 | Participante não gera relatório - 403 | `GET /estudos/{estudoId}/relatorio` | 403 Forbidden, código ACESSO_NEGADO | Gabriela | Aprovado | [Captura](backend/postman/rf22/08-rf22-erro-participante.png) |
| PMN-077 | RF22 | Pesquisador sem vínculo não gera relatório - 404 | `GET /estudos/{estudoId}/relatorio` | 404 Not Found, código RECURSO_NAO_ENCONTRADO | Gabriela | Aprovado | [Captura](backend/postman/rf22/09-rf22-erro-pesquisador-sem-vinculo.png) |
| PMN-078 | RF22 | Coordenador sem vínculo não gera relatório - 404 | `GET /estudos/{estudoId}/relatorio` | 404 Not Found, código RECURSO_NAO_ENCONTRADO | Gabriela | Aprovado | [Captura](backend/postman/rf22/10-rf22-erro-coordenador-sem-vinculo.png) |
| PMN-079 | RF21 | Painel com visita ausente: não conta como realizada nem pendente - 200 | `GET /estudos/{estudoId}/indicadores` | 200 OK: 1 incluído, 1 ativo, 1 realizada e 0 pendentes, com a outra visita ausente | Gabriela | Aprovado | [Captura](backend/postman/rf21/13-rf21-painel-visita-ausente.png) |
| PMN-080 | RF19 | Participante confirma presença na visita - 200 | `POST /participante/visitas/{visitaId}/confirmacao` | 200 OK, visita continua AGENDADA, com `presencaConfirmadaEm` preenchido e a data mantida | Gabriela | Aprovado | [Captura](backend/postman/rf19/01-rf19-confirma-presenca.png) |
| PMN-081 | RF19 | Confirmação de visita já realizada - 400 | `POST /participante/visitas/{visitaId}/confirmacao` | 400 Bad Request, código TRANSICAO_VISITA_INVALIDA | Gabriela | Aprovado | [Captura](backend/postman/rf19/02-rf19-confirmacao-visita-realizada.png) |
| PMN-082 | RF19 | Pedido de reagendamento sem data - 400 | `POST /participante/visitas/{visitaId}/reagendamentos` | 400 Bad Request, código VALIDACAO_INVALIDA, com erro no campo `dataHoraDesejada` | Gabriela | Aprovado | [Captura](backend/postman/rf19/03-rf19-reagendamento-sem-data.png) |
| PMN-083 | RF19 | Pedido de reagendamento com data passada - 400 | `POST /participante/visitas/{visitaId}/reagendamentos` | 400 Bad Request, código DATA_VISITA_INVALIDA | Gabriela | Aprovado | [Captura](backend/postman/rf19/04-rf19-reagendamento-data-passada.png) |
| PMN-084 | RF19 | Participante pede reagendamento da visita - 201 | `POST /participante/visitas/{visitaId}/reagendamentos` | 201 Created, pedido PENDENTE, sem data aprovada, sem justificativa e sem dados de quem respondeu | Gabriela | Aprovado | [Captura](backend/postman/rf19/05-rf19-pedido-reagendamento.png) |
| PMN-085 | RF19 | Segundo pedido pendente na mesma visita - 409 | `POST /participante/visitas/{visitaId}/reagendamentos` | 409 Conflict, código SOLICITACAO_JA_PENDENTE | Gabriela | Aprovado | [Captura](backend/postman/rf19/06-rf19-pedido-duplicado.png) |
| PMN-086 | RF19 | Coordenador lista pedidos de reagendamento - 200 | `GET /estudos/{estudoId}/solicitacoes-reagendamento` | 200 OK, com o pedido PENDENTE, a visita e o nome da participante | Gabriela | Aprovado | [Captura](backend/postman/rf19/07-rf19-coordenador-lista-pedidos.png) |
| PMN-087 | RF19 | Coordenador recusa o reagendamento - 200 | `POST /estudos/{estudoId}/solicitacoes-reagendamento/{solicitacaoId}/recusa` | 200 OK, pedido RECUSADA, com a justificativa e o encerramento | Gabriela | Aprovado | [Captura](backend/postman/rf19/08-rf19-coordenador-recusa.png) |
| PMN-088 | RF19 | Coordenador aprova o reagendamento - 200 | `POST /estudos/{estudoId}/solicitacoes-reagendamento/{solicitacaoId}/aprovacao` | 200 OK, pedido APROVADA, com a nova data aprovada | Gabriela | Aprovado | [Captura](backend/postman/rf19/09-rf19-coordenador-aprova.png) |
| PMN-089 | RF19 | Aprovação limpa a confirmação e mostra o histórico de pedidos - 200 | `GET /participante/visitas/proximas` | 200 OK, `presencaConfirmadaEm` nulo e pedidos RECUSADA e APROVADA na visita | Gabriela | Aprovado | [Captura](backend/postman/rf19/10-rf19-aprovacao-limpa-confirmacao.png) |
| PMN-090 | RF19, RF03 | Outro participante não confirma visita alheia - 404 | `POST /participante/visitas/{visitaId}/confirmacao` | 404 Not Found, código RECURSO_NAO_ENCONTRADO | Gabriela | Aprovado | [Captura](backend/postman/rf19/11-rf19-outro-participante-confirma-404.png) |
| PMN-091 | RF19, RF03 | Outro participante não pede reagendamento de visita alheia - 404 | `POST /participante/visitas/{visitaId}/reagendamentos` | 404 Not Found, código RECURSO_NAO_ENCONTRADO | Gabriela | Aprovado | [Captura](backend/postman/rf19/12-rf19-outro-participante-reagenda-404.png) |
| PMN-092 | RF19, RF02 | Confirmação sem sessão - 401 | `POST /participante/visitas/{visitaId}/confirmacao` | 401 Unauthorized, código AUTENTICACAO_NECESSARIA | Gabriela | Aprovado | [Captura](backend/postman/rf19/13-rf19-confirmacao-sem-sessao-401.png) |
| PMN-093 | RF19, RF03 | Participante não lista pedidos de reagendamento - 403 | `GET /estudos/{estudoId}/solicitacoes-reagendamento` | 403 Forbidden, código ACESSO_NEGADO | Gabriela | Aprovado | [Captura](backend/postman/rf19/14-rf19-participante-nao-lista-pedidos-403.png) |
| PMN-094 | RF20 | Participante pede retirada do estudo - 201 | `POST /participante/estudos/{estudoId}/retirada-solicitacoes` | 201 Created, pedido PENDENTE, com o motivo informado | Gabriela | Aprovado | [Captura](backend/postman/rf20/01-rf20-pedido-retirada.png) |
| PMN-095 | RF20 | Segundo pedido de retirada pendente - 409 | `POST /participante/estudos/{estudoId}/retirada-solicitacoes` | 409 Conflict, código SOLICITACAO_JA_PENDENTE | Gabriela | Aprovado | [Captura](backend/postman/rf20/02-rf20-retirada-duplicada.png) |
| PMN-096 | RF20 | Pedido de retirada com motivo acima de 500 caracteres - 400 | `POST /participante/estudos/{estudoId}/retirada-solicitacoes` | 400 Bad Request, código VALIDACAO_INVALIDA, com erro no campo `motivo` | Gabriela | Aprovado | [Captura](backend/postman/rf20/03-rf20-motivo-longo.png) |
| PMN-097 | RF20, RF03 | Outro participante não pede retirada de estudo alheio - 404 | `POST /participante/estudos/{estudoId}/retirada-solicitacoes` | 404 Not Found, código RECURSO_NAO_ENCONTRADO | Gabriela | Aprovado | [Captura](backend/postman/rf20/04-rf20-outro-participante-retirada-404.png) |
| PMN-098 | RF20 | Coordenador lista pedidos de retirada - 200 | `GET /estudos/{estudoId}/solicitacoes-retirada?situacao=PENDENTE` | 200 OK, com o pedido PENDENTE, o motivo e o nome da participante | Gabriela | Aprovado | [Captura](backend/postman/rf20/05-rf20-coordenador-lista-retiradas.png) |
| PMN-099 | RF20 | Retirada direta conclui o pedido de retirada pendente - 200 | `GET /estudos/{estudoId}/solicitacoes-retirada?situacao=CONCLUIDA` | 200 OK, pedido CONCLUIDA, com encerramento e coordenador responsável | Gabriela | Aprovado | [Captura](backend/postman/rf20/06-rf20-retirada-conclui-pedido.png) |
| PMN-100 | RF20, RF19 | Retirada cancela o pedido de reagendamento pendente - 200 | `GET /estudos/{estudoId}/solicitacoes-reagendamento?situacao=CANCELADA` | 200 OK, pedido de reagendamento CANCELADA, com encerramento | Gabriela | Aprovado | [Captura](backend/postman/rf20/07-rf20-retirada-cancela-reagendamento.png) |
| PMN-101 | RF20 | Concluir pedido de retirada já concluído - 400 | `POST /estudos/{estudoId}/solicitacoes-retirada/{solicitacaoId}/conclusao` | 400 Bad Request, código SOLICITACAO_NAO_PENDENTE | Gabriela | Aprovado | [Captura](backend/postman/rf20/08-rf20-concluir-ja-concluido-400.png) |
| PMN-102 | RF19 | Administrador não confirma presença - 403 | `POST /participante/visitas/{visitaId}/confirmacao` | 403 Forbidden, código ACESSO_NEGADO | Gabriela | Aprovado | [Execução completa](backend/postman/runner/Release2_Postman_Execucao_Completa_499_testes_0_falhas.png) |
| PMN-103 | RF19 | Coordenador sem vínculo não lista reagendamentos - 404 | `GET /estudos/{estudoId}/solicitacoes-reagendamento` | 404 Not Found, código RECURSO_NAO_ENCONTRADO | Gabriela | Aprovado | [Execução completa](backend/postman/runner/Release2_Postman_Execucao_Completa_499_testes_0_falhas.png) |
| PMN-104 | RF19 | Filtro de reagendamentos com valor inválido - 400 | `GET /estudos/{estudoId}/solicitacoes-reagendamento?situacao=INEXISTENTE` | 400 Bad Request, código REQUISICAO_INVALIDA | Gabriela | Aprovado | [Execução completa](backend/postman/runner/Release2_Postman_Execucao_Completa_499_testes_0_falhas.png) |
| PMN-105 | RF19 | Aprovação sem data - 400 | `POST /estudos/{estudoId}/solicitacoes-reagendamento/{solicitacaoId}/aprovacao` | 400 Bad Request, código VALIDACAO_INVALIDA | Gabriela | Aprovado | [Execução completa](backend/postman/runner/Release2_Postman_Execucao_Completa_499_testes_0_falhas.png) |
| PMN-106 | RF19 | Recusa sem justificativa - 400 | `POST /estudos/{estudoId}/solicitacoes-reagendamento/{solicitacaoId}/recusa` | 400 Bad Request, código JUSTIFICATIVA_RECUSA_INVALIDA | Gabriela | Aprovado | [Execução completa](backend/postman/runner/Release2_Postman_Execucao_Completa_499_testes_0_falhas.png) |
| PMN-107 | RF20 | Pesquisador não lista pedidos de retirada - 403 | `GET /estudos/{estudoId}/solicitacoes-retirada` | 403 Forbidden, código ACESSO_NEGADO | Gabriela | Aprovado | [Execução completa](backend/postman/runner/Release2_Postman_Execucao_Completa_499_testes_0_falhas.png) |
| PMN-108 | RF20 | Coordenador sem vínculo não conclui retirada - 404 | `POST /estudos/{estudoId}/solicitacoes-retirada/{solicitacaoId}/conclusao` | 404 Not Found, código RECURSO_NAO_ENCONTRADO | Gabriela | Aprovado | [Execução completa](backend/postman/runner/Release2_Postman_Execucao_Completa_499_testes_0_falhas.png) |

## 4. Testes da web e do mobile

### 4.1 Web (automatizados)

Testes de serviços, regras e telas com Vitest e Testing Library, em `web/src`. Por causa do volume, a web tem uma linha por arquivo de teste, e não uma por teste.

| ID | Requisito | Arquivo | O que cobre | Nº de testes | Resultado |
|---|---|---|---|---|---|
| WEB-001 | RF12 a RF16 | `web/src/api/acompanhamento.test.ts` | Serviço real do acompanhamento: rotas e métodos da lista, do histórico, do registro e da correção de visitas, dos resultados e da retirada, com token CSRF e repasse dos erros do backend | 18 | Aprovado |
| WEB-002 | RF12 a RF16 | `web/src/api/acompanhamentoSimulado.test.ts` | Serviço simulado do acompanhamento: agendamento, registro e correção das visitas, resultados, histórico e retirada, com as mesmas regras e códigos de erro do backend | 54 | Aprovado |
| WEB-003 | RF02 | `web/src/api/autenticacao.test.ts` | Login, logout com token CSRF, consulta da sessão atual e troca da própria senha (`PUT /auth/senha`), com repasse do SENHA_ATUAL_INCORRETA | 8 | Aprovado |
| WEB-004 | RF08 a RF11 | `web/src/api/candidatos.test.ts` | Serviço real dos candidatos: cadastro, elegibilidade, consentimento e inclusão, com repasse das recusas do backend | 13 | Aprovado |
| WEB-005 | RF08 a RF11 | `web/src/api/candidatosSimulado.test.ts` | Serviço simulado dos candidatos: cadastro, elegibilidade, consentimento e inclusão | 24 | Aprovado |
| WEB-006 | Geral | `web/src/api/cliente.test.ts` | Cliente HTTP: conversão dos erros da API, token CSRF e tratadores de sessão (401, 403 e o 403 TROCA_SENHA_OBRIGATORIA, separado do acesso negado) | 14 | Aprovado |
| WEB-007 | RF04, RF07 | `web/src/api/estudos.test.ts` | Serviço real dos estudos: listagem, cadastro, mudança de estado e atribuição de coordenador | 10 | Aprovado |
| WEB-008 | RF04, RF07 | `web/src/api/estudosSimulado.test.ts` | Serviço simulado dos estudos: cadastro, mudança de estado com as pendências do backend e atribuição de coordenador | 18 | Aprovado |
| WEB-009 | RF21 | `web/src/api/painel.test.ts` | Serviço do painel de indicadores no modo real e no simulado: contagens de incluídos, ativos, retirados e visitas realizadas e pendentes, e 404 do estudo fora do vínculo | 6 | Aprovado |
| WEB-010 | RF22 | `web/src/api/pdfSimples.test.ts` | Montagem do PDF do relatório: página A4, tabela xref, acentos e quebra das linhas longas | 4 | Aprovado |
| WEB-011 | RF19, RF20 | `web/src/api/pedidos.test.ts` | Serviço real dos pedidos: listagem dos pendentes, aprovação e recusa do reagendamento e conclusão da retirada, com token CSRF e repasse dos erros do backend | 7 | Aprovado |
| WEB-012 | RF19, RF20 | `web/src/api/pedidosSimulado.test.ts` | Serviço simulado dos pedidos: ordem da listagem, aprovação com as regras da data, recusa com justificativa, conclusão da retirada e ligação com a retirada direta do RF16 | 15 | Aprovado |
| WEB-013 | RF05, RF06 | `web/src/api/protocolo.test.ts` | Serviço real do protocolo: critérios de inclusão e exclusão, visitas previstas e atividades | 14 | Aprovado |
| WEB-014 | RF05, RF06 | `web/src/api/protocoloSimulado.test.ts` | Serviço simulado do protocolo: critérios, visitas e atividades, com as validações do backend | 33 | Aprovado |
| WEB-015 | RF12, RF15, RF16 | `web/src/api/recursosAcompanhamento.test.ts` | Recursos do acompanhamento ligados no modo real e no simulado | 2 | Aprovado |
| WEB-016 | RF22 | `web/src/api/relatorio.test.ts` | Serviço do relatório do estudo: download do PDF com o nome do arquivo, leitura dos erros que chegam como arquivo e relatório simulado com as contagens do painel | 13 | Aprovado |
| WEB-017 | RF01 | `web/src/api/usuarios.test.ts` | Serviço de usuários: listagem, cadastro, edição, desativação e reativação | 6 | Aprovado |
| WEB-018 | RF02, RF03 | `web/src/autenticacao/autenticacao.test.tsx` | Rota protegida, sessão expirada, acesso negado, revalidação da sessão, saída e troca de senha obrigatória (qualquer rota leva a `/conta/senha` até a troca) | 28 | Aprovado |
| WEB-019 | RF02, RF03 | `web/src/components/BarraNavegacao.test.tsx` | Barra de navegação: "Alterar senha" no menu da conta dos quatro perfis e modo restrito com a troca pendente, só com a marca e "Sair" | 8 | Aprovado |
| WEB-020 | RF12 | `web/src/pages/acompanhamento/agendamento.test.ts` | Regras do agendamento: datas no fuso de Recife, limites do período e validação dos campos | 9 | Aprovado |
| WEB-021 | RF12, RF13, RF19 | `web/src/pages/acompanhamento/agendamentoVisitas.test.tsx` | Tela de agendamento: agendar e reagendar visitas, registrar realização, ausência e cancelamento, corrigir com justificativa e mostrar a presença confirmada | 44 | Aprovado |
| WEB-022 | RF16 | `web/src/pages/acompanhamento/dialogoRetirada.test.tsx` | Diálogo de retirada: consequências, motivo obrigatório e contador de caracteres | 11 | Aprovado |
| WEB-023 | RF15 | `web/src/pages/acompanhamento/historico.test.ts` | Ordem cronológica do histórico e nome de quem registrou | 4 | Aprovado |
| WEB-024 | RF15, RF16, RF19 | `web/src/pages/acompanhamento/historicoParticipante.test.tsx` | Tela do histórico: visitas, motivos, correções, resultados, presença confirmada e retirada pelo histórico | 26 | Aprovado |
| WEB-025 | RF12, RF16, RF19, RF20 | `web/src/pages/acompanhamento/participantesEstudo.test.tsx` | Lista de participantes: ações por perfil e estado do estudo, consulta do pesquisador, retirada e botão "Pedidos" com a quantidade de pendentes | 18 | Aprovado |
| WEB-026 | RF19 | `web/src/pages/acompanhamento/pedidos.test.ts` | Regras dos pedidos: justificativa da recusa de 1 a 500 caracteres e texto da quantidade de pendentes | 2 | Aprovado |
| WEB-027 | RF19, RF20 | `web/src/pages/acompanhamento/pedidosEstudo.test.tsx` | Tela de pedidos do estudo: listagem por tipo, aprovação com validação da data, recusa com justificativa, conclusão da retirada, pedido já respondido e estudo encerrado | 21 | Aprovado |
| WEB-028 | RF13 | `web/src/pages/acompanhamento/registroVisita.test.ts` | Regras do registro: motivo, justificativa, dia da visita e situações registráveis e corrigíveis | 11 | Aprovado |
| WEB-029 | RF14 | `web/src/pages/acompanhamento/resultados.test.ts` | Regras dos resultados: limite de 1.000 caracteres e o que registrar ou editar | 4 | Aprovado |
| WEB-030 | RF14 | `web/src/pages/acompanhamento/resultadosVisita.test.tsx` | Tela de resultados: um campo por atividade, registro, edição e bloqueio em visita não realizada | 14 | Aprovado |
| WEB-031 | RF16 | `web/src/pages/acompanhamento/retirada.test.ts` | Regras da retirada: motivo obrigatório até 500 caracteres e quando a retirada é permitida | 2 | Aprovado |
| WEB-032 | RF02 | `web/src/pages/conta/alterarSenha.test.tsx` | Tela de troca de senha: campos vazios, mínimo de 8 caracteres, máximo de 72 bytes, confirmação diferente e nova igual à atual, erros da API no campo certo, sucesso com a sessão atualizada e os modos obrigatório e voluntário | 22 | Aprovado |
| WEB-033 | RF04 | `web/src/pages/estudos/estudos.test.tsx` | Lista e cadastro de estudos | 19 | Aprovado |
| WEB-034 | RF07 | `web/src/pages/estudos/transicoes.test.ts` | Transições de estado, justificativa de encerramento e pendências do recrutamento | 31 | Aprovado |
| WEB-035 | RF04 | `web/src/pages/estudos/validacao.test.ts` | Validação dos campos do estudo e formatação de datas | 14 | Aprovado |
| WEB-036 | RF03 | `web/src/pages/Inicio.test.tsx` | Tela inicial com os atalhos de cada perfil | 6 | Aprovado |
| WEB-037 | RF02 | `web/src/pages/login/Login.test.tsx` | Tela de login: campos vazios, credenciais inválidas e falha de conexão | 7 | Aprovado |
| WEB-038 | RF21, RF22 | `web/src/pages/painel/painelIndicadores.test.tsx` | Tela do painel: escolha do estudo, contagens, atualização, estados vazio, de erro e de não encontrado, e download do relatório | 26 | Aprovado |
| WEB-039 | RF22 | `web/src/pages/painel/salvarArquivo.test.ts` | Salvamento do relatório baixado por um link temporário com o nome do arquivo | 1 | Aprovado |
| WEB-040 | Geral | `web/src/pages/protocolo/coordenador.test.tsx` | Atribuição e troca do coordenador na aba Resumo | 8 | Aprovado |
| WEB-041 | RF07 | `web/src/pages/protocolo/mudancaEstado.test.tsx` | Mudança de estado do estudo pela tela, com confirmação e recusas do backend | 11 | Aprovado |
| WEB-042 | RF05 a RF07 | `web/src/pages/protocolo/protocolo.test.tsx` | Tela do protocolo: abas, critérios e acesso aos participantes incluídos | 22 | Aprovado |
| WEB-043 | RF06 | `web/src/pages/protocolo/visitas.test.tsx` | Aba Visitas: visitas previstas, atividades e pendências do recrutamento | 15 | Aprovado |
| WEB-044 | RF10 | `web/src/pages/recrutamento/consentimentoCandidato.test.tsx` | Tela de consentimento: resposta obrigatória, observação e correção | 13 | Aprovado |
| WEB-045 | RF09 | `web/src/pages/recrutamento/elegibilidade.test.ts` | Cálculo da elegibilidade e resumo da avaliação | 7 | Aprovado |
| WEB-046 | RF09 | `web/src/pages/recrutamento/elegibilidadeCandidato.test.tsx` | Tela de elegibilidade: respostas por critério e resultado da avaliação | 13 | Aprovado |
| WEB-047 | RF10, RF11 | `web/src/pages/recrutamento/inclusao.test.ts` | Condições da inclusão, comparação dos nomes do aviso de nome divergente (ignora maiúsculas, acentos e espaços), validação do consentimento e próxima etapa do candidato | 17 | Aprovado |
| WEB-048 | RF11 | `web/src/pages/recrutamento/inclusaoCandidato.test.tsx` | Tela de inclusão: seis condições, conta com o mesmo e-mail, aviso de nome divergente sem bloquear a inclusão e bloqueios | 17 | Aprovado |
| WEB-049 | RF08 | `web/src/pages/recrutamento/recrutamento.test.tsx` | Tela de recrutamento e cadastro de candidato | 17 | Aprovado |
| WEB-050 | RF08 | `web/src/pages/recrutamento/validacao.test.ts` | Validação do nome e do e-mail do candidato | 11 | Aprovado |
| WEB-051 | RF01 | `web/src/pages/usuarios/usuarios.test.tsx` | Telas de usuários: lista, cadastro, edição, desativação, reativação, a própria conta do administrador e a mensagem do EMAIL_COM_VINCULOS na edição | 36 | Aprovado |
| WEB-052 | RF01 | `web/src/pages/usuarios/validacao.test.ts` | Validação dos campos do usuário e erros do servidor por campo | 12 | Aprovado |
| WEB-053 | RF02, RF03, RF19, RF20, RF21 | `web/src/routes/AppRoutes.test.tsx` | Rotas da aplicação, página não encontrada e acesso por perfil, incluindo as rotas dos pedidos, do painel e da troca de senha (`/conta/senha`, nos modos obrigatório e voluntário) | 36 | Aprovado |

**Total:** 53 arquivos e 822 testes passando (`npm test -- --run`). Cobertura de linhas: **99,53%** (`npm run test:coverage`).
Evidências depois da troca de senha e do aviso de nome: [execução dos testes](web/62-senha-testes.png) e [relatório de cobertura](web/63-senha-cobertura.png). Ao fim da Sprint 4, antes dessa feature, eram 51 arquivos, 757 testes e 99,49%: [execução dos testes](web/48-sprint4-testes.png) e [relatório de cobertura](web/49-sprint4-cobertura.png).

### 4.2 Web (manuais)

Cada linha é um print da web. Os prints 01 a 15 (WEBM-001 a WEBM-014: RF12, RF13 e pesquisador) foram feitos com o serviço de acompanhamento simulado (`VITE_ACOMPANHAMENTO_API=simulado`), com o login pelo backend local e só dados fictícios. Os prints 18 a 33 (WEBM-015 a WEBM-030: RF14, RF15 e RF16) usam a API real. Os cenários desses prints vêm da seção "Evidências da Sprint 3" do [guia de execução da web](../../../docs/execucao/guia-execucao-web.md). Os prints 34 a 47 (WEBM-031 a WEBM-044: Sprint 4) também são do modo simulado, com as quatro variáveis `VITE_*_API=simulado`, e os cenários vêm da seção "Evidências da Sprint 4" do mesmo guia. Os prints 66 a 72 (WEBM-045 a WEBM-051: painel e relatório, RF21 e RF22) usam a API real, com `VITE_PAINEL_API=real`, e os cenários vêm da seção "Evidências do painel e do relatório (Sprint 4)" do mesmo guia.

| ID | Requisito | Cenário | Esperado | Resultado | Evidência |
|---|---|---|---|---|---|
| WEBM-001 | RF12 | Lista de participantes do coordenador | Participantes incluídos com data de inclusão, situação e as ações "Ver histórico", "Agendar visitas" e "Retirar" | Aprovado | [01-rf12-lista-participantes.png](web/01-rf12-lista-participantes.png) |
| WEBM-002 | RF12 | Agendamento com campos vazios | Erros em visita prevista, data e hora, sem enviar ao backend | Aprovado | [02-rf12-agendamento-erro-campos-vazios.png](web/02-rf12-agendamento-erro-campos-vazios.png) |
| WEBM-003 | RF12 | Agendamento com data anterior a hoje | Mensagem "A data da visita não pode ser anterior a hoje." | Aprovado | [03-rf12-agendamento-erro-data.png](web/03-rf12-agendamento-erro-data.png) |
| WEBM-004 | RF12 | Agendamento com sucesso | Notificação da visita agendada; a mesma visita prevista pode ser agendada depois de uma situação final | Aprovado | [04-rf12-agendamento-sucesso.png](web/04-rf12-agendamento-sucesso.png) |
| WEBM-005 | RF12 | Visita prevista já agendada | Mensagem no campo da visita (`VISITA_JA_AGENDADA`) | Aprovado | [05-rf12-agendamento-erro-duplicado.png](web/05-rf12-agendamento-erro-duplicado.png) |
| WEBM-006 | RF12 | Reagendamento com sucesso | Notificação com a nova data, sem criar outra visita | Aprovado | [06-rf12-reagendamento-sucesso.png](web/06-rf12-reagendamento-sucesso.png) |
| WEBM-007 | RF13 | Ações conforme a situação e a data | Visita futura só com "Reagendar" e "Cancelar visita"; visita registrada só com "Corrigir"; correção bloqueada na visita com resultados | Aprovado | [07-rf13-acoes-por-data.png](web/07-rf13-acoes-por-data.png) |
| WEBM-008 | RF13 | Cancelamento sem motivo | Mensagem "Informe o motivo do cancelamento." | Aprovado | [08-rf13-cancelamento-erro-motivo.png](web/08-rf13-cancelamento-erro-motivo.png) |
| WEBM-009 | RF13 | Cancelamento com motivo | Visita "Cancelada", com o motivo na lista | Aprovado | [09-rf13-cancelamento-sucesso.png](web/09-rf13-cancelamento-sucesso.png) |
| WEBM-010 | RF13 | Correção de cancelada para ausente | Notificação da correção e visita "Ausente" | Aprovado | [10-rf13-correcao-cancelada-ausente.png](web/10-rf13-correcao-cancelada-ausente.png) |
| WEBM-011 | RF13 | Correção sem justificativa | Mensagem "Informe a justificativa da correção." | Aprovado | [11-rf13-correcao-erro-justificativa.png](web/11-rf13-correcao-erro-justificativa.png) |
| WEBM-012 | RF13 | Correção de ausente para realizada | Notificação da correção e visita "Realizada", com a mesma data | Aprovado | [12-rf13-correcao-sucesso.png](web/12-rf13-correcao-sucesso.png) |
| WEBM-013 | RF13, RF15 | Histórico com correções | Correções listadas com autor, data e justificativa, sem apagar o registro anterior | Aprovado | [13-rf13-historico-correcao.png](web/13-rf13-historico-correcao.png) |
| WEBM-014 | RF12, RF15 | Lista do pesquisador somente para consulta | Aviso "Somente consulta" e só a ação "Ver histórico" | Aprovado | [15-rf12-pesquisador-somente-consulta.png](web/15-rf12-pesquisador-somente-consulta.png) |
| WEBM-015 | RF16 | Lista com a ação Retirar | Participante ativo com as ações "Agendar visitas" e "Retirar" | Aprovado | [18-rf16-retirada-lista-participantes.png](web/18-rf16-retirada-lista-participantes.png) |
| WEBM-016 | RF16 | Diálogo de confirmação da retirada | Diálogo explica que a retirada é irreversível e o que é cancelado ou mantido | Aprovado | [19-rf16-retirada-dialogo-confirmacao.png](web/19-rf16-retirada-dialogo-confirmacao.png) |
| WEBM-017 | RF16 | Retirada sem motivo | Mensagem "Informe o motivo da retirada.", sem enviar ao backend | Aprovado | [20-rf16-retirada-erro-motivo-obrigatorio.png](web/20-rf16-retirada-erro-motivo-obrigatorio.png) |
| WEBM-018 | RF16 | Motivo da retirada preenchido | Motivo aceito, com contador de até 500 caracteres | Aprovado | [21-rf16-retirada-motivo-preenchido.png](web/21-rf16-retirada-motivo-preenchido.png) |
| WEBM-019 | RF16 | Retirada registrada | Notificação da retirada e participante "Retirado", sem ações, ainda na lista | Aprovado | [22-rf16-retirada-sucesso.png](web/22-rf16-retirada-sucesso.png) |
| WEBM-020 | RF16 | Agendamento bloqueado para o retirado | Aviso de que não é possível agendar, reagendar nem registrar visitas, sem o formulário | Aprovado | [23-rf16-retirada-agendamento-bloqueado.png](web/23-rf16-retirada-agendamento-bloqueado.png) |
| WEBM-021 | RF14 | Histórico com a ação Registrar resultados | Visita realizada sem resultado mostra o botão "Registrar resultados" | Aprovado | [24-rf14-historico-registrar-resultados.png](web/24-rf14-historico-registrar-resultados.png) |
| WEBM-022 | RF14 | Formulário de resultados | Um campo por atividade prevista e aviso de dados fictícios | Aprovado | [25-rf14-resultados-formulario.png](web/25-rf14-resultados-formulario.png) |
| WEBM-023 | RF14 | Resultado acima de 1.000 caracteres | Mensagem "O resultado pode ter até 1000 caracteres.", sem enviar | Aprovado | [26-rf14-resultados-erro-texto-longo.png](web/26-rf14-resultados-erro-texto-longo.png) |
| WEBM-024 | RF14 | Resultados salvos | Notificação e resultado exibido no histórico, com o botão "Editar resultados" | Aprovado | [27-rf14-resultados-sucesso.png](web/27-rf14-resultados-sucesso.png) |
| WEBM-025 | RF14 | Edição do resultado | Texto salvo alterado, com quem registrou e quando | Aprovado | [28-rf14-resultados-edicao.png](web/28-rf14-resultados-edicao.png) |
| WEBM-026 | RF14 | Resultados em visita não realizada | Aviso "Visita não realizada", sem o formulário | Aprovado | [29-rf14-resultados-visita-nao-realizada.png](web/29-rf14-resultados-visita-nao-realizada.png) |
| WEBM-027 | RF15 | Histórico visto pelo pesquisador | Histórico completo em ordem cronológica, somente para consulta | Aprovado | [30-rf15-historico-pesquisador.png](web/30-rf15-historico-pesquisador.png) |
| WEBM-028 | RF15 | Histórico de participante inexistente | Mensagem "Participante não encontrado" (404 `RECURSO_NAO_ENCONTRADO`), sem expor dados | Aprovado | [31-rf15-historico-nao-encontrado.png](web/31-rf15-historico-nao-encontrado.png) |
| WEBM-029 | RF16 | Diálogo de retirada aberto pelo histórico | Mesmo diálogo da lista, com motivo obrigatório e aviso da visita que será cancelada | Aprovado | [32-rf16-retirada-pelo-historico-dialogo.png](web/32-rf16-retirada-pelo-historico-dialogo.png) |
| WEBM-030 | RF16 | Retirada registrada pelo histórico | Participante "Retirado", visita agendada cancelada e visitas realizadas e resultados preservados | Aprovado | [33-rf16-retirada-pelo-historico-sucesso.png](web/33-rf16-retirada-pelo-historico-sucesso.png) |
| WEBM-031 | RF19 | Presença confirmada na lista de visitas | "Presença confirmada em 05/12/2026 às 14:30" abaixo da data da "Visita final" agendada, só na visita confirmada | Aprovado | [34-rf19-presenca-confirmada-lista.png](web/34-rf19-presenca-confirmada-lista.png) |
| WEBM-032 | RF19, RF15 | Presença confirmada no histórico | Campo "Presença confirmada" com data e hora nas visitas confirmadas, realizada ou agendada, e ausente nas outras | Aprovado | [35-rf19-presenca-confirmada-historico.png](web/35-rf19-presenca-confirmada-historico.png) |
| WEBM-033 | RF19, RF20 | Lista com o botão Pedidos | Botão "Pedidos" no topo da lista do coordenador, com o número 2 de pedidos pendentes | Aprovado | [36-rf19-rf20-lista-botao-pedidos.png](web/36-rf19-rf20-lista-botao-pedidos.png) |
| WEBM-034 | RF19, RF20 | Tela Pedidos do estudo | Seções "Reagendamento" e "Retirada", cada uma com 1 pedido pendente, datas no horário de Recife, motivo e as ações "Aprovar", "Recusar" e "Concluir retirada" | Aprovado | [37-rf19-rf20-pedidos-do-estudo.png](web/37-rf19-rf20-pedidos-do-estudo.png) |
| WEBM-035 | RF19 | Recusa sem justificativa | Mensagem "Informe a justificativa da recusa.", contador em 0/500, sem enviar | Aprovado | [38-rf19-recusa-erro-justificativa.png](web/38-rf19-recusa-erro-justificativa.png) |
| WEBM-036 | RF19 | Diálogo de aprovação do reagendamento | Consequências da aprovação e data e hora já preenchidas com o pedido (12/12/2026 às 14:00) | Aprovado | [39-rf19-aprovacao-dialogo.png](web/39-rf19-aprovacao-dialogo.png) |
| WEBM-037 | RF19 | Aprovação com data anterior a hoje | Mensagem "A data da visita não pode ser anterior a hoje." no campo da data | Aprovado | [40-rf19-aprovacao-erro-data-passada.png](web/40-rf19-aprovacao-erro-data-passada.png) |
| WEBM-038 | RF19 | Reagendamento aprovado | Notificação "Reagendamento de Maria Souza aprovado: Visita final em 12/12/2026 às 14:00." e "Nenhum pedido pendente" em Reagendamento | Aprovado | [41-rf19-aprovacao-sucesso.png](web/41-rf19-aprovacao-sucesso.png) |
| WEBM-039 | RF19 | Visita reagendada pela aprovação | Uma só "Visita final", agendada em 12/12/2026 às 14:00, sem a confirmação de presença anterior | Aprovado | [42-rf19-visita-reagendada.png](web/42-rf19-visita-reagendada.png) |
| WEBM-040 | RF20 | Diálogo de conclusão da retirada | Consequências da retirada, iguais às do RF16, e o motivo informado pelo participante | Aprovado | [43-rf20-conclusao-dialogo.png](web/43-rf20-conclusao-dialogo.png) |
| WEBM-041 | RF20 | Retirada concluída | Notificação "Retirada de João Pereira concluída." e "Nenhum pedido pendente" nas duas seções | Aprovado | [44-rf20-conclusao-sucesso.png](web/44-rf20-conclusao-sucesso.png) |
| WEBM-042 | RF20, RF16 | Participante retirado na lista | João Pereira "Retirado", só com "Ver histórico", e o botão "Pedidos" sem número | Aprovado | [45-rf20-participante-retirado.png](web/45-rf20-participante-retirado.png) |
| WEBM-043 | RF19 | Reagendamento recusado | Notificação "Pedido de reagendamento de Maria Souza recusado." e "Nenhum pedido pendente" em Reagendamento | Aprovado | [46-rf19-recusa-sucesso.png](web/46-rf19-recusa-sucesso.png) |
| WEBM-044 | RF19, RF20 | Pesquisador abre a tela de pedidos | Tela "Acesso negado" (Erro 403), porque só o coordenador responde aos pedidos | Aprovado | [47-rf19-rf20-pesquisador-acesso-negado.png](web/47-rf19-rf20-pesquisador-acesso-negado.png) |
| WEBM-045 | RF21 | Pesquisador abre o painel do estudo | "Qualidade do sono em idosos" em Recrutamento: 5 candidatos, 3 incluídos (3 de 20 vagas), 2 ativos, 1 retirado, 2 visitas realizadas e 2 pendentes | Aprovado | [66-rf21-painel-pesquisador.png](web/66-rf21-painel-pesquisador.png) |
| WEBM-046 | RF21 | Coordenador vinculado abre o painel do mesmo estudo | As mesmas seis contagens, com o menu do coordenador | Aprovado | [67-rf21-painel-coordenador.png](web/67-rf21-painel-coordenador.png) |
| WEBM-047 | RF22 | Pesquisador baixa o relatório | Notificação "Relatório baixado: relatorio-estudo-9.pdf." | Aprovado | [68-rf22-relatorio-baixado.png](web/68-rf22-relatorio-baixado.png) |
| WEBM-048 | RF22 | PDF baixado aberto no navegador | Identificação, estado, data de geração em UTC e as mesmas seis contagens do painel | Aprovado | [69-rf22-relatorio-pdf.png](web/69-rf22-relatorio-pdf.png) |
| WEBM-049 | RF21 | Painel com estudo inexistente no endereço (`?estudo=999`) | "Estudo não encontrado", sem contagens e sem o botão do relatório | Aprovado | [70-rf21-estudo-nao-encontrado.png](web/70-rf21-estudo-nao-encontrado.png) |
| WEBM-050 | RF21, RF22 | Administrador abre `/painel` | Tela "Acesso negado" (Erro 403); o menu do administrador não tem o item Painel | Aprovado | [71-rf21-rf22-administrador-acesso-negado.png](web/71-rf21-rf22-administrador-acesso-negado.png) |
| WEBM-051 | RF21, RF22 | Participante abre `/painel` | Tela "Acesso negado" (Erro 403); o menu do participante só tem Início | Aprovado | [72-rf21-rf22-participante-acesso-negado.png](web/72-rf21-rf22-participante-acesso-negado.png) |
| WEBM-052 | RF01 | Administrador cadastra uma conta nova | Formulário "Novo usuário" com "Coordenador Fictício", e-mail fictício, senha inicial e perfil Coordenador | Aprovado | [50-rf01-cadastro-conta-nova.png](web/50-rf01-cadastro-conta-nova.png) |
| WEBM-053 | RF01 | Conta nova criada | Notificação "Usuário cadastrado com sucesso." e "Coordenador Fictício" destacado na lista, Ativo | Aprovado | [51-rf01-conta-criada.png](web/51-rf01-conta-criada.png) |
| WEBM-054 | RF01, RF02 | Primeiro acesso da conta nova | Tela "Alterar senha" no modo obrigatório, com o aviso da senha inicial criada pelo administrador e a barra sem menu principal | Aprovado | [52-rf02-primeiro-acesso-troca-obrigatoria.png](web/52-rf02-primeiro-acesso-troca-obrigatoria.png) |
| WEBM-055 | RF02 | Menu da conta no primeiro acesso | Menu da conta só com "Sair", sem "Alterar senha" e sem os links de navegação | Aprovado | [53-rf02-primeiro-acesso-menu-restrito.png](web/53-rf02-primeiro-acesso-menu-restrito.png) |
| WEBM-056 | RF02 | Troca com nova senha curta e confirmação diferente | "A nova senha deve ter pelo menos 8 caracteres." e "A confirmação não é igual à nova senha.", sem enviar | Aprovado | [54-rf02-troca-erros-validacao.png](web/54-rf02-troca-erros-validacao.png) |
| WEBM-057 | RF02 | Troca com senha atual incorreta | "A senha atual está incorreta." no campo da senha atual (400 `SENHA_ATUAL_INCORRETA`), com a sessão mantida | Aprovado | [55-rf02-troca-senha-atual-incorreta.png](web/55-rf02-troca-senha-atual-incorreta.png) |
| WEBM-058 | RF02 | Troca com nova senha igual à atual | "A nova senha deve ser diferente da senha atual." no campo da nova senha | Aprovado | [56-rf02-troca-nova-igual-atual.png](web/56-rf02-troca-nova-igual-atual.png) |
| WEBM-059 | RF02 | Troca obrigatória concluída | Notificação "Senha alterada." e página inicial do coordenador com o menu completo | Aprovado | [57-rf02-troca-sucesso.png](web/57-rf02-troca-sucesso.png) |
| WEBM-060 | RF02 | Novo login com a nova senha | Página inicial direto, sem pedir a troca de novo | Aprovado | [58-rf02-login-nova-senha.png](web/58-rf02-login-nova-senha.png) |
| WEBM-061 | RF02 | Menu da conta sem troca pendente | Menu da conta do "Coordenador Demo" com "Alterar senha" e "Sair" | Aprovado | [59-rf02-menu-alterar-senha.png](web/59-rf02-menu-alterar-senha.png) |
| WEBM-062 | RF02 | Tela de troca voluntária | "Alterar senha" com trilha, menu principal e botão "Cancelar", sem o aviso do primeiro acesso | Aprovado | [60-rf02-troca-voluntaria.png](web/60-rf02-troca-voluntaria.png) |
| WEBM-063 | RF01 | Administrador troca o e-mail de participante com participação | "Não é possível alterar o e-mail de uma conta com participação em estudo." (400 `EMAIL_COM_VINCULOS`), com os dados digitados mantidos | Aprovado | [61-rf01-email-com-vinculos.png](web/61-rf01-email-com-vinculos.png) |
| WEBM-064 | RF11 | Inclusão com conta de mesmo e-mail e nome diferente | Aviso "O nome da conta (Ana Lima) é diferente do nome do candidato (Ana Teste). Confira se é a mesma pessoa antes de incluir.", com "Incluir participante" habilitado | Aprovado | [64-rf11-inclusao-aviso-nome-divergente.png](web/64-rf11-inclusao-aviso-nome-divergente.png) |
| WEBM-065 | RF11 | Inclusão com nomes que só diferem em maiúsculas e acentos | Conta "bruno cóstá" para o candidato "Bruno Costa", sem aviso de nome | Aprovado | [65-rf11-inclusao-nome-sem-aviso.png](web/65-rf11-inclusao-nome-sem-aviso.png) |

As linhas WEBM-052 a WEBM-065 (prints 50 a 61, 64 e 65) são da troca de senha, do bloqueio da troca de e-mail com vínculo e do aviso de nome divergente (RF01, RF02 e RF11). Elas foram feitas com a API real, com as cinco variáveis `VITE_*_API=real`, o login pelo backend local do Docker e só dados fictícios. Os cenários estão na seção "Evidências da troca de senha e do aviso de nome" do [guia de execução da web](../../../docs/execucao/guia-execucao-web.md). Os prints 62 e 63 são da 4.1.

### 4.3 Web (E2E)

Fluxo do coordenador na web com Playwright e o backend real, em `web/e2e/acompanhamento.e2e.ts` e `web/e2e/pedidos-painel.e2e.ts`. Os dados são criados pela API a cada execução (`web/e2e/api.ts`), inclusive a troca de senha do primeiro acesso das contas novas. Os pedidos do participante (reagendamento e retirada) também são feitos pela API, como o aplicativo faria. Procedimento no [guia de execução da web](../../../docs/execucao/guia-execucao-web.md).

| ID | Requisito | Cenário | Esperado | Responsável | Resultado | Evidência |
|---|---|---|---|---|---|---|
| E2E-001 | RF12, RF13 | Coordenador agenda uma visita e registra a realização | Notificação "Visita inicial agendada para ...", visita "Agendada"; depois "Visita inicial registrada como realizada." e visita "Realizada" | Gabriela | Aprovado | [02-rf12-e2e-agendamento-sucesso.png](web/e2e/02-rf12-e2e-agendamento-sucesso.png) e [04-rf13-e2e-registro-sucesso.png](web/e2e/04-rf13-e2e-registro-sucesso.png) |
| E2E-002 | RF12 | Agendamento com data anterior a hoje | Mensagem "A data da visita não pode ser anterior a hoje." | Gabriela | Aprovado | [05-rf12-e2e-agendamento-erro-data.png](web/e2e/05-rf12-e2e-agendamento-erro-data.png) |
| E2E-003 | RF12 | Visita prevista já agendada | Mensagem "Já existe um agendamento pendente para essa visita." (código `VISITA_JA_AGENDADA`) | Gabriela | Aprovado | [06-rf12-e2e-agendamento-erro-duplicado.png](web/e2e/06-rf12-e2e-agendamento-erro-duplicado.png) |
| E2E-004 | RF19, RF20 | Coordenador recusa o reagendamento e a justificativa é obrigatória | Tela "Pedidos do estudo" com o pedido de reagendamento (data desejada e motivo) e o de retirada; recusa sem justificativa mostra "Informe a justificativa da recusa."; com justificativa, notificação "Pedido de reagendamento de Participante E2E recusado." e "Nenhum pedido pendente" em Reagendamento | Gabriela | Aprovado | [08-rf19-e2e-pedidos-pendentes.png](web/e2e/08-rf19-e2e-pedidos-pendentes.png), [09-rf19-e2e-recusa-erro-justificativa.png](web/e2e/09-rf19-e2e-recusa-erro-justificativa.png) e [10-rf19-e2e-recusa-sucesso.png](web/e2e/10-rf19-e2e-recusa-sucesso.png) |
| E2E-005 | RF19 | Coordenador aprova o reagendamento com a data desejada | Diálogo "Aprovar o reagendamento?" com a hora desejada (14:00) já preenchida; notificação "Reagendamento de Participante E2E aprovado: Visita inicial em ..." e "Nenhum pedido pendente" em Reagendamento | Gabriela | Aprovado | [11-rf19-e2e-aprovacao-dialogo.png](web/e2e/11-rf19-e2e-aprovacao-dialogo.png) e [12-rf19-e2e-aprovacao-sucesso.png](web/e2e/12-rf19-e2e-aprovacao-sucesso.png) |
| E2E-006 | RF21 | Painel com participação ativa e visita pendente | 1 candidato, 1 incluído, 1 ativo, 0 retirados, 0 visitas realizadas e 1 pendente | Gabriela | Aprovado | [13-rf21-e2e-painel-antes-retirada.png](web/e2e/13-rf21-e2e-painel-antes-retirada.png) |
| E2E-007 | RF20 | Coordenador conclui o pedido de retirada | Diálogo "Concluir a retirada?" com o motivo do participante; notificação "Retirada de Participante E2E concluída." e "Nenhum pedido pendente" em Retirada | Gabriela | Aprovado | [14-rf20-e2e-conclusao-dialogo.png](web/e2e/14-rf20-e2e-conclusao-dialogo.png) e [15-rf20-e2e-conclusao-sucesso.png](web/e2e/15-rf20-e2e-conclusao-sucesso.png) |
| E2E-008 | RF20, RF21 | Painel depois da retirada | Total de incluídos preservado (1), 0 ativos, 1 retirado e 0 visitas pendentes | Gabriela | Aprovado | [16-rf21-e2e-painel-apos-retirada.png](web/e2e/16-rf21-e2e-painel-apos-retirada.png) |

**Total:** 8 cenários E2E, 8 passando (`npm run e2e`). Evidência da execução: [07-e2e-execucao.png](web/e2e/07-e2e-execucao.png).

### 4.4 Mobile (automatizados)

Testes de serviços, contexto de autenticação e telas com Jest, em `mobile/__tests__`, e fluxo E2E com Maestro. Por causa do volume, uma linha por arquivo de teste.

| ID | Requisito | Arquivo | O que cobre | Nº de testes | Resultado |
|---|---|---|---|---|---|
| MOB-001 | RF02 | `mobile/__tests__/authContext.test.tsx` | Sessão do participante (AuthProvider): guarda a sessão, recusa outro perfil, credenciais inválidas e saída mesmo com falha do servidor | 4 | Aprovado |
| MOB-002 | RF02 | `mobile/__tests__/authRestricao.test.tsx` | Restrição ao participante com o AuthProvider real e só o serviço mockado: perfil recusado com logout, participante aceito e recusa na restauração da sessão | 3 | Aprovado |
| MOB-003 | RF02 | `mobile/__tests__/login.test.tsx` | Tela de login: campos, credenciais inválidas, e-mail sem espaços, falha de conexão, outro perfil e sessão expirada | 7 | Aprovado |
| MOB-004 | RF02 | `mobile/__tests__/loginRestricao.test.tsx` | Mensagem de perfil não participante, aviso de sessão expirada e envio de e-mail e senha | 5 | Aprovado |
| MOB-005 | RF17 | `mobile/__tests__/estudos.test.tsx` | Tela de estudos | 6 | Aprovado |
| MOB-006 | RF18 | `mobile/__tests__/visitas.test.tsx` | Tela de visitas | 8 | Aprovado |
| MOB-007 | Geral | `mobile/__tests__/navegacao.test.tsx` | Navegação do aplicativo | 6 | Aprovado |
| MOB-008 | RF02 | `mobile/.maestro/login-navegacao-logout.yaml` | E2E no emulador: login, navegação por Estudos, Visitas e Perfil e logout | 1 fluxo | Aprovado |

**Total:** 7 suítes e 39 testes Jest passando (`npm test`), mais 1 fluxo E2E com Maestro.
Evidências: [login (Jest)](mobile/13-rf02-jest-login.png), [suíte completa (Jest)](mobile/14-geral-jest-suite-completa.png) e [E2E (Maestro)](mobile/15-rf02-e2e-maestro-login-navegacao-logout.png).

### 4.5 Mobile (manuais)

Cada linha é um print do aplicativo no emulador Android, com o backend real. O procedimento está no [roteiro de testes do mobile](mobile/roteiro-rf02-validacao-sessao.md).

| ID | Requisito | Cenário | Esperado | Resultado | Evidência |
|---|---|---|---|---|---|
| MOBM-001 | RF02 | Validação de autenticação e sessão no Android | Login, reutilização de sessão por cookie, proteção CSRF, logout e persistência após reabrir o Expo Go, conforme roteiro | Aprovado | [Roteiro e evidências](mobile/roteiro-rf02-validacao-sessao.md) |
| MOBM-002 | RF02 | Tela de login vazia | Campos de e-mail e senha e botão Entrar | Aprovado | [01-rf02-login-tela-vazia.jpeg](mobile/01-rf02-login-tela-vazia.jpeg) |
| MOBM-003 | RF02 | Credenciais inválidas | Aviso "E-mail ou senha inválidos. Confira os dados e tente novamente." | Aprovado | [02-rf02-login-erro-credenciais.jpeg](mobile/02-rf02-login-erro-credenciais.jpeg) |
| MOBM-004 | RF02 | Login com sucesso | Abre a tela inicial do participante | Aprovado | [03-rf02-login-sucesso.jpeg](mobile/03-rf02-login-sucesso.jpeg) |
| MOBM-005 | RF02 | Sair pela aba Perfil | Retorno à tela de login | Aprovado | [04-rf02-login-aba-perfil-sair.jpeg](mobile/04-rf02-login-aba-perfil-sair.jpeg) |
| MOBM-006 | RF02 | Acesso de pesquisador bloqueado | Sessão encerrada e aviso "Este aplicativo é para participantes. Use o sistema web." | Aprovado | [05-rf02-acesso-pesquisador-bloqueado.jpeg](mobile/05-rf02-acesso-pesquisador-bloqueado.jpeg) |
| MOBM-007 | RF02 | Acesso de coordenador bloqueado | Mesmo comportamento do pesquisador | Aprovado | [06-rf02-acesso-coordenador-bloqueado.jpeg](mobile/06-rf02-acesso-coordenador-bloqueado.jpeg) |
| MOBM-008 | RF02 | Falha de conexão no login | Aviso "Não foi possível entrar agora. Tente novamente." | Aprovado | [19-rf02-login-erro-conexao.jpeg](mobile/19-rf02-login-erro-conexao.jpeg) |
| MOBM-009 | RF17 | Lista de estudos vazia | Mensagem de que não há estudos | Aprovado | [07-rf17-estudos-lista-vazia.jpeg](mobile/07-rf17-estudos-lista-vazia.jpeg) |
| MOBM-010 | RF17 | Participação ativa | Estudo listado com a situação ativa | Aprovado | [08-rf17-estudos-participacao-ativa.jpeg](mobile/08-rf17-estudos-participacao-ativa.jpeg) |
| MOBM-011 | RF17 | Participação retirada | Estudo listado com a situação "Retirada" | Aprovado | [09-rf17-estudos-participacao-retirada.jpeg](mobile/09-rf17-estudos-participacao-retirada.jpeg) |
| MOBM-012 | RF17 | Falha ao carregar estudos | Aviso "Não foi possível carregar seus estudos. Tente novamente." | Aprovado | [20-rf17-estudos-erro-carregamento.jpeg](mobile/20-rf17-estudos-erro-carregamento.jpeg) |
| MOBM-013 | RF18 | Lista de visitas vazia | Mensagem de que não há visitas | Aprovado | [10-rf18-visitas-lista-vazia.jpeg](mobile/10-rf18-visitas-lista-vazia.jpeg) |
| MOBM-014 | RF18 | Visita agendada | Visita futura na aba Próximas | Aprovado | [11-rf18-visitas-visita-agendada.jpeg](mobile/11-rf18-visitas-visita-agendada.jpeg) |
| MOBM-015 | RF18 | Histórico com visitas canceladas | Aba Histórico com contadores e visitas "Cancelada" | Aprovado | [12-rf18-visitas-historico-visitas-canceladas.jpeg](mobile/12-rf18-visitas-historico-visitas-canceladas.jpeg) |
| MOBM-016 | RF18 | Falha ao carregar, aba Próximas | Aviso "Não foi possível carregar suas visitas. Tente novamente." | Aprovado | [21-rf18-visitas-proximas-erro-carregamento.jpeg](mobile/21-rf18-visitas-proximas-erro-carregamento.jpeg) |
| MOBM-017 | RF18 | Falha ao carregar, aba Histórico | Mesmo aviso, com os dados da última carga mantidos | Aprovado | [22-rf18-visitas-historico-erro-carregamento.jpeg](mobile/22-rf18-visitas-historico-erro-carregamento.jpeg) |

### 4.6 Mobile (Sprint 4)

As seções 4.4 e 4.5 registram a Sprint 3. Os arquivos Jest da versão atual ficam em `mobile/mobile/__tests__`. O [guia de execução mobile](../../../docs/execucao/guia-execucao-mobile.md) descreve a preparação da API, os roteiros de sessão e troca de senha e os comandos do Maestro.

| ID | Requisito | Cenário registrado | Evidências |
|---|---|---|---|
| MOBM-018 | RF19 | Confirmação de visita agendada, confirmação persistida e visita indisponível | [Agendada](mobile/23-rf19-confirmar-presenca-visita-agendada-sucesso.jpeg), [confirmada](mobile/24-rf19-confirmar-presenca-confirmada-sucesso.jpeg), [indisponível](mobile/25-rf19-confirmar-presenca-visita-indisponivel-erro.jpeg), [Jest](mobile/26-rf19-teste-visitas.png), [Maestro](mobile/45-rf19-maestro-confirmacao-presenca-sucesso.png) |
| MOBM-019 | RF19 | Pedido de reagendamento, resposta do coordenador e validação de data e hora | [Visitas confirmadas](mobile/27-rf19-reagendamento-visitas-confirmadas-sucesso.jpeg), [formulário](mobile/28-rf19-reagendamento-formulario-preenchido.jpeg), [pedido pendente](mobile/29-rf19-reagendamento-pedido-pendente-sucesso.jpeg), [aprovação](mobile/30-rf19-reagendamento-aprovado-sucesso.jpeg), [confirmação na nova data](mobile/31-rf19-reagendamento-confirmacao-nova-data-sucesso.jpeg), [recusa](mobile/32-rf19-reagendamento-recusado-sucesso.jpeg), [data inválida](mobile/33-rf19-reagendamento-data-invalida-erro.jpeg), [hora inválida](mobile/34-rf19-reagendamento-hora-invalida-erro.jpeg), [Maestro](mobile/46-rf19-maestro-reagendamento-sucesso.png) |
| MOBM-020 | RF20 | Solicitação de retirada, motivo opcional, pedido pendente e conclusão | [Estudo com visita agendada](mobile/36-rf20-retirada-estudo-ativo-visita-agendada-sucesso.jpeg), [visita confirmada](mobile/37-rf20-retirada-estudo-ativo-visita-confirmada-sucesso.jpeg), [confirmação](mobile/38-rf20-retirada-confirmacao-motivo-opcional-sucesso.jpeg), [pedido com motivo](mobile/39-rf20-retirada-pedido-pendente-com-motivo-sucesso.jpeg), [retirada concluída](mobile/40-rf20-retirada-concluida-estudo-retirado-sucesso.jpeg), [detalhe após retirada](mobile/44-rf20-detalhe-estudo-retirado-sucesso.jpeg), [Maestro](mobile/47-rf20-maestro-retirada-sucesso.png) |
| MOBM-021 | RF17 | Card com inclusão e próxima visita, data de saída e ordenação dos estudos | [Participação ativa](mobile/42-rf17-card-estudo-inclusao-proxima-visita-sucesso.jpeg), [retirada](mobile/43-rf17-card-estudo-retirado-saida-sucesso.jpeg), [ordenação](mobile/49-rf17-lista-estudos-mais-recente-primeiro-sucesso.jpeg) |
| MOBM-022 | Geral | Texto da tela inicial | [Captura](mobile/50-home-texto-proximas-sprints-sucesso.jpeg) |
| MOBM-023 | RF02 | Troca voluntária de senha pelo Perfil | [Atalho](mobile/51-rf02-alterar-senha-atalho-perfil.jpeg), [formulário vazio](mobile/52-rf02-alterar-senha-formulario-vazio.jpeg), [senha oculta](mobile/53-rf02-alterar-senha-nova-senha-ocult.jpeg), [senha visível](mobile/54-rf02-alterar-senha-nova-senha-visivel.jpeg), [formulário preenchido](mobile/55-rf02-alterar-senha-formulario-preenchido.jpeg), [sucesso](mobile/56-rf02-alterar-senha-sucesso.jpeg) |
| MOBM-024 | RF02 | Validações da troca de senha | [Campos obrigatórios](mobile/57-rf02-alterar-senha-erro-campos-obrigatorios.jpeg), [confirmação vazia com senhas iguais](mobile/58-rf02-alterar-senha-erro-senha-igual-e-confirmacao-vazia.jpeg), [nova senha igual à atual](mobile/59-rf02-alterar-senha-erro-nova-senha-igual-a-atual.jpeg), [senha atual incorreta](mobile/60-rf02-alterar-senha-erro-senha-atual-incorreta.jpeg), [nova senha curta](mobile/61-rf02-alterar-senha-erro-nova-senha-curta.jpeg) |
| MOBM-025 | Geral | Execuções da suíte Jest durante a sprint | [Captura 35](mobile/35-testes-mobile-todos-sucesso.jpg), [captura 41](mobile/41-testes-mobile-todos-sucesso.jpg), [captura 48](mobile/48-testes-mobile-todos-sucesso.png), [cobertura com 124 testes](mobile/62-mobile-jest-cobertura-geral-124-testes.png) |
| MOBM-026 | Geral | Perfil sem "Minhas solicitações" | [Perfil só com "Alterar senha" e "Sair"](mobile/63-mobile-perfil-sem-minhas-solicitacoes.jpeg) |

**Regressão após a revisão da PR #108.** Em 08/12/2026, sobre o código de `b7d26fc`, o comando `npm test -- --coverage --runInBand`, executado na pasta `mobile`, aprovou **124 testes em 11 suítes**, com **88,21% de cobertura de linhas** ([captura da cobertura](mobile/62-mobile-jest-cobertura-geral-124-testes.png)). Os testes cobrem a restauração de sessão, a rejeição de outro perfil, o bloqueio das abas com troca pendente e a reconsulta após o `403 TROCA_SENHA_OBRIGATORIA`. As capturas manuais e de Maestro acima são das execuções já registradas na sprint.
