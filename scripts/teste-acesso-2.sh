#!/usr/bin/env bash
set -euo pipefail
[[ "$GITHUB_ACTIONS" == true && "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" == 1 ]]
bar=br.com.itzreal.islandbar
acesso=$bar.acesso2
entry=$acesso/$bar.acesso.AccessActivity
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
adb install --user 0 bar.apk
adb install --user 0 acesso.apk
trap 'adb logcat -d | grep -Ei "AndroidRuntime|E Shizuku|E Island|ProfileApps|Permission Denial" | tail -45 || true' ERR
view() {
  sleep 2
  adb shell uiautomator dump /sdcard/screen.xml
  adb pull /sdcard/screen.xml screen.xml
  python3 - "$@" <<'PY'
import xml.etree.ElementTree as ET, sys, re, subprocess
nodes = [n.attrib for n in ET.parse('screen.xml').iter('node') if n.get('text')]
print([n['text'] for n in nodes][:20],flush=True)
hits = [n for n in nodes if re.search(sys.argv[1],n['text'],re.I)]
assert hits, sys.argv
if 'tap' in sys.argv:
    x,y,r,b = map(int, re.findall(r'\d+', hits[0]['bounds']))
    subprocess.run(['adb','shell','input','tap',str((x+r)//2),str((y+b)//2)],check=True)
PY
}
adb shell am start -W --user 0 -n "$entry"
view 'não mostrou o perfil'
view 'Abrir Island$' tap
view 'Island sem atalho'
adb shell input keyevent KEYCODE_BACK
adb shell input keyevent KEYCODE_HOME
novo=$(adb shell pm create-user --profileOf 0 --managed Trabalho | tr -d '\r')
echo "$novo"
perfil=${novo##* }
[[ "$perfil" =~ ^[1-9][0-9]*$ ]]
adb shell am start-user -w "$perfil"
adb shell pm install-existing --user "$perfil" "$bar"
adb shell pm list users
adb shell am force-stop --user 0 "$bar"
adb shell am force-stop --user "$perfil" "$bar"
adb shell am start -W --user 0 -n "$entry"
view 'Atualizar' tap
view 'Abrir IslandBar' tap
sleep 2
adb shell dumpsys activity activities | grep -E "ResumedActivity.* u$perfil $bar/\.MainActivity"
echo 'Consulta pessoal validada'
adb shell pm install-existing --user "$perfil" "$acesso"
adb shell am start -W --user "$perfil" -n "$entry"
view 'dentro do perfil de trabalho'
view 'Abrir IslandBar' tap
sleep 2
adb shell dumpsys activity activities | grep -E "ResumedActivity.* u$perfil $bar/\.MainActivity"
echo 'Consulta dentro do trabalho validada'
adb shell input keyevent KEYCODE_HOME
adb install --user 0 shizuku.apk
adb shell monkey -p moe.shizuku.privileged.api -c android.intent.category.LAUNCHER 1
sleep 5
adb shell 'pm_path=$(pm path moe.shizuku.privileged.api) && apk_path=${pm_path#package:} && $(dirname "$apk_path")/lib/*/libshizuku.so'
sleep 5
adb shell am force-stop --user 0 "$acesso"
adb shell am start -W --user 0 -n "$entry"
view 'Usar Shizuku$' tap
view 'Allow all the time|Allow only this time|^Allow$|Always allow|^While using the app$|^Only this time
sleep 4
view '[1-9][0-9]* via Shizuku'
view 'Abrir IslandBar' tap
sleep 3
adb shell dumpsys activity activities | grep -E "ResumedActivity.* u$perfil $bar/\.MainActivity"
echo 'Abertura pelo Shizuku validada'
 tap
sleep 4
view '[1-9][0-9]* via Shizuku'
view 'Abrir IslandBar' tap
sleep 3
adb shell dumpsys activity activities | grep -E "ResumedActivity.* u$perfil $bar/\.MainActivity"
echo 'Abertura pelo Shizuku validada'
