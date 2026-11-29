MAX_VERTICES = 50
INF = 1000000000


class GraphType:
    def __init__(self):
        self.n = 0
        self.weight = [[INF] * MAX_VERTICES for _ in range(MAX_VERTICES)]
        for vertex in range(MAX_VERTICES):
            self.weight[vertex][vertex] = 0


def floyd_warshall(g: GraphType, distance: list[list[int]]) -> bool:
    # 함수 본문을 구현하세요.
    raise NotImplementedError
