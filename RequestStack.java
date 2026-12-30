/** Stack (LIFO) built on our doubly linked list. Used for "Cancel Last Request". */
public class RequestStack {
    private final DoublyLinkedList list = new DoublyLinkedList();

    public void push(int floor) { list.addLast(floor); }

    public int pop() { return list.removeLast(); } // O(1) because of prev pointer

    public boolean isEmpty() { return list.isEmpty(); }
}
