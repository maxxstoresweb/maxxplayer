
import sys
import subprocess
import os
import json
import base64
from datetime import datetime

# Configurações de Ambiente
ADB_PATH = "adb" # Na VPS o ADB costuma estar no path
TV_IP = os.getenv("NEXUS_TV_IP", "100.x.y.z") # Substituiremos pelo seu IP Tailscale

def run_adb(command):
    try:
        full_cmd = f"{ADB_PATH} -s {TV_IP} {command}"
        result = subprocess.run(full_cmd, shell=True, capture_output=True, text=True)
        return result.stdout, result.stderr
    except Exception as e:
        return "", str(e)

def get_screenshot():
    timestamp = datetime.now().strftime("%Y%m%d_%H%M%S")
    path = f"/tmp/screen_{timestamp}.png"
    run_adb(f"shell screencap -p /sdcard/screen.png")
    run_adb(f"pull /sdcard/screen.png {path}")
    if os.path.exists(path):
        with open(path, "rb") as f:
            return base64.b64encode(f.read()).decode('utf-8')
    return "Erro ao capturar tela"

def main():
    # Estrutura simplificada do protocolo MCP para ferramentas de IA
    if len(sys.argv) < 2:
        print("Nexus MCP Server Online. Aguardando ordens de IA...")
        return

    command = sys.argv[1]
    
    if command == "connect":
        out, err = run_adb(f"connect {TV_IP}")
        print(json.dumps({"status": "ok", "output": out, "error": err}))
    
    elif command == "screenshot":
        img_b64 = get_screenshot()
        print(json.dumps({"status": "ok", "image_b64": img_b64}))
    
    elif command == "get_logs":
        out, err = run_adb("logcat -d *:E")
        print(json.dumps({"status": "ok", "logs": out}))

    elif command == "key":
        key_code = sys.argv[2] if len(sys.argv) > 2 else "23" # Default OK
        run_adb(f"shell input keyevent {key_code}")
        print(json.dumps({"status": "ok", "key": key_code}))

if __name__ == "__main__":
    main()
