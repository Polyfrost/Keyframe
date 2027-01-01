import glob
import subprocess

from kf import *

wait_up()
wt(60)
print(call('world_create', name='frames'))
wt(60)
ev(RC + '.toggle()')
wt(60)
ev(RC + '.toggle()')
wt(20)
call('world_leave')
wt(60)
path = newest('recordings')
C = 'org.polyfrost.keyframe.KeyframeConfig.INSTANCE'
ev(f'{C}.setFfmpegPath("ffmpeg")')


def export(label, wait=900):
    before = set(glob.glob('run/**/exports/*.m*', recursive=True))
    print('export', ev(f'{ED}.export()'), ev(f'{ED}.exportProblem'))
    end = time.time() + wait
    while time.time() < end:
        done = set(glob.glob('run/**/exports/*.m*', recursive=True)) - before
        if done:
            time.sleep(5)
            for f in done:
                print('RESULT', label, subprocess.run(['ffprobe', '-v', 'error', '-count_packets', '-show_entries', 'stream=codec_name,r_frame_rate,avg_frame_rate,nb_read_packets,duration,color_range,color_space', '-of', 'csv=p=0', f], capture_output=True, text=True).stdout.split(), flush=True)
            return
        time.sleep(2)
    print('RESULT', label, 'never finished', ev(ED + '.opened'))
    shot('stuck-' + label.replace(' ', '-'))


open_recording(path)
ev(f'{ED}.setFrame(320, 180)')
ev(f'{ED}.setFrameRate(480)')
print('fps', ev(C + '.frameRate'), 'clips', ev(ED + '.clips.size()'))
export('480 fps, 1 clip')
wt(60)
print('opened', ev(ED + '.opened'), ev('"" + screen'))
ev(f'{ED}.cutAt({int(ev(ED + ".total")) // 2})')
print('clips', ev(ED + '.clips.size()'))
export('480 fps, 2 clips')
wt(60)
ev(f'{ED}.setFrameRate(144)')
export('144 fps, 2 clips')
subprocess.run('find run -path "*exports*"', shell=True)
print(str(call('logs_errors'))[:2000])
call('game_quit')
