#!/usr/bin/env bash
# Temporary porting aid: prints parts of the decompiled Minecraft (and loader) sources into the CI log.
# Each line of tools/ci/probe.txt is "path/inside/sources/jar.java [grep -E pattern]"; with no pattern
# the whole file is printed. Lines starting with "find " list matching file names instead.
set -u
JARS=$( (find . "$HOME/.gradle" -name '*sources*.jar' 2>/dev/null) | grep -iE 'neoforge|vanilla|minecraft|moddev|fabric-api|loom' | sort -u)
echo "PROBE jars:"; echo "$JARS" | sed 's/^/PROBE   /'
while IFS= read -r line; do
  [ -z "$line" ] && continue
  case "$line" in \#*) continue;; esac
  if [[ "$line" == find\ * ]]; then
    pat=${line#find }
    for j in $JARS; do unzip -Z1 "$j" 2>/dev/null | grep -E "$pat" | sed "s|^|PROBE find $(basename "$j"): |"; done | sort -u | head -60
    continue
  fi
  path=${line%% *}; pattern=""; [ "$path" != "$line" ] && pattern=${line#* }
  found=0
  for j in $JARS; do
    if unzip -Z1 "$j" 2>/dev/null | grep -qx "$path"; then
      found=1
      echo "PROBE ===== $path ($(basename "$j"))"
      if [ -n "$pattern" ]; then unzip -p "$j" "$path" | grep -nE "$pattern" | sed 's/^/PROBE /' | head -80
      else unzip -p "$j" "$path" | sed 's/^/PROBE /' | head -400; fi
      break
    fi
  done
  [ $found = 0 ] && echo "PROBE ===== $path NOT FOUND"
done < tools/ci/probe.txt
exit 0
