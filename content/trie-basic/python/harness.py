import runpy
import sys

submission = runpy.run_path("/input/submission.py", run_name="submission")

def check_node(node, prefix, seen):
    if node is None or id(node) in seen or len(prefix) > 31:
        raise ValueError("트라이 순환·노드 공유 오류")
    seen.add(id(node))
    if len(node.children) != 26 or node.is_end not in (False, True) or bool(node.is_end) != (prefix in stored):
        raise ValueError("단어 끝·자식 구조 오류")
    for index in range(26):
        child_prefix = prefix + chr(ord("a") + index)
        needed = any(word.startswith(child_prefix) for word in stored)
        child = node.children[index]
        if (child is not None) != needed:
            raise ValueError("공유 경로·불필요한 참조 오류")
        if child is not None:
            check_node(child, child_prefix, seen)


stored = set()
root = submission["create_node"]()
other = submission["create_node"]()
if root is other or root.children is other.children:
    raise ValueError("새 노드 독립성 오류")
check_node(root, "", set())
lines = iter(sys.stdin.read().splitlines())
for command in lines:
    if command == "CLEAR":
        submission["clear_trie"](root)
        stored.clear()
        print("CLEARED")
    else:
        word = next(lines)
        if len(word) > 31 or any(not "a" <= character <= "z" for character in word):
            sys.exit(2)
        exists = word in stored
        if command == "INSERT":
            submission["insert_word"](root, word)
            stored.add(word)
        elif command == "SEARCH":
            result = submission["search_word"](root, word)
            if result not in (False, True) or bool(result) != exists:
                raise ValueError("완전한 단어 검색 오류")
            print("FOUND", int(result))
        elif command == "DELETE":
            result = submission["delete_word"](root, word)
            if result not in (False, True) or bool(result) != exists:
                raise ValueError("삭제 반환 오류")
            stored.discard(word)
            print("DELETED", int(result))
        else:
            sys.exit(2)
    check_node(root, "", set())
submission["clear_trie"](root)
submission["clear_trie"](None)
stored.clear()
check_node(root, "", set())
