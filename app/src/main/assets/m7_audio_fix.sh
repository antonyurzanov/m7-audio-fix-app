#!/system/bin/sh
# M7 command-only audio restore.
#
# Reads the current EQ_CUSTOM array and EQ mode from CarService, re-delivers
# EQ_CUSTOM at runtime (so EcarxAudioImpl fills mCustomEQFreqency), then
# re-applies the current equalizer mode.
#
# No AccessibilityService, no UI automation, no hard-coded equalizer values.
set -u

wait_audio_service() {
    i=0
    while [ "$i" -lt 60 ]; do
        if service check ecarx_audio_service 2>/dev/null | grep -q ': found'; then
            return 0
        fi
        sleep 2
        i=$((i + 1))
    done
    return 1
}

# Wait for EcarxAudioService and for its CarService property callbacks to settle.
if ! wait_audio_service; then
    echo "ecarx_audio_service not ready" >&2
    exit 1
fi
sleep "${M7_AUDIO_FIX_DELAY:-10}"

int_array() {
    cmd car_service get-property-value "$1" "$2" 2>/dev/null |
        sed -n 's/.*int32Values: \[\([^]]*\)\].*/\1/p' |
        tr -d ' \t\r\n'
}

# SETTING_FUNC_AUDIO_EQ_CUSTOM, area 0.
vals="$(int_array 21417648 0)"
[ -n "$vals" ] || { echo "cannot read EQ_CUSTOM" >&2; exit 1; }

old_ifs=$IFS
IFS=,
set -- $vals
IFS=$old_ifs

if [ "$#" -ne 6 ] && [ "$#" -ne 7 ]; then
    echo "unexpected EQ_CUSTOM: $vals" >&2
    exit 1
fi
for v in "$@"; do
    case "$v" in
        ''|*[!0-9-]*) echo "non-numeric EQ_CUSTOM: $vals" >&2; exit 1 ;;
    esac
    if [ "$v" -lt -10 ] || [ "$v" -gt 10 ]; then
        echo "out-of-range EQ_CUSTOM: $vals" >&2
        exit 1
    fi
done

# SETTING_FUNC_AUDIO_EQ_MODE, area 0.
mode="$(int_array 214075f7 0)"
case "$mode" in
    ''|*[!0-9]*) echo "cannot read EQ mode: $mode" >&2; exit 1 ;;
esac

cmd car_service inject-vhal-event 0x21417648 0 "$vals" >/dev/null || {
    echo "inject-vhal-event failed" >&2
    exit 1
}
sleep 1

service call ecarx_audio_service 10 i32 "$mode" >/dev/null || {
    echo "setEqualizerMode call failed" >&2
    exit 1
}

exit 0
