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
for segundo in $(seq 1 30); do
  adb shell cmd notification list > ativas.txt
  if grep -F "$perfil|$bar|2401|" ativas.txt; then
    echo "Notificação encontrada na consulta $segundo"
    break
  fi
  sleep 1
done
cat ativas.txt
adb shell dumpsys notification | grep -i 'itzreal' | cut -c1-280 | head -25 || true
adb shell dumpsys activity services "$bar" | grep -E 'ServiceRecord|isForeground|foregroundId' || true
adb logcat -d -t 1800 | grep -E 'AndroidRuntime|islandbar.*(exception|rror)|Bad notification' | tail -30 || true
grep -F "$perfil|$bar|2401|" ativas.txt
adb shell input keyevent KEYCODE_HOME
adb shell am force-stop --user 0 "$bar"
sleep 3
adb shell cmd notification list | grep -F "$perfil|$bar|2401|"
echo "CONTROLE: parar apenas o app pessoal preservou a barra do trabalho"
adb shell am force-stop "$bar"
sleep 4
adb shell cmd notification list > depois.txt
if grep -F "$perfil|$bar|2401|" depois.txt; then
  echo "A barra permaneceu ativa"
  exit 1
fi
adb shell dumpsys package "$bar" | grep -E "User $perfil:.*stopped=true"
echo "REPRODUZIDO: parada sem perfil derrubou a barra de trabalho"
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
for segundo in $(seq 1 30); do
  adb shell cmd notification list > ativas.txt
  if grep -F "$perfil|$bar|2401|" ativas.txt; then
    echo "Notificação encontrada na consulta $segundo"
    break
  fi
  sleep 1
done
grep -F "$perfil|$bar|2401|" ativas.txt
echo "RECUPERADO: abrir pelo Island Acesso restaurou a notificação de trabalho"
adb shell am force-stop --user "$perfil" "$bar"
adb shell am start -W --user 0 -n "$acesso/.AccessActivity"
sleep 2
adb shell uiautomator dump /sdcard/clock.xml
adb pull /sdcard/clock.xml clock.xml
python3 - <<'PY'
import subprocess,re,xml.etree.ElementTree as ET
clock = next(n for n in ET.parse("clock.xml").iter("node") if n.get("text","").startswith("Clock "))
x,y,r,b=map(int,re.findall(r'\d+',clock.get("bounds")))
subprocess.run(["adb","shell","input","tap",str((x+r)//2),str((y+b)//2)],check=True)
PY
sleep 3
adb shell dumpsys activity activities > relogio.txt
grep 'ResumedActivity' relogio.txt
grep -E "ResumedActivity.* u$perfil [^ ]*deskclock/" relogio.txt
echo "Relógio de trabalho aberto com a barra desligada"
grep -F "$perfil|$bar|2401|" ativas.txt
echo "Notificação confirmada no perfil $perfil"
