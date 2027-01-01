from kf import *

W = 'mc.getWindow()'
size = f'"" + {W}.getWidth() + "x" + {W}.getHeight() + " gui " + {W}.getGuiScaledWidth() + "x" + {W}.getGuiScaledHeight() + " scale " + {W}.getGuiScale()'
wait_up()
wt(60)
print(call('world_create', name='f3'))
wt(120)
print('window', ev(size))
ev('mc.debugEntries.setOverlayVisible(true)')
wt(20)
shot('live-f3')
ev(RC + '.toggle()')
wt(120)
ev(RC + '.toggle()')
wt(20)
print(call('world_leave'))
wt(60)
open_recording(newest('recordings'))
seek(40)
for scale in (-1, 1):
    if scale == 1:
        r = ev('options.debugGuiScale().set(1)')
        print('debug scale', r)
    for name, w, h in (('9x16', 1080, 1920), ('16x9', 1920, 1080)):
        ev(f'{ED}.setFrame({w}, {h})')
        wt(60)
        print('overlay', ev('mc.debugEntries.isOverlayVisible()'))
        shot(f'preview-{name}-debug{scale}')
print('window after', ev(size))
print(str(call('logs_errors'))[:3000])
call('game_quit')
