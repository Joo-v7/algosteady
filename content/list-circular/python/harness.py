import runpy
import sys

submission = runpy.run_path("/input/submission.py", run_name="submission")

heads = [None, None]
previous_heads = [None, None]
argument_counts = {"INIT": 1, "INSERT_FIRST": 2, "INSERT_LAST": 2, "PRINT": 1,
                   "STATE": 1, "SIZE": 1, "HEAD": 1, "FIRST": 1, "WALK": 2, "HEAD_SAME": 1}


# 첫 노드로 돌아오는 고리와 마지막 노드인 head 확인
def nodes_of(head):
    if head is None:
        return []
    nodes = []
    seen = set()
    first = head.link
    node = first
    while True:
        if not isinstance(node, submission["ListNode"]) or id(node) in seen:
            raise ValueError("잘못된 원형 리스트 연결")
        seen.add(id(node))
        nodes.append(node)
        node = node.link
        if node is first:
            break
    if nodes[-1] is not head:
        raise ValueError("head는 마지막 노드여야 함")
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
    if command in ("INSERT_FIRST", "INSERT_LAST"):
        previous_heads[list_id] = head
    match command:
        case "INIT":
            heads[list_id] = None
        case "INSERT_FIRST":
            heads[list_id] = submission["insert_first"](head, args[1])
        case "INSERT_LAST":
            heads[list_id] = submission["insert_last"](head, args[1])
        case "PRINT":
            saved = [(node, node.data, node.link) for node in nodes]
            submission["print_list"](head)
            if any(node.data != data or node.link is not link for node, data, link in saved):
                raise ValueError("출력 중 고리 변경")
        case "STATE":
            print("STATE", *[node.data for node in nodes])
        case "SIZE":
            print("SIZE", len(nodes))
        case "HEAD" | "FIRST":
            if not nodes:
                sys.exit(2)
            print(command, head.data if command == "HEAD" else head.link.data)
        case "WALK":
            if not 0 <= args[1] <= 1000 or not nodes and args[1] > 0:
                sys.exit(2)
            values = []
            node = head.link if head is not None else None
            for _ in range(args[1]):
                values.append(node.data)
                node = node.link
            print("WALK", *values)
        case "HEAD_SAME":
            print("HEAD_SAME", int(head is previous_heads[list_id]))
    if {id(node) for node in nodes_of(heads[0])} & {id(node) for node in nodes_of(heads[1])}:
        raise ValueError("서로 다른 리스트의 노드 공유")
