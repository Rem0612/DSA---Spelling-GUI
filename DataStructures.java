// ===== DataStructures.java =====
// =====================================================================================
// DataStructures.java - the data structures taught in Module 1 (linear) and Module 2
// (balanced trees), plus the hash table from Module 3. Every class below is written from
// scratch (not java.util), is used by a real feature of the game, and is documented with
// the lesson it applies.
//   LinkedStack      Module 1 L2  Stack (LIFO), linked-list implementation
//   CircularDeque    Module 1 L2  Queue (FIFO), circular queue and deque
//   DoublyLinkedList Module 1 L2  Linked List, doubly linked
//   AvlTree          Module 2 L1  Balanced trees (AVL)
//   ChainedHashTable Module 3 L3  Hashing with separate chaining
// =====================================================================================

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * LESSON APPLIED: Module 1, Lesson 2 (Linear Data Structures) - 1.3 STACK (LIFO)
 *                 and 1.2.1 Singly Linked List ("Linked List Stack" implementation).
 *
 * A stack follows Last In, First Out: push puts an item on top, pop removes the top item,
 * peek looks at the top without removing it. Each node points to the node below it, so the
 * stack grows dynamically (no fixed size) at the cost of one extra pointer per element.
 *
 * USED IN THE GAME: GameModel keeps every answer on this stack so the UNDO button can
 * reverse the most recent answer first (the lesson's "undo/redo" application).
 */
class LinkedStack<T> {

    /** One node = the data plus a link to the next node (the one below it). */
    private static class Node<T> {
        final T data;
        final Node<T> next;
        Node(T data, Node<T> next) {
            this.data = data;
            this.next = next;
        }
    }

    private Node<T> top;      // the head of the singly linked list is the top of the stack
    private int size;

    /** Push: insert at the top. Only the head pointer changes, so it is O(1). */
    public void push(T item) {
        top = new Node<>(item, top);
        size++;
    }

    /** Pop: remove and return the top element. O(1). */
    public T pop() {
        if (top == null) {
            throw new NoSuchElementException("The stack is empty");
        }
        T item = top.data;
        top = top.next;
        size--;
        return item;
    }

    /** Peek/Top: look at the top element without removing it. O(1). */
    public T peek() {
        return (top == null) ? null : top.data;
    }

    public boolean isEmpty() { return top == null; }
    public int size()        { return size; }
}

/**
 * LESSON APPLIED: Module 1, Lesson 2 (Linear Data Structures) - 1.4 QUEUE (FIFO),
 *                 "Array-based Queue", "Circular Queue" (modular arithmetic) and
 *                 "Deque (Double-Ended Queue)".
 *
 * Items live in a fixed array. Instead of shifting elements, the front index moves forward and
 * wraps around with the modulo operator, so no array space is wasted (circular queue).
 *   enqueue  : insert at the rear            (FIFO: join the back of the line)
 *   dequeue  : remove from the front         (FIFO: first in, first out)
 *   pushFront: insert at the FRONT           (deque: insertion at both ends)
 *   removeRear: remove from the rear         (deque: deletion at both ends)
 * Every operation is O(1).
 *
 * USED IN THE GAME: GameModel stores the words of the current round in this queue.
 *   - NEXT word      -> dequeue
 *   - SKIP button    -> the current word is enqueued at the BACK (task-scheduling style)
 *   - UNDO button    -> the unanswered word goes back to the FRONT with pushFront
 */
class CircularDeque<T> {

    private final Object[] items;
    private int front = 0;     // index of the first element
    private int size = 0;

    public CircularDeque(int capacity) {
        items = new Object[capacity];
    }

    public boolean isEmpty() { return size == 0; }
    public boolean isFull()  { return size == items.length; }
    public int size()        { return size; }
    public int capacity()    { return items.length; }

    /** Enqueue: the rear position is (front + size) wrapped with modulo. */
    public void enqueue(T item) {
        if (isFull()) {
            throw new IllegalStateException("The queue is full");
        }
        items[(front + size) % items.length] = item;
        size++;
    }

    /** Dequeue: remove the front element, then move 'front' forward (wrapping around). */
    @SuppressWarnings("unchecked")
    public T dequeue() {
        if (isEmpty()) {
            throw new NoSuchElementException("The queue is empty");
        }
        T item = (T) items[front];
        items[front] = null;
        front = (front + 1) % items.length;
        size--;
        return item;
    }

    /** Deque operation: insert at the front by moving 'front' one step BACKWARD (wrapping). */
    public void pushFront(T item) {
        if (isFull()) {
            throw new IllegalStateException("The queue is full");
        }
        front = (front - 1 + items.length) % items.length;
        items[front] = item;
        size++;
    }

    /** Deque operation: remove from the rear. */
    @SuppressWarnings("unchecked")
    public T removeRear() {
        if (isEmpty()) {
            throw new NoSuchElementException("The queue is empty");
        }
        int rear = (front + size - 1) % items.length;
        T item = (T) items[rear];
        items[rear] = null;
        size--;
        return item;
    }

    /** Front: look at the first element without removing it (null when empty). */
    @SuppressWarnings("unchecked")
    public T peekFront() {
        return isEmpty() ? null : (T) items[front];
    }

    /** Rear: look at the last element without removing it (null when empty). */
    @SuppressWarnings("unchecked")
    public T peekRear() {
        return isEmpty() ? null : (T) items[(front + size - 1) % items.length];
    }

    public void clear() {
        for (int i = 0; i < items.length; i++) {
            items[i] = null;
        }
        front = 0;
        size = 0;
    }
}

/**
 * LESSON APPLIED: Module 1, Lesson 2 (Linear Data Structures) - 1.2 Linked List and
 *                 1.2.2 DOUBLY LINKED LIST.
 *
 * Every node holds its data, a pointer to the NEXT node and a pointer to the PREVIOUS node,
 * which allows two-way traversal. The price is the extra pointer (more memory) per node.
 * Adding at the tail only changes pointers, so no elements are shifted (unlike an array).
 *
 * USED IN THE GAME: GameModel keeps the answer history in this list; the History tab walks
 * it forward and backward with the Previous / Next buttons (following prev() and next()).
 */
class DoublyLinkedList<T> implements Iterable<T> {

    /** A node with links in both directions. */
    public static class Node<T> {
        private final T data;
        private Node<T> prev;
        private Node<T> next;

        private Node(T data) { this.data = data; }

        public T getData()    { return data; }
        public Node<T> prev() { return prev; }
        public Node<T> next() { return next; }
    }

    private Node<T> head;
    private Node<T> tail;
    private int size;

    /** Insertion at the tail: only pointers change (O(1)). */
    public void addLast(T item) {
        Node<T> node = new Node<>(item);
        if (tail == null) {
            head = node;
            tail = node;
        } else {
            tail.next = node;
            node.prev = tail;
            tail = node;
        }
        size++;
    }

    /** Deletion at the tail: we have direct access to the node, so it is O(1). */
    public T removeLast() {
        if (tail == null) {
            throw new NoSuchElementException("The list is empty");
        }
        Node<T> node = tail;
        tail = node.prev;
        if (tail == null) {
            head = null;
        } else {
            tail.next = null;
        }
        size--;
        return node.data;
    }

    public Node<T> first()  { return head; }
    public Node<T> last()   { return tail; }
    public int size()       { return size; }
    public boolean isEmpty(){ return size == 0; }

    /** Traversal: visit each node sequentially from the head (O(n)). */
    @Override
    public Iterator<T> iterator() {
        return new Iterator<>() {
            private Node<T> current = head;
            @Override public boolean hasNext() { return current != null; }
            @Override public T next() {
                T data = current.data;
                current = current.next;
                return data;
            }
        };
    }
}

/**
 * LESSON APPLIED: Module 2, Lesson 1 (Advanced Non-Linear Data Structures) - BALANCED TREES / AVL TREE.
 *
 * An AVL tree is a binary search tree that rotates to stay balanced. Every node keeps a
 *   Balance Factor = Height(left subtree) - Height(right subtree)  which must stay in {-1, 0, 1}.
 * Without balancing, inserting sorted keys turns a BST into a linked list (O(n) search);
 * the AVL tree keeps the height at about log2(n), so search/insert/delete stay O(log n).
 *
 * INSERTION (slide "How Insertion Works"): insert like a BST, update heights of the ancestors,
 * check the balance factors, rotate if a factor leaves the range.
 * DELETION  (slide "How Deletion Works"): leaf -> remove it; one child -> replace by the child;
 * two children -> copy the in-order successor (smallest key of the right subtree) and delete
 * that successor; then update balance factors and rotate if needed.
 * ROTATIONS: Left, Right, Left-Right (double) and Right-Left (double).
 *
 * USED IN THE GAME: the Library tab stores every word in an AvlTree (in-order traversal gives
 * alphabetical order), and Lab > AVL Tree lets you watch the rotations with numbers.
 */
class AvlTree<K extends Comparable<K>, V> {

    /** One node: key, value, its height (a leaf has height 1) and two children. */
    public static class Node<K, V> {
        private K key;
        private V value;
        private int height = 1;
        private Node<K, V> left;
        private Node<K, V> right;

        private Node(K key, V value) {
            this.key = key;
            this.value = value;
        }

        public K getKey()           { return key; }
        public V getValue()         { return value; }
        public Node<K, V> getLeft() { return left; }
        public Node<K, V> getRight(){ return right; }
        public int getHeight()      { return height; }
    }

    private Node<K, V> root;
    private int size;
    private final List<String> log = new ArrayList<>();   // rotations done by the last operation

    public Node<K, V> getRoot() { return root; }
    public int size()           { return size; }
    public boolean isEmpty()    { return size == 0; }
    public int height()         { return height(root); }

    /** Rotation messages produced by the most recent insert/delete (empty = no rotation). */
    public List<String> getLog() { return Collections.unmodifiableList(log); }

    public void clear() {
        root = null;
        size = 0;
        log.clear();
    }

    // ---------------------------------------------------------------- balance helpers

    private static <K, V> int height(Node<K, V> node) {
        return (node == null) ? 0 : node.height;
    }

    /** Balance Factor = Height(left subtree) - Height(right subtree). */
    public static <K, V> int balanceFactor(Node<K, V> node) {
        return (node == null) ? 0 : height(node.left) - height(node.right);
    }

    private void update(Node<K, V> node) {
        node.height = 1 + Math.max(height(node.left), height(node.right));
    }

    // ---------------------------------------------------------------- rotations

    /** RIGHT ROTATION: the left child becomes the new root of this subtree. */
    private Node<K, V> rotateRight(Node<K, V> y) {
        Node<K, V> x = y.left;
        y.left = x.right;
        x.right = y;
        update(y);
        update(x);
        return x;
    }

    /** LEFT ROTATION: the right child becomes the new root of this subtree. */
    private Node<K, V> rotateLeft(Node<K, V> x) {
        Node<K, V> y = x.right;
        x.right = y.left;
        y.left = x;
        update(x);
        update(y);
        return y;
    }

    /** Update the height, check the balance factor, and rotate when it is beyond -1..1. */
    private Node<K, V> rebalance(Node<K, V> node) {
        update(node);
        int bf = balanceFactor(node);
        if (bf > 1) {                                   // left side too heavy
            if (balanceFactor(node.left) < 0) {         // LEFT-RIGHT (double rotation)
                log.add("Left-Right rotation at " + node.key);
                node.left = rotateLeft(node.left);
            } else {                                    // simple RIGHT rotation
                log.add("Right rotation at " + node.key);
            }
            return rotateRight(node);
        }
        if (bf < -1) {                                  // right side too heavy
            if (balanceFactor(node.right) > 0) {        // RIGHT-LEFT (double rotation)
                log.add("Right-Left rotation at " + node.key);
                node.right = rotateRight(node.right);
            } else {                                    // simple LEFT rotation
                log.add("Left rotation at " + node.key);
            }
            return rotateLeft(node);
        }
        return node;
    }

    // ---------------------------------------------------------------- insertion

    public void insert(K key, V value) {
        log.clear();
        root = insert(root, key, value);
    }

    private Node<K, V> insert(Node<K, V> node, K key, V value) {
        if (node == null) {                             // regular BST insertion
            size++;
            return new Node<>(key, value);
        }
        int c = key.compareTo(node.key);
        if (c < 0) {
            node.left = insert(node.left, key, value);
        } else if (c > 0) {
            node.right = insert(node.right, key, value);
        } else {
            node.value = value;                         // same key: just replace the value
            return node;
        }
        return rebalance(node);                         // ancestors: update height, rotate if needed
    }

    // ---------------------------------------------------------------- deletion

    /** Returns true when the key was found and removed. */
    public boolean delete(K key) {
        log.clear();
        int before = size;
        root = delete(root, key);
        return size < before;
    }

    private Node<K, V> delete(Node<K, V> node, K key) {
        if (node == null) {
            return null;
        }
        int c = key.compareTo(node.key);
        if (c < 0) {
            node.left = delete(node.left, key);
        } else if (c > 0) {
            node.right = delete(node.right, key);
        } else {
            if (node.left == null || node.right == null) {
                size--;                                 // leaf, or one child: replace with that child
                return (node.left != null) ? node.left : node.right;
            }
            Node<K, V> successor = node.right;          // two children: in-order successor
            while (successor.left != null) {
                successor = successor.left;
            }
            node.key = successor.key;                   // copy the successor's key and value ...
            node.value = successor.value;
            node.right = delete(node.right, successor.key);   // ... then delete the successor
        }
        return rebalance(node);
    }

    // ---------------------------------------------------------------- search and traversal

    public V find(K key) {
        Node<K, V> node = root;
        while (node != null) {
            int c = key.compareTo(node.key);
            if (c == 0) {
                return node.value;
            }
            node = (c < 0) ? node.left : node.right;
        }
        return null;
    }

    public boolean contains(K key) {
        Node<K, V> node = root;
        while (node != null) {
            int c = key.compareTo(node.key);
            if (c == 0) {
                return true;
            }
            node = (c < 0) ? node.left : node.right;
        }
        return false;
    }

    /** In-order traversal (left, node, right) visits the keys in sorted order. */
    public List<K> inOrderKeys() {
        List<K> keys = new ArrayList<>();
        inOrder(root, keys, null);
        return keys;
    }

    public List<V> inOrderValues() {
        List<V> values = new ArrayList<>();
        inOrder(root, null, values);
        return values;
    }

    private void inOrder(Node<K, V> node, List<K> keys, List<V> values) {
        if (node == null) {
            return;
        }
        inOrder(node.left, keys, values);
        if (keys != null) {
            keys.add(node.key);
        }
        if (values != null) {
            values.add(node.value);
        }
        inOrder(node.right, keys, values);
    }

    /** Pre-order traversal (node, left, right); handy for checking the shape of the tree. */
    public List<K> preOrderKeys() {
        List<K> keys = new ArrayList<>();
        preOrder(root, keys);
        return keys;
    }

    private void preOrder(Node<K, V> node, List<K> keys) {
        if (node == null) {
            return;
        }
        keys.add(node.key);
        preOrder(node.left, keys);
        preOrder(node.right, keys);
    }
}

/**
 * LESSON APPLIED: Module 3, Lesson 3 (Hashing Algorithms) - HASH TABLE with SEPARATE CHAINING.
 *
 * KEY -> HASH FUNCTION -> index in the table:   index = hashCode(key) mod m
 * Two keys that map to the same index COLLIDE; with separate chaining every bucket holds a
 * linked list, so colliding keys simply share a chain. put/get/remove are O(1) on average
 * because a chain stays short. When the table gets crowded (load factor above 0.75) it grows and
 * every entry is re-hashed, which keeps the chains short.
 *
 * (The lesson's other collision strategies - linear probing, quadratic probing and double
 * hashing - are not used: chaining suits a table that grows and shrinks, so they are skipped.)
 *
 * USED IN THE GAME:
 *   - Database keeps every account in one: username -> Account. A login is ONE lookup instead of
 *     a scan through all accounts.
 *   - LibraryModel finds a word by hashing it (exact match) and removes deleted words from it.
 */
class ChainedHashTable<K, V> {

    private static class Entry<K, V> {
        final K key;
        V value;
        Entry(K key, V value) {
            this.key = key;
            this.value = value;
        }
    }

    private List<List<Entry<K, V>>> buckets;
    private int size;
    private final boolean autoResize;

    public ChainedHashTable(int capacity) {
        this(capacity, true);
    }

    public ChainedHashTable(int capacity, boolean autoResize) {
        if (capacity < 1) {
            throw new IllegalArgumentException("capacity must be at least 1");
        }
        this.autoResize = autoResize;
        this.buckets = newBuckets(capacity);
    }

    private static <K, V> List<List<Entry<K, V>>> newBuckets(int capacity) {
        List<List<Entry<K, V>>> list = new ArrayList<>();
        for (int i = 0; i < capacity; i++) {
            list.add(new LinkedList<>());              // one linked list per bucket
        }
        return list;
    }

    private int indexOf(K key, int capacity) {
        return Math.floorMod(key.hashCode(), capacity);        // hash function: h(k) = k mod m
    }

    /** Insert, or replace the value when the key already exists. */
    public void put(K key, V value) {
        List<Entry<K, V>> chain = buckets.get(indexOf(key, buckets.size()));
        for (Entry<K, V> e : chain) {
            if (e.key.equals(key)) {
                e.value = value;
                return;
            }
        }
        chain.add(new Entry<>(key, value));            // a collision just lengthens the chain
        size++;
        if (autoResize && size > buckets.size() * 3 / 4) {
            resize(buckets.size() * 2 + 1);
        }
    }

    /** The value stored for the key, or null. */
    public V get(K key) {
        for (Entry<K, V> e : buckets.get(indexOf(key, buckets.size()))) {
            if (e.key.equals(key)) {
                return e.value;
            }
        }
        return null;
    }

    public boolean containsKey(K key) {
        for (Entry<K, V> e : buckets.get(indexOf(key, buckets.size()))) {
            if (e.key.equals(key)) {
                return true;
            }
        }
        return false;
    }

    /** Removes the key; returns the old value or null. */
    public V remove(K key) {
        Iterator<Entry<K, V>> it = buckets.get(indexOf(key, buckets.size())).iterator();
        while (it.hasNext()) {
            Entry<K, V> e = it.next();
            if (e.key.equals(key)) {
                it.remove();
                size--;
                return e.value;
            }
        }
        return null;
    }

    private void resize(int newCapacity) {
        List<List<Entry<K, V>>> bigger = newBuckets(newCapacity);
        for (List<Entry<K, V>> chain : buckets) {
            for (Entry<K, V> e : chain) {              // re-hash: the index depends on the capacity
                bigger.get(indexOf(e.key, newCapacity)).add(e);
            }
        }
        buckets = bigger;
    }

    public int size()     { return size; }
    public int capacity() { return buckets.size(); }

    /** Every value in the table (bucket order). */
    public List<V> values() {
        List<V> all = new ArrayList<>();
        for (List<Entry<K, V>> chain : buckets) {
            for (Entry<K, V> e : chain) {
                all.add(e.value);
            }
        }
        return all;
    }

    /** Keys of one bucket's chain (used by the tests to check collisions). */
    public List<K> chainKeys(int bucket) {
        List<K> keys = new ArrayList<>();
        for (Entry<K, V> e : buckets.get(bucket)) {
            keys.add(e.key);
        }
        return keys;
    }
}
