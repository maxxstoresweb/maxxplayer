import os
import time
import subprocess
import requests

# --- CONFIGURAÇÃO ---
TELEGRAM_TOKEN = "SEU_TOKEN_AQUI"
CHAT_ID = "SEU_CHAT_ID_AQUI"
PROJECT_PATH = r"G:\Meu Drive\TV-MAXX-PRO-Android"
LOG_FILE = os.path.join(PROJECT_PATH, "build_errors.txt")
ADB_PATH = r"R:\adb\adb.exe"

def send_telegram(message):
    try:
        url = f"https://api.telegram.org/bot{TELEGRAM_TOKEN}/sendMessage"
        payload = {"chat_id": CHAT_ID, "text": message, "parse_mode": "Markdown"}
        requests.post(url, json=payload)
    except Exception as e:
        print(f"Erro ao enviar Telegram: {e}")

def check_build_errors():
    if not os.path.exists(LOG_FILE):
        return

    with open(LOG_FILE, 'r', encoding='utf-8') as f:
        content = f.read()

    if "FAILED" in content or "error:" in content.lower():
        print("🚨 Build Error Detectado!")
        # Extrair apenas os erros principais para não poluir o Telegram
        errors = [line for line in content.split('\n') if "error:" in line.lower() or "Unresolved reference" in line][:5]
        msg = "⚠️ *SENTINELA MAXX: FALHA NO BUILD*\n\n"
        msg += "\n".join(errors)
        msg += "\n\n💡 *Dica:* A IA da VPS pode ter injetado código incompatível. Verifique MainActivity.kt."
        send_telegram(msg)
        
        # Limpar o log após notificar para não repetir
        with open(LOG_FILE, 'w') as f: f.write("")

def monitor_adb():
    try:
        # Pega a última linha do logcat filtrando por erros do app
        result = subprocess.run([ADB_PATH, "logcat", "-d", "com.tvmaxx.pro:E", "*:S"], capture_output=True, text=True)
        if result.stdout:
            lines = result.stdout.strip().split('\n')[-3:]
            msg = "🔥 *SENTINELA MAXX: ERRO EM RUNTIME*\n\n"
            msg += "\n".join(lines)
            send_telegram(msg)
    except Exception as e:
        pass

if __name__ == "__main__":
    print("🛰️ Sentinela TV MAXX PRO Ativado (Foco: App Android)")
    while True:
        check_build_errors()
        # monitor_adb() # Ativar se estiver com dispositivo conectado
        time.sleep(10) # Verifica a cada 10 segundos
