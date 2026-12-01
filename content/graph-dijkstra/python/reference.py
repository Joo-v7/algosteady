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
    selected = [False] * g.n
    for vertex in range(g.n):
        distance[vertex] = INF
    distance[start] = 0
    for _ in range(g.n):
        vertex = get_min_vertex(g.n, distance, selected)
        if vertex == -1 or distance[vertex] == INF:
            break
        selected[vertex] = True
        for neighbor in range(g.n):
            if not selected[neighbor] and g.weight[vertex][neighbor] != INF:
                candidate = distance[vertex] + g.weight[vertex][neighbor]
                if candidate < distance[neighbor]:
                    distance[neighbor] = candidate
