import json
import subprocess
import urllib.request

from kf import *

os.makedirs('server', exist_ok=True)
index = json.load(urllib.request.urlopen('https://piston-meta.mojang.com/mc/game/version_manifest_v2.json'))
meta = json.load(urllib.request.urlopen(next(v['url'] for v in index['versions'] if v['id'] == '1.8.9')))
urllib.request.urlretrieve(meta['downloads']['server']['url'], 'server/server.jar')
open('server/eula.txt', 'w').write('eula=true\n')
open('server/server.properties', 'w').write('online-mode=false\nserver-port=25570\nserver-ip=127.0.0.1\nlevel-type=FLAT\nuse-native-transport=false\nmax-tick-time=-1\nspawn-protection=0\n')
server = subprocess.Popen(['java', '-Xmx1G', '-jar', 'server.jar', 'nogui'], cwd='server', stdin=subprocess.PIPE, stdout=open(f'{OUT}/server.log', 'w'), stderr=subprocess.STDOUT)


def look(label):
    print('RESULT', label, 'replay', ev(KF + '.active'), 'editor', ev(ED + '.away'), 'tick', ev(KF + '.tick'), 'screen', str(ev('"" + mc.screen')).split('.')[-1],
          'level', str(ev('"" + mc.level'))[-40:], 'player', ev('"" + mc.player'), flush=True)


def connect(port):
    print('connect', ev(f'mc.setScreen(new net.minecraft.client.gui.screens.ConnectScreen(new net.minecraft.client.gui.screens.TitleScreen(), mc, "127.0.0.1", {port}))'))


wait_up()
print('native', ev('mc.options.useNativeTransport = false'), ev('mc.options.useNativeTransport'))
wt(60)
print(call('world_create', name='connect'))
wt(60)
ev(RC + '.toggle()')
wt(200)
ev(RC + '.toggle()')
wt(20)
call('world_leave')
wt(60)
path = newest('recordings')
open_recording(path)
seek(40)
look('preview')
connect(1)
wt(40)
look('refused')
shot('refused')
ev('mc.setScreen(null)')
wt(100)
look('back in the editor')
shot('back')
connect(25570)
time.sleep(6)
look('joined')
shot('joined')
time.sleep(4)
look('joined, later')
call('world_leave')
wt(60)
look('left')
open_recording(path)
ev(f'{ED}.setFrame(1280, 720)')
ev(f'{ED}.export()')
time.sleep(6)
look('exporting')
connect(25570)
time.sleep(6)
look('joined from an export')
time.sleep(5)
look('joined from an export, later')
os.system('find run -path "*exports*"')
print(str(call('logs_errors'))[:3000])
server.kill()
call('game_quit')
