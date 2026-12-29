def split_string(text: str, delimiter: str) -> list[str]:
    words = []
    index = 0

    while index < len(text):
        while index < len(text) and text[index] == delimiter:
            index += 1
        if index == len(text):
            break

        start = index
        while index < len(text) and text[index] != delimiter:
            index += 1
        words.append(text[start:index])

    return words


def join_strings(words: list[str], delimiter: str) -> str:
    characters = []

    for index in range(len(words)):
        if index > 0:
            characters.append(delimiter)
        for character in words[index]:
            characters.append(character)

    return "".join(characters)


def reverse_string(text: str) -> str:
    characters = list(text)
    left = 0
    right = len(characters) - 1

    while left < right:
        characters[left], characters[right] = characters[right], characters[left]
        left += 1
        right -= 1

    return "".join(characters)


def sort_strings(words: list[str]) -> None:
    for end in range(len(words) - 1, 0, -1):
        for index in range(end):
            if words[index] > words[index + 1]:
                words[index], words[index + 1] = words[index + 1], words[index]
