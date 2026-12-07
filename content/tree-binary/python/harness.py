import runpy
import sys

submission = runpy.run_path("/input/submission.py", run_name="submission")

nodes = [None] * 128


# 같은 값의 노드도 실제 객체의 동일성으로 구분
def index_of(node):
    if node is None:
        return -1
    for index, existing in enumerate(nodes):
        if node is existing:
            return index
    raise ValueError("등록되지 않은 자식 노드")


def shape_of(node, seen):
    if node is None:
        return "#"
    index = index_of(node)
    if index in seen:
        raise ValueError("순환 또는 공유된 자식 노드")
    seen.add(index)
    return f"{node.data}({shape_of(node.left, seen)},{shape_of(node.right, seen)})"


# 노드 등록과 기존 자식 보존 확인
for line in sys.stdin:
    tokens = line.split()
    if not tokens:
        continue
    command = tokens[0]
    if command == "CLEAR" and len(tokens) == 1:
        nodes = [None] * 128
        continue
    if command not in ("NODE", "SHAPE", "LINKS") or len(tokens) != (5 if command == "NODE" else 2):
        sys.exit(2)
    try:
        args = [int(value) for value in tokens[1:]]
    except ValueError:
        sys.exit(2)
    index = args[0]
    if not 0 <= index < 128:
        sys.exit(2)
    match command:
        case "NODE":
            _, data, left_id, right_id = args
            if nodes[index] is not None or not -1000000 <= data <= 1000000:
                sys.exit(2)
            if any(child < -1 or child >= 128 or child >= 0 and nodes[child] is None for child in [left_id, right_id]):
                sys.exit(2)
            left = None if left_id == -1 else nodes[left_id]
            right = None if right_id == -1 else nodes[right_id]
            original = [(node, node.data, node.left, node.right) for node in nodes if node is not None]
            node = submission["create_node"](data, left, right)
            if not isinstance(node, submission["TreeNode"]) or any(node is existing for existing in nodes):
                raise ValueError("새 노드 객체 필요")
            if node.data != data or node.left is not left or node.right is not right:
                raise ValueError("생성한 노드의 값 또는 자식 연결 오류")
            if any(existing.data != value or existing.left is not lchild or existing.right is not rchild for existing, value, lchild, rchild in original):
                raise ValueError("기존 자식 노드 변경")
            nodes[index] = node
        case "SHAPE":
            print("SHAPE", shape_of(nodes[index], set()))
        case "LINKS":
            if nodes[index] is None:
                sys.exit(2)
            print("LINKS", index_of(nodes[index].left), index_of(nodes[index].right))
