from __future__ import annotations

TABLE_SIZE = 7


class Element:
    def __init__(self, key: int):
        self.key = key


class ListNode:
    def __init__(self, item: Element, link: ListNode | None = None):
        self.item = item
        self.link = link


def hash_function(key: int) -> int:
    return key % TABLE_SIZE


def hash_chain_add(item: Element, ht: list[ListNode | None]) -> None:
    bucket = hash_function(item.key)
    before = None
    node = ht[bucket]

    while node is not None:
        if node.item.key == item.key:
            return
        before = node
        node = node.link

    created = ListNode(item)
    if before is None:
        ht[bucket] = created
    else:
        before.link = created


def hash_chain_search(item: Element, ht: list[ListNode | None]) -> ListNode | None:
    node = ht[hash_function(item.key)]
    while node is not None:
        if node.item.key == item.key:
            return node
        node = node.link
    return None


def hash_chain_delete(item: Element, ht: list[ListNode | None]) -> None:
    bucket = hash_function(item.key)
    before = None
    node = ht[bucket]

    while node is not None and node.item.key != item.key:
        before = node
        node = node.link
    if node is None:
        return

    if before is None:
        ht[bucket] = node.link
    else:
        before.link = node.link
