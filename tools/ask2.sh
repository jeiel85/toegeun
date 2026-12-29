#!/bin/bash
# tools/ask.sh <id> [...]: asks Codex's image tool for the pictures described in art/prompts/<id>.txt (style in art/prompts/_style.txt, pictures to look at in <id>.refs), into art/new/<id>.png. What is there already is left alone.
cd "$(dirname "$0")/.." || exit 1; root=$PWD
one() {
  id=$1; [ -s "art/new/$id.png" ] && { echo "$id: there"; return; }; [ -s "art/prompts/$id.txt" ] || { echo "$id: no prompt"; return; }
  refs=(); [ -f "art/prompts/$id.refs" ] && while read -r r; do [ -n "$r" ] && { [ -s "$root/art/new/$r.png" ] || { echo "$id: waits for $r"; return; }; refs+=(-i "$root/art/new/$r.png"); }; done < "art/prompts/$id.refs"
  d="art/log/$id"; mkdir -p "$d"; cd "$d" || return
  timeout 900 codex exec -c "mcp_servers={}" -m gpt-6.1-sol -c model_reasoning_effort=low --sandbox workspace-write --skip-git-repo-check "Use your image generation tool to create exactly ONE image and save the PNG as picture.png in the current folder. Do not draw it with code and do not post-process it. $(cat "$root/art/prompts/$id.txt") $(cat "$root/art/prompts/_style.txt")" "${refs[@]}" < /dev/null > log.txt 2>&1
  cd "$root" || return; [ -s "$d/picture.png" ] && mv "$d/picture.png" "art/new/$id.png" && echo "$id: drawn" || echo "$id: FAILED $(grep -iE 'error|limit|try again' "$d/log.txt" | tail -1 | cut -c1-200)"
}
export -f one; export root
printf '%s\0' "$@" | xargs -0 -r -P 2 -n 1 bash -c 'one "$0"'
