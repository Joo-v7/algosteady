def bubble_sort(values: list[int], n: int) -> None:
    for end in range(n - 1, 0, -1):
        for index in range(end):
            if values[index] > values[index + 1]:
                values[index], values[index + 1] = values[index + 1], values[index]
