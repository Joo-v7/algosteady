import runpy
import sys

# 사용자 코드 연결과 테스트 객체 준비
submission = runpy.run_path("/input/submission.py", run_name="submission")
objects = [submission["LinkedStackType"](), submission["LinkedStackType"]()]


# 순환·양 끝 참조·양방향 연결을 검사하며 노드 순서 수집
def nodes_of(obj):
    nodes = []
    seen = set()
    node = obj.top
    while node is not None:
        if not isinstance(node, submission["StackNode"]) or id(node) in seen:
            raise ValueError("올바르지 않은 노드 연결")
        seen.add(id(node))
        nodes.append(node)
        node = node.link
    return nodes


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
    if command in ['PUSH']:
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
            submission["init"](obj)
        case "PUSH":
            submission["push"](obj, value)
        case "POP":
            print("POP", submission["pop"](obj))
        case "PEEK":
            print("PEEK", submission["peek"](obj))
        case "EMPTY":
            print("EMPTY", int(submission["is_empty"](obj)))
        case "FULL":
            print("FULL", int(submission["is_full"](obj)))
        case "PRINT":
            submission["print_stack"](obj)
        case "STATE":
            print("STATE", *[node.data for node in nodes_of(obj)])
        case "SIZE":
            print("SIZE", len(nodes_of(obj)))
        case _:
            sys.exit(2)
    nodes_of(obj)
