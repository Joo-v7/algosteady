def power(x: float, n: int) -> float:
    if n == 0:
        return 1.0
    if n % 2 == 0:
        return power(x * x, n // 2)
    return x * power(x * x, n // 2)
