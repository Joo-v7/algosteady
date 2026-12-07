import runpy
import sys

submission = runpy.run_path("/input/submission.py", run_name="submission")

tables = [[None] * 7 for _ in range(2)]
expected = [[[] for _ in range(7)] for _ in range(2)]
argument_counts = {"ADD": 2, "SEARCH": 2, "DELETE": 2, "HASH": 2, "STATE": 1, "SIZE": 1, "CLEAR": 1}


# 버킷·삽입 순서·고리·테이블 간 노드 공유 검사
def collect_tables():
    all_nodes = []
    seen = set()
    for table_id, table in enumerate(tables):
        for bucket in range(7):
            node = table[bucket]
            nodes = []
            while node is not None:
                if not isinstance(node, submission["ListNode"]) or id(node) in seen or node.item.key % 7 != bucket:
                    raise ValueError("버킷 또는 노드 연결 오류")
                seen.add(id(node))
                nodes.append(node)
                node = node.link
            if [node.item.key for node in nodes] != expected[table_id][bucket]:
                raise ValueError("체인 값 또는 순서 보존 오류")
            all_nodes.extend(nodes)
    return all_nodes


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
    table_id = args[0]
    if table_id not in (0, 1) or len(args) == 2 and not -1000000 <= args[1] <= 1000000:
        sys.exit(2)
    all_nodes = collect_tables()
    before_keys = {id(node): node.item.key for node in all_nodes}
    table = tables[table_id]
    if len(args) == 2:
        key = args[1]
        bucket = key % 7
        keys = expected[table_id][bucket]
        item = submission["Element"](key)
    match command:
        case "ADD":
            was_present = key in keys
            submission["hash_chain_add"](item, table)
            if key not in keys:
                keys.append(key)
        case "DELETE":
            removed = table[bucket]
            while removed is not None and removed.item.key != key:
                removed = removed.link
            submission["hash_chain_delete"](item, table)
            if key in keys:
                keys.remove(key)
        case "HASH":
            result = submission["hash_function"](key)
            if result != bucket:
                raise ValueError("음수 키 또는 버킷 계산 오류")
            print("HASH", result)
        case "SEARCH":
            target = table[bucket]
            while target is not None and target.item.key != key:
                target = target.link
            original = [(node, node.item.key, node.link) for node in all_nodes]
            heads = [list(current) for current in tables]
            result = submission["hash_chain_search"](item, table)
            if result is not target or any(node.item.key != value or node.link is not link for node, value, link in original):
                raise ValueError("검색 반환 참조 또는 원본 보존 오류")
            if any(before is not after for saved, current in zip(heads, tables) for before, after in zip(saved, current)):
                raise ValueError("검색 중 버킷 변경")
            print("SEARCH", result.item.key if result is not None else "None")
        case "CLEAR":
            tables[table_id] = [None] * 7
            expected[table_id] = [[] for _ in range(7)]
        case "STATE":
            for index, keys in enumerate(expected[table_id]):
                print(f"[{index}]" + "".join(f" {key}" for key in keys))
        case "SIZE":
            print("SIZE", sum(len(keys) for keys in expected[table_id]))
    after_nodes = collect_tables()
    after_ids = {id(node) for node in after_nodes}
    before_ids = set(before_keys)
    if any(before_keys[id(node)] != node.item.key for node in after_nodes if id(node) in before_keys):
        raise ValueError("기존 노드의 키 변경")
    if command == "ADD" and (not before_ids <= after_ids or len(after_ids - before_ids) != int(not was_present)):
        raise ValueError("삽입 중 기존 노드 교체")
    if command == "DELETE":
        removed_ids = {id(removed)} if removed is not None else set()
        if after_ids != before_ids - removed_ids:
            raise ValueError("삭제 대상 외 노드 변경")
