import runpy
import sys

submission = runpy.run_path("/input/submission.py", run_name="submission")

# 슬롯 입력으로 트리를 구성하고 순회 전후 원본 비교
tokens = iter(sys.stdin.read().split())
while True:
    token = next(tokens, None)
    if token is None:
        break
    try:
        repeat = int(token)
        count = int(next(tokens))
        if not 1 <= repeat <= 3 or not 0 <= count <= 63:
            sys.exit(2)
        nodes = []
        for index in range(count):
            value = next(tokens)
            node = None
            if value != "#":
                number = int(value)
                if not -1000000 <= number <= 1000000 or index > 0 and nodes[(index - 1) // 2] is None:
                    sys.exit(2)
                node = submission["TreeNode"](number)
            nodes.append(node)
    except (ValueError, StopIteration):
        sys.exit(2)
    for index, node in enumerate(nodes):
        if node is not None:
            if 2 * index + 1 < count:
                node.left = nodes[2 * index + 1]
            if 2 * index + 2 < count:
                node.right = nodes[2 * index + 2]
    original = [(node, node.data, node.left, node.right) for node in nodes if node is not None]
    root = nodes[0] if nodes else None
    for _ in range(repeat):
        submission["level_order"](root)
        print()
        if any(node.data != data or node.left is not left or node.right is not right for node, data, left, right in original):
            raise ValueError("순회 중 트리 변경")
