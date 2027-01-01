import os
import re
import sys

shots = sys.argv[1]
for label in [r.split(':')[0] for r in os.environ['RUNS'].split()]:
    out = open(f'{shots}/{label}.txt').read()
    log = open(f'{shots}/{label}-latest.log', errors='replace').read()
    marks = {m[0]: int(m[1]) for m in re.findall(r'MARK (add|swept) (\d+)', out)}
    shows = [(int(a), b, c) for a, b, c in re.findall(r'KFT show at (\d+) .*? (moved|RESTART) sweeping (true|false)', log)]
    restarts = [a for a, b, _ in shows if b == 'RESTART']
    pumps = [(int(a), int(b), c == 'true') for a, b, c in re.findall(r'KFT pump at (\d+) (\d+) ms .*?frozen (true|false)', log)]
    a, z = marks.get('add', 0), marks.get('swept', 0)
    sweep = [t for t, _, s in shows if s == 'true' and a <= t <= z]
    frozen = [(t, ms) for t, ms, f in pumps if f and a <= t <= z]
    steady = sorted((ms for t, ms in frozen if not any(0 <= t - r < 3000 for r in restarts)), reverse=True)
    print(f'== {label}')
    print('sweep shows', len(sweep), 'length s', (sweep[-1] - sweep[0]) / 1000 if sweep else None,
          'restarts', len([r for r in restarts if a <= r <= z]))
    print('worst sweep pumps ms', steady[:10], 'count over 60', len([m for m in steady if m > 60]), 'over 10', len(steady))
    print('worst sweep pumps incl. first load ms', sorted((ms for _, ms in frozen), reverse=True)[:5])
    events = [(int(a), kind, int(ms or 0), rest) for kind, a, rest, ms in re.findall(r'KFT (show|pump) at (\d+)((?: \S+ -> \S+)?) (\d+) ms', log)]
    restores = [(t, ms) for t, kind, ms, _ in events if kind == 'show' and ms > 10 and a <= t <= z]
    print('restores in sweep ms', [ms for _, ms in restores])
    if restores:
        end, ms = restores[-1]
        after = [m for t, kind, m, _ in events if kind == 'pump' and end <= t <= end + 5000]
        print('RETURN restore', ms, 'worst pump after', max(after, default=0), 'restore + first long pump', ms + max(after, default=0), 'all pumps after', after)
    restored = sorted((ms for t, kind, ms, _ in events if kind == 'show' and ms > 10 and t > z), reverse=True)
    print('click restores after sweep ms', restored)
    print('\n'.join(l for l in out.splitlines() if l.startswith(('STEP', 'CHECK', 'during', 'library', 'total', 'NOT', 'SWEEP', 'ERR', 'MARK swept'))))
    print('warnings', [l for l in log.splitlines() if re.search(r'Could not (capture|restore|pack)', l)][:5])
