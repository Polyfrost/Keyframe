import glob
import subprocess

from kf import *

SIDE = os.environ.get('SIDE', 'new')
SODIUM = bool(glob.glob('mods-extra/sodium*'))
Y = 19 if OLD else -45
WHO = '@p' if OLD else '@s'
C = 'org.polyfrost.keyframe.KeyframeConfig.INSTANCE'
FF = 'net.caffeinemc.mods.sodium.client.util.FlawlessFrames.ACTIVE'
wait_up()
wt(60)
print(call('world_create', name='terrain'))
wt(100)
cmd('/gamemode 3' if OLD else '/gamemode spectator')
cmd(f'/tp {WHO} 0 {Y} 0')
time.sleep(30)
ev(RC + '.toggle()')
for x in range(0, 640, 8):
    cmd(f'/tp {WHO} {x} {Y} 0 -90 20')
    time.sleep(0.5)
if not OLD:
    cmd('/tick freeze')
time.sleep(4)
ev(RC + '.toggle()')
time.sleep(3)
call('world_leave')
wt(60)
path = newest('recordings')


def num(code):
    try:
        return int(ev(code))
    except Exception:
        return -1


def built():
    if OLD:
        return num('mc.levelRenderer.argentum$getWorldRenderer().getRenderSectionManager().getVisibleChunkCount()')
    return num('net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer.instance().getVisibleChunkCount()') if SODIUM else -1


def flawless(on):
    ev(f'{FF}.{"add" if on else "remove"}("check")')


def shown():
    if str(ev(f'"" + {KF}.settled')) != 'true' and str(ev(f'"" + {KF}.settled')) != 'True':
        return False
    if SIDE == 'old':
        return True
    return 'alse' in str(ev(f'{ED}.building'))


def diff(a, b):
    r = subprocess.run(['ffmpeg', '-i', f'{OUT}/{a}.png', '-i', f'{OUT}/{b}.png', '-lavfi', 'psnr', '-f', 'null', '-'], capture_output=True, text=True).stderr
    return r.split('average:')[1].split()[0] if 'average:' in r else r[-200:]


def jump(label, t):
    t0 = time.time()
    ev(f'{ED}.seek({t})')
    worst = 0
    while time.time() - t0 < 40:
        worst = max(worst, num('mc.getFrameTimeNs()'))
        if shown() and shown():
            break
    took = time.time() - t0
    wt(1)
    first = built()
    shot(f'{label}-shown')
    time.sleep(3)
    if SODIUM:
        flawless(True)
    time.sleep(4)
    best = built()
    shot(f'{label}-complete')
    if SODIUM:
        flawless(False)
    print(f'RESULT {SIDE} {label} to {t}: shown after {took:.2f}s, sections {first} of {best}, psnr to complete {diff(label + "-shown", label + "-complete")}, longest frame {worst / 1e6:.0f} ms', flush=True)


print('open', ev(f'{ED}.open(java.nio.file.Paths.get("{path}"))'))
time.sleep(15)
total = int(ev(ED + '.total'))
print('total', total, 'sodium', SODIUM, flush=True)
print('building', ev(f'{ED}.building'))
ev(f'{C}.hud = false')
for i, t in enumerate((total - 30, 60, total // 2, 120, total - 60, 200)):
    jump(f'jump{i}', t)
time.sleep(60)
shot('after-sweep')
thumbs = glob.glob('run/**/*.thumbs', recursive=True)
print('thumbs', thumbs)
for i, f in enumerate(thumbs):
    data = open(f, 'rb').read()
    at, n = 0, 0
    while at + 8 <= len(data):
        tick = int.from_bytes(data[at:at + 4], 'big', signed=True)
        size = int.from_bytes(data[at + 4:at + 8], 'big')
        if tick != -1:
            open(f'{OUT}/thumb-{tick:05}.jpg', 'wb').write(data[at + 8:at + 8 + size])
        at += 8 + size


def export(label):
    before = set(glob.glob('run/**/exports/*.mp4', recursive=True))
    t0 = time.time()
    ev(f'{ED}.export()')
    while time.time() - t0 < 600:
        done = set(glob.glob('run/**/exports/*.mp4', recursive=True)) - before
        if done:
            took = time.time() - t0
            time.sleep(5)
            out = f'{OUT}/{label}.mp4'
            os.replace(done.pop(), out)
            print(f'RESULT {SIDE} {label} took {took:.1f}s', flush=True)
            return out
        time.sleep(0.5)
    print('RESULT', label, 'never finished')


ev(f'{C}.setFfmpegPath("ffmpeg")')
ev(f'{ED}.setFrame(640, 360)')
ev(f'{ED}.setFrameRate(20)')
ev(f'{ED}.markIn({total // 2})')
ev(f'{ED}.markOut({total // 2 + 100})')
a = export('export')
wt(80)
a2 = export('export-again')
wt(80)
if SODIUM:
    flawless(True)
b = export('export-complete')
for x in (a, a2):
    if x and b:
        r = subprocess.run(['ffmpeg', '-i', x, '-i', b, '-lavfi', 'psnr=stats_file=psnr.txt', '-f', 'null', '-'], capture_output=True, text=True).stderr
        vals = [float(l.split('psnr_avg:')[1].split()[0]) for l in open('psnr.txt') if 'inf' not in l.split('psnr_avg:')[1].split()[0]]
        print('RESULT', SIDE, x, 'psnr to complete, first frames', vals[:8], 'min', min(vals or [99]), 'frames under 35', sum(v < 35 for v in vals), 'of', len(vals), flush=True)
print(str(call('logs_errors'))[:2500])
call('game_quit')
