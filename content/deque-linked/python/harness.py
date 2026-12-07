import runpy
import sys

# 사용자 코드 연결과 테스트 객체 준비
submission = runpy.run_path("/input/submission.py", run_name="submission")
objects = [submission["LinkedDequeType"](), submission["LinkedDequeType"]()]


# 순환·양 끝 참조·양방향 연결을 검사하며 노드 순서 수집
def nodes_of(obj):
    nodes = []
    seen = set()
    node = obj.front
    while node is not None:
        if not isinstance(node, submission["DequeNode"]) or id(node) in seen:
            raise ValueError("올바르지 않은 노드 연결")
        seen.add(id(node))
        previous = nodes[-1] if nodes else None
        if node.llink is not previous:
            raise ValueError("이전 노드 연결 오류")
        nodes.append(node)
        node = node.rlink
    last = nodes[-1] if nodes else None
    if obj.rear is not last:
        raise ValueError("rear 연결 오류")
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
        case "STATE":
            print("STATE", *[node.data for node in nodes_of(obj)])
        case "SIZE":
            print("SIZE", len(nodes_of(obj)))
        case "ENDS":
            nodes = nodes_of(obj)
            if nodes:
                print("ENDS", nodes[0].data, nodes[-1].data)
            else:
                print("ENDS None None")
        case "REVERSE":
            nodes_of(obj)
            values = []
            node = obj.rear
            while node is not None:
                values.append(node.data)
                node = node.llink
            print("REVERSE", *values)
        case _:
            sys.exit(2)
    nodes_of(obj)
