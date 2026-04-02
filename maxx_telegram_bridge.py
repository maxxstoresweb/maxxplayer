import os
import time
import urllib.request
import urllib.parse
import json
import subprocess
from datetime import datetime

# Integração Gemini (Nexus AI)
try:
    import google.generativeai as genai
    HAS_GEMINI = True
except ImportError:
    HAS_GEMINI = False

# Integração Claude 4 (Vertex AI)
try:
    from anthropic import AnthropicVertex
    HAS_VERTEX = True
except ImportError:
    HAS_VERTEX = False

# ==========================================================
# 🛰️ MAXX-TELEGRAM-BRIDGE PRO (V2.0 - ANTIGRAVITY)
# ==========================================================
# RECURSOS: Botões Interativos, Screenshots, Instalação Remota
# ==========================================================

# --- CARREGAMENTO DE AMBIENTE (.env) ---
SCRIPT_DIR = os.path.dirname(os.path.abspath(__file__))
ENV_PATH = os.path.join(SCRIPT_DIR, ".env")

def manual_load_env(path):
    """Fallback manual robusto para carregar .env (Blindado contra BOM)."""
    if os.path.exists(path):
        keys_found = []
        try:
            with open(path, "r", encoding="utf-8-sig") as f: # utf-8-sig ignora BOM
                for line in f:
                    line = line.strip()
                    if line and not line.startswith("#") and "=" in line:
                        key, value = line.split("=", 1)
                        clean_key = key.strip()
                        os.environ[clean_key] = value.strip()
                        keys_found.append(clean_key)
        except Exception as e:
            print(f"⚠️ Alerta: Falha na leitura manual do .env: {e}")
        return keys_found
    return []

# Tenta carregar via biblioteca oficial
try:
    from dotenv import load_dotenv
    load_dotenv(ENV_PATH)
except:
    pass

# Garante o carregamento manual (Reforço Antigravity)
detected = manual_load_env(ENV_PATH)

BOT_TOKEN = os.getenv("TELEGRAM_BOT_TOKEN")
GEMINI_API_KEY = os.getenv("GEMINI_API_KEY")
ALLOWED_USERS = os.getenv("TELEGRAM_ALLOWED_USER_IDS", "").split(",")
PROJECT_ROOT = os.getenv("PROJECT_ROOT", SCRIPT_DIR)
ADB_EXE = os.getenv("ADB_PATH", r"R:\adb\adb.exe")

# Configurações GCP / Vertex AI
GCP_PROJECT_ID = os.getenv("GCP_PROJECT_ID", "project-be4a2ddb-756f-4f4f-8fe")
GCP_REGION = os.getenv("GCP_REGION", "us-central1")
PRIMARY_PROVIDER = os.getenv("PRIMARY_AI_PROVIDER", "gemini")

if not BOT_TOKEN or "TOKEN" in BOT_TOKEN: # Evita placeholders
    print(f"❌ ERRO CRÍTICO: TELEGRAM_BOT_TOKEN não encontrado!")
    print(f"Caminho verificado: {ENV_PATH}")
    if os.path.exists(ENV_PATH):
        with open(ENV_PATH, "r") as f: print(f"Conteúdo detectado:\n{f.read()}")
    exit(1)
# ----------------------------------------

BASE_URL = f"https://api.telegram.org/bot{BOT_TOKEN}/"

if HAS_GEMINI and GEMINI_API_KEY:
    genai.configure(api_key=GEMINI_API_KEY)
INBOX_DIR = os.path.join(PROJECT_ROOT, ".agent", "agent-brain", "inbox")
OUTBOX_DIR = os.path.join(PROJECT_ROOT, ".agent", "agent-brain", "outbox")
APK_PATH = os.path.join(PROJECT_ROOT, "app", "build", "outputs", "apk", "debug", "tmaxx12-armeabi-v7a-debug.apk")

# Documentos de Contexto para a IA
MEMORIA_FILE = os.path.join(PROJECT_ROOT, ".agent", "agent-brain", "memoria", "memoria-agente.md")
TASK_FILE = os.path.join(PROJECT_ROOT, "task.md")
WALKTHROUGH_FILE = os.path.join(PROJECT_ROOT, "walkthrough.md")
CHAT_HISTORY_FILE = os.path.join(PROJECT_ROOT, ".agent", "agent-brain", "memoria", "chat_history.md")
CORE_KNOWLEDGE_FILE = os.path.join(PROJECT_ROOT, ".agent", "agent-brain", "memoria", "core_knowledge.md")

# Estado Global do Hub (Mútavel para evitar erros de escopo v10.3)
HUB_STATE = {
    "selected_provider": PRIMARY_PROVIDER,
    "selected_model": "gemini-1.5-flash",
    "selected_vertex_model": "claude-sonnet-4@20250514",
    "last_chat_id": os.getenv("TELEGRAM_ALLOWED_USER_IDS", "").split(",")[0] if ALLOWED_USERS else None,
    "last_check_time": 0,
    "last_task_state": None,
    "last_walkthrough_time": 0
}

def api_call(method, data=None, files=None):
    url = BASE_URL + method
    if files:
        # Multipart form-data para fotos
        import uuid
        boundary = uuid.uuid4().hex
        body = []
        for name, value in data.items():
            body.extend([f'--{boundary}', f'Content-Disposition: form-data; name="{name}"', '', str(value)])
        for name, filepath in files.items():
            content_type = 'image/png' if filepath.endswith('.png') else 'application/octet-stream'
            with open(filepath, 'rb') as f:
                body.extend([f'--{boundary}', f'Content-Disposition: form-data; name="{name}"; filename="{os.path.basename(filepath)}"', f'Content-Type: {content_type}', '', f.read()])
        body.append(f'--{boundary}--')
        body.append('')
        body_binary = b'\r\n'.join([b if isinstance(b, bytes) else b.encode('utf-8') for b in body])
        req = urllib.request.Request(url, data=body_binary)
        req.add_header('Content-Type', f'multipart/form-data; boundary={boundary}')
    else:
        # JSON para mensagens
        req = urllib.request.Request(url)
        req.add_header('Content-Type', 'application/json')
        body_binary = json.dumps(data).encode('utf-8') if data else None

    try:
        with urllib.request.urlopen(req, data=body_binary) as response:
            return json.loads(response.read().decode())
    except Exception as e:
        print(f"❌ Erro na API do Telegram ({method}): {e}")
        return None

def send_message(chat_id, text, buttons=None):
    reply_markup = None
    if buttons:
        reply_markup = {"inline_keyboard": buttons}
    
    data = {"chat_id": chat_id, "text": text, "parse_mode": "HTML"}
    if reply_markup:
        data["reply_markup"] = reply_markup
    return api_call("sendMessage", data)

def send_photo(chat_id, photo_path, caption=""):
    return api_call("sendPhoto", data={"chat_id": chat_id, "caption": caption}, files={"photo": photo_path})

def set_bot_commands():
    """Configura o menu de comandos nativo do Telegram (V10.0)."""
    commands = [
        {"command": "start", "description": "🚀 Iniciar o Hub"},
        {"command": "menu", "description": "🎮 Menu de Controle PRO"},
        {"command": "models", "description": "🧠 Escolher Cérebro IA (Free)"},
        {"command": "status", "description": "📊 Relatório do Projeto"},
        {"command": "screen", "description": "📸 Screenshot da TV Box"}
    ]
    return api_call("setMyCommands", {"commands": commands})

def take_screenshot():
    filename = "screenshot.png"
    filepath = os.path.join(PROJECT_ROOT, filename)
    try:
        # 1. Tira o print na box
        subprocess.run([ADB_EXE, "shell", "screencap", "-p", "/sdcard/screen.png"], check=True, capture_output=True)
        # 2. Puxa pro PC
        subprocess.run([ADB_EXE, "pull", "/sdcard/screen.png", filepath], check=True, capture_output=True)
        return filepath
    except Exception as e:
        print(f"Erro ao tirar print: {e}")
        return None

def install_apk():
    if not os.path.exists(APK_PATH):
        return "❌ APK não encontrado em build/outputs!"
    try:
        result = subprocess.run([ADB_EXE, "install", "-r", APK_PATH], capture_output=True, text=True)
        if "Success" in result.stdout:
            return "✅ APK Instalado com Sucesso na TV Box!"
        else:
            return f"❌ Falha na instalação: {result.stderr or result.stdout}"
    except Exception as e:
        return f"❌ Erro no ADB: {e}"

def main_menu_buttons():
    return [
        [{"text": "📊 Status do Projeto", "callback_data": "cmd_status"}],
        [{"text": "📸 Print da TV Box", "callback_data": "cmd_screen"}, {"text": "📲 Instalar APK", "callback_data": "cmd_install"}],
        [{"text": "🤖 Delegar para Agente", "callback_data": "menu_agents"}],
        [{"text": "📜 Ver Logcat (Erros)", "callback_data": "cmd_logs"}]
    ]

def agents_menu_buttons():
    return [
        [{"text": "🛡️ Auditor (Qualidade)", "callback_data": "agt_auditor"}, {"text": "🛠️ Engenheiro (Core)", "callback_data": "agt_engenheiro"}],
        [{"text": "⚽ Esportes API", "callback_data": "agt_esportes"}, {"text": "🎨 Nav Layout", "callback_data": "agt_nav"}],
        [{"text": "🎬 TMDB API", "callback_data": "agt_tmdb"}, {"text": "🔒 Segurança", "callback_data": "agt_seguranca"}],
        [{"text": "⬅️ Voltar ao Menu", "callback_data": "cmd_back"}]
    ]

def get_project_context():
    """Lê arquivos de memória para dar cérebro à IA (Hub V7.0)."""
    ctx = "Você é o Agente Nexus, extensão direta do Antigravity.\n"
    # Ordem de prioridade: Conhecimento Core -> Memória -> Tasks -> Walkthrough -> Histórico
    files = [CORE_KNOWLEDGE_FILE, MEMORIA_FILE, TASK_FILE, WALKTHROUGH_FILE, CHAT_HISTORY_FILE]
    for fpath in files:
        if os.path.exists(fpath):
            try:
                with open(fpath, "r", encoding="utf-8") as f:
                    ctx += f"\n--- {os.path.basename(fpath)} ---\n"
                    # Conhecimento core lemos tudo, outros limitamos
                    limit = 2500 if fpath == CORE_KNOWLEDGE_FILE else 1500
                    ctx += f.read()[:limit] 
            except: pass
    return ctx

def ask_vertex_ai(message):
    if not HAS_VERTEX: return "⚠️ Instale: pip install anthropic[vertex]"
    
    m_name = HUB_STATE["selected_vertex_model"]
    try:
        # Inicializa cliente Vertex
        client = AnthropicVertex(region=GCP_REGION, project_id=GCP_PROJECT_ID)
        context = get_project_context()
        
        prompt = f"""
        Você é o Agente Nexus (Modelo Claude 4 no Vertex AI).
        Contexto do Projeto: {context}
        Instrução: Responda em Português como um mestre em TV MAXX PRO.
        """
        
        response = client.messages.create(
            model=m_name,
            max_tokens=4096,
            messages=[
                {"role": "user", "content": f"{prompt}\n\nMensagem do Rangel: {message}"}
            ]
        )
        return response.content[0].text
    except Exception as e:
        return f"❌ Erro no Claude (Vertex): {str(e)}\n\nVerifique se o gcloud auth está ativo e se a API está habilitada."

def ask_ai(message):
    """Orquestrador que decide qual provedor usar."""
    provider = HUB_STATE["selected_provider"]
    if provider == "vertex":
        return ask_vertex_ai(message)
    else:
        return ask_gemini(message)

def ask_gemini(message):
    if not HAS_GEMINI: return "⚠️ Instale: pip install google-generativeai"
    
    m_name = HUB_STATE["selected_model"]
    # Auto-descoberta e Fallback inteligente v10.3
    try:
        model = genai.GenerativeModel(m_name)
        context = get_project_context()
        
        # PROMPT DE PERSONA UNIFICADA (V10.3)
        prompt = f"""
        Você é o Agente Nexus (Modelo Gemini no Google AI).
        Contexto do Projeto: {context}
        Instrução: Responda em Português como um mestre em TV MAXX PRO.
        """
        
        response = model.generate_content(f"{prompt}\n\nMensagem do Rangel: {message}\n\nResposta do Nexus:")
        return response.text
    except Exception as e:
        return f"❌ Erro no Gemini {m_name}: {str(e)}\n\nTente trocar o modelo com /models."

def process_telegram_update(update):
    # 1. Trata Mensagens de Texto
    message = update.get("message", {})
    if message:
        chat_id = message.get("chat", {}).get("id")
        user_id = str(message.get("from", {}).get("id"))
        text = message.get("text", "").strip()
        HUB_STATE["last_chat_id"] = chat_id

        if not text: return

        # Filtro de Segurança MAXX
        if ALLOWED_USERS and user_id not in ALLOWED_USERS:
            print(f"🚫 Tentativa de acesso negada: UserID {user_id}")
            send_message(chat_id, "⚠️ Acesso restrito ao Administrador do TV MAXX PRO.")
            return

        if text.startswith("/start") or text.startswith("/menu"):
            send_message(chat_id, "<b>🛰️ MAXX-CONTROL PRO (NEXUS AI V3)</b>\nBem-vindo ao centro de comando inteligente.", main_menu_buttons())
        elif text.startswith("/models"):
            buttons = [
                [{"text": "💎 Google Gemini (Nativo)", "callback_data": "switch_to_gemini"}],
                [{"text": "🧠 Anthropic Claude 4 (Vertex)", "callback_data": "switch_to_vertex"}]
            ]
            provider_name = str(HUB_STATE.get('selected_provider', 'gemini')).upper()
            status = f"Atual: {provider_name}"
            send_message(chat_id, f"<b>SELETOR DE INTELIGÊNCIA</b>\n{status}\nEscolha o provedor principal:", buttons)
            provider_name = str(HUB_STATE.get('selected_provider', 'gemini')).upper()
            if "?" in text or len(text) > 10:
                send_message(chat_id, f"🧠 <i>Consultando Nexus ({provider_name})...</i>")
                reply = ask_ai(text)
                send_message(chat_id, reply)
                
        # Se parecer comando de mudança ou delegação, manda pro Antigravity no VS Code
        is_change = any(cmd in text.lower() for cmd in ["mude", "cor", "crie", "fix", "ajuste", "mudar", "delete"])
        is_agent = text.startswith("/agente") or text.startswith("/call")
        
        if is_change or is_agent:
            ts_file = datetime.now().strftime("%Y-%m-%d_%H-%M-%S")
            target_agent = "Antigravity"
            if is_agent:
                parts = text.split(" ", 2)
                if len(parts) > 2: target_agent = parts[1].capitalize()
            
            fname = os.path.join(INBOX_DIR, f"{ts_file}-telegram-task.md")
            with open(fname, "w", encoding="utf-8") as f:
                f.write(f"# TAREFA: {text[:30]}...\n\nPARA: {target_agent}\nDE: Telegram (Rangel)\n")
                f.write(f"DATA: {datetime.now().strftime('%Y-%m-%d %H:%M')}\nPRIORIDADE: alta\n---\n")
                f.write(f"CONTEÚDO:\n{text}")
            send_message(chat_id, f"⚙️ <i>Delegação enviada para <b>{target_agent}</b> no IDE.</i>")

    # 2. Trata Cliques em Botões
    query = update.get("callback_query", {})
    if query:
        chat_id = query["message"]["chat"]["id"]
        data = query["data"]
        # username = query["from"]["first_name"]
        LAST_CHAT_ID = chat_id

        if data == "cmd_status":
            send_message(chat_id, "📝 <i>Solicitando relatório ao sistema...</i>")
            with open(os.path.join(INBOX_DIR, "status_req.md"), "w") as f: f.write("Relatório Completo")
        
        elif data == "cmd_screen":
            send_message(chat_id, "📸 <i>Capturando tela da TV Box... Aguarde.</i>")
            pic = take_screenshot()
            if pic:
                send_photo(chat_id, pic, "📺 Resumo visual da Box atual.")
                os.remove(pic)
            else:
                send_message(chat_id, "❌ Falha. Verifique se a TV Box está conectada via ADB.")

        elif data == "cmd_install":
            send_message(chat_id, "📲 <i>Iniciando instalação remota do APK debug...</i>")
            res = install_apk()
            send_message(chat_id, res)

        elif data == "menu_agents":
            send_message(chat_id, "🤖 <b>AGENTES ESPECIALISTAS</b>\nEscolha um agente para delegar uma tarefa específica:", agents_menu_buttons())

        elif data.startswith("agt_"):
            agent_name = data.split("_")[1].capitalize()
            send_message(chat_id, f"✍️ <i>Digite agora a instrução para o <b>{agent_name}</b>:</i>\n(Ex: Analisar seguranca da API x)")

        elif data == "switch_to_gemini":
            HUB_STATE["selected_provider"] = "gemini"
            send_message(chat_id, "🎯 <b>PROVEDOR ALTERADO:</b>\nAgora usando o <b>Google Gemini</b>.")

        elif data == "switch_to_vertex":
            HUB_STATE["selected_provider"] = "vertex"
            send_message(chat_id, "🎯 <b>PROVEDOR ALTERADO:</b>\nAgora usando o <b>Claude 4 (Vertex AI)</b>.")

        elif data.startswith("set_model_"):
            HUB_STATE["selected_model"] = data.replace("set_model_", "")
            send_message(chat_id, f"🎯 <b>MODELO ATUALIZADO:</b>\nAgora estou usando o <b>{HUB_STATE['selected_model']}</b>.")

        elif data == "cmd_back":
            send_message(chat_id, "<b>🛰️ MAXX-CONTROL PRO (NEXUS AI V3)</b>", main_menu_buttons())

        elif data == "cmd_logs":
            try:
                out = subprocess.run([ADB_EXE, "logcat", "-d", "-t", "20", "*:E"], capture_output=True, text=True).stdout
                send_message(chat_id, f"<b>📜 ÚLTIMOS ERROS:</b>\n<pre>{out[-4000:] if out else 'Sem erros no logcat.'}</pre>")
            except:
                send_message(chat_id, "❌ Erro ao ler logcat.")

        # Responde o callback para o Telegram parar de girar o ícone
        api_call("answerCallbackQuery", {"callback_query_id": query["id"]})

def main():
    print("🚀 MAXX-TELEGRAM-BRIDGE PRO INICIADO!")
    
    # Configura Menu Nativo V10.0
    set_bot_commands()
    
    last_update_id = 0
    while True:
        # A. Checar Updates do Telegram
        updates = api_call("getUpdates", {"offset": last_update_id + 1, "timeout": 5})
        if updates and updates.get("result"):
            for update in updates["result"]:
                last_update_id = update["update_id"]
                process_telegram_update(update)

        # C. Monitoramento de Erros e Progresso (Watchdog V6.0)
        if HUB_STATE["last_check_time"] + 30 < time.time(): # A cada 30 segundos
            HUB_STATE["last_check_time"] = time.time()
            check_for_critical_errors()
            check_for_progress_updates()

        time.sleep(1)

def check_for_progress_updates():
    """Monitora task.md e walkthrough.md para avisar o usuário no Telegram."""
    # 1. Monitora Tasks Concluídas
    if os.path.exists(TASK_FILE):
        try:
            with open(TASK_FILE, "r", encoding="utf-8") as f:
                content = f.read()
                tasks_done = [line for line in content.split("\n") if "[x]" in line.lower()]
                current_task_state = len(tasks_done)
                
                if HUB_STATE["last_task_state"] is not None and current_task_state > HUB_STATE["last_task_state"]:
                    new_task = tasks_done[-1].replace("- [x]", "✅").strip()
                    if HUB_STATE["last_chat_id"]:
                        send_message(HUB_STATE["last_chat_id"], f"🎉 <b>PROCESSO CONCLUÍDO:</b>\n{new_task}")
                HUB_STATE["last_task_state"] = current_task_state
        except: pass

    # 2. Monitora Walkthrough (Resultados)
    if os.path.exists(WALKTHROUGH_FILE):
        mtime = os.path.getmtime(WALKTHROUGH_FILE)
        if HUB_STATE["last_walkthrough_time"] > 0 and mtime > HUB_STATE["last_walkthrough_time"]:
             if HUB_STATE["last_chat_id"]:
                send_message(HUB_STATE["last_chat_id"], "📝 <b>WALKTHROUGH ATUALIZADO:</b>\nO Antigravity documentou novos resultados. Digite /status para ler.")
        HUB_STATE["last_walkthrough_time"] = mtime

def check_for_critical_errors():
    """Busca erros nos arquivos de log e avisa no Telegram."""
    log_files = ["build_errors.txt", "app_log.txt", "error_log.txt"]
    for log in log_files:
        path = os.path.join(PROJECT_ROOT, log)
        if os.path.exists(path):
            mtime = os.path.getmtime(path)
            if mtime > time.time() - 60: # Modificado no último minuto
                try:
                    with open(path, "r", encoding="utf-8") as f:
                        content = f.read()[-1000:]
                    if "Error" in content or "Exception" in content or "FAILED" in content:
                        if HUB_STATE["last_chat_id"]:
                            send_message(HUB_STATE["last_chat_id"], f"⚠️ <b>ALERTA DE ERRO DETECTADO NO {log}:</b>\n<pre>{content}</pre>")
                except: pass

if __name__ == "__main__":
    main()
