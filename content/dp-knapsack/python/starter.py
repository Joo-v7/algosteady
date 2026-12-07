MAX_ITEMS = 20
MAX_CAPACITY = 100


class Item:
    def __init__(self, weight: int, value: int):
        self.weight = weight
        self.value = value


def knapsack_01(items: list[Item], n: int, capacity: int, table: list[list[int]]) -> int:
    # 함수 본문을 구현하세요.
    raise NotImplementedError
