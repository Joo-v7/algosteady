from __future__ import annotations


class ListNode:
    def __init__(self, data: int, link: ListNode | None = None):
        self.data = data
        self.link = link


def insert_first(head: ListNode | None, value: int) -> ListNode:
    node = ListNode(value)
    if head is None:
        node.link = node
        return node

    node.link = head.link
    head.link = node
    return head


def insert_last(head: ListNode | None, value: int) -> ListNode:
    node = ListNode(value)
    if head is None:
        node.link = node
    else:
        node.link = head.link
        head.link = node
    return node


def print_list(head: ListNode | None) -> None:
    if head is None:
        return

    first = head.link
    node = first
    while True:
        print(f"{node.data}->", end="")
        node = node.link
        if node is first:
            break
    print()
