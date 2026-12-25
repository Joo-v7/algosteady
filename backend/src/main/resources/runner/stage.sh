#!/bin/sh

# 사용자 프로그램의 stderr와 timeout 진단을 분리한다.
seconds=$1
shift
rm -f /work/result /work/timeout-error /work/timeout.pid
exec 3>&2
exec 4<&0
start=$(date +%s%N)
timeout --verbose --signal=KILL "${seconds}s" sh -c 'exec "$@" 2>&3' runner "$@" <&4 2>/work/timeout-error &
pid=$!
printf '%s' "$pid" > /work/timeout.pid
wait "$pid" 2>/dev/null
code=$?
end=$(date +%s%N)

# timeout은 코어 덤프도 기록하므로 KILL 종료 코드(128 + 9)와 진단 출력을 함께 확인
timed_out=0
if [ "$code" -eq 137 ] && [ -s /work/timeout-error ]; then
    timed_out=1
fi
printf '%s %s %s' "$code" "$((end-start))" "$timed_out" > /work/result
