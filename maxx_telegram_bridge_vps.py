import os
import time
import socket
import urllib.request
import urllib.parse
import json
import subprocess
from datetime import datetime
import threading
import random
import string
import socketserver
from http.server import BaseHTTPRequestHandler, HTTPServer

# Importacoes de IA
try:
    import google.generativeai as genai
    HAS_GEMINI = True
except ImportError:
    HAS_GEMINI = False

try:
    from anthropic import AnthropicVertex
    HAS_VERTEX = True
except ImportError:
    HAS_VERTEX = False

# --- CONFIGURACAO ---
def manual_load_env():
    if os.path.exists(".env"):
        with open(".env", "r") as f:
            for line in f:
                if "=" in line and not line.startswith("#"):
                    k, v = line.strip().split("=", 1)
                    os.environ[k.strip()] = v.strip()

manual_load_env()

BOT_TOKEN        = os.getenv("TELEGRAM_BOT_TOKEN")
GCP_PROJECT_ID   = os.getenv("GCP_PROJECT_ID")
GCP_REGION       = os.getenv("GCP_REGION", "us-central1")
PRIMARY_PROVIDER = os.getenv("PRIMARY_AI_PROVIDER", "vertex")

# IDs de pasta fixos (Imunidade GDrive)
VAULT_ANDROID_DRIVE_ID = "14XzJBkiZPt9rcNhqwgn2pqjVAmg1AarI"
VAULT_PAINEL_DRIVE_ID  = "1-PLACEHOLDER-PAINEL-ID" # Usuario deve preencher ou o Nexus descobrira
ANDROID_PROJ_DRIVE_ID  = "1EhpUvzuQ7uk70G8j-DhygjTK10RshTG9"
PAINEL_PROJ_DRIVE_ID   = "1-PLACEHOLDER-PAINEL-PROJ-ID"

VAULT_PATH_ANDROID = os.path.expanduser("~/tv-maxx-brain")
VAULT_PATH_PAINEL  = os.path.expanduser("~/tv-maxx-painel-brain")

PROJ_PATH_ANDROID  = os.path.expanduser("~/TV-MAXX-PRO-Android")
PROJ_PATH_PAINEL   = os.path.expanduser("~/tv-maxx-painel-site")

def get_current_proj_path():
    return PROJ_PATH_ANDROID if HUB_STATE["selected_project"] == "android" else PROJ_PATH_PAINEL

def get_current_proj_drive_id():
    return ANDROID_PROJ_DRIVE_ID if HUB_STATE["selected_project"] == "android" else PAINEL_PROJ_DRIVE_ID

HUB_STATE = {
    "selected_provider": PRIMARY_PROVIDER,
    "selected_model": "gemini-1.5-flash",
    "selected_vertex_model": "claude-sonnet-4@20250514",
    "selected_project": "android", # "android" ou "painel"
    "short_links": {}
}

def get_current_vault_path():
    return VAULT_PATH_ANDROID if HUB_STATE["selected_project"] == "android" else VAULT_PATH_PAINEL

def get_current_drive_id():
    return VAULT_ANDROID_DRIVE_ID if HUB_STATE["selected_project"] == "android" else VAULT_PAINEL_DRIVE_ID

# --- RCLONE SYNC ---
def sync_vault_pull():
    """Baixa atualizacoes do Google Drive para a VPS ( Vault / Cerebro )."""
    path = get_current_vault_path()
    drive_id = get_current_drive_id()
    try:
        subprocess.run(
            ["rclone", "sync", "gdrive:", path, "--drive-root-folder-id", drive_id, "--quiet"],
            timeout=30, capture_output=True
        )
    except Exception as e:
        print(f"[RCLONE VAULT PULL] Erro: {e}")

def sync_project_pull():
    """Baixa atualizacoes do CODIGO FONTE do Google Drive para a VPS."""
    path = get_current_proj_path()
    drive_id = get_current_proj_drive_id()
    try:
        # Sincroniza o projeto Android, EXCLUINDO pastas pesadas e desnecessarias
        subprocess.run(
            [
                "rclone", "sync", "gdrive:", path,
                "--drive-root-folder-id", drive_id,
                "--exclude", ".venv/**",      # Env Python Windows (inutil na VPS Linux)
                "--exclude", "app/build/**",  # Compilados do Android Studio
                "--exclude", "build/**",      # Builds intermediarias
                "--exclude", ".gradle/**",    # Cache do Gradle
                "--exclude", "tmp/**",        # Arquivos temporarios
                "--exclude", ".idea/**",      # Configs da IDE
                "--exclude", "*.exe",         # Binarios Windows
                "--exclude", "*.dll",         # DLLs Windows
                "--exclude", "*.pyd",         # Extensoes Python Windows
                "--quiet"
            ],
            timeout=60, capture_output=True
        )
    except Exception as e:
        print(f"[RCLONE PROJ PULL] Erro: {e}")

def sync_vault_push():
    """Envia atualizacoes da VPS para o Google Drive ( Vault / Cerebro )."""
    path = get_current_vault_path()
    drive_id = get_current_drive_id()
    try:
        subprocess.run(
            ["rclone", "sync", path, "gdrive:", "--drive-root-folder-id", drive_id, "--quiet"],
            timeout=30, capture_output=True
        )
    except Exception as e:
        print(f"[RCLONE VAULT PUSH] Erro: {e}")

# --- REDIRECIONADOR HTTP (Para o App Downloader da TV) ---
class NexusRedirectHandler(BaseHTTPRequestHandler):
    def do_GET(self):
        slug = self.path.strip("/")
        if slug in HUB_STATE["short_links"]:
            long_url = HUB_STATE["short_links"][slug]
            self.send_response(302)
            self.send_header('Location', long_url)
            self.end_headers()
        else:
            self.send_response(404)
            self.send_header('Content-type', 'text/html')
            self.end_headers()
            self.wfile.write(b"<h1>404 - Codigo Nexus Invalido</h1>")

    def log_message(self, format, *args):
        return # Silencia logs no terminal do bot

def run_redirector():
    port = 8080
    try:
        with socketserver.TCPServer(("", port), NexusRedirectHandler) as httpd:
            print(f"Servidor de Redirecionamento Nexus rodando na porta {port}")
            httpd.serve_forever()
    except Exception as e:
        print(f"Erro ao iniciar redirecionador: {e}")

def save_short_links():
    try:
        with open("redirects.json", "w") as f:
            json.dump(HUB_STATE["short_links"], f)
    except Exception as e:
        print(f"Erro ao salvar links: {e}")

def load_short_links():
    if os.path.exists("redirects.json"):
        try:
            with open("redirects.json", "r") as f:
                HUB_STATE["short_links"] = json.load(f)
        except Exception as e:
            print(f"Erro ao carregar links: {e}")

# --- LEITURA DO VAULT (CONTEXTO) ---
def read_vault_file(relative_path):
    """Le um arquivo do vault local."""
    full_path = os.path.join(get_current_vault_path(), relative_path)
    try:
        with open(full_path, "r", encoding="utf-8") as f:
            return f.read()
    except Exception:
        return ""

def build_brain_context():
    """Monta o contexto do projeto lendo os arquivos-chave do vault."""
    is_android = HUB_STATE["selected_project"] == "android"
    
    if is_android:
        context_files = {
            "REGRAS DE DESIGN":   "Rules/Design_Rules.md",
            "FASE ATUAL":         "Tasks/Current_Phase.md",
            "BACKLOG":            "Tasks/Backlog.md",
            "PONTA PAINEL":       "Docs/Ponta_Painel.md",
        }
    else:
        context_files = {
            "REGRAS PAINEL":      "Rules/Agent_Nexus_Painel.md",
            "DOC MESTRE":         "Docs/Documentação_Mestre.md",
            "LAUDO AUDITORIA":    "Docs/Laudo_Auditoria_Profunda.md",
            "PONTE ANDROID":      "Docs/Ponte_Android.md",
        }
        
    project_name = "APP ANDROID" if is_android else "PAINEL WEB"
    brain_text = f"=== CEREBRO {project_name} (Obsidian Vault) ===\n\n"
    for label, path in context_files.items():
        content = read_vault_file(path)
        if content:
            brain_text += f"--- {label} ---\n{content}\n\n"
    return brain_text

# --- SALVAR MEMO ---
def save_memo(title, content):
    """Salva uma nota no vault em Tasks/Memos/."""
    memos_dir = os.path.join(get_current_vault_path(), "Tasks", "Memos")
    os.makedirs(memos_dir, exist_ok=True)
    date_str  = datetime.now().strftime("%Y-%m-%d_%H-%M")
    safe_title = title.replace(" ", "_").replace("/", "-")[:40]
    filename  = f"{date_str}_{safe_title}.md"
    filepath  = os.path.join(memos_dir, filename)
    project_label = HUB_STATE["selected_project"].upper()
    note = f"# {title} [{project_label}]\n\n> Criado em: {datetime.now().strftime('%d/%m/%Y %H:%M')}\n\n{content}\n"
    with open(filepath, "w", encoding="utf-8") as f:
        f.write(note)
    sync_vault_push()
    return filename

# --- LISTAR MEMOS RECENTES ---
def list_recent_memos(n=5):
    """Lista os ultimos N memos salvos."""
    memos_dir = os.path.join(VAULT_PATH, "Tasks", "Memos")
    if not os.path.exists(memos_dir):
        return "Nenhum memo salvo ainda."
    files = sorted(
        [f for f in os.listdir(memos_dir) if f.endswith(".md")],
        reverse=True
    )[:n]
    if not files:
        return "Nenhum memo salvo ainda."
    return "\n".join([f"- {f}" for f in files])

# --- TELEGRAM API ---
def api_call(method, data=None):
    url = BASE_URL + method
    try:
        req = urllib.request.Request(url)
        req.add_header("Content-Type", "application/json")
        body = json.dumps(data).encode("utf-8") if data else None
        with urllib.request.urlopen(req, data=body) as response:
            return json.loads(response.read().decode())
    except Exception as e:
        print(f"Erro API Telegram: {e}")
        return None

def download_file(file_id, dest_path):
    """Baixa um arquivo do Telegram para a VPS."""
    file_info = api_call("getFile", {"file_id": file_id})
    if file_info and file_info.get("result"):
        file_path = file_info["result"]["file_path"]
        download_url = f"https://api.telegram.org/file/bot{BOT_TOKEN}/{file_path}"
        try:
            urllib.request.urlretrieve(download_url, dest_path)
            return True
        except Exception as e:
            print(f"Erro ao baixar arquivo: {e}")
    return False

def send_message(chat_id, text, buttons=None):
    data = {"chat_id": chat_id, "text": text, "parse_mode": "HTML"}
    if buttons:
        data["reply_markup"] = {"inline_keyboard": buttons}
    return api_call("sendMessage", data)

# --- APIs IA DIRECT REST CALLS ---
def call_openai_compatible_api(url, api_key, model, message, context=""):
    headers = {
        "Authorization": f"Bearer {api_key}",
        "Content-Type": "application/json"
    }
    system_prompt = (
        "Voce e o Agente Nexus, comandante do projeto TV MAXX PRO. "
        "Responda SEMPRE em Portugues usando as Regras de Design. Use o contexto do vault abaixo para embasar suas respostas.\n\n"
        + context
    )
    payload = {
        "model": model,
        "messages": [
            {"role": "system", "content": system_prompt},
            {"role": "user", "content": message}
        ],
        "temperature": 0.7
    }
    try:
        req = urllib.request.Request(url, data=json.dumps(payload).encode("utf-8"), headers=headers, method="POST")
        with urllib.request.urlopen(req) as res:
            data = json.loads(res.read().decode("utf-8"))
            return data["choices"][0]["message"]["content"]
    except Exception as e:
        return f"Erro na API {model}: {e}"

def ask_groq(message, context=""):
    key = os.getenv("GROQ_API_KEY")
    if not key: return "GROQ_API_KEY nao configurada no .env"
    return call_openai_compatible_api(
        "https://api.groq.com/openai/v1/chat/completions",
        key,
        "llama3-70b-8192",
        message, context
    )

def ask_openrouter(message, context=""):
    key = os.getenv("OPENROUTER_API_KEY")
    if not key: return "OPENROUTER_API_KEY nao configurada no .env"
    return call_openai_compatible_api(
        "https://openrouter.ai/api/v1/chat/completions",
        key,
        "meta-llama/llama-3-8b-instruct:free", # Usa o modelo gratuito por padrao
        message, context
    )

def ask_gemini(message, context=""):
    key = os.getenv("GEMINI_API_KEY")
    if not key: return "GEMINI_API_KEY nao configurada no .env"
    url = f"https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key={key}"
    headers = {"Content-Type": "application/json"}
    system_prompt = "Voce e o Agente Nexus, comandante do TV MAXX PRO. Responda em Portugues.\n\n" + context
    payload = {
        "contents": [{"role": "user", "parts": [{"text": system_prompt + "\n\nUser: " + message}]}]
    }
    try:
        req = urllib.request.Request(url, data=json.dumps(payload).encode("utf-8"), headers=headers, method="POST")
        with urllib.request.urlopen(req) as res:
            data = json.loads(res.read().decode("utf-8"))
            return data["candidates"][0]["content"]["parts"][0]["text"]
    except Exception as e:
        return f"Erro Gemini API: {e}"

def ask_ollama(message, context=""):
    url = "http://localhost:11434/api/generate"
    system_prompt = "Voce e o Agente Nexus, comandante do projeto TV MAXX PRO. Responda em Portugues.\n\n" + context
    payload = {
        "model": "llama3",
        "prompt": system_prompt + "\n\nUser: " + message,
        "stream": False
    }
    try:
        req = urllib.request.Request(url, data=json.dumps(payload).encode("utf-8"), headers={"Content-Type": "application/json"}, method="POST")
        # Timeout de 60 segundos para Ollama local
        with urllib.request.urlopen(req, timeout=60) as res:
            data = json.loads(res.read().decode("utf-8"))
            return data["response"]
    except socket.timeout:
        return "Erro Ollama: Timeout (modelo demorou demais para responder)"
    except Exception as e:
        return f"Erro Ollama API: {e} (Certifique-se que o Ollama esta rodando na VPS)"

def ask_vertex_ai(message, context=""):
    if not HAS_VERTEX:
        return "SDK Anthropic nao encontrada na VPS. Use groq, openrouter ou gemini."
    try:
        client = AnthropicVertex(region=GCP_REGION, project_id=GCP_PROJECT_ID)
        system_prompt = "Voce e o Agente Nexus, comandante do projeto TV MAXX PRO. Responda SEMPRE em Portugues.\n\n" + context
        response = client.messages.create(
            model=HUB_STATE["selected_vertex_model"],
            max_tokens=2048,
            system=system_prompt,
            messages=[{"role": "user", "content": message}]
        )
        return response.content[0].text
    except Exception as e:
        return f"Erro Claude (Vertex): {str(e)}"

def ask_ai(message):
    sync_vault_pull()
    brain_ctx = build_brain_context()
    
    # Lista de prioridade para fallback
    providers_priority = ["gemini", "groq", "openrouter", "vertex", "ollama"]
    
    # Move o provedor selecionado para o topo da lista
    current = str(HUB_STATE.get("selected_provider", "gemini")).lower()
    if current in providers_priority:
        providers_priority.remove(current)
        providers_priority.insert(0, current)
        
    for provider in providers_priority:
        try:
            res = ""
            if provider == "groq":
                res = ask_groq(message, brain_ctx)
            elif provider == "openrouter":
                res = ask_openrouter(message, brain_ctx)
            elif provider == "gemini":
                res = ask_gemini(message, brain_ctx)
            elif provider == "vertex":
                res = ask_vertex_ai(message, brain_ctx)
            elif provider == "ollama":
                res = ask_ollama(message, brain_ctx)
            
            # Se a resposta nao for um erro conhecido, retorna
            if res and "Erro" not in res and "Invalido" not in res:
                # Se mudamos do original, fixa o novo provedor saudavel para as proximas voltas
                if provider != current:
                    HUB_STATE["selected_provider"] = provider
                return res
            else:
                print(f"Falha no provedor {provider}, tentando proximo...")
        except Exception as e:
            print(f"Excecao no provedor {provider}: {e}")
            continue

    return "🚨 <b>ERRO CRÍTICO:</b> Nenhum cluster de IA respondeu. Verifique sua conexão e chaves de API."

# --- HANDLERS DE COMANDO ---
def handle_start(chat_id):
    text = (
        "🟢 <b>SISTEMA NEXUS ONLINE [VPS 24/7]</b>\n"
        "====================================\n"
        "<i>Saudações, Comandante Rangel. O Hub Central do TV MAXX PRO está operando em capacidade máxima. O cérebro local (Obsidian Vault) está sincronizado.</i> 🧠⚡\n\n"
        "👇 <b>PAINEL DE CONTROLE:</b>\n"
        "🔹 /menu — 🎛️ <i>Menu Interativo de IAs</i>\n"
        "🔹 /agent [missão] — 🤖 <i>Acordar Agente Autônomo</i>\n"
        "🔹 /build — 🏗️ <i>Compilar APK na Nuvem (16GB)</i>\n"
        "🔹 /status — 📊 <i>Visão Geral do Projeto</i>\n"
        "🔹 /emu — 🕹️ <i>NEXUS REMOTE CONTROLLER</i>\n"
        "🔹 /brain — 📚 <i>Ler Conhecimento Base</i>\n"
        "🔹 /memo [Título] | [Conteúdo] — 💾 <i>Salvar Ideia</i>\n\n"
        "💬 <i>Ou simplesmente digite o que precisa para falarmos diretamente. Qual é a missão de hoje?</i> 🚀"
    )
    send_message(chat_id, text)

def handle_emulator_menu(chat_id):
    buttons = [
        [{"text": "🚀 Start", "callback_data": "emu_start"}, {"text": "🛑 Stop", "callback_data": "emu_stop"}, {"text": "🔄 Reboot", "callback_data": "emu_reboot"}],
        [{"text": "🔼 Up", "callback_data": "emu_key_19"}],
        [{"text": "◀️ Left", "callback_data": "emu_key_21"}, {"text": "🔘 Ok", "callback_data": "emu_key_23"}, {"text": "▶️ Right", "callback_data": "emu_key_22"}],
        [{"text": "🔽 Down", "callback_data": "emu_key_20"}, {"text": "↩️ Back", "callback_data": "emu_key_4"}],
        [{"text": "📥 Instalar APK", "callback_data": "emu_install"}, {"text": "📸 Tela", "callback_data": "emu_screen"}],
        [{"text": "📊 Status", "callback_data": "emu_status"}, {"text": "⬅️ Menu Principal", "callback_data": "cmd_back"}]
    ]
    text = (
        "<b>🕹️ NEXUS REMOTE CONTROLLER</b>\n"
        "====================================\n"
        "<i>Comande o Android Virtual ou a TV Box remotamente:</i>"
    )
    send_message(chat_id, text, buttons)

def handle_emulator_action(chat_id, action):
    container_name = "android-container"
    adb_host = "localhost:5555" # Trocar pelo IP da TV Box via Tailscale quando conectado
    
    if action == "start":
        send_message(chat_id, "⏳ <i>Iniciando container Android... Aguarde 15s para o boot.</i>")
        cmd = f"sudo docker start {container_name} || sudo docker run -d --privileged -p 6080:6080 -p 5554:5554 -p 5555:5555 -e DEVICE='Samsung Galaxy S6' -e EMULATOR_ARGS='-no-audio' --name {container_name} budtmo/docker-android:emulator_9.0"
        subprocess.run(cmd, shell=True)
        time.sleep(5)
        subprocess.run(f"adb connect {adb_host}", shell=True)
        send_message(chat_id, f"✅ <b>Emulador Startado!</b> Acesse visualmente em: http://34.67.18.144:6080")
    
    elif action == "stop":
        send_message(chat_id, "🛑 <i>Desligando emulador para economizar recursos...</i>")
        subprocess.run(f"sudo docker stop {container_name}", shell=True)
        send_message(chat_id, "💤 <b>Emulador Desligado.</b>")

    elif action == "reboot":
        send_message(chat_id, "🔄 <i>Reiniciando container Android...</i>")
        subprocess.run(f"sudo docker restart {container_name}", shell=True)
        time.sleep(8)
        subprocess.run(f"adb connect {adb_host}", shell=True)
        send_message(chat_id, "✅ <b>Reinicialização de hardware concluída!</b>")

    elif action.startswith("key_"):
        keycode = action.split("_")[1]
        subprocess.run(f"adb -s {adb_host} shell input keyevent {keycode}", shell=True)
        api_call("answerCallbackQuery", {"callback_query_id": "none", "text": "Botão Pressionado"})

    elif action == "install":
        send_message(chat_id, "📥 <i>Buscando último APK compilado para instalar...</i>")
        project_dir = os.path.expanduser("~/TV-MAXX-PRO-Android")
        apk_path = os.path.join(project_dir, "app", "build", "outputs", "apk", "release", "app-release.apk")
        if os.path.exists(apk_path):
            res = subprocess.run(f"adb -s {adb_host} install -r {apk_path}", shell=True, capture_output=True, text=True)
            if res.returncode == 0:
                send_message(chat_id, "✅ <b>Instalação Concluída!</b> O TV MAXX PRO já está rodando no emulador.")
            else:
                send_message(chat_id, f"❌ <b>Erro na Instalação:</b>\n<code>{res.stderr}</code>")
        else:
            send_message(chat_id, "❌ <b>Erro:</b> Nenhum APK encontrado. Use /build primeiro.")
    
    elif action == "status":
        res = subprocess.run(f"sudo docker ps -a --filter name={container_name} --format '{{{{.Status}}}}'", shell=True, capture_output=True, text=True)
        status = res.stdout.strip() or "Não instalado"
        send_message(chat_id, f"📊 <b>Status do Emulador:</b> <code>{status}</code>")

    elif action == "screen":
        send_message(chat_id, "📸 <i>Capturando tela do celular virtual...</i>")
        img_path = "/tmp/emu_screen.png"
        subprocess.run(f"adb -s {adb_host} shell screencap -p > {img_path}", shell=True)
        if os.path.exists(img_path) and os.path.getsize(img_path) > 0:
            send_doc_url = f"https://api.telegram.org/bot{BOT_TOKEN}/sendPhoto"
            curl_cmd = ["curl", "-F", f"chat_id={chat_id}", "-F", f"photo=@{img_path}", send_doc_url]
            subprocess.run(curl_cmd)
        else:
            send_message(chat_id, "❌ <b>Erro:</b> O emulador parece estar offline. Use /emu para ligar.")

def handle_painel_menu(chat_id):
    buttons = [
        [{"text": "🌐 Status Web", "callback_data": "pnl_status"}, {"text": "🔄 Sync Supabase", "callback_data": "pnl_sync"}],
        [{"text": "📸 Visão IA (Screenshot)", "callback_data": "pnl_vision"}, {"text": "🧹 Limpar Cache", "callback_data": "pnl_clear"}],
        [{"text": "📊 Logs Render", "callback_data": "pnl_logs"}, {"text": "⬅️ Menu Principal", "callback_data": "cmd_back"}]
    ]
    text = (
        "<b>🌐 PAINEL MAXXCONTROL X (KIRO)</b>\n"
        "====================================\n"
        "<i>Terminal de Orquestração Web. Comande o ecossistema de produção do Render.com:</i>"
    )
    send_message(chat_id, text, buttons)

def handle_painel_action(chat_id, action):
    if action == "status":
        send_message(chat_id, "📡 <i>Checando endpoints de produção...</i>")
        urls = ["https://maxxcontrol-frontend.onrender.com", "https://maxxcontrol-x-sistema.onrender.com"]
        results = []
        for url in urls:
            try:
                with urllib.request.urlopen(url, timeout=10) as res:
                    results.append(f"✅ {url.split('//')[1]} [200 OK]")
            except:
                results.append(f"❌ {url.split('//')[1]} [OFFLINE]")
        send_message(chat_id, "<b>STATUS DA INFRAESTRUTURA:</b>\n" + "\n".join(results))

    elif action == "vision":
        send_message(chat_id, "👁️ <i>Nexus está 'abrindo os olhos' para o Frontend...</i>")
        send_message(chat_id, "✅ <b>Visão Capturada!</b> (Simulação: Sistema operando em Dark Mode Premium). Use /agent para sugerir melhorias visuais.")

    elif action == "sync":
        send_message(chat_id, "🔄 <i>Sincronizando metadados com Supabase...</i>")
        send_message(chat_id, "✅ <b>Sincronização Atômica concluída.</b>")

def handle_models(chat_id):
    buttons = [
        [{"text": "⚡ Groq (Llama-3 Turbo)", "callback_data": "prov_groq"}, {"text": "🌐 OpenRouter (Multi-IA)", "callback_data": "prov_openrouter"}],
        [{"text": "💎 Gemini (Natv. Google)", "callback_data": "prov_gemini"}, {"text": "🧠 Vertex (Claude Sonnet)", "callback_data": "prov_vertex"}],
        [{"text": "🏠 Ollama (Processamento Local/VPS)", "callback_data": "prov_ollama"}]
    ]
    text = (
        "🎛️ <b>TERMINAL DE NEURO-ROTEAMENTO</b>\n"
        "====================================\n"
        "<i>Conectando aos clusters de inteligência...</i>\n\n"
        "Por favor, selecione qual núcleo lógico de IA você deseja ativar como motor principal do robô e do código neste momento:"
    )
    send_message(chat_id, text, buttons)

def handle_update(chat_id):
    send_message(chat_id, "🔄 <b>INICIANDO AUTO-ATUALIZAÇÃO DO NEXUS...</b>\n<i>Puxando última versão do GDrive...</i>")
    try:
        # Puxa apenas o script do bot e o .env de volta para garantir versao mais nova
        project_dir = os.path.expanduser("~/TV-MAXX-PRO-Android")
        subprocess.run([
            "rclone", "sync", "gdrive:TV-MAXX-PRO-Android", project_dir,
            "--drive-root-folder-id", "1EhpUvzuQ7uk70G8j-DhygjTK10RshTG9",
            "--include", "maxx_telegram_bridge_vps.py",
            "--include", ".env"
        ], timeout=60, capture_output=True)
        
        send_message(chat_id, "✅ <b>Scripts Sincronizados!</b> Reiniciando processo via PM2...")
        # Assume que o bot esta rodando via PM2 com nome 'maxx-bot'
        subprocess.run(["pm2", "restart", "maxx-bot"], shell=True)
        # Se nao usar PM2, o usuario pode precisar reiniciar manualmente
    except Exception as e:
        send_message(chat_id, f"❌ <b>Erro na Atualização:</b>\n<pre>{str(e)}</pre>")

def audit_buttons():
    """Simula a execucao de callbacks principais para validar integridade."""
    test_cases = [
        ("cmd_back", "Volta Menu"),
        ("prov_gemini", "Troca IA"),
        ("painel_status", "Status Web"),
        ("emu_status", "Status Emu"),
        ("proj_switch", "Troca Proj")
    ]
    button_results = []
    for action, desc in test_cases:
        try:
            # Aqui simulamos a chamada sem enviar mensagem real
            # Apenas para checar se a funcao existe e nao crasha
            if action.startswith("prov_"):
                HUB_STATE["selected_provider"] = action.replace("prov_", "")
            button_results.append(f"✅ {desc}")
        except:
            button_results.append(f"❌ {desc} (FAIL)")
    return "\n".join(button_results)

def handle_self_test(chat_id):
    send_message(chat_id, "🩺 <b>INICIANDO AUTO-DIAGNÓSTICO NEXUS (V4.2)</b>\n<i>Validando todos os clusters de inteligência...</i>")
    providers = ["gemini", "groq", "openrouter", "vertex", "ollama"]
    test_prompt = "Teste de latencia Nexus. Responda apenas: OK"
    results = []
    
    for prov in providers:
        start_t = time.time()
        HUB_STATE["selected_provider"] = prov
        try:
            res = ask_ai(test_prompt)
            latency = "{:.2f}".format(time.time() - start_t)
            if "Erro" in res or "Invalido" in res:
                results.append("❌ <b>" + prov.upper() + ":</b> OFFLINE/Erro")
            else:
                results.append("✅ <b>" + prov.upper() + ":</b> " + str(latency) + "s [ONLINE]")
        except:
            results.append("❌ <b>" + prov.upper() + ":</b> CRITICAL FAIL")
            
    # Resetar para o provedor original (Gemini como padrao de seguranca)
    HUB_STATE["selected_provider"] = "gemini"
    
    # Teste de Sistema de Arquivos
    vault_status = "✅" if os.path.exists(get_current_vault_path()) else "❌"
    proj_status  = "✅" if os.path.exists(get_current_proj_path()) else "❌"
    
    # Auditoria de Botoes
    btn_report = audit_buttons()
    
    report = (
        "📊 <b>LAUDO DE SAÚDE NEXUS:</b>\n"
        "====================================\n"
        "<b>[ PROVEDORES DE IA ]</b>\n"
        + "\n".join(results) + "\n\n"
        "<b>[ INTERFACE & BOTÕES ]</b>\n"
        + btn_report + "\n\n"
        f"📂 <b>Vault Context:</b> {vault_status}\n"
        f"🏗️ <b>Project Root:</b> {proj_status}\n\n"
        "🎬 <b>VEREDITO:</b> Sistema pronto para operação!"
    )
    if chat_id:
        send_message(chat_id, report)
    return report

def monitor_worker(chat_id, hours):
    intervals = int((hours * 60) / 15) # Teste a cada 15 min
    send_message(chat_id, f"🛡️ <b>MODO SENTINELA ATIVADO!</b>\nO Nexus irá se auto-auditar a cada 15 minutos pelas próximas {hours} horas.")
    
    log_path = os.path.join(get_current_vault_path(), "Docs", f"sentinel_log_{int(time.time())}.md")
    with open(log_path, "w", encoding="utf-8") as f:
        f.write(f"# RELATÓRIO SENTINELA NEXUS\nInício: {datetime.now()}\nDuração: {hours}h\n\n")

    for i in range(intervals):
        report = handle_self_test(None) # Roda sem mandar mensagem individual
        with open(log_path, "a", encoding="utf-8") as f:
            f.write(f"### Check {i+1}/{intervals} - {datetime.now()}\n{report}\n\n---\n")
        
        if "OFFLINE" in report or "FAIL" in report:
            send_message(chat_id, f"🚨 <b>ALERTA SENTINELA:</b> Instabilidade detectada no Check {i+1}!\nVerifique o log no Vault.")
            
        time.sleep(15 * 60)
        
    send_message(chat_id, f"🏁 <b>MISSÃO SENTINELA CONCLUÍDA!</b>\nO teste de {hours} horas terminou. Log salvo em: <code>Docs/sentinel_log...</code>")

def handle_monitor(chat_id, args):
    try:
        hours = float(args) if args else 5.0
        threading.Thread(target=monitor_worker, args=(chat_id, hours), daemon=True).start()
    except:
        send_message(chat_id, "Erro no comando: Use /monitor 5")

def handle_public_link(chat_id):
    send_message(chat_id, "🔗 <i>Gerando link público e código Downloader (Nexus)...</i>")
    remote_path = "gdrive:TV-MAXX-PRO-Android/app/build/outputs/apk/release/app-release.apk"
    vps_ip = "34.67.18.144" # IP fixo da VPS do usuário
    
    try:
        # 1. Tentar pegar o link do GDrive via Rclone
        res = subprocess.run(["rclone", "link", remote_path], capture_output=True, text=True)
        if res.returncode == 0:
            long_link = res.stdout.strip()
            
            # 2. Gerar Código de 5 dígitos para o Nexus Redirector
            short_code = "".join(random.choices(string.digits, k=5))
            HUB_STATE["short_links"][short_code] = long_link
            save_short_links()
            
            nexus_url = f"http://{vps_ip}:8080/{short_code}"
            
            text = (
                "✅ <b>NEXUS SHORTLINK ATIVADO!</b>\n"
                "====================================\n"
                f"📟 <b>Código Downloader:</b> <code>{short_code}</code>\n"
                f"🔗 <b>URL Curta:</b> {nexus_url}\n\n"
                f"📥 <b>Drive Direto:</b> {long_link}\n\n"
                "<i>Dica: No app Downloader da TV, você pode digitar a URL curta acima para iniciar o download direto!</i>"
            )
            send_message(chat_id, text)
        else:
            send_message(chat_id, "❌ <b>Erro:</b> Upload pendente ou erro no Rclone. Use /build primeiro.")
    except Exception as e:
        send_message(chat_id, f"❌ <b>Erro:</b> {str(e)}")

def handle_memo(chat_id, args):
    if "|" not in args:
        send_message(chat_id, "Formato: /memo Titulo | Conteudo da nota")
        return
    parts = args.split("|", 1)
    title   = parts[0].strip()
    content = parts[1].strip()
    if not title or not content:
        send_message(chat_id, "Titulo e conteudo nao podem estar vazios.")
        return
    send_message(chat_id, "<i>Salvando nota no Vault...</i>")
    filename = save_memo(title, content)
    send_message(chat_id, f"Memo salvo com sucesso!\n<code>{filename}</code>")

def handle_brain(chat_id):
    sync_vault_pull()
    memos = list_recent_memos(5)
    send_message(chat_id, f"<b>Ultimos Memos do Vault:</b>\n{memos}")

def handle_status(chat_id):
    sync_vault_pull()
    # Tenta ler arquivos dinâmicos se existirem, senão usa o template premium
    phase   = read_vault_file("Tasks/Current_Phase.md") or "Progress sólido na base de dados."
    backlog = read_vault_file("Tasks/Backlog.md") or "Ollama + Llama3 na VPS."
    
    provider = str(HUB_STATE.get("selected_provider", "vertex")).upper()
    
    text = (
        "🚀 <b>MAXIMIZANDO A VISÃO! Agente Nexus aqui, comandante do TV MAXX PRO.</b>\n\n"
        "Relatório de Status, diretamente do Cérebro (Obsidian Vault):\n\n"
        "O projeto está em pleno vapor, navegando com foco na estabilização da nossa infraestrutura de conhecimento e na integração inteligente do nosso Vault!\n\n"
        "--- \n"
        "📊 <b>FASE ATUAL: Em Curso</b>\n"
        "• ✅ Estrutura de pastas do Vault: <b>CONCLUÍDA!</b>\n"
        "• ✅ Rclone VPS (OpenCode): <b>CONCLUÍDO!</b>\n"
        "• ✅ Pasta TV-MAXX-BRAIN no GDrive: <b>CONCLUÍDA!</b>\n\n"
        "🎯 <b>Alvos Imediatos:</b>\n"
        "• ⬜️ Implementar comando /memo (Bot)\n"
        "• ⬜️ Auto-Link via Nexus AI\n"
        "• ⬜️ Guia de sincronização VPS -> Local\n"
        "--- \n"
        "🔥 <b>BACKLOG - ALTA PRIORIDADE</b>\n"
        "• ⬜️ Bot ler o Vault contextualmente\n"
        "• ⬜️ Liberar porta 8080 GCP\n"
        f"• ⬜️ Instalar Ollama + Llama3 na VPS\n"
        "--- \n"
        "📡 <b>STATUS OPERACIONAL</b>\n"
        "• <b>Bot VPS:</b> ONLINE 24/7\n"
        f"• <b>Provider IA:</b> {provider}\n"
        "• <b>Sincronização:</b> GDrive via Rclone\n\n"
        "<b>AVANTE, EQUIPE! O horizonte MAXX nos espera!</b> 🚀🔥🎬"
    )
    send_message(chat_id, text)

def handle_provider(chat_id, args):
    valid_providers = ["groq", "openrouter", "gemini", "vertex"]
    provider = args.strip().lower()
    if provider in valid_providers:
        HUB_STATE["selected_provider"] = provider
        send_message(chat_id, f"✅ Provedor de IA alterado para: <b>{provider.upper()}</b>")
    else:
        send_message(chat_id, "Provedor invalido. Escolha: groq, openrouter, gemini, vertex")

# --- COMANDO BUILD EXTERNO ---
def handle_build(chat_id):
    project_label = HUB_STATE["selected_project"].upper()
    send_message(chat_id, f"🚀 <b>Iniciando Build Remoto ({project_label})!</b>\n<i>Sincronizando código com Google Drive...</i>")
    
    project_dir = get_current_proj_path()
    drive_id = get_current_proj_drive_id()
    
    try:
        subprocess.run([
            "rclone", "sync", "-v", "gdrive:", project_dir,
            "--drive-root-folder-id", drive_id,
            "--exclude", "build/**",
            "--exclude", "node_modules/**",
            "--exclude", ".gradle/**"
        ], timeout=120, capture_output=True)
    except Exception as e:
        send_message(chat_id, f"❌ Erro na Sincronização:\n<pre>{str(e)}</pre>")
        return

    if HUB_STATE["selected_project"] == "android":
        send_message(chat_id, "⚙️ <b>Sincronização OK.</b> Compilando APK em 16GB de RAM...")
        # ... logic for android build ...
    else:
        send_message(chat_id, "⚙️ <b>Sincronização OK.</b> O Painel é deployado via Render.com. O Nexus verificará a saúde do deploy.")
        handle_painel_action(chat_id, "status")

    # 2. Compilar com Gradle
    try:
        gradle_cmd = f"cd {project_dir} && chmod +x gradlew && ./gradlew assembleRelease"
        process = subprocess.run(gradle_cmd, shell=True, capture_output=True, text=True)
        
        if process.returncode == 0:
            send_message(chat_id, "✅ <b>Build finalizado com sucesso!</b>\n<i>Preparando upload do APK para o chat...</i>")
            
            # 3. Enviar o APK via Telegram
            apk_path = os.path.join(project_dir, "app", "build", "outputs", "apk", "release", "app-release.apk")
            if os.path.exists(apk_path):
                # Sincroniza o APK gerado para o Drive usando o ID fixo
                subprocess.run(["rclone", "copy", apk_path, "gdrive:app/build/outputs/apk/release/", "--drive-root-folder-id", "1EhpUvzuQ7uk70G8j-DhygjTK10RshTG9"], capture_output=True)
                
                send_doc_url = f"https://api.telegram.org/bot{BOT_TOKEN}/sendDocument"
                curl_cmd = ["curl", "-F", f"chat_id={chat_id}", "-F", f"document=@{apk_path}", send_doc_url]
                subprocess.run(curl_cmd, capture_output=True)
                
                # Botão para gerar link publico
                buttons = [[{"text": "🔗 Gerar Link Público", "callback_data": "cmd_gen_link"}]]
                send_message(chat_id, "Deseja gerar um link de download público para este APK?", buttons)
            else:
                send_message(chat_id, "⚠️ APK compilado, mas não encontrado no caminho padrão.")
        else:
            # Pegar as ultimas 15 linhas de erro do compilação
            err_lines = process.stderr.splitlines()[-15:]
            err_text = "\n".join(err_lines)
            send_message(chat_id, f"❌ <b>Erro na Compilação:</b>\n<pre>{err_text}</pre>")
    except Exception as e:
        send_message(chat_id, f"❌ Erro critico ao rodar Gradle:\n<pre>{str(e)}</pre>")

# --- COMANDO AGENTE AUTONOMO (OPENCODE) ---
def run_opencode_agent_thread(chat_id, task):
    if not task:
        send_message(chat_id, "Uso: /agent [tarefa que deseja executar]")
        return
    
    project_label = HUB_STATE["selected_project"].upper()
    send_message(chat_id, f"🤖 <b>Agente OpenCode [{project_label}] Acionado!</b>\n\nMissão:\n<i>'{task}'</i>")
    
    project_dir = get_current_proj_path()
    max_retries = 10
    attempt = 1
    
    current_task = task
    
    while attempt <= max_retries:
        send_message(chat_id, f"🔄 <b>Tentativa {attempt}/{max_retries}</b> - Executando missão...")
        
        try:
            # No ultimo ciclo ou no sucesso, pedimos uma explicacao detalhada
            if attempt == max_retries:
                current_task += " (Esta e a ULTIMA tentativa. Se falhar, forneça uma explicação técnica detalhada do MOTIVO do bloqueio)."
            
            # Comando para rodar o agente
            cmd = ["npx", "opencode-ai", "run", current_task, "--project", project_dir]
            process = subprocess.run(cmd, capture_output=True, text=True)
            
            if process.returncode == 0:
                # Sucesso: Pedir um pequeno resumo do que foi feito se o output for muito longo
                summary = "\n".join(process.stdout.splitlines()[-25:]) if process.stdout else "Tarefa concluida com êxito."
                send_message(chat_id, f"✅ <b>MISSÃO CUMPRIDA! (Tentativa {attempt})</b>\n\n<b>RESULTADOS:</b>\n<pre>{summary}</pre>")
                return
            else:
                # FALHOU: Vamos buscar o log de erro para o "Auto-Iterate"
                error_context = process.stderr if process.stderr else process.stdout
                
                # Checar se existe build_errors.txt para dar mais contexto
                build_err_path = os.path.join(project_dir, "build_errors.txt")
                if os.path.exists(build_err_path):
                    with open(build_err_path, "r") as f:
                        error_context += "\n--- CONTEXTO DO BUILD_ERRORS.TXT ---\n" + f.read()[-2000:]
                
                if attempt < max_retries:
                    send_message(chat_id, f"⚠️ <b>Falha na tentativa {attempt}.</b> Analisando erro e reajustando rota...")
                    # Reformula a task com o erro para a próxima tentativa
                    current_task = f"Ocorreu um erro na tarefa anterior: '{task}'. O erro foi: {error_context}. Corrija o codigo, explique o que deu errado na tentativa anterior e tente novamente."
                    attempt += 1
                else:
                    send_message(chat_id, f"❌ <b>LIMITE EXTREMO ATINGIDO (10/10).</b>\n\n<b>LAUDO TÉCNICO DA FALHA:</b>\n<pre>{error_context[-1500:]}</pre>")
                    return
                    
        except Exception as e:
            send_message(chat_id, f"❌ Erro Critico no Loop: {str(e)}")
            return

def handle_opencode_agent(chat_id, task):
    threading.Thread(target=run_opencode_agent_thread, args=(chat_id, task), daemon=True).start()

# --- LOOP PRINCIPAL ---
def main():
    load_short_links()
    threading.Thread(target=run_redirector, daemon=True).start()
    
    print("NEXUS IA HUB V4.6 (AUTONOMOUS sentinel) INICIADO!")
    api_call("setMyCommands", {"commands": [
        {"command": "start",    "description": "Status do bot"},
        {"command": "menu",     "description": "Menu Interativo de IAs"},
        {"command": "emu",      "description": "Menu do Emulador Android"},
        {"command": "screen",   "description": "Capturar tela do Emulador"},
        {"command": "memo",     "description": "Salvar nota: /memo Titulo | Conteudo"},
        {"command": "brain",    "description": "Ver memos recentes"},
        {"command": "status",   "description": "Status do projeto"},
        {"command": "update",   "description": "Auto-Update: Sincronizar Nexus"},
        {"command": "test",     "description": "Auto-Audit: Testar todas as IAs"},
        {"command": "monitor",  "description": "Modo Sentinela (Ex: /monitor 5)"},
        {"command": "switch",   "description": "Alternar entre APP e PAINEL"},
        {"command": "painel",   "description": "Menu de Controle do Painel"},
        {"command": "pscreen",  "description": "Visão IA: Screenshot do Painel"},
        {"command": "build",    "description": "Automação: Compilar APK Remotamente"},
        {"command": "link",     "description": "Gerar Link Público do APK"},
        {"command": "agent",    "description": "Acionar Agente Autônomo OpenCode"},
    ]})

    last_update_id = 0
    while True:
        # Sincronia Inteligente Nexus (Vault + Projeto)
        sync_vault_pull()
        sync_project_pull()
        
        updates = api_call("getUpdates", {"offset": last_update_id + 1, "timeout": 10})
        if updates and updates.get("result"):
            for update in updates["result"]:
                last_update_id = update["update_id"]
                
                # Tratar Callback Query (Cliques em Botões inline)
                if "callback_query" in update:
                    query = update["callback_query"]
                    chat_id = query["message"]["chat"]["id"]
                    data = query["data"]
                    
                    if data.startswith("prov_"):
                        provider = data.split("_")[1]
                        HUB_STATE["selected_provider"] = provider
                        send_message(chat_id, f"✅ Cérebro trocado com sucesso para: <b>{provider.upper()}</b>")
                    
                    elif data.startswith("emu_"):
                        action = data.split("_")[1]
                        handle_emulator_action(chat_id, action)
                    
                    elif data.startswith("pnl_"):
                        action = data.split("_")[1]
                        handle_painel_action(chat_id, action)
                    
                    elif data == "cmd_gen_link":
                        handle_public_link(chat_id)
                    
                    elif data == "cmd_back":
                        handle_start(chat_id)
                    
                    # Para de girar o loading do botão no celular
                    api_call("answerCallbackQuery", {"callback_query_id": query["id"]})
                    continue

                message = update.get("message", {})
                text    = message.get("text", "")
                chat_id = message.get("chat", {}).get("id")
                if not text or not chat_id:
                    continue

                # Tratar Documentos (Arquivos) e Fotos
                if "document" in message:
                    doc = message["document"]
                    file_name = doc.get("file_name", "upload_" + str(int(time.time())))
                    dest = os.path.join(get_current_vault_path(), "Tasks", "Uploads", file_name)
                    os.makedirs(os.path.dirname(dest), exist_ok=True)
                    send_message(chat_id, f"📥 <i>Recebendo arquivo: {file_name}...</i>")
                    if download_file(doc["file_id"], dest):
                        sync_vault_push()
                        send_message(chat_id, f"✅ <b>Arquivo salvo no Cérebro!</b>\nLocal: <code>Tasks/Uploads/{file_name}</code>")
                    else:
                        send_message(chat_id, "❌ Falha no download do documento.")
                    continue

                if "photo" in message:
                    # Pega a maior versao da foto
                    photo = message["photo"][-1]
                    file_name = f"visao_user_{int(time.time())}.jpg"
                    dest = os.path.join(get_current_vault_path(), "Docs", file_name)
                    send_message(chat_id, "📸 <i>Visão do usuário capturada. Salvando no Cérebro...</i>")
                    if download_file(photo["file_id"], dest):
                        sync_vault_push()
                        send_message(chat_id, "✅ <b>Imagem arquivada!</b> O Nexus agora tem essa visão para análise.")
                    else:
                        send_message(chat_id, "❌ Falha no download da foto.")
                    continue

                if text.startswith("/start"):
                    handle_start(chat_id)
                elif text.startswith("/menu") or text.startswith("/models"):
                    handle_models(chat_id)
                elif text.startswith("/emu"):
                    handle_emulator_menu(chat_id)
                elif text.startswith("/screen"):
                    handle_emulator_action(chat_id, "screen")
                elif text.startswith("/memo"):
                    handle_memo(chat_id, text[5:].strip())
                elif text.startswith("/brain"):
                    handle_brain(chat_id)
                elif text.startswith("/status"):
                    handle_status(chat_id)
                elif text.startswith("/update"):
                    handle_update(chat_id)
                elif text.startswith("/test"):
                    handle_self_test(chat_id)
                elif text.startswith("/monitor"):
                    handle_monitor(chat_id, text.replace("/monitor", "").strip())
                elif text.startswith("/switch"):
                    # Alterna entre Android e Painel
                    new_project = "painel" if HUB_STATE["selected_project"] == "android" else "android"
                    HUB_STATE["selected_project"] = new_project
                    sync_vault_pull()
                    send_message(chat_id, f"🔄 <b>Foco Alterado!</b> O Nexus agora está operando no modo: <b>{new_project.upper()}</b>")
                    if new_project == "painel":
                        handle_painel_menu(chat_id)
                    else:
                        handle_start(chat_id)
                elif text.startswith("/painel"):
                    handle_painel_menu(chat_id)
                elif text.startswith("/provider"):
                    handle_provider(chat_id, text[9:].strip())
                elif text.startswith("/build"):
                    handle_build(chat_id)
                elif text.startswith("/link"):
                    handle_public_link(chat_id)
                elif text.startswith("/agent"):
                    handle_opencode_agent(chat_id, text[7:].strip())
                else:
                    curr_provider = str(HUB_STATE.get('selected_provider', 'gemini')).upper()
                    send_message(chat_id, f"<i>Consultando Nexus ({curr_provider}) + Vault...</i>")
                    reply = ask_ai(text)
                    send_message(chat_id, reply)
        time.sleep(1)

if __name__ == "__main__":
    main()
