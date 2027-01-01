import glob
import threading
from kf import *

LABEL = os.environ['LABEL']
REC = 'run/keyframe/recordings'


def now():
    return int(time.time() * 1000)


def thumbs():
    return sum(os.path.getsize(p) for p in glob.glob(REC + '/*.thumbs'))


def truth(code):
    return str(ev(code)).lower() == 'true'


def wait_settled(limit=300):
    end = time.time() + limit
    while time.time() < end:
        if truth(KF + '.settled'):
            return
        time.sleep(0.05)
    print('NOT SETTLED')


def step(label, code, window=30):
    out = {}
    th = threading.Thread(target=lambda: out.update(p=call('perf_capture', seconds=window)))
    th.start()
    time.sleep(1.0)
    start = time.time()
    ev(code)
    wait_settled()
    took = time.time() - start
    th.join()
    f = out['p']['frameTimeMs']
    print(f"STEP {label}: longest frame {f['max']:.0f} ms settled {took:.2f} s tick {ev(KF + '.tick')}", flush=True)
    shot(f"{LABEL}-{label.replace(' ', '-')}")


def sweep_wait(limit=1800):
    end = time.time() + limit
    last, since = -1, time.time()
    while time.time() < end:
        size, frozen = thumbs(), truth(ED + '.getFrozen()')
        if size != last or frozen:
            last, since = size, time.time()
        elif size > 0 and time.time() - since > 30:
            return
        time.sleep(2)
    print('SWEEP NOT FINISHED')


wait_up()
wt(100)
ev(ED + '.open()')
time.sleep(15)
ev(ED + '.newProject()')
time.sleep(10)
print('library', ev('new java.util.ArrayList(' + ED + '.getLibrary()).get(0).getFileName()'), 'thumbs', thumbs())
print('MARK add', now(), flush=True)
ev(ED + '.add(new java.util.ArrayList(' + ED + '.getLibrary()).get(0))')
sweep_wait()
print('MARK swept', now(), 'thumbs', thumbs(), flush=True)
shot(LABEL + '-swept')
total = int(ev(ED + '.total'))
print('total', total)
step('near end', f'{ED}.seek({total - 100})')
step('back 25', f'{ED}.seek({total // 4})')
step('back 12', f'{ED}.seek({total // 8})')
step('forward 60', f'{ED}.seek({total * 3 // 5})')
step('back 40', f'{ED}.seek({total * 2 // 5})')
for rep in range(3):
    ev(f'{ED}.seek(10)')
    wait_settled()
    ev(KF + '.session.checkpoints.clear()')
    step(f'cold {rep}', f'{ED}.seek({total - 100})', 60)

# Click, scrub and play while the sweep runs.
ev(ED + '.newProject()')
time.sleep(10)
for p in glob.glob(REC + '/*.thumbs'):
    os.remove(p)
ev(ED + '.add(new java.util.ArrayList(' + ED + '.getLibrary()).get(0))')


def wait_frozen(limit=180):
    end = time.time() + limit
    while time.time() < end:
        if truth(ED + '.getFrozen()'):
            return
        time.sleep(0.05)
    print('NOT FROZEN')


for i, part in enumerate((2, 5, 3, 7, 4)):
    wait_frozen()
    time.sleep(3 + i * 0.7)
    print('during sweep frozen', ev(ED + '.getFrozen()'), 'tick', ev(KF + '.tick'), 'reading', ev(KF + '.session.reading'))
    step(f'sweep click {i}', f'{ED}.seek({total // part})', 12)
wait_frozen()
time.sleep(3)
print('during sweep frozen', ev(ED + '.getFrozen()'))
for t in range(total // 2, total // 2 - 600, -60):
    ev(f'{ED}.seek({t})')
step('sweep scrub', f'{ED}.seek({total // 3})')
ev(ED + '.togglePlaying()')
time.sleep(5)
print('CHECK play from', total // 3, 'playhead', ev(ED + '.playhead'), 'tick', ev(KF + '.tick'), 'playing', ev(ED + '.playing'))
shot(LABEL + '-playing')
ev(ED + '.togglePlaying()')
wait_frozen()
time.sleep(3)
print('CHECK close while frozen', ev(ED + '.getFrozen()'), flush=True)
ev(ED + '.close()')
time.sleep(5)
print('CHECK closed: active', ev(KF + '.active'), 'frozen', ev(ED + '.getFrozen()'))
ev(ED + '.open()')
time.sleep(15)
wait_settled()
step('reopened', f'{ED}.seek({total // 3})')
call('game_quit')
