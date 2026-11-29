import runpy
import sys

submission = runpy.run_path("/input/submission.py", run_name="submission")

lines = iter(sys.stdin.read().splitlines())
for command in lines:
    if command.startswith("SPLIT ") and len(command) == 7:
        result = submission["split_string"](next(lines), command[6])
        if not isinstance(result, list) or len(result) > 16 or any(not isinstance(word, str) or len(word) > 31 for word in result):
            raise ValueError("토큰 리스트 반환 오류")
        print("TOKENS", len(result))
        for index, word in enumerate(result):
            print(f"[{index}] {word}")
    elif command.startswith("JOIN ") and len(command) == 6:
        count = int(next(lines))
        words = [next(lines) for _ in range(count)]
        before = list(words)
        result = submission["join_strings"](words, command[5])
        if words != before or not isinstance(result, str):
            raise ValueError("결합 입력·반환 오류")
        print("TEXT", result)
    elif command == "REVERSE":
        result = submission["reverse_string"](next(lines))
        if not isinstance(result, str):
            raise ValueError("뒤집기 문자열 반환 오류")
        print("TEXT", result)
    elif command == "SORT":
        count = int(next(lines))
        words = [next(lines) for _ in range(count)]
        before = list(words)
        result = submission["sort_strings"](words)
        if result is not None or sorted(words) != sorted(before):
            raise ValueError("정렬 원소·반환 오류")
        print("TOKENS", count)
        for index, word in enumerate(words):
            print(f"[{index}] {word}")
    else:
        sys.exit(2)
