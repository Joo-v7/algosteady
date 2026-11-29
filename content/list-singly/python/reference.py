from __future__ import annotations


class ListNode:
    def __init__(self, data: int, link: ListNode | None = None):
        self.data = data
        self.link = link


def insert_first(head: ListNode | None, value: int) -> ListNode:
    return ListNode(value, head)


def insert(head: ListNode, pre: ListNode, value: int) -> ListNode:
    node = ListNode(value, pre.link)
    pre.link = node
    return head


def delete_first(head: ListNode | None) -> ListNode | None:
    if head is None:
        return None
    return head.link


def delete(head: ListNode, pre: ListNode) -> ListNode:
    pre.link = pre.link.link
    return head


def print_list(head: ListNode | None) -> None:
    node = head
    while node is not None:
        print(f"{node.data}->", end="")
        node = node.link
    print("None")
