// ===== Algorithms.java =====
// =====================================================================================
// Algorithms.java - the algorithms of Modules 2 and 3 that the game really uses.
//   Searcher       Module 3 L1  LINEAR search  -> "your rank" on the leaderboard
//                               BINARY search  -> prefix search in the word library
//   Sorter         Module 3 L2  MERGE sort     -> leaderboard ranking (stable, O(n log n))
//                               INSERTION sort -> statistics table (small data, O(n^2) is fine)
//   SetOperations  Module 2 L2  Set difference/intersection/union/symmetric difference
//                               -> the study lists and the "practice missed words" round
// Bubble, selection, quick and heap sort were skipped: no feature needs them.
// =====================================================================================
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;

/**
 * LESSON APPLIED: Module 3, Lesson 1 (Search Algorithms).
 *
 * LINEAR SEARCH : compare the target with each element from index 0. Works on unsorted data
 *                 (the leaderboard is sorted by SCORE, not by name, so a player's rank is found
 *                 this way). O(n).
 * BINARY SEARCH : only for a SORTED array. Compare the middle element first, then continue in
 *                 the left or right half: mid = low + (high - low) / 2. O(log n).
 *                 When the target is missing, 'insertionPoint' is the first index whose element
 *                 is larger than the target - exactly where a PREFIX search must start.
 *
 * USED IN THE GAME: Leaderboard "your rank" (linear) and Library prefix search (binary).
 */
class Searcher {

    static class Result {
        final int index;            // where it was found, or -1
        final int insertionPoint;   // binary search only: first index >= target
        final int comparisons;
        Result(int index, int insertionPoint, int comparisons) {
            this.index = index;
            this.insertionPoint = insertionPoint;
            this.comparisons = comparisons;
        }
        boolean found() { return index >= 0; }
    }

    static <T extends Comparable<T>> Result linear(T[] array, T target) {
        int comparisons = 0;
        for (int i = 0; i < array.length; i++) {
            comparisons++;
            if (array[i].compareTo(target) == 0) {
                return new Result(i, -1, comparisons);
            }
        }
        return new Result(-1, -1, comparisons);
    }

    static <T extends Comparable<T>> Result binary(T[] sorted, T target) {
        int low = 0;
        int high = sorted.length - 1;
        int comparisons = 0;
        while (low <= high) {
            int mid = low + (high - low) / 2;
            comparisons++;
            int c = target.compareTo(sorted[mid]);
            if (c == 0) {
                return new Result(mid, mid, comparisons);
            } else if (c < 0) {
                high = mid - 1;                          // search the left half
            } else {
                low = mid + 1;                           // search the right half
            }
        }
        return new Result(-1, low, comparisons);         // 'low' ends at the insertion point
    }
}

/**
 * LESSON APPLIED: Module 3, Lesson 2 (Sorting Algorithms).
 *
 * MERGE SORT     : divide and conquer - split until one element is left, then merge sorted halves.
 *                  O(n log n) in every case and STABLE (equal items keep their order), at the cost
 *                  of O(n) extra space. USED FOR: the leaderboard - players with equal scores keep
 *                  the order in which they first reached that score.
 * INSERTION SORT : insert each element into the sorted part on its left. O(n^2) worst case but
 *                  very fast on small or nearly sorted data and needs no extra space.
 *                  USED FOR: the statistics table (a player has a few dozen rows at most).
 */
class Sorter {

    static <T> void insertionSort(T[] a, Comparator<? super T> cmp) {
        for (int i = 1; i < a.length; i++) {
            T key = a[i];
            int j = i - 1;
            while (j >= 0 && cmp.compare(a[j], key) > 0) {
                a[j + 1] = a[j];                         // shift larger elements one place right
                j--;
            }
            a[j + 1] = key;
        }
    }

    static <T> void mergeSort(T[] a, Comparator<? super T> cmp) {
        mergeSort(a, 0, a.length - 1, cmp);
    }

    private static <T> void mergeSort(T[] a, int lo, int hi, Comparator<? super T> cmp) {
        if (lo >= hi) {
            return;                                      // one element is sorted by definition
        }
        int mid = lo + (hi - lo) / 2;
        mergeSort(a, lo, mid, cmp);                      // divide ...
        mergeSort(a, mid + 1, hi, cmp);
        T[] temp = Arrays.copyOfRange(a, lo, hi + 1);    // ... and conquer: merge the two halves
        int i = 0;
        int j = mid + 1 - lo;
        int k = lo;
        while (i <= mid - lo && j < temp.length) {
            a[k++] = (cmp.compare(temp[i], temp[j]) <= 0) ? temp[i++] : temp[j++];   // <= keeps it stable
        }
        while (i <= mid - lo) {
            a[k++] = temp[i++];
        }
        while (j < temp.length) {
            a[k++] = temp[j++];
        }
    }
}

/**
 * LESSON APPLIED: Module 2, Lesson 2 (Abstract Data Types) - SET operations using Java's Set interface.
 *
 * A Set is an unordered collection of UNIQUE elements.
 *   Union                 A U B  = {x | x in A or x in B}
 *   Intersection          A n B  = {x | x in A and x in B}
 *   Difference            A - B  = {x | x in A and x not in B}
 *   Symmetric difference  A ^ B  = (A - B) U (B - A)
 * Each method returns a NEW set; the inputs are never changed.
 *
 * USED IN THE GAME (Stats tab and the practice round):
 *   Difference (missed - correct)        = words you still have to practice  -> PRACTICE round
 *   Intersection (correct and missed)    = words you learned after mistakes
 *   Union (correct or missed)            = every word you have played
 *   Symmetric difference of two rounds   = words whose result changed between your last two rounds
 */
class SetOperations {

    static <T> Set<T> union(Set<T> a, Set<T> b) {
        Set<T> result = new HashSet<>(a);
        result.addAll(b);
        return result;
    }

    static <T> Set<T> intersection(Set<T> a, Set<T> b) {
        Set<T> result = new HashSet<>(a);
        result.retainAll(b);
        return result;
    }

    static <T> Set<T> difference(Set<T> a, Set<T> b) {
        Set<T> result = new HashSet<>(a);
        result.removeAll(b);
        return result;
    }

    static <T> Set<T> symmetricDifference(Set<T> a, Set<T> b) {
        return union(difference(a, b), difference(b, a));
    }
}
