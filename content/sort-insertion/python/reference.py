def insertion_sort(values: list[int], n: int) -> None:
    for index in range(1, n):
        key = values[index]
        before = index - 1

        while before >= 0 and values[before] > key:
            values[before + 1] = values[before]
            before -= 1

        values[before + 1] = key
