#!/usr/bin/env bash
set -euo pipefail
cd -- "$(dirname -- "${BASH_SOURCE[0]}")"

mode=${1:-wifi}
case "$mode" in
    wifi) host=${2:-$(ip -4 route get 1.1.1.1 | awk '{for (i=1; i<NF; i++) if ($i=="src") {print $(i+1); exit}}')} ;;
    usb) host=127.0.0.1 ;;
    emulator) host=10.0.2.2 ;;
    *) echo "Использование: $0 [wifi [IPv4 ПК]|usb|emulator]" >&2; exit 2 ;;
esac
[[ "$host" =~ ^([0-9]{1,3}\.){3}[0-9]{1,3}$ ]] || { echo 'Не удалось определить IPv4 ПК' >&2; exit 1; }

url="http://$host:54321"
health_url=$url
[[ "$mode" != emulator ]] || health_url=http://127.0.0.1:54321
key=${SUPABASE_ANON_KEY:-}
if [[ -z "$key" ]]; then
    status=$(supabase status --workdir ../../DB -o env)
    key=$(awk -F'"' '/^PUBLISHABLE_KEY=/{print $2}' <<< "$status")
    [[ -n "$key" ]] || key=$(awk -F'"' '/^ANON_KEY=/{print $2}' <<< "$status")
fi
[[ -n "$key" ]] || { echo 'Публичный ключ Supabase не найден' >&2; exit 1; }
curl -fsS --noproxy '*' --max-time 5 "$health_url/auth/v1/settings" -H "apikey: $key" >/dev/null

task=assembleDebug
if [[ "$mode" == usb ]]; then
    adb reverse tcp:54321 tcp:54321
    task=installDebug
elif [[ "$mode" == emulator ]]; then
    task=installDebug
fi
echo "Supabase: $url ($mode)"
./gradlew "$task" -Papp.localOnly=false "-Psupabase.url=$url" "-Psupabase.anonKey=$key"
[[ "$task" != assembleDebug ]] || echo 'APK: app/build/outputs/apk/debug/app-debug.apk'
