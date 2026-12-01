> Task: 0000 | RF00
<!-- Task do Azure DevOps e RF relacionado. Com várias: "> Tasks: 0000; 0001 | RF00, RF01". Sem RF (CI, docs gerais), use "| sem RF". Mantenha esta linha como a primeira do PR. -->

## Resumo
<!-- 1 ou 2 frases: o que este PR entrega e por quê -->

## O que mudou
<!-- o que mudou de fato (de preferência em tópicos) -->

**Funcionalidades**
- 

**Arquivos criados**
- `caminho/do/arquivo`: para que serve

**Arquivos editados**
- `caminho/do/arquivo`: o que mudou

## Testes de verificação
<!-- Marque só o que você rodou e apague o que não se aplica. -->
- [ ] Backend, testes unitários e build: `./mvnw -B verify`
- [ ] Backend, persistência: `./mvnw -B test "-Dtest=*IT"` (com `CLINICALSTUDYPB_TEST_DB_*` e `docker compose --profile test up -d db-test`; sem as variáveis, esses testes são pulados)
- [ ] Web: `npm run lint`, `npm run test:coverage` e `npm run build`
- [ ] Mobile: `npm test -- --ci --coverage`
- [ ] E2E web: `npm run e2e` (Playwright)
- [ ] E2E mobile: `maestro test .maestro/<fluxo>.yaml`
- [ ] Swagger, Postman ou teste manual: <!-- descreva o cenário -->

**Resultado:** <!-- ex.: 619 testes aprovados, cobertura mínima atingida, build concluído -->

## Como testar (opcional)
<!-- Passos curtos para quem revisa reproduzir. -->
1. Perfil de acesso:
2. Tela ou rota:
3. Dados necessários:
4. Resultado esperado:

## Documentação modificada
- [ ] Nenhuma (só código)
- [ ] Documentos em `docs/` (contrato da API, modelagem, execução): <!-- quais -->
- [ ] Swagger/OpenAPI
- [ ] Evidências ou guias em `releases/`

## Observações para a revisão (opcional)
<!-- Decisões tomadas, limitações, pendências e quem deve revisar (@usuario) -->