MAX_ITEMS = 20
MAX_CAPACITY = 100


class Item:
    def __init__(self, weight: int, value: int):
        self.weight = weight
        self.value = value


def knapsack_01(items: list[Item], n: int, capacity: int, table: list[list[int]]) -> int:
    # 물건이 없는 기저 행 초기화
    for weight in range(capacity + 1):
        table[0][weight] = 0
    # 이전 행에서 제외·포함한 가치를 비교해 현재 행 저장
    for index in range(1, n + 1):
        for weight in range(capacity + 1):
            best = table[index - 1][weight]
            if items[index - 1].weight <= weight:
                included = table[index - 1][weight - items[index - 1].weight] + items[index - 1].value
                if included > best:
                    best = included
            table[index][weight] = best
    return table[n][capacity]
