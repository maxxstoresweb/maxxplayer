# Guia de Contribuição — MAXX PLAYERS Android

## Padrão de Commits

Os commits devem ser organizados **por módulo ou tela** e incluir **data e hora** no título para rastreabilidade:

```text
<tipo>(<escopo>): [AAAA-MM-DD HH:MM -0300] Descrição clara da alteração
```

### Exemplos
- `feat(screen-details): [2026-12-09 18:30 -0300] Adiciona preview sincronizado na DetailsScreen`
- `fix(player-vlc): [2026-12-09 18:30 -0300] Corrige troca de faixa de áudio em streams TS`
- `docs(reversa): [2026-12-09 18:30 -0300] Atualiza diário técnico e registro de bugs`

### Tipos aceitos
- `feat`: nova funcionalidade ou melhoria em tela/módulo
- `fix`: correção de bug
- `build`: Gradle, dependências, wrapper ou `jniLibs`
- `test`: testes unitários (`test/`) ou instrumentados (`androidTest/`)
- `docs`: documentação (`README.md`, `docs/`, diários, bugs)
- `chore`: limpeza de repositório, `.gitignore`, scripts

---

## Como Rodar Testes e Validações

```bash
# Testes unitários
./gradlew testDevSmartMxqDebugUnitTest

# Build de verificação
./gradlew assembleDevSmartMxqDebug
```

---

## Diários Técnicos e Registro de Bugs

Sempre que houver alterações documentadas no fluxo Reversa (`.reversa/technical-diary/` e `_reversa_bugs/`), utilize o script de sincronização:

```bash
./scripts/sync_diaries_and_bugs.sh
```
