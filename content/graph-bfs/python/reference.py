from collections import deque

MAX_VERTICES = 50


class GraphType:
    def __init__(self):
        self.n = 0
        self.adj_mat = [[0] * MAX_VERTICES for _ in range(MAX_VERTICES)]


# 순회 학습에 필요한 그래프 생성 연산 제공
def init_graph(g: GraphType) -> None:
    g.n = 0
    g.adj_mat = [[0] * MAX_VERTICES for _ in range(MAX_VERTICES)]


def insert_vertex(g: GraphType) -> None:
    if g.n >= MAX_VERTICES:
        raise OverflowError("정점 수 초과")
    g.n += 1


def insert_edge(g: GraphType, u: int, v: int) -> None:
    if not 0 <= u < g.n or not 0 <= v < g.n or u == v:
        raise ValueError("간선의 정점 오류")
    g.adj_mat[u][v] = 1
    g.adj_mat[v][u] = 1


visited = [False] * MAX_VERTICES


def bfs_mat(g: GraphType, v: int) -> None:
    visited[v] = True
    print(v, end=" ")
    queue = deque([v])
    while queue:
        vertex = queue.popleft()
        for neighbor in range(g.n):
            if g.adj_mat[vertex][neighbor] and not visited[neighbor]:
                visited[neighbor] = True
                print(neighbor, end=" ")
                queue.append(neighbor)
