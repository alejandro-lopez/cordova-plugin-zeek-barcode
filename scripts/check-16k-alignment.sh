#!/usr/bin/env bash
set -euo pipefail
artifact=${1:?usage: check-16k-alignment.sh app.apk|app.aab}
[[ -f "$artifact" ]] || { echo "artifact not found: $artifact" >&2; exit 2; }
tmp=$(mktemp -d); trap 'rm -r "$tmp"' EXIT
unzip -qq "$artifact" 'lib/*/*.so' -d "$tmp" 2>/dev/null || true
count=0
while IFS= read -r -d '' so; do
  count=$((count+1)); out=$(llvm-readelf -l "$so")
  if awk '/ LOAD / { if ($NF != "0x4000" && $NF != "0x10000") bad=1 } END { exit bad }' <<<"$out"; then :; else echo "unaligned ELF: $so" >&2; exit 1; fi
done < <(find "$tmp" -name '*.so' -print0)
echo "PASS: checked $count native libraries for 16 KB-compatible LOAD alignment"
