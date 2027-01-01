import base64
import json
import os
import sys
import time
import urllib.request

URL = os.environ.get('MMCP_URL', 'http://127.0.0.1:25599/mcp')
OUT = os.environ.get('SHOTS', 'shots')
os.makedirs(OUT, exist_ok=True)
sid = None
n = 0


def rpc(method, params):
    global sid, n
    n += 1
    headers = {'Content-Type': 'application/json', 'Accept': 'application/json, text/event-stream'}
    if sid:
        headers['Mcp-Session-Id'] = sid
    body = json.dumps({'jsonrpc': '2.0', 'id': n, 'method': method, 'params': params}).encode()
    r = urllib.request.urlopen(urllib.request.Request(URL, body, headers), timeout=280)
    sid = r.headers.get('Mcp-Session-Id', sid)
    b = r.read().decode()
    if b.startswith(('event', 'data', 'id:')):
        b = [l[5:] for l in b.splitlines() if l.startswith('data:')][-1]
    return json.loads(b) if b else {}


def wait_up(seconds=900):
    end = time.time() + seconds
    while time.time() < end:
        try:
            rpc('initialize', {'protocolVersion': '2025-03-26', 'capabilities': {}, 'clientInfo': {'name': 'c', 'version': '1'}})
            return
        except Exception:
            time.sleep(5)
    sys.exit('the game never answered')


def raw(tool, **a):
    r = rpc('tools/call', {'name': tool, 'arguments': a})
    return r.get('result', r)


def call(tool, **a):
    res = raw(tool, **a)
    text = ' '.join(c.get('text', '') for c in res.get('content', []) if c['type'] == 'text')
    if res.get('isError') or 'error' in res:
        print('ERR', tool, a, (text or str(res))[:500], flush=True)
    try:
        return json.loads(text)
    except Exception:
        return text


def shot(name):
    for c in raw('screenshot').get('content', []):
        if c['type'] == 'image':
            open(f'{OUT}/{name}.png', 'wb').write(base64.b64decode(c['data']))


def ev(code):
    r = call('eval', code=code)
    return r.get('value', r) if isinstance(r, dict) else r


def cmd(c):
    return call('command_run', command=c)


def wt(ticks):
    call('wait_ticks', ticks=ticks)


ED = 'org.polyfrost.keyframe.editor.Editor.INSTANCE'
KF = 'org.polyfrost.keyframe.playback.Keyframe.INSTANCE'
RC = 'org.polyfrost.keyframe.recording.Recorder.INSTANCE'


def newest(sub):
    files = []
    for base, _, names in os.walk('run'):
        if base.endswith(os.path.join('keyframe', sub)):
            files += [os.path.join(base, f) for f in names if '.pbr' in f and not f.endswith('.thumbs')]
    print('files', files, flush=True)
    return os.path.abspath(max(files, key=os.path.getmtime))


def open_recording(path):
    p = path.replace('\\', '/')
    print('open', ev(f'{ED}.open(java.nio.file.Paths.get("{p}"))'))
    wt(80)
    print('total', ev(ED + '.total'))


def seek(t, ticks=60):
    ev(f'{ED}.seek({t})')
    wt(ticks)


OLD = os.environ.get('NODE', '').startswith('1.8.9')
