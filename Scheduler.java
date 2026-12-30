/** FCFS and SCAN logic. SCAN turns back at the last request, not at the end of the shaft. */
public class Scheduler {
    public static final int FLOORS = 10;
    boolean up = true; // SCAN direction

    /** Returns the floor to move towards, or 0 if there is no request. */
    public int next(DoublyLinkedList pending, int current, boolean fcfs) {
        if (pending.isEmpty()) return 0;
        if (fcfs) return pending.head.floor;

        DoublyLinkedList sorted = pending.sortedCopy();
        // nothing left in this direction -> turn around at once
        if (up && sorted.tail.floor < current) up = false;
        else if (!up && sorted.head.floor > current) up = true;

        if (up) {
            for (DoublyLinkedList.Node n = sorted.head; n != null; n = n.next)
                if (n.floor >= current) return n.floor;
        } else {
            for (DoublyLinkedList.Node n = sorted.tail; n != null; n = n.prev)
                if (n.floor <= current) return n.floor;
        }
        return pending.head.floor;
    }

    /** Recursive total distance in arrival order. */
    public int fcfsDistance(DoublyLinkedList.Node node, int current) {
        if (node == null) return 0;
        return Math.abs(node.floor - current) + fcfsDistance(node.next, node.floor);
    }

    public int scanDistance(DoublyLinkedList pending, int current) {
        if (pending.isEmpty()) return 0;
        DoublyLinkedList sorted = pending.sortedCopy();
        int min = sorted.head.floor, max = sorted.tail.floor;
        boolean goingUp = up;
        if (goingUp && max < current) goingUp = false;
        else if (!goingUp && min > current) goingUp = true;
        if (goingUp)
            return min >= current ? max - current : (max - current) + (max - min);
        return max <= current ? current - min : (current - min) + (max - min);
    }
}
