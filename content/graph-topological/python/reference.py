from collections import deque

MAX_VERTICES = 50


class GraphType:
    def __init__(self):
        self.n = 0
        self.adj_mat = [[0] * MAX_VERTICES for _ in range(MAX_VERTICES)]


def topological_sort(g: GraphType, order: list[int]) -> int:
    in_degree = [0] * g.n
    for source in range(g.n):
        for target in range(g.n):
            if g.adj_mat[source][target]:
                in_degree[target] += 1

    queue = deque(vertex for vertex in range(g.n) if in_degree[vertex] == 0)
    count = 0

    while queue:
        vertex = queue.popleft()
        order[count] = vertex
        count += 1

        for neighbor in range(g.n):
            if g.adj_mat[vertex][neighbor]:
                in_degree[neighbor] -= 1
                if in_degree[neighbor] == 0:
                    queue.append(neighbor)

    if count != g.n:
        return -1

    return count
