import runpy
import sys

submission = runpy.run_path("/input/submission.py", run_name="submission")

roots = [None, None]
argument_counts = {"INIT": 1, "NEW": 2, "INSERT": 2, "DELETE": 2, "SEARCH": 2,
                   "MIN": 1, "STATE": 1, "SHAPE": 1, "ROOT": 1, "SIZE": 1}


# 키 정렬·순환·노드 공유 검사와 중위 순서 수집
def collect(root, seen, lower=-1000001, upper=1000001):
    if root is None:
        return []
    if not isinstance(root, submission["TreeNode"]) or id(root) in seen or not lower < root.key < upper:
        raise ValueError("잘못된 이진 탐색 트리")
    seen.add(id(root))
    left = collect(root.left, seen, lower, root.key)
    right = collect(root.right, seen, root.key, upper)
    return [*left, root, *right]


def shape_of(root):
    if root is None:
        return "#"
    return f"{root.key}({shape_of(root.left)},{shape_of(root.right)})"


# 명령별 연산과 조회 시 실제 노드 반환·원본 보존 확인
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
    tree_id = args[0]
    if tree_id not in (0, 1) or len(args) == 2 and not -1000000 <= args[1] <= 1000000:
        sys.exit(2)
    root = roots[tree_id]
    nodes = collect(root, set())
    match command:
        case "INIT":
            roots[tree_id] = None
        case "NEW":
            if root is not None:
                sys.exit(2)
            node = submission["new_node"](args[1])
            if node is None or node.key != args[1] or node.left is not None or node.right is not None:
                raise ValueError("단말 노드 생성 오류")
            roots[tree_id] = node
        case "INSERT":
            original = [(node, node.key, node.left, node.right) for node in nodes]
            roots[tree_id] = submission["insert_node"](root, args[1])
            if any(node.key == args[1] for node in nodes):
                if roots[tree_id] is not root or any(node.key != key or node.left is not left or node.right is not right for node, key, left, right in original):
                    raise ValueError("중복 삽입 중 트리 변경")
        case "DELETE":
            roots[tree_id] = submission["delete_node"](root, args[1])
        case "SEARCH" | "MIN":
            if command == "MIN" and not nodes:
                sys.exit(2)
            expected = nodes[0] if command == "MIN" else next((node for node in nodes if node.key == args[1]), None)
            original = [(node, node.key, node.left, node.right) for node in nodes]
            actual = submission["min_value_node"](root) if command == "MIN" else submission["search"](root, args[1])
            if actual is not expected or any(node.key != key or node.left is not left or node.right is not right for node, key, left, right in original):
                raise ValueError("조회 반환 참조 또는 원본 보존 오류")
            print(command, actual.key if actual is not None else "None")
        case "STATE":
            print("STATE", *[node.key for node in nodes])
        case "SHAPE":
            print("SHAPE", shape_of(root))
        case "ROOT":
            print("ROOT", root.key if root is not None else "None")
        case "SIZE":
            print("SIZE", len(nodes))
    seen = set()
    collect(roots[0], seen)
    collect(roots[1], seen)
