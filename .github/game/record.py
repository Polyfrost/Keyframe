from kf import *

wait_up()
wt(60)
print(call('world_create', name='sweep', flat=False, seed='1554'))
wt(100)
cmd('/gamemode spectator')
cmd('/tp @s 0 140 0')
time.sleep(60)
print('record', ev(RC + '.toggle()'), flush=True)
end = time.time() + 270
i, x = 0, 0
while time.time() < end:
    i += 1
    x += 4
    cmd(f'/tp @s {x} 140 0 -90 25')
    dx, dz = (i * 37) % 120 - 60, (i * 53) % 120 - 60
    if i % 3 == 0:
        cmd(f'/setblock {x + dx} 110 {dz} glowstone')
    if i % 3 == 1:
        cmd(f'/fill {x + dx} 70 {dz} {x + dx + 6} 90 {dz + 6} air')
    if i % 10 == 0:
        cmd(f'/summon cow {x} 120 6')
    time.sleep(2)
print('tick', ev(RC + '.currentTick'), 'x', x)
print('stop', ev(RC + '.toggle()'))
time.sleep(10)
call('world_leave')
wt(100)
path = newest('recordings')
print('size MB', os.path.getsize(path) / 1048576)
call('game_quit')
