import runpy
import sys

submission = runpy.run_path("/input/submission.py", run_name="submission")

lines = iter(sys.stdin.read().splitlines())
for command in lines:
    if command != "FIND":
        sys.exit(2)
    text = next(lines)
    pattern = next(lines)
    if len(text) > 127 or len(pattern) > 63:
        sys.exit(2)
    result = submission["brute_force_search"](text, pattern)
    if type(result) is not int:
        raise ValueError("검색 인덱스 반환 오류")
    print("INDEX", result)
