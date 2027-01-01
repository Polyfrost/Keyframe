from kf import *

MC = 'org.polyfrost.crosshair.config.ModConfig.INSTANCE'
W = 'mc.getWindow()'
wait_up()
wt(60)
print(call('world_create', name='xhair'))
wt(120)
print('enabled', ev(f'{MC}.enabled'), 'set', ev(f'{MC}.setEnabled(true)'), ev(f'{MC}.getEnabled()'))
print('window', ev(f'"" + {W}.getWidth() + "x" + {W}.getHeight() + " gui " + {W}.getGuiScaledWidth() + "x" + {W}.getGuiScaledHeight() + " scale " + {W}.getGuiScale()'))
wt(20)
shot('live')
ev(RC + '.toggle()')
wt(120)
ev(RC + '.toggle()')
wt(20)
print(call('world_leave'))
wt(60)
open_recording(newest('recordings'))
seek(40)
for name, w, h in (('9x16', 1080, 1920), ('1x1', 1080, 1080), ('16x9', 1920, 1080), ('4x3', 1440, 1080)):
    ev(f'{ED}.setFrame({w}, {h})')
    wt(60)
    shot('preview-' + name)
print('window after', ev(f'"" + {W}.getWidth() + "x" + {W}.getHeight() + " gui " + {W}.getGuiScaledWidth() + "x" + {W}.getGuiScaledHeight()'))
print(str(call('logs_errors'))[:3000])
call('game_quit')
