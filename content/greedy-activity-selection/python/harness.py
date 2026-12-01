import runpy
import sys

submission = runpy.run_path("/input/submission.py", run_name="submission")

tokens = iter(sys.stdin.read().split())
activities = None
while True:
    command = next(tokens, None)
    if command is None:
        break
    if command == "SELECT":
        n = int(next(tokens))
        if not 0 <= n <= 100:
            sys.exit(2)
        original = [(index, int(next(tokens)), int(next(tokens))) for index in range(n)]
        activities = [submission["Activity"](*activity) for activity in original]
    elif command != "AGAIN" or activities is None:
        sys.exit(2)
    selected = [-987654321] * n
    count = submission["select_activities"](activities, n, selected)
    if type(count) is not int or not 0 <= count <= n or len(selected) != n:
        raise ValueError("선택 개수·출력 범위 오류")
    if sorted((activity.id, activity.start, activity.end) for activity in activities) != original:
        raise ValueError("원래 ID·시각 보존 오류")
    seen = set()
    last_end = None
    for activity_id in selected[:count]:
        if type(activity_id) is not int or not 0 <= activity_id < n or activity_id in seen:
            raise ValueError("선택 ID·중복 오류")
        _, start, end = original[activity_id]
        if last_end is not None and start < last_end:
            raise ValueError("활동 겹침 오류")
        seen.add(activity_id)
        last_end = end
    print("SELECTED", count)
