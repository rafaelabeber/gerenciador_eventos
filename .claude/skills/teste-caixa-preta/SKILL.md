---
name: teste-caixa-preta
description: Deriva casos de teste de caixa-preta a partir dos requisitos do enunciado (partição de equivalência, valores-limite, tabela de decisão da matriz de permissões) e os implementa/executa em RequisitosCaixaPretaIT. Use quando surgir requisito novo ou para revisar a rastreabilidade requisito → teste.
---

# Skill: testes de caixa-preta

## Tarefa
Garantir que cada requisito funcional do enunciado tenha cenários verificados **somente pela interface pública** (controllers/serviços), sem olhar a implementação.

## Pré-condições
- Requisito identificado (seção do enunciado, ex.: "3.2 Cadastro de eventos").
- `support/AmbienteTeste` disponível (banco temporário com dados de demonstração).

## Procedimento
1. Para cada requisito, liste entradas e saídas esperadas e aplique:
   - **Partições de equivalência** (válido / inválido por motivo);
   - **Valores-limite** (ex.: nome com 120 e 121 caracteres; senha com 7 e 8; data 1900-01-01 e 1899-12-31);
   - **Tabela de decisão** para perfil × operação (matriz da seção 2.4).
2. Registre o cenário na tabela de `docs/TESTES.md` (ID, requisito, entrada, resultado esperado).
3. Implemente em `src/test/java/.../caixapreta/RequisitosCaixaPretaIT.java`, num `@Nested` com `@DisplayName("RF x.y ...")`; prefira `@ParameterizedTest` + `@CsvSource` para partições.

## Comando
```bash
mvn -B verify -Dit.test=RequisitosCaixaPretaIT -Dtest=NENHUM -Dsurefire.failIfNoSpecifiedTests=false
```

## Critérios de sucesso
- Todo requisito do enunciado com ao menos um cenário; todos passando.
- Nenhum cenário acessa `repository` ou SQL diretamente (apenas pela API pública).

## Coleta e diagnóstico
- Resultados em `target/failsafe-reports/*RequisitosCaixaPretaIT*.txt`.
- Falha = divergência entre requisito e comportamento: confirme a leitura do enunciado antes de mudar o teste; se o requisito estiver correto, corrija o código.
