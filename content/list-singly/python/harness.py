import runpy
import sys

submission = runpy.run_path("/input/submission.py", run_name="submission")

heads = [None, None]
previous_heads = [None, None]
argument_counts = {"INIT": 1, "INSERT_FIRST": 2, "INSERT_AFTER": 3, "DELETE_FIRST": 1,
                   "DELETE_AFTER": 2, "PRINT": 1, "STATE": 1, "NODE": 2, "HEAD_SAME": 1}


# 연결 순환과 다른 리스트의 노드 공유 검사
def nodes_of(head):
    nodes = []
    seen = set()
    while head is not None:
        if not isinstance(head, submission["ListNode"]) or id(head) in seen:
            raise ValueError("잘못된 단일 리스트 연결")
        seen.add(id(head))
        nodes.append(head)
        head = head.link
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
    if command in ("INSERT_FIRST", "INSERT_AFTER", "DELETE_FIRST", "DELETE_AFTER"):
        previous_heads[list_id] = head
    match command:
        case "INIT":
            heads[list_id] = None
        case "INSERT_FIRST":
            heads[list_id] = submission["insert_first"](head, args[1])
        case "INSERT_AFTER":
            if not 0 <= args[1] < len(nodes):
                sys.exit(2)
            heads[list_id] = submission["insert"](head, nodes[args[1]], args[2])
        case "DELETE_FIRST":
            heads[list_id] = submission["delete_first"](head)
        case "DELETE_AFTER":
            if not 0 <= args[1] < len(nodes) - 1:
                sys.exit(2)
            heads[list_id] = submission["delete"](head, nodes[args[1]])
        case "PRINT":
            saved = [(node, node.data, node.link) for node in nodes]
            submission["print_list"](head)
            if any(node.data != data or node.link is not link for node, data, link in saved):
                raise ValueError("출력 중 리스트 변경")
        case "STATE":
            print("STATE", *[node.data for node in nodes])
        case "NODE":
            if not 0 <= args[1] < len(nodes):
                sys.exit(2)
            print("NODE", args[1], nodes[args[1]].data)
        case "HEAD_SAME":
            print("HEAD_SAME", int(head is previous_heads[list_id]))
    first = {id(node) for node in nodes_of(heads[0])}
    second = {id(node) for node in nodes_of(heads[1])}
    if first & second:
        raise ValueError("서로 다른 리스트의 노드 공유")
