# Política de Segurança — MAXX PLAYERS Android

## Relatando Vulnerabilidades

Se você identificar uma falha de segurança, vazamento de credenciais ou comportamento crítico neste projeto:
- **Não** abra uma *Issue* pública com detalhes exploráveis, tokens ou URLs internas.
- Entre em contato diretamente com a equipe responsável pelo repositório.

## Regras Obrigatórias de Segurança no Repositório

1. **Nunca versionar segredos:** `.env`, `local.properties`, keystores (`*.jks`, `*.keystore`), `google-services.json`, tokens JWT ou senhas nunca devem ser adicionados ao Git.
2. **Nunca expor endpoints internos:** URLs de bancadas de desenvolvimento, IPs internos ou credenciais de painel não devem constar em documentação pública (`README.md`, `CONTRIBUTING.md` ou *Issues*).
3. **Logs e dumps:** Arquivos `*.log`, `*.db` e `window_dump.xml` são bloqueados pelo `.gitignore` e não devem ser enviados ao repositório.
