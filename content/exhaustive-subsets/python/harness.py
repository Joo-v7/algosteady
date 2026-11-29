import runpy
import sys

submission = runpy.run_path("/input/submission.py", run_name="submission")

tokens = iter(sys.stdin.read().split())
while True:
    command = next(tokens, None)
    if command is None:
        break
    n = int(next(tokens))
    if command != "GENERATE" or not 0 <= n <= 10:
        sys.exit(2)
    selected = [0] * 11
    submission["generate_subsets"](n, 1, selected)
    if selected != [0] * 11:
        raise ValueError("선택 상태 복구 오류")
