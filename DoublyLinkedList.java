/** Our own doubly linked list: every node knows its previous and next node. */
public class DoublyLinkedList {
    public static class Node {
        int floor;
        Node prev, next;
        Node(int floor) { this.floor = floor; }
    }

    Node head, tail;

    public boolean isEmpty() { return head == null; }

    public void addLast(int floor) {
        Node n = new Node(floor);
        if (head == null) { head = tail = n; return; }
        n.prev = tail;
        tail.next = n;
        tail = n;
    }

    public int removeLast() {
        if (tail == null) return 0;
        int floor = tail.floor;
        unlink(tail);
        return floor;
    }

    public boolean remove(int floor) {
        for (Node n = head; n != null; n = n.next) {
            if (n.floor == floor) { unlink(n); return true; }
        }
        return false;
    }

    private void unlink(Node n) {
        if (n.prev == null) head = n.next; else n.prev.next = n.next;
        if (n.next == null) tail = n.prev; else n.next.prev = n.prev;
    }

    public boolean contains(int floor) {
        for (Node n = head; n != null; n = n.next)
            if (n.floor == floor) return true;
        return false;
    }

    /** Recursive sorted insertion (smallest floor at head). */
    public void insertSorted(int floor) { insertSorted(head, floor); }

    private void insertSorted(Node current, int floor) {
        if (current == null) { addLast(floor); return; }
        if (floor < current.floor) {
            Node n = new Node(floor);
            n.next = current;
            n.prev = current.prev;
            if (current.prev == null) head = n; else current.prev.next = n;
            current.prev = n;
            return;
        }
        insertSorted(current.next, floor);
    }

    public DoublyLinkedList sortedCopy() {
        DoublyLinkedList sorted = new DoublyLinkedList();
        for (Node n = head; n != null; n = n.next) sorted.insertSorted(n.floor);
        return sorted;
    }

    public String toString() {
        StringBuilder s = new StringBuilder();
        for (Node n = head; n != null; n = n.next) {
            s.append(n.floor);
            if (n.next != null) s.append(" <-> ");
        }
        return s.length() == 0 ? "empty" : s.toString();
    }
}
