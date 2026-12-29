def selection_sort(values: list[int], n: int) -> None:
    for index in range(n - 1):
        minimum = index
        for candidate in range(index + 1, n):
            if values[candidate] < values[minimum]:
                minimum = candidate

        values[index], values[minimum] = values[minimum], values[index]
