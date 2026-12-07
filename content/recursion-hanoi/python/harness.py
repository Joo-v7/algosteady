import runpy
import sys

# 사용자 코드 연결 및 테스트 입력 해석
submission = runpy.run_path("/input/submission.py", run_name="submission")

for line in sys.stdin:
    values = line.split()
    if not values:
        continue
    if len(values) != 4:
        sys.exit(2)
    try:
        n = int(values[0])
    except ValueError:
        sys.exit(2)
    source, auxiliary, target = values[1:]
    if not 1 <= n <= 8 or {source, auxiliary, target} != {"A", "B", "C"}:
        sys.exit(2)
    submission["hanoi_tower"](n, source, auxiliary, target)
