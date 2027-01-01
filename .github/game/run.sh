#!/bin/bash
# run.sh <node> <scenario> <extra mod urls...>
set -u
node=$1
scenario=$2
shift 2
here=$(cd "$(dirname "$0")" && pwd)
export ALSOFT_DRIVERS=null NODE=$node SHOTS=$PWD/shots LIBGL_ALWAYS_SOFTWARE=1 MESA_GL_VERSION_OVERRIDE=4.5
mkdir -p "$SHOTS" run mods-extra
printf 'useNativeTransport:false\nonboardAccessibility:false\nskipMultiplayerWarning:true\nrenderDistance:'"${RD:-4}"'\nsimulationDistance:5\nmaxFps:30\nenableVsync:false\npauseOnLostFocus:false\ntutorialStep:none\nsoundCategory_master:0.5\nfullscreen:false\nguiScale:2\noverrideWidth:1280\noverrideHeight:1024\n' > run/options.txt
mkdir -p run/ornithe/config && echo '{"version":1,"overrides":{"soundfix":{"-depends":{"legacy-lwjgl3":""}}}}' > run/ornithe/config/fabric_loader_dependencies.json && cp run/options.txt run/ornithe/options.txt
v=1.4.2
mmcp=mmcp-${node}-${v}.jar
curl -sfLo "mods-extra/$mmcp" "https://maven.deftu.dev/releases/dev/deftu/mmcp-${node}/${v}/${mmcp}" || exit 1
for url in "$@"; do curl -sfLO --output-dir mods-extra "$url" || exit 1; done
mods=$(ls -d "$PWD"/mods-extra/*.jar | paste -sd:)
export JAVA_TOOL_OPTIONS="-Dfabric.noGui=true -Dfabric.addMods=$mods -Dmmcp.port=25599"
case $node in 1.8.9*|26.3*|26.4*) export SDL_VIDEO_DRIVER=x11 SDL_VIDEO_FORCE_EGL=1 SDL_VIDEO_X11_FORCE_EGL=1 ;; esac
xvfb-run -a -s "-screen 0 1600x1100x24 +extension GLX" ./gradlew ":$node:runClient" -x :polyfrostSuppressionReasons > client.log 2>&1 &
unset JAVA_TOOL_OPTIONS
timeout 1500 python3 -u "$here/$scenario.py" 2>&1 | tee "$SHOTS/result.txt"
sleep 5
cp client.log "$SHOTS/"
tail -5 client.log
