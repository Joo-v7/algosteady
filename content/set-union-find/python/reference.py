MAX_VERTICES = 100
parent = [0] * MAX_VERTICES


def set_init(n: int) -> None:
    for index in range(n):
        parent[index] = -1


def set_find(curr: int) -> int:
    if parent[curr] == -1:
        return curr
    parent[curr] = set_find(parent[curr])
    return parent[curr]


def set_union(a: int, b: int) -> None:
    root_a = set_find(a)
    root_b = set_find(b)
    if root_a != root_b:
        parent[root_a] = root_b
