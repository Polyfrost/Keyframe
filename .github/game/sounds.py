import glob

from kf import *

OLDMC = OLD


SOUNDFIX = bool(glob.glob('mods-extra/soundfix*'))


def loud():
    for c in ('MASTER', 'RECORDS', 'BLOCKS', 'NEUTRAL', 'AMBIENT') if not OLDMC else ('MASTER', 'RECORDS', 'BLOCKS', 'ANIMALS', 'PLAYERS'):
        e = f'net.minecraft.sounds.SoundSource.{c}'
        if OLDMC:
            print('volume', c, ev(f'mc.options.getSoundCategoryVolume({e})'), ev(f'mc.options.setSoundCategoryVolume({e}, 1.0f)'), ev(f'mc.options.getSoundCategoryVolume({e})'))
        else:
            o = f'mc.options.getSoundSourceOptionInstance({e})'
            print('volume', c, ev(f'{o}.get()'), ev(f'{o}.set(1.0)'), ev(f'{o}.get()'))


def fixed():
    m = 'io.github.moehreag.soundfix.SoundFix.engine.instanceToChannel'
    out = []
    for i in range(int(ev(f'{m}.size()') or 0)):
        out.append(str(ev(f'"" + new java.util.ArrayList({m}.keySet()).get({i}).getLocation() + "|" + new java.util.ArrayList({m}.values()).get({i}).channel.getState()')))
    return out


def sounds():
    if SOUNDFIX:
        return fixed()
    m = 'mc.getSoundManager().' + ('engine.eventsByChannel' if OLDMC else 'soundEngine.instanceToChannel')
    n = int(ev(f'{m}.size()') or 0)
    out = []
    for i in range(n):
        if OLDMC:
            r = ev(f'"" + new java.util.ArrayList({m}.values()).get({i}).getLocation() + "|" + mc.getSoundManager().engine.system.playing("" + new java.util.ArrayList({m}.keySet()).get({i}))')
        else:
            r = ev(f'"" + new java.util.ArrayList({m}.keySet()).get({i}) + "|" + new java.util.ArrayList({m}.values()).get({i}).channel.getState()')
        out.append(str(r).replace('SoundInstance', ''))
    return out


def at(label):
    print(label, 'tick', ev(KF + '.tick'), 'playing', ev(KF + '.playing'), sounds(), flush=True)


def base():
    return int(ev(KF + '.tick')) - int(ev(ED + '.playhead'))
