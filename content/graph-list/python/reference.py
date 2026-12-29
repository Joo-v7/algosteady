from __future__ import annotations

MAX_VERTICES = 50


class GraphNode:
    def __init__(self, vertex: int, link: GraphNode | None = None):
        self.vertex = vertex
        self.link = link


class GraphType:
    def __init__(self):
        self.n = 0
        self.adj_list = [None] * MAX_VERTICES


def init_graph(g: GraphType) -> None:
    g.n = 0
    for vertex in range(MAX_VERTICES):
        g.adj_list[vertex] = None


def insert_vertex(g: GraphType) -> None:
    if g.n >= MAX_VERTICES:
        raise OverflowError("정점 수 초과")
    g.adj_list[g.n] = None
    g.n += 1


def insert_edge(g: GraphType, u: int, v: int) -> None:
    if not 0 <= u < g.n or not 0 <= v < g.n or u == v:
        raise ValueError("간선의 정점 오류")

    node = g.adj_list[u]
    while node is not None:
        if node.vertex == v:
            return
        node = node.link

    g.adj_list[u] = GraphNode(v, g.adj_list[u])
    g.adj_list[v] = GraphNode(u, g.adj_list[v])


def free_graph(g: GraphType) -> None:
    for vertex in range(MAX_VERTICES):
        g.adj_list[vertex] = None
    g.n = 0
