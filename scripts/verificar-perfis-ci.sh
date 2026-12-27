#!/usr/bin/env bash
set -euo pipefail
[[ "$GITHUB_ACTIONS" == true && "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" == 1 ]]
bar=br.com.itzreal.islandbar
acesso=$bar.acesso
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
adb install --user 0 bar.apk
adb install --user 0 acesso.apk
novo=$(adb shell pm create-user --profileOf 0 --managed Trabalho | tr -d '\r')
echo "$novo"
perfil=${novo##* }
[[ "$perfil" =~ ^[1-9][0-9]*$ ]]
adb shell am start-user -w "$perfil"
adb shell pm install-existing --user "$perfil" "$bar"
adb shell pm list users
adb shell am force-stop --user 0 "$bar"
adb shell am force-stop --user "$perfil" "$bar"
adb shell am start -W --user 0 -n "$acesso/.AccessActivity"
sleep 3
adb shell uiautomator dump /sdcard/catalogo.xml
adb pull /sdcard/catalogo.xml catalogo.xml
python3 - <<'PY'
import re, subprocess, xml.etree.ElementTree as ET
nodes = ET.parse('catalogo.xml').iter('node')
items = [n.attrib for n in nodes if n.attrib.get('text')]
print([n['text'] for n in items])
hits = [n for n in items if n['text'].startswith("Abrir IslandBar")]
assert len(hits) == 1, hits
x1,y1,x2,y2 = map(int, re.findall(r'\d+', hits[0]['bounds']))
subprocess.run(['adb','shell','input','tap',str((x1+x2)//2),str((y1+y2)//2)],check=True)
PY
sleep 3
adb shell dumpsys activity activities > atividades.txt
grep -E 'ResumedActivity|topResumedActivity' atividades.txt
grep -E "(ResumedActivity|topResumedActivity).* u$perfil br\.com\.itzreal\.islandbar/\.MainActivity" atividades.txt
adb shell dumpsys notification > notificacoes.txt
grep -E "NotificationRecord.*pkg=br\.com\.itzreal\.islandbar .*user=UserHandle\\{$perfil\\}.*id=2401" notificacoes.txt
echo "Validado no perfil de trabalho $perfil"
