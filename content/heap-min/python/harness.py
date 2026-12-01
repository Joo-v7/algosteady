import runpy
import sys

submission = runpy.run_path("/input/submission.py", run_name="submission")
from collections import Counter

heaps = [submission["HeapType"](), submission["HeapType"]()]
expected = [[], []]
for heap in heaps:
    submission["init"](heap)


# 부모·자식 순서와 중복을 포함한 원소 보존 검사
def validate(heap, keys):
    if heap.heap_size != len(keys) or not 0 <= heap.heap_size < 200 or len(heap.heap) != 200:
        raise ValueError("힙 크기 오류")
    actual = []
    for index in range(1, heap.heap_size + 1):
        item = heap.heap[index]
        if not isinstance(item, submission["Element"]):
            raise ValueError("힙 원소 타입 오류")
        if index > 1 and heap.heap[index // 2].key > item.key:
            raise ValueError("힙 순서 오류")
        actual.append(item.key)
    if Counter(actual) != Counter(keys):
        raise ValueError("힙 원소 보존 오류")


for line in sys.stdin:
    tokens = line.split()
    if not tokens:
        continue
    command = tokens[0]
    if command not in ("INIT", "PUSH", "POP", "SIZE", "ROOT") or len(tokens) != (3 if command == "PUSH" else 2):
        sys.exit(2)
    try:
        heap_id = int(tokens[1])
        key = int(tokens[2]) if command == "PUSH" else None
    except ValueError:
        sys.exit(2)
    if heap_id not in (0, 1) or key is not None and not -1000000 <= key <= 1000000:
        sys.exit(2)
    heap = heaps[heap_id]
    keys = expected[heap_id]
    match command:
        case "INIT":
            submission["init"](heap)
            keys.clear()
        case "PUSH":
            submission["insert_min_heap"](heap, submission["Element"](key))
            keys.append(key)
        case "POP":
            result = submission["delete_min_heap"](heap)
            if not keys or not isinstance(result, submission["Element"]) or result.key != min(keys):
                raise ValueError("루트 삭제 반환값 오류")
            keys.remove(result.key)
            print("POP", result.key)
        case "SIZE":
            print("SIZE", heap.heap_size)
        case "ROOT":
            print("ROOT", heap.heap[1].key if heap.heap_size else "EMPTY")
    for current, keys in zip(heaps, expected):
        validate(current, keys)
