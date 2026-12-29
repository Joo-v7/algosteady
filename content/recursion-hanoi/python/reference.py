def hanoi_tower(n: int, source: str, auxiliary: str, target: str) -> None:
    if n == 1:
        print(f"원판 1을 {source}에서 {target}으로 옮긴다.")
        return

    hanoi_tower(n - 1, source, target, auxiliary)
    print(f"원판 {n}을 {source}에서 {target}으로 옮긴다.")
    hanoi_tower(n - 1, auxiliary, source, target)
