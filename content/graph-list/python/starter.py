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
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def insert_vertex(g: GraphType) -> None:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def insert_edge(g: GraphType, u: int, v: int) -> None:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def free_graph(g: GraphType) -> None:
    # 함수 본문을 구현하세요.
    raise NotImplementedError
