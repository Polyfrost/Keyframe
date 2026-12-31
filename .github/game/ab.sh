#!/bin/bash
set -u
root=$PWD
here=$root/check/.github/game
node=1.21.11-fabric
export SHOTS=$root/shots LIBGL_ALWAYS_SOFTWARE=1 MESA_GL_VERSION_OVERRIDE=4.5
mkdir -p "$SHOTS" mods-extra base/run
v=1.4.2
mmcp=mmcp-${node}-${v}.jar
curl -sfLo "mods-extra/$mmcp" "https://maven.deftu.dev/releases/dev/deftu/mmcp-${node}/${v}/${mmcp}" || exit 1
for side in base head; do
  git -C "$side" apply "$here/timing.patch" || exit 1
  (cd "$side" && ./gradlew ":$node:classes" -x :polyfrostSuppressionReasons) > "$SHOTS/build-$side.log" 2>&1 || { tail -50 "$SHOTS/build-$side.log"; exit 1; }
done
printf 'onboardAccessibility:false\nskipMultiplayerWarning:true\nrenderDistance:16\nsimulationDistance:5\ngraphicsPreset:"custom"\nmaxFps:60\nenableVsync:false\npauseOnLostFocus:false\ntutorialStep:none\nsoundCategory_master:0.0\nfullscreen:false\n' > base/run/options.txt

client() {
  side=$1; script=$2; label=$3
  (cd "$side" && JAVA_TOOL_OPTIONS="-Dfabric.noGui=true -Dfabric.addMods=$root/mods-extra/$mmcp -Dmmcp.port=25599" \
    xvfb-run -a -s "-screen 0 1280x800x24 +extension GLX" ./gradlew ":$node:runClient" -x :polyfrostSuppressionReasons > "$SHOTS/$label-client.log" 2>&1) &
  (cd "$side" && LABEL=$label timeout 4200 python3 -u "$here/$script") 2>&1 | tee "$SHOTS/$label.txt"
  wait
  cp "$side/run/logs/latest.log" "$SHOTS/$label-latest.log"
}

client base record.py record
template=$root/template
cp -r base/run "$template"
find "$template" -name '*.thumbs' -delete
mkdir -p used
mv "$template/logs" used/logs-record
[ -d "$template/keyframe/projects" ] && mv "$template/keyframe/projects" used/projects-record
[ -f "$template/keyframe/editor.json" ] && mv "$template/keyframe/editor.json" used/editor-record.json
ls -l "$template/keyframe/recordings"

for run in A1:base B1:head A2:base B2:head; do
  label=${run%:*}; side=${run#*:}
  mv "$side/run" "used/$label" 2>/dev/null
  cp -r "$template" "$side/run"
  nproc; uptime
  client "$side" run.py "$label"
done
python3 "$here/report.py" "$SHOTS" | tee "$SHOTS/summary.txt"
