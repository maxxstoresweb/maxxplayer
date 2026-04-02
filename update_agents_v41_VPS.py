import os
import platform

# Identificação automática de onde o script está rodando (PC Local ou Computador da VPS)
if platform.system() == "Windows":
    # Raiz no PC do Rangel
    VAULT_DIR = r"G:\Meu Drive\CEREBRO TV MAXX\Agents"
else:
    # Raiz na VPS Linux
    VAULT_DIR = os.path.expanduser("~/tv-maxx-brain/Agents")

AGENT_FILES_REL = [
    "TMDB/tmdb-api.md",
    "Auditor/Auditor.md",
    "Engenheiro/Engenheiro.md",
    "MaxxControl/maxxcontrol.md",
    "Esportes/esportes-api.md",
    "NavLayout/nav-layout.md",
    "Nexus/maxx.md",
    "Nexus/gestor-agentes.md",
    "Nexus/nexus-ia.md",
    "Nexus/Nexus.md",
    "Seguranca/seguranca.md",
    "Revisor/revisor-codigo.md"
]

PROTOCOL_BLOCK_V41 = """
---

### 🔄 Protocolo de Auto-Correção e Memória (Nexus Auto-Iterate V4.1)

**ESTE PROTOCOLO É OBRIGATÓRIO PARA TODOS OS MODELOS (Cloud, Groq, Gemini e Ollama Local).**

1. **Consulta à Memória Coletiva:** ANTES de iniciar qualquer tarefa, leia os arquivos em `/Agentes_Memoria`.
2. **Execução:** Realize a tarefa seguindo as `Design_Rules.md`.
3. **Verificação de Build:** Após codificar, acione o build.
4. **Ciclo de Persistência (Loop Karpathy):** Você tem até **10 TENTATIVAS** automáticas para resolver erros.
5. **Auto-Correção e Laudo:** Se o build falhar, leia o `build_errors.txt`. Você deve OBRIGATORIAMENTE explicar o "PORQUÊ" do erro anterior e o "RESULTADO" da sua correção atual em cada ciclo.
6. **Atualização de Memória:** Após o sucesso (ou esgotar as 10 tentativas), registre o laudo técnico final na pasta de memória.
"""

print(f"🚀 Iniciando atualização Nexus Auto-Iterate V4.1 no Cofre (Alvo: {VAULT_DIR})...")

for rel_path in AGENT_FILES_REL:
    file_path = os.path.join(VAULT_DIR, rel_path)
    
    if os.path.exists(file_path):
        with open(file_path, 'r', encoding='utf-8') as f:
            content = f.read()
        
        if "Nexus Auto-Iterate V4.1" in content:
            print(f"✅ Já atualizado (V4.1): {rel_path}")
            continue

        if "### 🔄 Protocolo de Auto-Correção e Memória (Nexus Auto-Iterate V4.0)" in content:
            parts = content.split("### 🔄 Protocolo de Auto-Correção e Memória (Nexus Auto-Iterate V4.0)")
            content = parts[0] + parts[1].split("---")[-1] if "---" in parts[1] else parts[0]
            
        if "---" in content:
            parts = content.split("---")
            new_content = "---".join(parts[:-1]) + PROTOCOL_BLOCK_V41 + "---" + parts[-1]
        else:
            new_content = content + PROTOCOL_BLOCK_V41
        
        with open(file_path, 'w', encoding='utf-8') as f:
            f.write(new_content)
        print(f"🔄 Injetado com SUCESSO V4.1: {rel_path}")
    else:
        print(f"❌ Arquivo não original ignorado: {file_path}")

print("🏁 Atualização dos agentes concluída com sucesso.")
