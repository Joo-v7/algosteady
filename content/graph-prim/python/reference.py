MAX_VERTICES = 50
INF = 1000000000


class GraphType:
    def __init__(self):
        self.n = 0
        self.weight = [[INF] * MAX_VERTICES for _ in range(MAX_VERTICES)]
        for vertex in range(MAX_VERTICES):
            self.weight[vertex][vertex] = 0


class Edge:
    def __init__(self, start: int, end: int, weight: int):
        self.start = start
        self.end = end
        self.weight = weight


# 아직 선택하지 않은 정점의 최소 거리 조회 제공
def get_min_vertex(n: int, distance: list[int], selected: list[bool]) -> int:
    vertex = -1
    for candidate in range(n):
        if not selected[candidate] and (vertex == -1 or distance[candidate] < distance[vertex]):
            vertex = candidate
    return vertex


def prim(g: GraphType, start: int, mst: list[Edge | None]) -> int:
    distance = [INF] * g.n
    selected = [False] * g.n
    parent = [-1] * g.n
    distance[start] = 0
    count = 0
    for _ in range(g.n):
        vertex = get_min_vertex(g.n, distance, selected)
        if vertex == -1 or distance[vertex] == INF:
            return -1
        selected[vertex] = True
        if parent[vertex] != -1:
            mst[count] = Edge(parent[vertex], vertex, distance[vertex])
            count += 1
        for neighbor in range(g.n):
            if not selected[neighbor] and g.weight[vertex][neighbor] < distance[neighbor]:
                distance[neighbor] = g.weight[vertex][neighbor]
                parent[neighbor] = vertex
    return count
