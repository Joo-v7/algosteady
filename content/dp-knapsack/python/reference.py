MAX_ITEMS = 20
MAX_CAPACITY = 100


class Item:
    def __init__(self, weight: int, value: int):
        self.weight = weight
        self.value = value


def knapsack_01(items: list[Item], n: int, capacity: int, table: list[list[int]]) -> int:
    for weight in range(capacity + 1):
        table[0][weight] = 0

    for index in range(1, n + 1):
        for weight in range(capacity + 1):
            best = table[index - 1][weight]
            if items[index - 1].weight <= weight:
                included = table[index - 1][weight - items[index - 1].weight] + items[index - 1].value
                if included > best:
                    best = included
            table[index][weight] = best

    return table[n][capacity]
