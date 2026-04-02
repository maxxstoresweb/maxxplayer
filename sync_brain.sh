#!/bin/bash
# sync_brain.sh - Sincroniza o vault Obsidian entre VPS e Google Drive
# Adicionar ao cron: */5 * * * * /home/user/tv-maxx-bot/sync_brain.sh

VAULT_LOCAL=~/tv-maxx-brain
VAULT_REMOTE="gdrive:TV-MAXX-BRAIN"
LOG=~/tv-maxx-bot/sync.log

echo "[$(date '+%Y-%m-%d %H:%M:%S')] Sincronizando vault..." >> $LOG

# Pull do Google Drive para VPS
rclone sync "$VAULT_REMOTE" "$VAULT_LOCAL" --quiet 2>> $LOG

if [ $? -eq 0 ]; then
    echo "[$(date '+%Y-%m-%d %H:%M:%S')] Sync concluido com sucesso." >> $LOG
else
    echo "[$(date '+%Y-%m-%d %H:%M:%S')] ERRO no sync!" >> $LOG
fi
