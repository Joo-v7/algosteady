MAX_VERTICES = 50
INF = 1000000000


class GraphType:
    def __init__(self):
        self.n = 0
        self.weight = [[INF] * MAX_VERTICES for _ in range(MAX_VERTICES)]
        for vertex in range(MAX_VERTICES):
            self.weight[vertex][vertex] = 0


# 아직 선택하지 않은 정점의 최소 거리 조회 제공
def get_min_vertex(n: int, distance: list[int], selected: list[bool]) -> int:
    vertex = -1
    for candidate in range(n):
        if not selected[candidate] and (vertex == -1 or distance[candidate] < distance[vertex]):
            vertex = candidate
    return vertex


def dijkstra(g: GraphType, start: int, distance: list[int]) -> None:
    # 함수 본문을 구현하세요.
    raise NotImplementedError
