import runpy
import sys

# 사용자 코드 연결 및 테스트 입력 해석
submission = runpy.run_path("/input/submission.py", run_name="submission")

for line in sys.stdin:
    values = line.split()
    if not values:
        continue
    if len(values) != 1:
        sys.exit(2)
    try:
        n = int(values[0])
    except ValueError:
        sys.exit(2)
    if n < 0 or n > 12:
        sys.exit(2)
    print(submission["factorial"](n))
