from __future__ import annotations


class DListNode:
    def __init__(self, data: int = 0):
        self.data = data
        self.llink = None
        self.rlink = None


def init(phead: DListNode) -> None:
    phead.llink = phead
    phead.rlink = phead


def dinsert(before: DListNode, value: int) -> None:
    node = DListNode(value)
    node.llink = before
    node.rlink = before.rlink
    before.rlink.llink = node
    before.rlink = node


def ddelete(head: DListNode, removed: DListNode) -> None:
    if removed is head:
        return
    removed.llink.rlink = removed.rlink
    removed.rlink.llink = removed.llink


def print_dlist(phead: DListNode) -> None:
    node = phead.rlink
    while node is not phead:
        print(f"<-| {node.data} |-> ", end="")
        node = node.rlink
    print()
