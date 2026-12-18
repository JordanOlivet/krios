#!/usr/bin/env bash
# Waits until a dev client reaches its menu, fails, or times out.
# Arguments: the run's log file, the background output file, and the start epoch in seconds.
log="$1"
gradle_out="$2"
started="$3"
deadline=$(( $(date +%s) + 300 ))
while [ "$(date +%s)" -lt "$deadline" ]; do
  if grep -q -E 'BUILD FAILED|FAILURE:' "$gradle_out" 2>/dev/null; then
    echo "GRADLE FAILED"
    grep -E -A6 'What went wrong|FAILURE:' "$gradle_out" | head -30
    exit 1
  fi
  if [ -f "$log" ] && [ "$(stat -c %Y "$log")" -ge "$started" ]; then
    if grep -q -E '/FATAL\]|Crash report saved|Failed to start the minecraft' "$log"; then
      echo "CLIENT FAILED"
      grep -E '/FATAL\]|Crash report saved' "$log" | head -10
      exit 1
    fi
    if grep -q 'Sound engine started' "$log"; then
      echo "CLIENT READY at $(date +%H:%M:%S)"
      grep -c -E '/ERROR\]' "$log" | sed 's/^/error lines: /'
      exit 0
    fi
  fi
  sleep 2
done
echo "TIMEOUT at $(date +%H:%M:%S)"
ls -l "$log" 2>/dev/null
tail -5 "$gradle_out"
exit 2
