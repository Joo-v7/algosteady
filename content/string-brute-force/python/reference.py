def brute_force_search(text: str, pattern: str) -> int:
    n = len(text)
    m = len(pattern)

    for start in range(n - m + 1):
        matched = 0
        while matched < m and text[start + matched] == pattern[matched]:
            matched += 1
        if matched == m:
            return start

    return -1
