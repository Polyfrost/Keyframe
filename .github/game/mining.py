import zlib

from sounds import *

wait_up()
wt(60)
print(call('world_create', name='mining'))
wt(100)
loud()
cmd('/gamemode survival')
cmd('/setblock ~ ~ ~2 obsidian')
wt(20)
ev(RC + '.toggle()')
wt(40)
GM = 'mc.gameMode'
P = 'player.blockPosition().offset(0, 0, 2)'
D = 'net.minecraft.core.Direction.NORTH'
print('before', ev(f'"" + {GM}.getPlayerMode() + " " + level.getBlockState({P})'))
print('start', ev(f'{GM}.startDestroyBlock({P}, {D})'))
for i in range(80):
    r = ev(f'{GM}.continueDestroyBlock({P}, {D})')
    if i % 20 == 3:
        print('live', r, ev(f'"" + {GM}.destroyTicks + " " + {GM}.destroyProgress'), sounds())
    if i % 4 == 3:
        wt(4)
wt(40)
ev(RC + '.toggle()')
wt(20)
call('world_leave')
wt(40)
data = open(newest('recordings'), 'rb').read()
found = 0
for at in range(len(data)):
    if data[at] == 0x78:
        try:
            found += zlib.decompressobj().decompress(data[at:]).count(b'.hit')
        except zlib.error:
            pass
print('RESULT hit sounds in the file', found, flush=True)
wt(60)
open_recording(newest('recordings'))
seek(1)
ev(f'{ED}.play(true)')
seen = {}
for i in range(60):
    for s in sounds():
        seen[s] = seen.get(s, 0) + 1
print('RESULT heard while playing', seen, flush=True)
print(str(call('logs_errors'))[:2000])
call('game_quit')
