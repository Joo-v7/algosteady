import runpy
import sys

# 사용자 코드 연결과 테스트 객체 준비
submission = runpy.run_path("/input/submission.py", run_name="submission")
objects = [submission["DequeType"](), submission["DequeType"]()]


# 명령별 함수 호출과 관찰 가능한 상태 출력
for line in sys.stdin:
    values = line.split()
    if not values:
        continue
    if len(values) < 2:
        sys.exit(2)
    try:
        object_id = int(values[1])
    except ValueError:
        sys.exit(2)
    if object_id not in (0, 1):
        sys.exit(2)
    command = values[0]
    obj = objects[object_id]
    if command in ['ADD_FRONT', 'ADD_REAR']:
        if len(values) != 3:
            sys.exit(2)
        try:
            value = int(values[2])
        except ValueError:
            sys.exit(2)
        if not -1000000 <= value <= 1000000:
            sys.exit(2)
    elif command == "DATA":
        if len(values) != 3:
            sys.exit(2)
        try:
            index = int(values[2])
        except ValueError:
            sys.exit(2)
        if index < 0 or index >= len(obj.data):
            sys.exit(2)
    elif len(values) != 2:
        sys.exit(2)
    match command:
        case "INIT":
            submission["init_deque"](obj)
        case "EMPTY":
            print("EMPTY", int(submission["is_empty"](obj)))
        case "FULL":
            print("FULL", int(submission["is_full"](obj)))
        case "ADD_FRONT":
            submission["add_front"](obj, value)
        case "ADD_REAR":
            submission["add_rear"](obj, value)
        case "DELETE_FRONT":
            print("DELETE_FRONT", submission["delete_front"](obj))
        case "DELETE_REAR":
            print("DELETE_REAR", submission["delete_rear"](obj))
        case "GET_FRONT":
            print("GET_FRONT", submission["get_front"](obj))
        case "GET_REAR":
            print("GET_REAR", submission["get_rear"](obj))
        case "FRONT":
            print("FRONT", obj.front)
        case "REAR":
            print("REAR", obj.rear)
        case "DATA":
            print("DATA", index, obj.data[index])
        case _:
            sys.exit(2)
