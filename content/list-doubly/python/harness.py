import runpy
import sys

submission = runpy.run_path("/input/submission.py", run_name="submission")

heads = [submission["DListNode"](), submission["DListNode"]()]
for head in heads:
    submission["init"](head)
argument_counts = {"INIT": 1, "INSERT": 3, "DELETE": 2, "PRINT": 1, "STATE": 1, "REVERSE": 1, "SIZE": 1}


# 헤드로 닫히는 고리와 양방향 링크의 동일성 검사
def nodes_of(head):
    nodes = []
    previous = head
    node = head.rlink
    seen = {id(head)}
    while node is not head:
        if not isinstance(node, submission["DListNode"]) or id(node) in seen or node.llink is not previous:
            raise ValueError("잘못된 이중 리스트 연결")
        seen.add(id(node))
        nodes.append(node)
        previous = node
        node = node.rlink
    if head.llink is not previous:
        raise ValueError("헤드 역방향 링크 오류")
    return nodes


# 테스트 명령과 인자 개수 확인
for line in sys.stdin:
    tokens = line.split()
    if not tokens:
        continue
    command = tokens[0]
    if command not in argument_counts or len(tokens) != argument_counts[command] + 1:
        sys.exit(2)
    try:
        args = [int(value) for value in tokens[1:]]
    except ValueError:
        sys.exit(2)
    list_id = args[0]
    if list_id not in (0, 1):
        sys.exit(2)
    head = heads[list_id]
    nodes = nodes_of(head)
    match command:
        case "INIT":
            submission["init"](head)
        case "INSERT" | "DELETE":
            index = args[1]
            if not -1 <= index < len(nodes):
                sys.exit(2)
            node = head if index == -1 else nodes[index]
            if command == "INSERT":
                submission["dinsert"](node, args[2])
            else:
                submission["ddelete"](head, node)
        case "PRINT":
            saved = [(node, node.data, node.llink, node.rlink) for node in [head, *nodes]]
            submission["print_dlist"](head)
            if any(node.data != data or node.llink is not left or node.rlink is not right for node, data, left, right in saved):
                raise ValueError("출력 중 리스트 변경")
        case "STATE":
            print("STATE", *[node.data for node in nodes])
        case "REVERSE":
            values = []
            node = head.llink
            while node is not head:
                values.append(node.data)
                node = node.llink
            print("REVERSE", *values)
        case "SIZE":
            print("SIZE", len(nodes))
    if {id(node) for node in nodes_of(heads[0])} & {id(node) for node in nodes_of(heads[1])}:
        raise ValueError("서로 다른 리스트의 노드 공유")
