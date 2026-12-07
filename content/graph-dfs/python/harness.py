import runpy
import sys

submission = runpy.run_path("/input/submission.py", run_name="submission")

from collections import deque

g = submission["GraphType"]()
submission["init_graph"](g)
namespace = submission["dfs_mat"].__globals__
for line in sys.stdin:
    tokens = line.split()
    if not tokens:
        continue
    command = tokens[0]
    counts = {"INIT": 1, "EDGE": 2, "TRAVERSE": 1, "CONTINUE": 1, "VISITED": 0}
    if command not in counts or len(tokens) != counts[command] + 1:
        sys.exit(2)
    try:
        args = [int(value) for value in tokens[1:]]
    except ValueError:
        sys.exit(2)
    match command:
        case "INIT":
            if not 0 <= args[0] <= 50:
                sys.exit(2)
            submission["init_graph"](g)
            namespace["visited"][:] = [False] * 50
            for _ in range(args[0]):
                submission["insert_vertex"](g)
        case "EDGE":
            submission["insert_edge"](g, *args)
        case "TRAVERSE" | "CONTINUE":
            start = args[0]
            if not 0 <= start < g.n:
                sys.exit(2)
            if command == "TRAVERSE":
                namespace["visited"][:] = [False] * 50
            if namespace["visited"][start]:
                sys.exit(2)
            expected = list(namespace["visited"])
            queue = deque([start])
            reached = {start}
            while queue:
                vertex = queue.popleft()
                expected[vertex] = True
                for neighbor in range(g.n):
                    if g.adj_mat[vertex][neighbor] and neighbor not in reached:
                        reached.add(neighbor)
                        queue.append(neighbor)
            original_n = g.n
            original = [list(row) for row in g.adj_mat]
            print("DFS", end=" ")
            submission["dfs_mat"](g, start)
            print()
            if g.n != original_n or g.adj_mat != original or namespace["visited"] != expected:
                raise ValueError("순회 방문 상태·그래프 보존 오류")
        case "VISITED":
            print("VISITED", *[int(value) for value in namespace["visited"][:g.n]])
