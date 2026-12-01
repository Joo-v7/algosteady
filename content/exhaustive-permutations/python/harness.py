import runpy
import sys

submission = runpy.run_path("/input/submission.py", run_name="submission")

tokens = iter(sys.stdin.read().split())
while True:
    command = next(tokens, None)
    if command is None:
        break
    n = int(next(tokens))
    if command != "GENERATE" or not 0 <= n <= 7:
        sys.exit(2)
    r = int(next(tokens))
    if not 0 <= r <= n:
        sys.exit(2)
    selected = [-987654321] * 7
    used = [0] * 8
    submission["generate_permutations"](n, r, 0, selected, used)
    if used != [0] * 8 or len(selected) != 7 or selected[r:] != [-987654321] * (7 - r):
        raise ValueError("사용 상태 복구·선택 범위 오류")
