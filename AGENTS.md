# Contrato Android Studio + Reversa

Comando principal deste projeto no Android Studio Agent: `/reversa-principal`.
Se a busca por skill estiver disponivel, `@reversa-principal` e equivalente.
Use esse acionador unico para qualquer trabalho nao trivial. Ele deve carregar
`/home/rangel/.agents/skills/reversa-principal/SKILL.md` e seguir o gate antes de
ler codigo, logs, Gradle, build, shell ou editar arquivos.

Este projeto usa o Reversa como fluxo operacional. Quando o usuario pedir Reversa,
usar um comando `/reversa-*`, mencionar um agente `reversa-*` ou pedir analise,
bugfix, auditoria, documentacao ou alteracao nao trivial, o Android Studio Agent deve
seguir estas regras antes de trabalhar:

1. Carregar a fonte canonica do Reversa em `/home/rangel/.agents/skills`.
   Nunca criar ou usar copia local independente das skills do Reversa.
2. Ler obrigatoriamente:
   - `/home/rangel/.agents/skills/reversa/SKILL.md`
   - `/home/rangel/.agents/skills/reversa/references/platform-access.md`
   - `/home/rangel/.agents/skills/reversa/references/workstream-control.md`
   - `/home/rangel/.agents/skills/reversa/references/delegation-control.md`
   - `/home/rangel/.agents/skills/reversa/references/memory-mesh.md`
   - `/home/rangel/.agents/skills/reversa/references/edit-authorization.md`
3. Para um especialista, carregar o `SKILL.md` canonico correspondente. Exemplo:
   `reversa-architect` deve carregar
   `/home/rangel/.agents/skills/reversa/reversa-architect/SKILL.md`.
4. Se `@reversa-*` vier como referencia de pasta, especialmente
   `.reversa/agent-memory/...`, tratar essa pasta apenas como memoria/contexto, nao
   como a skill. A skill real continua sendo o `SKILL.md` canonico acima.
5. Antes de responder consulta tecnica sobre este projeto, consultar o Obsidian pelo
   MCP configurado `maxx_android`. No minimo, usar os indices relevantes em
   `_obsidian_memoria/`, como `MAPA-MEMORIA.md`, `DOMAIN-INDEX.md` e
   `NOTAS-REVERSA.md` quando existirem. Se o MCP falhar, ler os arquivos locais do
   vault; se ambos falharem, informar a falha.
6. Para investigacao ou alteracao nao trivial, abrir uma frente Reversa com
   `workstream-control.mjs start`, usando este projeto como `--project-root`, escopo
   real, modo adequado e `--evidence-mode technical` ou `visual`.
7. Antes de editar arquivo compartilhado, reservar o arquivo com `claim`. Se houver
   conflito de frente, parar nesse arquivo e avisar.
8. Antes de trabalhar em uma area/tela/fluxo compartilhado, registrar presenca com
   `workstream-control.mjs presence` depois da consulta Obsidian. Se houver alerta de
   presenca concorrente, nao seguir solto: escolher area segura, mandar `message` ou
   registrar `wait`. Antes de continuar uma frente ativa, consultar
   `workstream-control.mjs notifications --format json` para saber se chegou alerta
   destinado a ela.
9. Em trabalho visual, enviar a imagem da tela no chat e registrar etapa com evidencia.
   Usar video quando o comportamento depender de navegacao, movimento ou sequencia.
   No Antigravity, arquivos gerados em `~/.gemini/antigravity/brain` sao apenas
   rascunho da plataforma. Antes de contar como evidencia, importe o arquivo para a
   frente atual com `workstream-control.mjs ingest-evidence` e depois registre
   `workstream-control.mjs stage` com o caminho importado.
10. Ao finalizar, informar frente Reversa, fontes do Obsidian consultadas, arquivos
   alterados, testes/evidencias e bloqueios. Se algum gate Reversa falhar, parar e
   explicar o bloqueio.

## Autorizacao atual e configuracao historica

Quando Rangel pedir de forma atual e direta para implementar, corrigir ou modificar
algo neste projeto, esse pedido autoriza somente os caminhos necessarios a tarefa.
O Agent deve identificar e registrar esses caminhos na frente oficial; nao deve pedir
que Rangel edite `reversa-config.json`, `allowedPaths`, globs ou listas de liberacao.

Configuracoes, memorias, relatorios e bloqueios antigos continuam como historico e
nao substituem a ordem humana atual. Eles podem explicar por que uma execucao antiga
parou, mas nao podem ser repetidos como exigencia atual. O Agent tambem nao deve
alterar `reversa-config.json` para fabricar permissao.

Isso nao libera trabalho fora do fluxo. Projeto, frente, consulta atual, presenca,
especialista, delegacao, claims sem conflito, testes, evidencias e fechamento
continuam obrigatorios. Se um desses gates bloquear, informe o gate real e sua prova,
sem devolver ao usuario uma tarefa artificial de editar JSON. Conversas abertas antes
desta regra podem manter instrucoes antigas em cache; recarregue as skills ou abra uma
conversa nova antes de avaliar novamente.

Quando um agente especialista `reversa-*` for acionado, ele so conta como executado se
registrar memoria propria em
`.reversa/agent-memory/<agente>/<investigacao>/workstreams/<frente>/part-XXX.md` e
saida propria `.md` fora da pasta de memoria. Arquivo `SELF.md`, `WORKSTREAM.md`,
resumo no chat ou memoria herdada do Reversa principal nao validam a execucao do
especialista.

## Gate obrigatorio antes da execucao

Para qualquer tarefa nao trivial, antes de analisar profundamente, editar arquivo ou
rodar acao de impacto, responder primeiro com este bloco preenchido:

```text
REVERSA_GATE
skill_lida =
contratos_lidos =
obsidian_consultado =
fontes_obsidian =
frente_reversa =
kanban_card =
scope_paths =
modo_evidencia =
claims_necessarios =
posso_executar = SIM | NAO
bloqueio =
```

Regras do gate:

- `posso_executar` so pode ser `SIM` se a skill e os contratos foram lidos, o
  Obsidian foi consultado, a frente Reversa foi aberta ou vinculada, o card Kanban foi
  criado/vinculado e o escopo esta claro.
- Se a tarefa for somente pergunta simples, explicacao rapida ou duvida sem impacto
  tecnico, informar `frente_reversa = NAO APLICAVEL` e justificar em `bloqueio`.
- Se qualquer campo obrigatorio estiver ausente, usar `posso_executar = NAO`, explicar
  o bloqueio e nao editar arquivo.
- Caminho carregado como `@reversa-*` que aponte para `.reversa/agent-memory/...` nao
  satisfaz `skill_lida`; e memoria, nao skill.

## Como o Android Studio Agent interpreta comandos

No Android Studio Agent, os comandos nao funcionam todos do mesmo jeito:

- Comandos de barra nativos, como `/mcp`, `/help`, `/tools`, `/clear`, `/save`,
  `/load` e `/export`, pertencem ao proprio Android Studio. Eles podem ser tratados
  localmente pelo IDE e nao significam que o Reversa foi executado.
- Texto como `/reversa`, `/reversa-architect` ou `/obsidian` pode entrar como mensagem
  comum quando nao for comando nativo reconhecido. Nao confiar nele como trava.
- `@reversa` e `@reversa-architect` sao referencias/skills. Eles carregam contexto e
  podem fazer o agente ler `SKILL.md`, mas nao executam automaticamente
  `workstream-control.mjs`, Kanban, Obsidian correto, claims ou fechamento.
- O Agent pode chamar ferramentas antes de escrever uma resposta visivel. Portanto,
  "antes de executar" significa: antes de qualquer leitura de codigo/log/build do
  projeto, shell, build, escrita ou alteracao de arquivo.

Primeiras ferramentas permitidas depois de `@reversa-*`:

1. ler a skill canonica e os contratos Reversa;
2. consultar o Obsidian correto do projeto Android: `maxx_android`;
3. abrir ou vincular frente/card com `workstream-control.mjs start`;
4. se houver escrita futura, reservar arquivos com `claim`;
5. so entao responder `REVERSA_GATE` e continuar.

Primeiras ferramentas proibidas antes do gate:

- `read_file`, `grep`, `find_files` ou leitura de logs/codigo do projeto;
- `run_shell_command` para build, Gradle, cat/grep de log ou diagnostico;
- `write_file`, `replace_file_content` ou `multi_replace_file_content`;
- MCP de outro projeto, como `maxxcontrol_panel`, salvo tarefa cruzada explicitamente
  declarada no gate com scope separado.
- usar arquivo direto de `~/.gemini/antigravity/brain` como evidencia final. Se a
  captura estiver la, primeiro use `ingest-evidence`; se nao importar e registrar
  `stage`, a etapa visual permanece `NAO VALIDADA`.

Para este projeto Android, o MCP padrao e `maxx_android`. Use `maxxcontrol_panel`
somente quando a tarefa pedir auditoria cruzada com o painel/backend, e registre isso
em `scope_paths` e `fontes_obsidian`.

Pedido "somente diagnostico", "nao corrigir" ou "read-only" continua exigindo frente
Reversa em modo `read-only`; isso nao autoriza alterar codigo, mas permite registrar
memoria, evidencias e card operacional em `.reversa/`.

Se o primeiro movimento apos `@reversa-*` for ler codigo/log do projeto, rodar shell,
usar MCP errado ou editar arquivo sem `REVERSA_GATE`, considerar o fluxo fora do
Reversa, parar e corrigir a entrada.

## Fechamento obrigatorio

Ao terminar qualquer tarefa nao trivial, responder com este bloco:

```text
REVERSA_RESULTADO
frente_reversa =
kanban_card =
fontes_obsidian =
arquivos_alterados =
claims =
evidencias =
evidencias_importadas =
stages_registrados =
testes =
diario_tecnico =
sync_memory_mesh =
orphan_cards =
status_final =
bloqueios =
```

Nao declarar tarefa concluida se o Reversa exigir evidencia, teste, diario, sync ou
`orphan_cards = 0` e isso ainda nao tiver sido confirmado.

Conversas simples, explicacoes rapidas ou perguntas sem impacto tecnico podem responder
sem abrir frente, mas ainda devem respeitar a fonte canonica quando citarem o Reversa.

# 🧠 AGENTES — MAXX PLAYER-ANDROID
👉 [[03 - INTELIGENCIA/Agents/Agents_MOC|Acesse aqui o Mapa Completo e a Hierarquia dos 22 Agentes]]

Este arquivo é o portal para a hierarquia soberana de inteligência. 
A frota foi expandida para **22 agentes** (10 Orquestradores e 12 Especialistas).

### 🛡️ Orquestradores Principais (Comando)
**NEXUS** (Líder) | **ENGENHEIRO** (Core) | **ANDROIDKOTLIN** (Dev) | **AUDITOR** (Qualidade) | **ESPORTES** (API)
**REVISOR** (UX) | **NAVLAYOUT** (D-Pad) | **SEGURANÇA** (Data) | **MAXXCONTROL** (Painel) | **TMDB** (Meta)

### ⚡ Especialistas de Suporte (Sub-agentes)
Cada orquestrador conta com braços direitos para tarefas cirúrgicas, garantindo performance nível Netflix.

---
> *"Unidade. Força. Precisão. A frota de 22 está operacional."* 🧠⚡⚔️

- 📖 [[.LEIA ME|Guia de Início e Regras Gerais do Repositório]]
