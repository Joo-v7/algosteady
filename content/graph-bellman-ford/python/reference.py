MAX_VERTICES = 50
INF = 1000000000


class Edge:
    def __init__(self, start: int, end: int, weight: int):
        self.start = start
        self.end = end
        self.weight = weight


class GraphType:
    def __init__(self):
        self.n = 0
        self.edge_count = 0
        self.edges = []


def bellman_ford(g: GraphType, start: int, distance: list[int]) -> bool:
    for vertex in range(g.n):
        distance[vertex] = INF
    distance[start] = 0

    for _ in range(g.n - 1):
        changed = False
        for edge in g.edges:
            if distance[edge.start] != INF and distance[edge.start] + edge.weight < distance[edge.end]:
                distance[edge.end] = distance[edge.start] + edge.weight
                changed = True

        if not changed:
            break

    for edge in g.edges:
        if distance[edge.start] != INF and distance[edge.start] + edge.weight < distance[edge.end]:
            return False

    return True
