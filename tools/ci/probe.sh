#!/usr/bin/env bash
# Temporary porting aid: prints Minecraft method signatures into the CI log with javap.
# Each line of tools/ci/probe.txt is "fully.qualified.ClassName [grep -E pattern]";
# "find <pattern>" lists class files whose path matches instead.
set -u
JARS=$( (find common/build/moddev neoforge/build/moddev "$HOME/.gradle/caches/fabric-loom" .gradle -name '*.jar' 2>/dev/null) | grep -vE 'sources|resources' | sort -u)
echo "PROBE jars:"; for j in $JARS; do echo "PROBE   $j $(stat -c %s "$j")"; done
VANILLA=$(echo "$JARS" | grep -E 'common/build/moddev/artifacts/vanilla' | head -1)
NEO=$(echo "$JARS" | grep -E 'neoforge/build/moddev/artifacts/neoforge-[0-9.]+(-beta)?\.jar' | head -1)
echo "PROBE vanilla=$VANILLA neo=$NEO"
while IFS= read -r line; do
  [ -z "$line" ] && continue
  case "$line" in \#*) continue;; esac
  if [[ "$line" == cfr\ * ]]; then
    # "cfr Class.Name method": decompile one method (needs network for the decompiler)
    [ -f /tmp/cfr.jar ] || curl -sSL -o /tmp/cfr.jar https://repo1.maven.org/maven2/org/benf/cfr/0.152/cfr-0.152.jar
    rest=${line#cfr }; cls=${rest%% *}; method=${rest#* }
    echo "PROBE ===== cfr $cls $method"
    rm -rf /tmp/cfrcls && mkdir -p /tmp/cfrcls && (cd /tmp/cfrcls && unzip -q -o "$OLDPWD/$VANILLA" "${cls//.//}.class")
    java -jar /tmp/cfr.jar --extraclasspath "$VANILLA" --methodname "$method" "/tmp/cfrcls/${cls//.//}.class" 2>&1 | sed 's/^/PROBE /' | head -120
    continue
  fi
  if [[ "$line" == find\ * ]]; then
    unzip -Z1 "$VANILLA" | grep -E "${line#find }" | sed 's/^/PROBE find: /' | head -60
    continue
  fi
  cls=${line%% *}; pattern=""; [ "$cls" != "$line" ] && pattern=${line#* }
  echo "PROBE ===== $cls"
  for j in "$VANILLA" "$NEO"; do
    [ -z "$j" ] && continue
    if out=$(javap -p -cp "$j" "$cls" 2>/dev/null); then
      if [ -n "$pattern" ]; then echo "$out" | grep -E "$pattern" | sed 's/^/PROBE /' | head -80
      else echo "$out" | sed 's/^/PROBE /' | head -300; fi
      break
    fi
  done
done < tools/ci/probe.txt
exit 0
