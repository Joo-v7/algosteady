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
    r = int(next(tokens))
    if not 0 <= r <= n:
        sys.exit(2)
    selected = [-987654321] * 10
    submission["generate_combinations"](n, r, 1, 0, selected)
    if len(selected) != 10 or selected[r:] != [-987654321] * (10 - r):
        raise ValueError("선택 범위 오류")
