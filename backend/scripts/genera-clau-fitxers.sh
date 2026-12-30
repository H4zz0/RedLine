#!/usr/bin/env bash
# Versio Linux de genera-clau-fitxers.ps1: crea la clau AES256_GCM de Tink (C01) i la desa al .env
# de l'arrel del repo, que no es puja mai. No la mostra per pantalla.
# Us, des de l'arrel:  ./backend/scripts/genera-clau-fitxers.sh
set -euo pipefail
cd "$(dirname "$0")/../.."

[ -f .env ] || { echo "Primer fes: cp .env.example .env"; exit 1; }
if grep -q "^REDLINE_FILE_KEYSET=..*" .env; then
  echo "REDLINE_FILE_KEYSET ja te valor al .env. No es canvia: els fitxers ja xifrats deixarien de poder-se llegir."
  exit 0
fi

# Format de Tink per a una clau AES256_GCM: camp 3 (0x1A), longitud 32 (0x20) i els 32 bytes de la clau.
value=$( { printf '\x1a\x20'; head -c 32 /dev/urandom; } | base64 | tr -d '\n')
keyid=$(( $(od -An -N4 -tu4 /dev/urandom | tr -d ' ') & 0x7FFFFFFF ))
[ "$keyid" -eq 0 ] && keyid=1
keyset="{\"primaryKeyId\":$keyid,\"key\":[{\"keyData\":{\"typeUrl\":\"type.googleapis.com/google.crypto.tink.AesGcmKey\",\"value\":\"$value\",\"keyMaterialType\":\"SYMMETRIC\"},\"status\":\"ENABLED\",\"keyId\":$keyid,\"outputPrefixType\":\"TINK\"}]}"

grep -v "^REDLINE_FILE_KEYSET=" .env > .env.tmp
echo "REDLINE_FILE_KEYSET='$keyset'" >> .env.tmp
mv .env.tmp .env
chmod 600 .env
echo "Clau creada i desada al .env."
