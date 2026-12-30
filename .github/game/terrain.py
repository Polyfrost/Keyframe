from kf import *

SIDE = os.environ.get('SIDE', 'new')
PT = 'org.polyfrost.keyframe.export.PreviewTexture'
wait_up()
wt(60)
print(call('world_create', name='terrain'))
wt(100)
cmd('/gamemode 3' if OLD else '/gamemode spectator')
who = '@p' if OLD else '@s'
cmd(f'/tp {who} 0 110 0')
time.sleep(30)
print('record', ev(RC + '.toggle()'))
for x in range(0, 640, 8):
    cmd(f'/tp {who} {x} 110 0 -90 25')
    time.sleep(0.5)
print('tick', ev(RC + '.currentTick'))
ev(RC + '.toggle()')
time.sleep(3)
call('world_leave')
wt(60)
path = newest('recordings')


def state():
    return str(ev(f"'' + {PT}.filled + '|' + {ED}.frozen + '|' + {KF}.settled + '|' + {KF}.tick"))


def watch(label, seconds, stop=None):
    t0, last, done, shots = time.time(), None, None, 0
    while time.time() - t0 < seconds:
        s = state()
        t = time.time() - t0
        key = s.rsplit('|', 1)[0]
        if key != last:
            print(f'{SIDE} {label} {t:6.2f} filled|frozen|settled|tick {s}', flush=True)
            last = key
        parts = s.split('|')
        if len(parts) == 4 and parts[0] == 'true' and parts[2] == 'true' and shots < 6:
            shot(f'{label}-{shots}-{t:05.2f}')
            shots += 1
            if shots == 6 and stop:
                return


p = path.replace('\\', '/')
print('open', ev(f'{ED}.open(java.nio.file.Paths.get("{p}"))'))
watch('open', 40)
total = int(ev(ED + '.total'))
print('total', total)
for i, t in enumerate((total - 30, 60, total // 2)):
    print('seek', t, ev(f'{ED}.seek({t})'))
    watch(f'seek{i}-{t}', 25, True)
ev(f'{ED}.play(true)')
wt(60)
print('playing at', ev(KF + '.tick'))
shot('playing')
print(str(call('logs_errors'))[:2500])
call('game_quit')
