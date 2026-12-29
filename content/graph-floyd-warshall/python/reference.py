MAX_VERTICES = 50
INF = 1000000000


class GraphType:
    def __init__(self):
        self.n = 0
        self.weight = [[INF] * MAX_VERTICES for _ in range(MAX_VERTICES)]
        for vertex in range(MAX_VERTICES):
            self.weight[vertex][vertex] = 0


def floyd_warshall(g: GraphType, distance: list[list[int]]) -> bool:
    for source in range(g.n):
        for target in range(g.n):
            distance[source][target] = g.weight[source][target]

    for via in range(g.n):
        for source in range(g.n):
            for target in range(g.n):
                if distance[source][via] != INF and distance[via][target] != INF:
                    candidate = distance[source][via] + distance[via][target]
                    if candidate < distance[source][target]:
                        distance[source][target] = candidate

        if any(distance[vertex][vertex] < 0 for vertex in range(g.n)):
            return False

    return True
