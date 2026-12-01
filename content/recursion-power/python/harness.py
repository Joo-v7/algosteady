import runpy
import sys

# 사용자 코드 연결 및 테스트 입력 해석
submission = runpy.run_path("/input/submission.py", run_name="submission")

for line in sys.stdin:
    values = line.split()
    if not values:
        continue
    if len(values) != 2:
        sys.exit(2)
    try:
        x = float(values[0])
        n = int(values[1])
    except ValueError:
        sys.exit(2)
    if not -10 <= x <= 10 or not 0 <= n <= 12:
        sys.exit(2)
    print(f"{submission['power'](x, n):.6f}")
