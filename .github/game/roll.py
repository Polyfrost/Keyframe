import re
from kf import *

DBG = 'org.polyfrost.keyframe.playback.SeekDbg'
MINUTES = float(os.environ.get('MINUTES', '0'))
wait_up()
wt(60)
print(call('world_create', name='roll'))
wt(100)
cmd('/gamemode 3' if OLD else '/gamemode spectator')
cmd('/tp @p 0 140 0' if OLD else '/tp @s 0 140 0')
time.sleep(45)
ev(f'{DBG}.mode = 2')
print('record', ev(RC + '.toggle()'), flush=True)
who = '@p' if OLD else '@s'
x, i = 0, 0


def edits(i, x):
    # Blocks, light sources and fills, placed and removed again, all around the player.
    dx, dz = (i * 37) % 160 - 80, (i * 53) % 160 - 80
    if i % 4 == 0:
        cmd(f'/setblock {x + dx} 110 {dz} glowstone')
    if i % 4 == 1:
        cmd(f'/setblock {x + dx} 90 {dz} stone')
    if i % 4 == 2:
        cmd(f'/fill {x + dx} 70 {dz} {x + dx + 6} 90 {dz + 6} air')
    if i % 4 == 3:
        cmd(f'/setblock {x + dx} 111 {dz} chest')


end = time.time() + MINUTES * 60
while time.time() < end:
    i += 1
    x += 2
    cmd(f'/tp {who} {x} 140 0 -90 25')
    edits(i, x)
    time.sleep(2)
end = time.time() + 170
while time.time() < end:
    i += 1
    x += 4
    cmd(f'/tp {who} {x} 140 0 -90 25')
    if i % 6 == 0:
        edits(i // 6, x)
    if i % 12 == 0:
        for mob in ('Cow', 'Zombie') if OLD else ('cow', 'zombie'):
            cmd(f'/summon {mob} {x} 120 6')
    time.sleep(0.3)
print('tick', ev(RC + '.currentTick'), 'x', x)
print('while recording: checked', ev(DBG + '.checked'), 'stale', ev(DBG + '.stale'))
print('stop', ev(RC + '.toggle()'))
time.sleep(5)
call('world_leave')
wt(60)
path = newest('recordings')
print('size MB', os.path.getsize(path) >> 20)
open_recording(path)


def settle(limit=300):
    end = time.time() + limit
    while time.time() < end:
        if str(ev(KF + '.settled')).lower() == 'true':
            return
        time.sleep(0.05)
    print('NOT SETTLED')


def rolls():
    return [re.sub(r'.*ROLL ', '', l).strip() for l in open('client.log', errors='replace') if 'ROLL ' in l]


settle()
total = int(ev(ED + '.total'))
target = total - 20
print('total', total, flush=True)


def fresh(mode):
    ev(f'{DBG}.mode = {mode}')
    ev(f'{ED}.seek(10)')
    settle()
    ev(KF + '.session.checkpoints.clear()')


def click(tick):
    start = time.time()
    ev(f'{ED}.seek({tick})')
    settle()
    return time.time() - start


def run(mode, tag):
    fresh(mode)
    time.sleep(0.5); before = len(rolls())
    took = click(target); time.sleep(0.5)
    print(f'{tag} mode={mode} click {took:.2f}s', rolls()[before:], flush=True)
    b1, b2 = click(target - 700), click(target - 1500)
    print(f'{tag} mode={mode} back700 {b1:.2f}s back1500 {b2:.2f}s', flush=True)
    fresh(mode)
    click(target)
    time.sleep(0.5); before = len(rolls())
    ev(f'{ED}.shuttleBack()')
    start = time.time()
    while time.time() - start < 90 and int(ev(ED + '.playhead')) > target - 800:
        time.sleep(0.05)
    took = time.time() - start
    ev(f'{ED}.stop()')
    settle()
    ms = [int(re.search(r'-> ?\d+ (\d+) ms', l).group(1)) for l in rolls()[before:]]
    print(f'{tag} mode={mode} reverse800 {took:.2f}s steps={len(ms)} longest={max(ms or [0])} sum={sum(ms)}', flush=True)


ev(f'{DBG}.checked = 0')
ev(f'{DBG}.stale = 0')
run(2, 'verify')
print('in the editor: checked', ev(DBG + '.checked'), 'stale', ev(DBG + '.stale'), 'different out of view', ev(DBG + '.hidden'), flush=True)
run(0, 'warmup')
run(1, 'warmup')
for rep in range(6):
    for mode in ((0, 1) if rep % 2 == 0 else (1, 0)):
        run(mode, 'all')
print(str(call('logs_errors'))[:3000])
call('game_quit')
