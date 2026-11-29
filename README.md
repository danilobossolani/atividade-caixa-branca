# Atividade Caixa Branca — Cenário 1: Autenticação com JDBC

**Aluno:** Danilo Bossolani  
**RA:** 250902  
**Curso:** Análise e Desenvolvimento de Sistemas — FACENS  
**Disciplina:** UX/UI e Testes de Software  
**Professor:** Daniel Ohata  
**Semestre:** 2026.2  


**Planilha da Etapa 1:** [PLANO_DE_TESTE.xlsx](PLANO_DE_TESTE.xlsx) (aba CAIXA BRANCA (ESTÁTICO))

---

## Sumário

1. [Introdução e cenário](#1-introdução-e-cenário)
2. [Como executar](#2-como-executar)
3. [Análise estática](#3-análise-estática)
4. [Grafos de fluxo de controle](#4-grafos-de-fluxo-de-controle)
5. [Complexidade ciclomática](#5-complexidade-ciclomática)
6. [Caminhos básicos independentes](#6-caminhos-básicos-independentes)
7. [Matriz de casos de teste e resultados](#7-matriz-de-casos-de-teste-e-resultados)
8. [Correções e comparação antes/depois](#8-correções-e-comparação-antesdepois)
9. [Limitações](#9-limitações)
10. [Conclusão e referências](#10-conclusão-e-referências)

---

## 1. Introdução e cenário

Este repositório contém a análise de caixa branca do código-base do **Cenário 1 — autenticação com JDBC**: a classe `AutenticacaoLegada`, com os métodos `abrirConexao()` e `autenticar(String usuario, String senha)`.

O trabalho foi feito em quatro etapas:

1. inspeção estática do código original, registrada na planilha `PLANO_DE_TESTE.xlsx`;
2. modelagem do fluxo de controle dos dois métodos, cálculo de V(G) e definição dos caminhos básicos;
3. criação de uma versão revisada e de testes automatizados executados sobre as duas versões;
4. organização do repositório e deste relatório.

Grafo, V(G) e caminhos foram calculados sobre o **código original**, antes de qualquer correção.

### Estrutura do repositório

```text
atividade-caixa-branca/
├── original/
│   └── AutenticacaoLegada.java        # código-base sem alterações
├── revisado/
│   ├── src/autenticacao/              # versão revisada
│   │   ├── Autenticacao.java
│   │   ├── ConfiguracaoBanco.java
│   │   ├── FabricaConexao.java
│   │   ├── FalhaAcessoBancoException.java
│   │   └── HashSenha.java
│   └── schema.sql                     # tabela esperada pela versão revisada
├── testes/
│   ├── comum/RastreadorRecursos.java  # conta recursos JDBC abertos/fechados
│   ├── original/                      # testes sobre o código original
│   ├── revisado/                      # testes sobre o código revisado
│   ├── executar-testes.sh             # Linux / macOS / Git Bash
│   └── executar-testes.ps1            # Windows PowerShell
├── diagramas/                         # grafos em .dot (fonte) e .png
├── evidencias/                        # saídas dos testes (.txt) e capturas (.png)
├── lib/                               # JUnit 5 e H2 (para rodar sem internet)
├── PLANO_DE_TESTE.xlsx                # aba CAIXA BRANCA (ESTÁTICO) preenchida
└── README.md
```

---

## 2. Como executar

**Requisito:** JDK 17 ou superior. As bibliotecas de teste já estão na pasta `lib/`, não é preciso Maven, Gradle nem internet.

| Biblioteca | Versão | Uso |
|---|---|---|
| JUnit Platform Console Standalone (JUnit 5) | 1.9.1 | execução dos testes |
| H2 Database | 2.2.220 | banco em memória, no modo de compatibilidade MySQL |

Na raiz do repositório:

```powershell
# Windows (PowerShell)
powershell -ExecutionPolicy Bypass -File testes\executar-testes.ps1
```

```bash
# Linux, macOS ou Git Bash
./testes/executar-testes.sh
```

O script compila as duas versões, roda as duas suítes e grava a saída em `evidencias/saida-testes-original.txt` e `evidencias/saida-testes-revisado.txt`.

### O que é realmente executado

Nenhum servidor MySQL é usado. O que roda de fato é:

- **Original:** a classe `AutenticacaoLegada` é compilada **sem nenhuma alteração**. Nos testes, um driver JDBC próprio (`DriverMySqlSimulado`) é registrado no `DriverManager` e responde à URL fixa `jdbc:mysql://localhost:3306/loja...`, repassando a conexão para um banco H2 em memória. As consultas, inclusive as de SQL injection, são executadas por um motor SQL real.
- **Revisado:** a classe `Autenticacao` recebe uma `FabricaConexao`. Nos testes ela aponta para um H2 em memória ou para um dublê que simula o banco fora do ar.

### Usar a versão revisada com um MySQL real

1. Criar a tabela de `revisado/schema.sql` e um usuário de banco só com `SELECT` nela.
2. Definir as variáveis de ambiente `AUTH_DB_URL`, `AUTH_DB_USUARIO` e `AUTH_DB_SENHA`.
3. Incluir o driver `mysql-connector-j` no classpath e usar `new Autenticacao()`.

---

## 3. Análise estática

A inspeção completa está na aba **CAIXA BRANCA (ESTÁTICO)** da planilha [`PLANO_DE_TESTE.xlsx`](PLANO_DE_TESTE.xlsx). As colunas do modelo (ID, item, status, artefato com erro, correções) foram mantidas. As colunas pedidas no enunciado foram acrescentadas à direita: descrição da ocorrência, categoria, severidade, justificativa da severidade, risco, casos de teste relacionados e se o item foi corrigido na versão revisada. Linhas em vermelho indicam problema encontrado; linhas em azul indicam verificação sem problema, seguindo as cores do modelo.

Critério de severidade usado:

| Severidade | Critério |
|---|---|
| Crítica | permite acesso indevido ou comprometimento do banco sem precisar de credencial válida |
| Alta | causa indisponibilidade, perda de dados ou esconde falhas reais |
| Média | dificulta diagnóstico, manutenção ou teste, ou agrava outro problema |
| Baixa | afeta legibilidade ou documentação, sem efeito em execução |

Resumo dos 19 itens:

| ID | Verificação | Local | Categoria | Severidade | Revisado |
|---|---|---|---|---|---|
| 1 | O código está documentado conforme os padrões da empresa? (NÃO) | AutenticacaoLegada — linhas 6, 11, 22 e 39 | Documentação | Baixa | Sim |
| 2 | Os arquivos e classes estão com a nomenclatura significativa? (SIM) | Classe AutenticacaoLegada; métodos abrirConexao, autenticar, getUltimoUsuario | Nomenclatura | Baixa | Sim |
| 3 | As variáveis e as constantes estão com nomenclatura significativa? (SIM) | Linhas 8, 9, 14 e 24 | Nomenclatura / Legibilidade | Baixa | Sim |
| 4 | Existe algum loop sem condição de parada? (NÃO) | — | Lógica | Não se aplica | — |
| 5 | Existe algum NullPointer não tratado? (SIM) | autenticar() — linhas 23 e 27 | Tratamento de erros / Validação | Alta | Sim |
| 6 | Existe alguma variável não inicializada? (NÃO) | Linhas 8, 9 e 12 | Estado | Baixa | Sim |
| 7 | O código obedece a arquitetura definida para o sistema? (NÃO) | Classe inteira; abrirConexao() público (linha 11) | Organização / Responsabilidades | Média | Sim |
| 8 | Foi realizado o tratamento de exceções? (NÃO) | abrirConexao() linhas 16–18; autenticar() linhas 33–35 | Tratamento de exceções | Alta | Sim |
| 9 | As consultas SQL usam parâmetros em vez de concatenação? (NÃO) | autenticar() — linhas 24–25 e 27–28 | Segurança — SQL injection (CWE-89) | Crítica | Sim |
| 10 | Há credenciais ou segredos escritos no código-fonte? (SIM) | abrirConexao() — linha 14 | Segurança — credencial embutida (CWE-798) | Crítica | Sim |
| 11 | O estado dos atributos é consistente entre chamadas? (NÃO) | autenticar() — linhas 9, 29–31 e 36 | Falha lógica / Estado | Crítica | Sim |
| 12 | As senhas são armazenadas e comparadas de forma segura? (NÃO) | autenticar() — linhas 24–25 | Segurança — senha em texto puro (CWE-256) | Alta | Sim |
| 13 | Conexões, statements e result sets são fechados após o uso? (NÃO) | autenticar() — linhas 23, 27 e 28 | Recursos externos | Alta | Sim |
| 14 | As entradas são validadas antes do uso? (NÃO) | autenticar(String usuario, String senha) — linha 22 | Validação de entrada / Condições de borda | Média | Sim |
| 15 | Os retornos distinguem os resultados possíveis? (NÃO) | autenticar() linha 36; abrirConexao() linha 19 | Retornos / Contrato do método | Média | Sim |
| 16 | As exceções capturadas são específicas? (NÃO) | Linhas 16 e 33 | Boas práticas | Média | Sim |
| 17 | A classe pode ser usada com segurança por várias threads? (NÃO) | Atributos ultimoUsuario e autenticado — linhas 8–9 | Boas práticas / Concorrência | Média | Parcial |
| 18 | Há registro (log) de falhas e controle de tentativas? (NÃO) | Linhas 16–18 e 33–35 | Segurança / Auditoria | Média | Parcial |
| 19 | Há redundância ou uso ineficiente de recursos? (SIM) | abrirConexao() linha 15; autenticar() linha 23 | Desempenho / Redundância | Baixa | Parcial |

### Discussão dos pontos principais

**Documentação, nomenclatura e responsabilidades.** Os nomes são claros, mas só a classe tem comentário, e ele apenas diz que o código é problemático. Nenhum método informa que `abrirConexao()` pode devolver `null`, o que é justamente a origem do defeito do item 5. A classe concentra credenciais, conexão, montagem de SQL, estado de sessão e regra de autenticação, e `abrirConexao()` é público. Isso impede testar `autenticar()` sem um MySQL real.

**Validação, estado e retornos.** `autenticar()` aceita `null` e texto vazio sem verificação: `null` vira a palavra `'null'` dentro do SQL. O atributo `autenticado` só recebe `true` (linha 31) e nunca volta a `false`. Depois de um login válido, a mesma instância aceita qualquer senha, o que foi confirmado no CT06. O retorno `false` cobre quatro situações diferentes (senha errada, usuário inexistente, banco fora do ar e SQL inválido), e o chamador não tem como diferenciá-las.

**Recursos externos e exceções.** `Connection`, `Statement` e `ResultSet` nunca são fechados: cada chamada deixa três recursos abertos, contados no CT13. Os dois `catch (Exception e)` estão vazios. Quando o banco cai, `abrirConexao()` devolve `null`, `conexao.createStatement()` lança `NullPointerException` na linha 27, e o segundo `catch` descarta o erro. O resultado é um `false` silencioso.

**Segurança.** O SQL é montado por concatenação (linhas 24–25). Com o usuário `ana' -- ` a verificação de senha vira comentário; com a senha `' OR '1'='1` a condição fica sempre verdadeira. Os dois casos autenticaram nos testes (CT07 e CT08). A URL da linha 14 traz `user=root&password=123`, ou seja, o superusuário do banco com senha trivial dentro do código. A comparação `senha = '...'` no SQL exige que as senhas fiquem em texto puro na tabela.

**Observação sobre o item 9 e o item 5.** Os dois defeitos se combinam: um usuário legítimo cujo login tem apóstrofo (`o'neil`) quebra o SQL, a `SQLException` é engolida e ele nunca consegue entrar (CT09).

---

## 4. Grafos de fluxo de controle

### Convenções adotadas

- Cada nó representa um comando ou bloco sequencial; o número da linha do código original aparece no nó.
- Nós de **entrada** e **saída** foram representados explicitamente.
- Losangos são nós de decisão: o `if` e as chamadas que podem desviar para um `catch`.
- Arestas tracejadas em vermelho são **arestas excepcionais** (desvio para o `catch`).
- Não há `while`, `for`, `switch` nem `break` nos dois métodos. Cada método tem um único `return`, que aparece como nó próprio antes da saída.

### Exceções modeladas

| Método | Nó de origem | Exceção | Quando ocorre | Aresta |
|---|---|---|---|---|
| `abrirConexao()` | 4 — `getConnection` (linha 15) | `SQLException` | banco fora do ar, driver ausente, credencial recusada | e5 |
| `autenticar()` | 4 — `createStatement` (linha 27) | `NullPointerException` ou `SQLException` | `conexao` é `null` porque `abrirConexao()` falhou | e5 |
| `autenticar()` | 5 — `executeQuery` (linha 28) | `SQLException` | SQL inválido, por exemplo login com apóstrofo | e7 |

As duas exceções da linha 27 foram agrupadas em uma única aresta porque saem do mesmo nó e chegam ao mesmo `catch`.

**Não modeladas:** `SQLException` em `resultado.next()` (linha 29) e em `getString("nome")` (linha 30). Elas só ocorrem se a conexão cair no meio da leitura de uma consulta já executada, e levariam ao mesmo nó 8 com o mesmo efeito da aresta e7. Se fossem incluídas, o grafo de `autenticar()` ganharia duas arestas e V(G) passaria de 4 para 6. Também não foram modelados erros da JVM (`OutOfMemoryError` e similares).

**Interação entre os métodos.** `autenticar()` chama `abrirConexao()` no nó 2. Como `abrirConexao()` engole a própria exceção, a falha não aparece no nó 2: ela só se manifesta dois nós depois, na aresta e5 de `autenticar()`, como `NullPointerException`. Por isso o caminho AC-C2 de `abrirConexao()` sempre leva ao caminho AU-C3 de `autenticar()`.

### Grafo 1 — `abrirConexao()`

![Grafo de fluxo de controle de abrirConexao](diagramas/grafo-abrirConexao.png)

| Nó | Linha(s) | Conteúdo |
|---|---|---|
| 1 | 11 | entrada |
| 2 | 12 | `conexao = null` |
| 3 | 14 | monta a URL com usuário e senha fixos |
| 4 | 15 | `DriverManager.getConnection(url)` (decisão: sucesso ou exceção) |
| 5 | 16–17 | `catch (Exception e)` vazio |
| 6 | 19 | `return conexao` |
| 7 | — | saída |

| Aresta | De → para | Condição |
|---|---|---|
| e1 | 1 → 2 | — |
| e2 | 2 → 3 | — |
| e3 | 3 → 4 | — |
| e4 | 4 → 6 | conexão obtida |
| e5 | 4 → 5 | `SQLException` |
| e6 | 5 → 6 | `conexao` continua `null` |
| e7 | 6 → 7 | — |

### Grafo 2 — `autenticar(usuario, senha)`

![Grafo de fluxo de controle de autenticar](diagramas/grafo-autenticar.png)

| Nó | Linha(s) | Conteúdo |
|---|---|---|
| 1 | 22 | entrada |
| 2 | 23 | `conexao = abrirConexao()` (pode retornar `null`) |
| 3 | 24–25 | monta o SQL concatenando `usuario` e `senha` |
| 4 | 27 | `conexao.createStatement()` (decisão: sucesso ou exceção) |
| 5 | 28 | `comando.executeQuery(sql)` (decisão: sucesso ou exceção) |
| 6 | 29 | `if (resultado.next())` |
| 7 | 30–31 | `ultimoUsuario = nome`; `autenticado = true` |
| 8 | 33–34 | `catch (Exception e)` vazio |
| 9 | 36 | `return autenticado` |
| 10 | — | saída |

| Aresta | De → para | Condição |
|---|---|---|
| e1 | 1 → 2 | — |
| e2 | 2 → 3 | — |
| e3 | 3 → 4 | — |
| e4 | 4 → 5 | `Statement` criado |
| e5 | 4 → 8 | `NullPointerException` (conexão nula) ou `SQLException` |
| e6 | 5 → 6 | consulta executada |
| e7 | 5 → 8 | `SQLException` (SQL inválido) |
| e8 | 6 → 7 | `next()` = `true` |
| e9 | 6 → 9 | `next()` = `false` |
| e10 | 7 → 9 | — |
| e11 | 8 → 9 | — |
| e12 | 9 → 10 | — |

Os arquivos-fonte dos grafos estão em `diagramas/*.dot` (Graphviz). Para gerar as imagens novamente: `dot -Tpng diagramas/grafo-autenticar.dot -o diagramas/grafo-autenticar.png`.

---

## 5. Complexidade ciclomática

Fórmula: **V(G) = E − N + 2P**, com P = 1 porque cada método forma um único componente conectado.

| Método | N (nós) | E (arestas) | P | V(G) = E − N + 2P |
|---|---|---|---|---|
| `abrirConexao()` | 7 | 7 | 1 | 7 − 7 + 2 = **2** |
| `autenticar()` | 10 | 12 | 1 | 12 − 10 + 2 = **4** |

### Verificação por decisões

V(G) = número de nós de decisão + 1. Cada ponto que pode desviar para o `catch` conta como uma decisão binária (segue normalmente ou desvia).

| Método | Decisões | Cálculo |
|---|---|---|
| `abrirConexao()` | nó 4 (`getConnection`: sucesso / exceção) | 1 + 1 = **2** |
| `autenticar()` | nó 4 (`createStatement`), nó 5 (`executeQuery`), nó 6 (`if`) | 3 + 1 = **4** |

### Verificação por regiões

Como os grafos são planares, o número de regiões (incluindo a externa) é igual a V(G).

| Método | Regiões internas | Região externa | Total |
|---|---|---|---|
| `abrirConexao()` | R1: 4 → 5 → 6 e 4 → 6 | 1 | **2** |
| `autenticar()` | R1: 4 → 5 → 8 e 4 → 8; R2: 5 → 6 → 9 e 5 → 8 → 9; R3: 6 → 7 → 9 e 6 → 9 | 1 | **4** |

Os três métodos de cálculo dão o mesmo resultado nos dois grafos.

**Sobre `switch` e exceções.** Não há `switch` no código. Se houvesse, a convenção seria contar cada `case` (incluindo `default`) como uma saída do nó de decisão, ou seja, `switch` com k saídas soma k − 1 a V(G). Para exceções, a convenção foi contar apenas os desvios modelados na seção 4; uma chamada que pode lançar exceção vira nó de decisão só quando o desvio foi modelado.

---

## 6. Caminhos básicos independentes

O conjunto tem exatamente V(G) caminhos por método. Cada caminho acrescenta pelo menos uma aresta que os anteriores não percorrem, o que garante a independência linear. Não há laços, então não existe o problema de enumerar iterações.

### `abrirConexao()` — V(G) = 2

| Caminho | Nós | Aresta nova | Condição de execução | Resultado | Testes |
|---|---|---|---|---|---|
| AC-C1 | 1 → 2 → 3 → 4 → 6 → 7 | e4 | banco acessível e driver disponível | retorna a conexão | CT01 |
| AC-C2 | 1 → 2 → 3 → 4 → 5 → 6 → 7 | e5, e6 | `getConnection` lança `SQLException` | retorna `null` sem aviso | CT02 |

### `autenticar(usuario, senha)` — V(G) = 4

| Caminho | Nós | Aresta nova | Condição de execução | Resultado | Testes |
|---|---|---|---|---|---|
| AU-C1 | 1 → 2 → 3 → 4 → 5 → 6 → 9 → 10 | caminho base | conexão ok, SQL válido, nenhuma linha encontrada | retorna o valor **atual** de `autenticado` (false numa instância nova, true se já houve sucesso antes) | CT04, CT05, CT06 (2ª chamada), CT11, CT12, CT14 (2ª chamada) |
| AU-C2 | 1 → 2 → 3 → 4 → 5 → 6 → 7 → 9 → 10 | e8, e10 | conexão ok, SQL válido, ao menos uma linha encontrada (credencial correta **ou** injeção) | retorna `true` e grava o nome | CT03, CT07, CT08, CT13 |
| AU-C3 | 1 → 2 → 3 → 4 → 8 → 9 → 10 | e5, e11 | `abrirConexao()` devolveu `null` (passou por AC-C2) | `NullPointerException` engolida; retorna `autenticado` | CT10 |
| AU-C4 | 1 → 2 → 3 → 4 → 5 → 8 → 9 → 10 | e7 | conexão ok, mas o SQL montado é inválido (apóstrofo na entrada) | `SQLException` engolida; retorna `autenticado` | CT09 |

Os caminhos AU-C1, AU-C3 e AU-C4 terminam devolvendo o atributo `autenticado`, e não um valor calculado na chamada. É por isso que o defeito de estado (item 11) aparece em três dos quatro caminhos.

---

## 7. Matriz de casos de teste e resultados

Os mesmos casos CT01 a CT14 foram executados sobre as duas versões, com o mesmo resultado esperado. CT15 a CT17 testam partes que só existem na versão revisada.

**Dados de teste** (banco H2 em memória, recriado antes de cada teste):

| usuario | senha | nome |
|---|---|---|
| `ana` | `senha123` | Ana Souza |
| `o'neil` | `abc@2026` | Pedro O'Neil |

Na versão revisada a tabela guarda hash e salt no lugar da senha.

| ID | Método | Caminho(s) no original | Tipo | Entrada | Pré-condição | Resultado esperado | Observado no original | Observado no revisado |
|---|---|---|---|---|---|---|---|---|
| CT01 | abrirConexao | AC-C1 | normal | — | banco disponível | conexão aberta, não nula | passou | passou |
| CT02 | abrirConexao | AC-C2 | erro | — | banco indisponível | falha sinalizada por exceção | **falhou**: retornou `null` sem exceção | passou: `FalhaAcessoBancoException` com a `SQLException` como causa |
| CT03 | autenticar | AU-C2 | normal | `ana` / `senha123` | usuário cadastrado | `true`; nome `Ana Souza` | passou | passou |
| CT04 | autenticar | AU-C1 | inválida | `ana` / `errada` | instância nova | `false` | passou | passou |
| CT05 | autenticar | AU-C1 | inválida | `carlos` / `senha123` | usuário não cadastrado | `false` | passou | passou |
| CT06 | autenticar | AU-C2, depois AU-C1 | estado | `ana`/`senha123`, depois `ana`/`errada` | mesma instância | 2ª chamada retorna `false` | **falhou**: retornou `true` | passou |
| CT07 | autenticar | AU-C2 | segurança | `ana' -- ` / `qualquer` | usuário `ana` existe | `false` | **falhou**: retornou `true` | passou |
| CT08 | autenticar | AU-C2 | segurança | `ana` / `' OR '1'='1` | usuário `ana` existe | `false` | **falhou**: retornou `true` | passou |
| CT09 | autenticar | AU-C4 | limite | `o'neil` / `abc@2026` | usuário com apóstrofo cadastrado | `true`; nome `Pedro O'Neil` | **falhou**: retornou `false` (SQL quebrado, exceção engolida) | passou |
| CT10 | autenticar | AU-C3 (via AC-C2) | erro | `ana` / `senha123` | banco indisponível | falha sinalizada por exceção | **falhou**: retornou `false` sem exceção | passou: `FalhaAcessoBancoException` |
| CT11 | autenticar | AU-C1 | limite | `""` / `""` e `"   "` / `senha123` | — | `IllegalArgumentException`, sem abrir conexão | **falhou**: consultou o banco e retornou `false` | passou; 0 conexões abertas |
| CT12 | autenticar | AU-C1 | inválida | `null` / `senha123` e `ana` / `null` | — | `IllegalArgumentException` | **falhou**: consultou com o texto `'null'` | passou |
| CT13 | autenticar | AU-C2 | recursos | `ana` / `senha123` | contador de recursos zerado | 0 recursos abertos após a chamada | **falhou**: 3 recursos abertos | passou: 9 abertos e 9 fechados em 3 chamadas |
| CT14 | autenticar | AU-C2, depois AU-C1 | estado | `ana`/`senha123`, depois `carlos`/`errada` | mesma instância | `getUltimoUsuario()` vazio | **falhou**: devolveu `Ana Souza` | passou |
| CT15 | ConfiguracaoBanco | — | configuração | variáveis simuladas; depois nenhuma | — | lê os valores; sem variáveis lança `IllegalStateException`; `toString()` não mostra a senha | não se aplica | passou |
| CT16 | HashSenha | — | segurança | `senha123`, `senha124` | — | só a senha correta confere; salts diferentes geram hashes diferentes | não se aplica | passou |
| CT17 | autenticar (revisado) | desvio para `catch` | erro | `ana` / `senha123` | tabela removida | `FalhaAcessoBancoException`; conexão fechada mesmo com erro | não se aplica | passou |

**Totais:** original — 4 passaram, 10 falharam; revisado — 17 passaram, 0 falharam.

As falhas do original são esperadas. Cada uma demonstra um defeito da análise estática, e a mensagem de cada asserção explica o motivo técnico (por exemplo: *"a consulta concatenada ignorou a verificação de senha"*).

### Evidências

Saída completa (com os rastros de pilha das falhas):

- [`evidencias/saida-testes-original.txt`](evidencias/saida-testes-original.txt)
- [`evidencias/saida-testes-revisado.txt`](evidencias/saida-testes-revisado.txt)

Execução sobre o código original:

![Testes sobre o código original](evidencias/testes-original.png)

Execução sobre o código revisado:

![Testes sobre o código revisado](evidencias/testes-revisado.png)

### Caminhos que dependem de condições externas

| Caminho | Condição difícil de induzir | Estratégia usada |
|---|---|---|
| AC-C2 / AU-C3 | banco fora do ar | **Original:** o driver de teste é removido do `DriverManager`, que passa a lançar `SQLException` ("No suitable driver"). **Revisado:** dublê do tipo *stub* de `FabricaConexao` que sempre lança `SQLException`. |
| AU-C4 | erro de SQL em `executeQuery` | **Original:** entrada com apóstrofo, que quebra o SQL concatenado. **Revisado:** a entrada não quebra mais o SQL, então a tabela é removida antes da chamada (CT17). |
| exceções em `next()` / `getString()` | queda da conexão no meio da leitura | Não executado. Seria possível com um *mock* de `ResultSet` (por exemplo, um `Proxy` que lança `SQLException` em `next()`). |
| vazamento de recursos | recursos não fechados não geram erro imediato | *Spy* (`RastreadorRecursos`): envolve `Connection`, `Statement` e `ResultSet` em proxies que contam aberturas e fechamentos. |
| banco MySQL | exigiria servidor instalado | *Fake*: H2 em memória no modo MySQL, alcançado pela URL original por meio do `DriverMySqlSimulado`. |

Não foi usada biblioteca de mocks (como Mockito). Os dublês foram escritos com `java.lang.reflect.Proxy` e expressões lambda, para manter o projeto sem dependências além do JUnit e do H2.

---

## 8. Correções e comparação antes/depois

O original está preservado em `original/`. A versão revisada fica em `revisado/src/autenticacao/`, comentada com JavaDoc.

### Correções implementadas

| Problema (item da planilha) | Correção | Teste que comprova |
|---|---|---|
| SQL injection (9) | `PreparedStatement` com parâmetro; a consulta busca só pelo login | CT07, CT08, CT09 |
| Credencial embutida e uso de root (10) | `ConfiguracaoBanco` lê `AUTH_DB_URL`, `AUTH_DB_USUARIO` e `AUTH_DB_SENHA`; `schema.sql` sugere usuário só com `SELECT` | CT15 |
| Estado que vaza entre chamadas (11) | `autenticado` e `ultimoUsuario` reiniciados no início de cada chamada; retorno calculado na própria chamada | CT06, CT14 |
| Senha em texto puro (12) | `HashSenha`: PBKDF2-HMAC-SHA256, 600 mil iterações, salt de 16 bytes, comparação em tempo constante (`MessageDigest.isEqual`) | CT16 |
| Recursos não fechados (13) | try-with-resources em `Connection`, `PreparedStatement` e `ResultSet` | CT13, CT17 |
| `catch` vazio e genérico (8, 16) | só `SQLException` é capturada, e é relançada como `FalhaAcessoBancoException` com a causa original | CT02, CT10, CT17 |
| `null` como retorno de erro (5, 15) | `abrirConexao()` nunca retorna `null`; `false` significa apenas credencial inválida | CT02, CT10 |
| Falta de validação (14) | `IllegalArgumentException` para usuário nulo/em branco ou senha nula/vazia, antes de abrir conexão | CT11, CT12 |
| Responsabilidades misturadas (7) | conexão em `FabricaConexao` (injetada no construtor), configuração em `ConfiguracaoBanco`, hash em `HashSenha` | CT02, CT10, CT17 |
| Documentação (1) | JavaDoc em todas as classes e métodos públicos, com `@param`, `@return` e `@throws` | — |

A troca para hash exige mudança na tabela (`senha_hash` e `senha_salt` no lugar de `senha`) e migração das senhas existentes. Isso está anotado em `revisado/schema.sql`.

### Trecho principal: antes e depois

Original (linhas 22–37):

```java
public boolean autenticar(String usuario, String senha) {
    Connection conexao = abrirConexao();
    String sql = "SELECT nome FROM usuarios WHERE usuario = '" + usuario
            + "' AND senha = '" + senha + "'";
    try {
        Statement comando = conexao.createStatement();
        ResultSet resultado = comando.executeQuery(sql);
        if (resultado.next()) {
            ultimoUsuario = resultado.getString("nome");
            autenticado = true;
        }
    } catch (Exception e) {
        // Erro ignorado.
    }
    return autenticado;
}
```

Revisado:

```java
public boolean autenticar(String usuario, String senha) {
    validarEntrada(usuario, senha);

    autenticado = false;
    ultimoUsuario = "";

    try (Connection conexao = abrirConexao();
         PreparedStatement comando = conexao.prepareStatement(SQL_BUSCA_USUARIO)) {

        comando.setString(1, usuario);

        try (ResultSet resultado = comando.executeQuery()) {
            if (!resultado.next()) {
                return false; // usuário não cadastrado
            }
            String hash = resultado.getString("senha_hash");
            String salt = resultado.getString("senha_salt");
            if (!HashSenha.confere(senha, salt, hash)) {
                return false; // senha incorreta
            }
            ultimoUsuario = resultado.getString("nome");
            autenticado = true;
            return true;
        }
    } catch (SQLException e) {
        throw new FalhaAcessoBancoException("Erro ao consultar o usuário no banco de dados.", e);
    }
}
```

### Comparação

| Aspecto | Original | Revisado |
|---|---|---|
| Segurança | SQL injection explorável pelo login; senha do root no código; senhas em texto puro | consulta parametrizada; credenciais fora do código; senha guardada como hash com salt |
| Confiabilidade | estado de uma tentativa vaza para a próxima; 3 recursos abertos por chamada | estado reiniciado a cada chamada; todos os recursos fechados, inclusive com erro |
| Tratamento de erros | dois `catch` vazios; banco fora do ar vira `false` | só `SQLException` é tratada e relançada com a causa; `false` só para credencial inválida |
| Legibilidade | regra, conexão e configuração na mesma classe; sem JavaDoc | uma responsabilidade por classe; JavaDoc completo; SQL em constante |
| Testabilidade | só testável trocando o driver JDBC global | conexão injetada pelo construtor, o que permite usar dublês diretamente |

### Complexidade ciclomática da versão revisada

A estrutura de controle mudou, e o enunciado não exige manter o mesmo V(G). Com as mesmas convenções da seção 4 (cada desvio para exceção modelado conta como decisão):

| Método | Decisões | V(G) original | V(G) revisado |
|---|---|---|---|
| `abrirConexao()` | `fabricaConexao.abrir()`: sucesso ou `SQLException` → `throw` | 2 | **2** |
| `autenticar()` | validação lança exceção; `abrirConexao()` lança exceção; `SQLException` em `prepareStatement`/`executeQuery`; `if (!resultado.next())`; `if (!HashSenha.confere(...))` | 4 | **6** |
| `validarEntrada()` (novo, privado) | um `if` com quatro condições ligadas por `\|\|` | — | 2 pelo grafo (5 contando cada condição) |

Os desvios implícitos que o compilador gera para o fechamento automático do try-with-resources não foram contados.

O V(G) de `autenticar()` aumentou de 4 para 6. Cada desvio novo corresponde a um caso que antes era ignorado e agora é tratado de forma explícita: entrada inválida, banco indisponível, usuário inexistente e senha incorreta passaram a ter saídas separadas. O código ficou mais seguro e mais fácil de ler, mesmo com complexidade maior, o que confirma a observação do enunciado de que melhorar o código não significa necessariamente reduzir V(G).

---

## 9. Limitações

- **H2 no lugar do MySQL.** O H2 roda no modo de compatibilidade MySQL, mas não é idêntico. As injeções testadas (`--` seguido de espaço e `' OR '1'='1`) funcionam igual no MySQL. Outras diferenças de dialeto não foram avaliadas.
- **Exceções durante a leitura do resultado** (`next()` e `getString()`) não foram modeladas no grafo nem testadas.
- **Enumeração de usuários por tempo de resposta.** Na versão revisada, um login inexistente responde mais rápido que uma senha errada, porque o hash só é calculado quando o usuário existe. A correção seria calcular um hash fictício nesse caso.
- **Força bruta.** Não há limite de tentativas nem registro de falhas (itens 17 e 18 da planilha, marcados como corrigidos parcialmente).
- **Concorrência.** A versão revisada ainda guarda estado na instância. Está documentado que deve ser usada uma instância por sessão; a solução definitiva seria retornar um objeto de resultado, mas isso mudaria a interface do método.
- **Pool de conexões.** Continua sendo aberta uma conexão por tentativa. A `FabricaConexao` permite trocar por um `DataSource` com pool sem alterar a regra de negócio.
- **Bibliotecas.** JUnit 1.9.1 e H2 2.2.220 foram incluídos na pasta `lib/` para que os testes rodem sem acesso à internet.

---

## 10. Conclusão e referências

A análise estática levantou 19 itens, dos quais três críticos: SQL injection, credencial do root no código e o atributo `autenticado`, que nunca volta a `false`. Os testes confirmaram esses problemas executando o código original sem alterações contra um motor SQL real: 10 dos 14 casos falharam, cada um por um defeito identificado na planilha.

Os grafos mostraram V(G) = 2 para `abrirConexao()` e V(G) = 4 para `autenticar()`, e os quatro caminhos básicos de `autenticar()` foram cobertos por testes. A análise dos caminhos também explicou por que o defeito de estado aparece em quase todas as execuções: três dos quatro caminhos devolvem o atributo em vez de um valor calculado na chamada.

A versão revisada passou nos 17 testes, incluindo os 14 casos aplicados ao original. A complexidade de `autenticar()` subiu de 4 para 6, porque situações que antes eram ignoradas passaram a ter tratamento próprio.

### Referências

- MCCABE, T. J. A Complexity Measure. *IEEE Transactions on Software Engineering*, v. SE-2, n. 4, p. 308–320, 1976.
- PRESSMAN, R. S.; MAXIM, B. R. *Engenharia de Software: uma abordagem profissional*. 8. ed. Porto Alegre: AMGH, 2016.
- OWASP. *SQL Injection Prevention Cheat Sheet*. https://cheatsheetseries.owasp.org/cheatsheets/SQL_Injection_Prevention_Cheat_Sheet.html
- OWASP. *Password Storage Cheat Sheet*. https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html
- MITRE. CWE-89 (SQL Injection), CWE-256 (Plaintext Storage of a Password), CWE-798 (Use of Hard-coded Credentials). https://cwe.mitre.org
