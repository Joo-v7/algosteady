from collections import deque

MAX_VERTICES = 50


class GraphType:
    def __init__(self):
        self.n = 0
        self.adj_mat = [[0] * MAX_VERTICES for _ in range(MAX_VERTICES)]


def topological_sort(g: GraphType, order: list[int]) -> int:
    # 함수 본문을 구현하세요.
    raise NotImplementedError
