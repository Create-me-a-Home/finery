#!/usr/bin/env bash
# Runs Finery's in-game check: dev server, dev check client, then prints the results and stops the server.
cd "$(dirname "$0")/.." || exit 1
W="${FINERY_CHECK_LOGS:-run/check-logs}"; mkdir -p "$W"
rm -f run/check-client/screenshots/finery-*.png
nohup ./gradlew.bat runCheckServer --console=plain > "$W/t5-server.log" 2>&1 &
for i in $(seq 1 120); do grep -qE "Done \(|BUILD FAILED|Crash Report" "$W/t5-server.log" 2>/dev/null && break; sleep 3; done
grep -E "Done \(|BUILD FAILED" "$W/t5-server.log" | head -1
timeout 1200 ./gradlew.bat runCheckClient --console=plain > "$W/t5-client.log" 2>&1
echo "client exit $?"
sleep 3
grep -E "FINERYCHECK|Crash Report|Caused by" "$W/t5-client.log" | grep -v "^\s" | cut -c 1-400
echo "== server"
grep FINERYSERVER "$W/t5-server.log" | cut -c 1-400
powershell -NoProfile -Command 'Get-CimInstance Win32_Process | Where-Object { $_.Name -eq "java.exe" -and $_.CommandLine -like "*finery*" -and $_.CommandLine -like "*fabric.dli*" } | ForEach-Object { Stop-Process -Id $_.ProcessId -Force }'
ls run/check-client/screenshots/
