#!/usr/bin/env bash
set -euo pipefail

SRC="${1:-/home/rangel/Imagens/MAXX PLAYER-Android}"
DST="${2:-/home/rangel/Documentos/GitHub/maxxplayer}"

sync_once() {
  mkdir -p "$DST/.reversa"
  rsync -a --delete "$SRC/.reversa/technical-diary/" "$DST/.reversa/technical-diary/"
  rsync -a --delete "$SRC/.reversa/agent-memory/" "$DST/.reversa/agent-memory/"
  rsync -a --delete "$SRC/.reversa/reports/" "$DST/.reversa/reports/"
  rsync -a --delete "$SRC/_reversa_bugs/" "$DST/_reversa_bugs/"

  cd "$DST"
  if [[ -n "$(git status --porcelain .reversa/technical-diary .reversa/agent-memory .reversa/reports _reversa_bugs)" ]]; then
    NOW=$(date '+%Y-%m-%d %H:%M %z')
    git add .reversa/technical-diary .reversa/agent-memory .reversa/reports _reversa_bugs
    git commit -m "docs(reversa-sync): [$NOW] Sincroniza diarios, memorias de agentes, reports e bugs em tempo real"
    echo "[$NOW] Commit criado com atualizacoes de diarios/agentes/bugs."
  else
    echo "Nenhuma alteracao nova em diarios, agentes ou bugs."
  fi
}

if [[ "${3:-}" == "--watch" ]]; then
  echo "Monitorando diarios, memorias de agentes e bugs em tempo real em: $SRC"
  while true; do
    sync_once
    sleep 15
  done
else
  sync_once
fi
