# Registro de Bugs (Reversa Bugs)

> Gerado pelo Reversa em 2026-10-16. Este arquivo é o contrato do registro de bugs deste projeto.
> Source of truth: cada `<contexto>/bugs/<ID>/bug.md`. Tudo em `generated/` é projeção regenerável.

## Configuração do projeto

```yaml
closure_policy: local-software   # apps Android DEV: testes de regressão físicos no device passando
control_mode: gated                  # supervised | gated | autonomous
```

- `closure_policy: local-software`: testes de regressão (físicos no device quando aplicável) + veredito de spec
- `control_mode: gated`: leitura, reprodução isolada e diagnóstico fluem sem aprovação; gate para aplicar change set, alterar spec ou operação destrutiva

## Estrutura

Os bugs são agrupados por **contexto**. Cada contexto é uma pasta agregadora com TUDO daquela área.

## Ciclo de vida

`status`: `open` → `active` → `resolved`. Trava de conclusão: `DONE.md` na pasta.

## Regra de rastreabilidade

Todo bug DEVE identificar spec do comportamento esperado, código afetado/raiz e testes de reprodução/regressão.

## Convenções

- ID canônico: `BUG-<YYYYMMDD>-<sufixo>` (merge-safe). `display_number` é apelido humano.
- Evidências em `evidence/`, nunca logs gigantes dentro do Markdown.
- Schema: `references/bug-schema.md` da skill reversa-debugger.
