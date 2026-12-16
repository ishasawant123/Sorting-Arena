import javax.swing.*;
import javax.swing.text.JTextComponent;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Sorting Arena - a game-style sorting algorithm visualizer (Java Swing).
 *
 * Algorithms: Bubble, Selection, Insertion, Shell, Quick and Merge sort.
 *
 * How it works
 *  1. The chosen algorithm is run once on an int[] and every comparison, swap,
 *     shift and write is recorded as a Step (stored in an ArrayList).
 *  2. The screen then replays those steps. Cards slide and swap in an animation,
 *     and a plain-language sentence explains each step.
 *
 * Data structures used
 *  - Arrays      : the list being sorted, the holding area, and the step snapshots.
 *  - ArrayList   : the ordered list of recorded steps (random access for Back / scrub).
 *  - HashMap     : answers given in Challenge mode.
 *  - Recursion   : Quick sort and Merge sort (the call stack acts as a stack).
 *
 * Run: in Eclipse create a Java project, copy this file into src (default package),
 * then Run As > Java Application.
 */
public class SortingArena extends JFrame {

    // ====================================================================
    //  PART 1 : SORTING ENGINE (records steps, no GUI code)
    // ====================================================================
    static final int NONE = -1;

    static class Ptr {
        final int i; final String t; final boolean aux;
        Ptr(int i, String t, boolean aux) { this.i = i; this.t = t; this.aux = aux; }
    }

    static class Quiz {
        final String text; final String[] opts; final int ans;
        Quiz(String text, int ans, String... opts) { this.text = text; this.ans = ans; this.opts = opts; }
    }

    /** One frame of the replay. main/aux hold card ids (or NONE for an empty slot). */
    static class Step {
        int[] main, aux;
        boolean[] done;
        int cmps, moves, line = -1, lo = -1, hi = -1;
        int[] cmpIds = {}, swpIds = {}, pivotIds = {}, holdIds = {}, groupIds = {}, group2Ids = {};
        List<Ptr> ptrs = new ArrayList<Ptr>();
        String msg = "", log = null, info = "";
        Quiz quiz;
        boolean fin;

        Step cmp(int... a) { cmpIds = a; return this; }
        Step swp(int... a) { swpIds = a; return this; }
        Step pivot(int... a) { pivotIds = a; return this; }
        Step hold(int... a) { holdIds = a; return this; }
        Step group(int... a) { groupIds = a; return this; }
        Step group2(int... a) { group2Ids = a; return this; }
        Step range(int l, int h) { lo = l; hi = h; return this; }
        Step ptr(int i, String t) { ptrs.add(new Ptr(i, t, false)); return this; }
        Step ptrAux(int i, String t) { ptrs.add(new Ptr(i, t, true)); return this; }
        Step log(String s) { log = s; return this; }
        Step info(String s) { info = s; return this; }
        Step quiz(String text, int ans, String... opts) { quiz = new Quiz(text, ans, opts); return this; }
    }

    static class Rec {
        final int[] vals;
        final int[] main, aux;
        final boolean[] done;
        final List<Step> steps = new ArrayList<Step>();
        int cmps, moves;

        Rec(int[] vals) {
            this.vals = vals;
            int n = vals.length;
            main = new int[n]; aux = new int[n]; done = new boolean[n];
            for (int i = 0; i < n; i++) { main[i] = i; aux[i] = NONE; }
        }
        int v(int id) { return vals[id]; }
        Step push(int line, String msg) {
            Step s = new Step();
            s.main = main.clone(); s.aux = aux.clone(); s.done = done.clone();
            s.cmps = cmps; s.moves = moves; s.line = line; s.msg = msg;
            steps.add(s);
            return s;
        }
        void finish(String label) {
            Arrays.fill(done, true);
            push(-1, "Sorted! That took " + cmps + " comparisons and " + moves + " " + label + ".").fin = true;
        }
    }

    static void bubble(Rec R) {
        int[] a = R.main; int n = a.length;
        R.push(0, "Start. Bubble sort looks at neighbours and swaps them when the left one is bigger.");
        for (int p = 0; p < n - 1; p++) {
            boolean swapped = false;
            int last = n - 1 - p;
            R.push(1, "Pass " + (p + 1) + ". Walk from the left and compare each pair of neighbours.").range(0, last);
            for (int j = 0; j < last; j++) {
                int x = a[j], y = a[j + 1];
                boolean bad = R.v(x) > R.v(y);
                R.cmps++;
                R.push(3, bad ? R.v(x) + " is bigger than " + R.v(y) + ", so they are in the wrong order. Swap them."
                              : R.v(x) + " is not bigger than " + R.v(y) + ", so they are already in order. Move on.")
                    .range(0, last).cmp(x, y).ptr(j, "j").ptr(j + 1, "j+1")
                    .quiz("Compare " + R.v(x) + " and " + R.v(y) + ". Will they be swapped?", bad ? 0 : 1, "Yes, swap", "No, leave them");
                if (bad) {
                    a[j] = y; a[j + 1] = x; R.moves++; swapped = true;
                    R.push(4, "Swapped. " + R.v(y) + " is now on the left and " + R.v(x) + " is on the right.")
                        .range(0, last).swp(x, y).ptr(j, "j").ptr(j + 1, "j+1").log("Swap " + R.v(x) + " <-> " + R.v(y));
                }
            }
            R.done[a[last]] = true;
            if (!swapped) {
                for (int id : a) R.done[id] = true;
                R.push(6, "No swaps happened in this pass, so every card is already in order. We can stop early.");
                break;
            }
            R.push(6, R.v(a[last]) + " has bubbled to the end and is now in its final place.");
        }
        R.finish("swaps");
    }

    static void selection(Rec R) {
        int[] a = R.main; int n = a.length;
        R.push(0, "Start. Selection sort finds the smallest card in the unsorted part and moves it to the front.");
        for (int i = 0; i < n - 1; i++) {
            int m = i;
            R.push(1, "Round " + (i + 1) + ". Assume " + R.v(a[m]) + " in slot " + i + " is the smallest so far.")
                .range(i, n - 1).pivot(a[m]).ptr(i, "i");
            for (int j = i + 1; j < n; j++) {
                boolean better = R.v(a[j]) < R.v(a[m]);
                R.cmps++;
                R.push(3, better ? R.v(a[j]) + " is smaller than " + R.v(a[m]) + ". New smallest found."
                                 : R.v(a[j]) + " is not smaller than " + R.v(a[m]) + ". Keep " + R.v(a[m]) + " as the smallest.")
                    .range(i, n - 1).cmp(a[j]).pivot(a[m]).ptr(i, "i").ptr(m, "min").ptr(j, "j")
                    .quiz("Is " + R.v(a[j]) + " smaller than the current smallest, " + R.v(a[m]) + "?", better ? 0 : 1, "Yes", "No");
                if (better) m = j;
            }
            if (m != i) {
                int x = a[i], y = a[m];
                a[i] = y; a[m] = x; R.moves++;
                R.push(4, "The smallest card is " + R.v(y) + ". Swap it with " + R.v(x) + " so it lands in slot " + i + ".")
                    .range(i, n - 1).swp(x, y).ptr(i, "i").ptr(m, "min").log("Swap " + R.v(x) + " <-> " + R.v(y));
            } else {
                R.push(4, R.v(a[i]) + " is already the smallest, so no swap is needed.")
                    .range(i, n - 1).pivot(a[i]).ptr(i, "i");
            }
            R.done[a[i]] = true;
        }
        R.finish("swaps");
    }

    static void insertion(Rec R) {
        int[] a = R.main, aux = R.aux; int n = a.length;
        R.done[a[0]] = true;
        R.push(0, "Start. The first card alone is a sorted list of one. Now we insert the other cards one at a time.");
        for (int i = 1; i < n; i++) {
            int key = a[i];
            aux[i] = key; a[i] = NONE;
            R.push(1, "Pick up " + R.v(key) + " and hold it aside. Find where it belongs in the sorted part on the left.")
                .hold(key).ptrAux(i, "key");
            int j = i - 1;
            while (j >= 0) {
                int c = a[j];
                boolean bigger = R.v(c) > R.v(key);
                R.cmps++;
                R.push(3, bigger ? R.v(c) + " is bigger than " + R.v(key) + ", so it must move one slot to the right."
                                 : R.v(c) + " is not bigger than " + R.v(key) + ", so " + R.v(key) + " belongs right after it.")
                    .cmp(c).ptr(j, "j").ptrAux(i, "key")
                    .quiz("Is " + R.v(c) + " bigger than the key " + R.v(key) + "? Will it shift right?", bigger ? 0 : 1, "Yes, shift", "No, stop here");
                if (!bigger) break;
                a[j + 1] = c; a[j] = NONE; R.moves++;
                R.push(4, "Shift " + R.v(c) + " one slot to the right. The empty gap moves left.")
                    .swp(c).ptr(j + 1, "gap").ptrAux(i, "key").log("Shift " + R.v(c) + " ->");
                j--;
            }
            a[j + 1] = key; aux[i] = NONE; R.done[key] = true;
            R.push(6, j + 1 == i ? R.v(key) + " is already in the right place, so it goes back where it was."
                                 : "Drop " + R.v(key) + " into slot " + (j + 1) + ". The sorted part is now one card longer.")
                .swp(key).ptr(j + 1, "key").log("Insert " + R.v(key) + " at slot " + (j + 1));
        }
        R.finish("shifts");
    }

    static int[] groupOf(int[] a, int i, int g, int key) {
        List<Integer> r = new ArrayList<Integer>();
        r.add(key);
        for (int p = i % g; p < a.length; p += g) if (a[p] != NONE) r.add(a[p]);
        int[] out = new int[r.size()];
        for (int k = 0; k < out.length; k++) out[k] = r.get(k);
        return out;
    }

    static void shell(Rec R) {
        int[] a = R.main, aux = R.aux; int n = a.length;
        int gap = n / 2;
        R.push(0, "Start. Shell sort first compares cards that are far apart (gap = " + gap + ") and then shrinks the gap until it reaches 1.")
            .info("gap = " + gap);
        while (gap > 0) {
            String info = "gap = " + gap;
            R.push(1, "The gap is " + gap + ". We sort the cards that sit " + gap + " slots apart, like several small insertion sorts.").info(info);
            for (int i = gap; i < n; i++) {
                int key = a[i];
                aux[i] = key; a[i] = NONE;
                R.push(3, "Pick up " + R.v(key) + ". Compare it with the cards " + gap + " slots to its left (they share a colour).")
                    .info(info).hold(key).group(groupOf(a, i, gap, key)).ptrAux(i, "key");
                int j = i;
                while (j >= gap) {
                    int c = a[j - gap];
                    boolean bigger = R.v(c) > R.v(key);
                    R.cmps++;
                    R.push(4, bigger ? R.v(c) + " is bigger than " + R.v(key) + ", so it jumps " + gap + " slots to the right."
                                     : R.v(c) + " is not bigger than " + R.v(key) + ", so " + R.v(key) + " stops here.")
                        .info(info).cmp(c).group(groupOf(a, i, gap, key)).ptr(j - gap, "j-gap").ptrAux(i, "key")
                        .quiz("Is " + R.v(c) + " bigger than the key " + R.v(key) + "? Will it shift right?", bigger ? 0 : 1, "Yes, shift", "No, stop here");
                    if (!bigger) break;
                    a[j] = c; a[j - gap] = NONE; R.moves++;
                    R.push(5, "Shift " + R.v(c) + " by " + gap + " slots to the right.")
                        .info(info).swp(c).group(groupOf(a, i, gap, key)).ptr(j - gap, "gap").ptrAux(i, "key")
                        .log("Shift " + R.v(c) + " -> (gap " + gap + ")");
                    j -= gap;
                }
                a[j] = key; aux[i] = NONE;
                R.push(6, j == i ? R.v(key) + " is already in the right place for this gap." : "Drop " + R.v(key) + " into slot " + j + ".")
                    .info(info).swp(key).ptr(j, "key").log("Insert " + R.v(key) + " at slot " + j);
            }
            int ng = gap / 2;
            if (ng > 0) R.push(7, "Every group for gap " + gap + " is sorted. Shrink the gap to " + ng + " and go again.").info("gap = " + ng);
            gap = ng;
        }
        R.finish("shifts");
    }

    static void quick(Rec R) {
        R.push(0, "Start. Quick sort picks a pivot, puts smaller cards on its left and bigger cards on its right, then repeats on each side.");
        quickRec(R, 0, R.main.length - 1);
        R.finish("swaps");
    }

    static void quickRec(Rec R, int lo, int hi) {
        int[] a = R.main;
        if (lo > hi) return;
        if (lo == hi) {
            R.done[a[lo]] = true;
            R.push(1, "Only one card (" + R.v(a[lo]) + ") is left here, so it is already in its place.").range(lo, hi);
            return;
        }
        int p = a[hi], pv = R.v(p), i = lo - 1;
        R.push(2, "Work on slots " + lo + " to " + hi + ". Choose the last card, " + pv + ", as the pivot.")
            .range(lo, hi).pivot(p).ptr(hi, "pivot");
        for (int j = lo; j < hi; j++) {
            boolean small = R.v(a[j]) < pv;
            R.cmps++;
            Step s = R.push(4, small ? R.v(a[j]) + " is smaller than the pivot " + pv + ", so it belongs on the small side."
                                     : R.v(a[j]) + " is not smaller than the pivot " + pv + ", so it stays on the big side.")
                .range(lo, hi).cmp(a[j]).pivot(p).ptr(j, "j").ptr(hi, "pivot")
                .quiz("Is " + R.v(a[j]) + " smaller than the pivot, " + pv + "?", small ? 0 : 1, "Yes", "No");
            if (i >= lo) s.ptr(i, "i");
            if (small) {
                i++;
                if (i != j) {
                    int x = a[i], y = a[j];
                    a[i] = y; a[j] = x; R.moves++;
                    R.push(5, "Swap " + R.v(x) + " with " + R.v(y) + " so the small card joins the small side.")
                        .range(lo, hi).swp(x, y).pivot(p).ptr(i, "i").ptr(j, "j").ptr(hi, "pivot").log("Swap " + R.v(x) + " <-> " + R.v(y));
                } else {
                    R.push(5, R.v(a[i]) + " already sits next to the small side, so no swap is needed. The small side grows by one.")
                        .range(lo, hi).pivot(p).ptr(i, "i").ptr(hi, "pivot");
                }
            }
        }
        int k = i + 1;
        if (k != hi) {
            int u = a[k], w = a[hi];
            a[k] = w; a[hi] = u; R.moves++;
            R.push(6, "Swap the pivot " + pv + " into slot " + k + ", between the small cards and the big cards.")
                .range(lo, hi).swp(u, w).ptr(k, "i+1").ptr(hi, "hi").log("Swap " + R.v(u) + " <-> " + R.v(w));
        }
        R.done[p] = true;
        R.push(7, pv + " is now in its final position. Next we sort the cards on its left, then the cards on its right.")
            .range(lo, hi).ptr(k, "done");
        quickRec(R, lo, k - 1);
        quickRec(R, k + 1, hi);
    }

    static void merge(Rec R) {
        R.push(0, "Start. Merge sort splits the list into halves, sorts each half, then merges two sorted halves by always taking the smaller front card.");
        mergeRec(R, 0, R.main.length - 1);
        R.finish("writes");
    }

    static void mergeRec(Rec R, int lo, int hi) {
        int[] a = R.main, aux = R.aux;
        int n = a.length;
        if (lo >= hi) return;
        int mid = (lo + hi) >> 1;
        R.push(2, "Split slots " + lo + " to " + hi + " into a left half (slots " + lo + " to " + mid + ") and a right half (slots " + (mid + 1) + " to " + hi + ").")
            .range(lo, hi).group(Arrays.copyOfRange(a, lo, mid + 1)).group2(Arrays.copyOfRange(a, mid + 1, hi + 1));
        mergeRec(R, lo, mid);
        mergeRec(R, mid + 1, hi);
        int[] L = Arrays.copyOfRange(a, lo, mid + 1), Rr = Arrays.copyOfRange(a, mid + 1, hi + 1);
        for (int q = lo; q <= hi; q++) { aux[q] = a[q]; a[q] = NONE; }
        R.push(4, "Merge step. Lift slots " + lo + " to " + hi + " into the holding area. Each half is already sorted.")
            .range(lo, hi).group(L).group2(Rr);
        int i = lo, j = mid + 1, k = lo;
        while (i <= mid && j <= hi) {
            int x = aux[i], y = aux[j];
            boolean left = R.v(x) <= R.v(y);
            R.cmps++;
            R.push(5, "Front of the left half is " + R.v(x) + ", front of the right half is " + R.v(y) + ". "
                    + (left ? R.v(x) + " is not bigger, so it goes first." : R.v(y) + " is smaller, so it goes first."))
                .range(lo, hi).cmp(x, y).ptrAux(i, "L").ptrAux(j, "R").ptr(k, "k")
                .quiz("The left front is " + R.v(x) + " and the right front is " + R.v(y) + ". Which card moves back first?",
                      left ? 0 : 1, R.v(x) + " (left)", R.v(y) + " (right)");
            int id = left ? x : y;
            a[k] = id; aux[left ? i : j] = NONE; R.moves++;
            if (left) i++; else j++;
            R.push(6, "Move " + R.v(id) + " back into slot " + k + ".").range(lo, hi).swp(id).ptr(k, "k").log("Write " + R.v(id) + " -> slot " + k);
            k++;
        }
        while (i <= mid) {
            int e = aux[i]; a[k] = e; aux[i] = NONE; R.moves++;
            R.push(7, "The right half is empty, so copy the rest of the left half. " + R.v(e) + " goes into slot " + k + ".")
                .range(lo, hi).swp(e).ptr(k, "k").log("Write " + R.v(e) + " -> slot " + k);
            i++; k++;
        }
        while (j <= hi) {
            int f = aux[j]; a[k] = f; aux[j] = NONE; R.moves++;
            R.push(7, "The left half is empty, so copy the rest of the right half. " + R.v(f) + " goes into slot " + k + ".")
                .range(lo, hi).swp(f).ptr(k, "k").log("Write " + R.v(f) + " -> slot " + k);
            j++; k++;
        }
        if (!(lo == 0 && hi == n - 1)) {
            R.push(3, "Slots " + lo + " to " + hi + " are now sorted among themselves.").range(lo, hi).group(Arrays.copyOfRange(a, lo, hi + 1));
        }
    }

    static Rec runAlgorithm(int algo, int[] vals) {
        Rec R = new Rec(vals.clone());
        switch (algo) {
            case 0: bubble(R); break;
            case 1: selection(R); break;
            case 2: insertion(R); break;
            case 3: shell(R); break;
            case 4: quick(R); break;
            default: merge(R); break;
        }
        return R;
    }

    // ---- algorithm descriptions ----
    static final String[] NAMES = {"Bubble sort", "Selection sort", "Insertion sort", "Shell sort", "Quick sort", "Merge sort"};
    static final boolean[] USES_AUX = {false, false, true, true, false, true};
    static final String[] MOVE = {"Swaps", "Swaps", "Shifts", "Shifts", "Swaps", "Writes"};
    static final String[] DESC = {
        "Walk along the row and compare neighbours. If the left card is bigger, swap the two. The biggest card bubbles to the right end on every pass.",
        "Search the unsorted part for the smallest card, then swap it into the first open slot. Repeat for the next slot until nothing is left.",
        "Works like sorting playing cards in your hand. Pick up the next card, slide bigger cards to the right, and drop the card into the gap.",
        "Insertion sort with a head start. First compare cards that are far apart so big values travel quickly, then shrink the gap until it is 1.",
        "Pick a pivot card. Move smaller cards to its left and bigger cards to its right, so the pivot lands in its final slot. Then repeat on both sides.",
        "Split the list in half again and again until single cards remain. Then merge sorted halves by always taking the smaller of the two front cards."
    };
    // Best, Average, Worst, Space, Stable
    static final String[][] CX = {
        {"O(n)", "O(n^2)", "O(n^2)", "O(1)", "Yes"},
        {"O(n^2)", "O(n^2)", "O(n^2)", "O(1)", "No"},
        {"O(n)", "O(n^2)", "O(n^2)", "O(1)", "Yes"},
        {"O(n log n)", "~O(n^1.5)", "O(n^2)", "O(1)", "No"},
        {"O(n log n)", "O(n log n)", "O(n^2)", "O(log n)", "No"},
        {"O(n log n)", "O(n log n)", "O(n log n)", "O(n)", "Yes"}
    };
    static final String[][] CODE = {
        {"repeat n-1 passes:", "  swapped = false", "  for j = 0 to n-pass-1:", "    if arr[j] > arr[j+1]:", "      swap(arr[j], arr[j+1])", "      swapped = true", "  if not swapped: stop early"},
        {"for i = 0 to n-2:", "  min = i", "  for j = i+1 to n-1:", "    if arr[j] < arr[min]: min = j", "  swap(arr[i], arr[min])"},
        {"for i = 1 to n-1:", "  key = arr[i]", "  j = i - 1", "  while j >= 0 and arr[j] > key:", "    arr[j+1] = arr[j]", "    j = j - 1", "  arr[j+1] = key"},
        {"gap = n / 2", "while gap > 0:", "  for i = gap to n-1:", "    key = arr[i]; j = i", "    while j >= gap and arr[j-gap] > key:", "      arr[j] = arr[j-gap]; j = j - gap", "    arr[j] = key", "  gap = gap / 2"},
        {"quickSort(lo, hi):", "  if lo >= hi: return", "  pivot = arr[hi]; i = lo - 1", "  for j = lo to hi-1:", "    if arr[j] < pivot:", "      i = i + 1; swap(arr[i], arr[j])", "  swap(arr[i+1], arr[hi])", "  quickSort(lo, i); quickSort(i+2, hi)"},
        {"mergeSort(lo, hi):", "  if lo >= hi: return", "  mid = (lo + hi) / 2", "  mergeSort(lo, mid); mergeSort(mid+1, hi)", "  copy both halves to the holding area", "  while both halves have cards:", "    move the smaller front card back", "  copy any leftover cards back"}
    };

    // ====================================================================
    //  PART 2 : STAGE (animated card drawing)
    // ====================================================================
    static final Color BG = new Color(0xED, 0xF0, 0xF4), STAGE = new Color(0xF4, 0xF6, 0xF9), INK = new Color(0x10, 0x1B, 0x26),
        MUTED = new Color(0x5A, 0x6B, 0x7B), LINE = new Color(0xD3, 0xDA, 0xE3), CARD = Color.WHITE,
        C_CMP = new Color(0xD9, 0x9A, 0x06), C_SWAP = new Color(0xE5, 0x48, 0x4D), C_PIVOT = new Color(0x8B, 0x5C, 0xF6),
        C_HOLD = new Color(0x2B, 0x7F, 0xFF), C_DONE = new Color(0x2E, 0xA6, 0x6B), C_G1 = new Color(0x6E, 0x8F, 0xB8),
        C_G2 = new Color(0x2F, 0xA3, 0x9B), C_OK = new Color(0x1F, 0x8A, 0x57), C_NO = new Color(0xC9, 0x3A, 0x3F);

    static Color mix(Color a, Color b, double w) {
        return new Color((int) (a.getRed() * (1 - w) + b.getRed() * w), (int) (a.getGreen() * (1 - w) + b.getGreen() * w),
                         (int) (a.getBlue() * (1 - w) + b.getBlue() * w));
    }
    static boolean has(int[] arr, int id) { for (int x : arr) if (x == id) return true; return false; }

    static class StagePanel extends JPanel {
        int[] vals = new int[0];
        boolean aux;
        Step cur, prev;
        int[] arc = new int[0];
        double t = 1;
        long t0, winT0;
        int dur = 600;
        boolean winOn;
        final javax.swing.Timer timer;

        StagePanel() {
            setBackground(STAGE);
            setPreferredSize(new Dimension(640, 210));
            timer = new javax.swing.Timer(15, new ActionListener() {
                public void actionPerformed(ActionEvent e) { tick(); }
            });
        }

        void setData(int[] v, boolean usesAux) {
            vals = v; aux = usesAux; cur = null; prev = null; t = 1; winOn = false; timer.stop();
            setPreferredSize(new Dimension(640, usesAux ? 340 : 212));
            revalidate();
        }

        void show(Step prevStep, Step curStep, Step swapRef, boolean animate, int duration, boolean win) {
            prev = prevStep; cur = curStep;
            arc = new int[vals.length];
            if (swapRef != null && swapRef.swpIds.length == 2) { arc[swapRef.swpIds[0]] = -1; arc[swapRef.swpIds[1]] = 1; }
            if (animate && prevStep != null && duration > 0) { t = 0; t0 = System.nanoTime(); dur = duration; timer.start(); }
            else t = 1;
            if (win) { winOn = true; winT0 = System.nanoTime(); timer.start(); } else winOn = false;
            repaint();
        }

        void tick() {
            long now = System.nanoTime();
            if (t < 1) t = Math.min(1, (now - t0) / 1e6 / dur);
            boolean winActive = false;
            if (winOn) winActive = (now - winT0) / 1e6 < 600 + vals.length * 55;
            repaint();
            if (t >= 1 && !winActive) { timer.stop(); winOn = false; }
        }

        int[] where(Step s, int id) {
            for (int i = 0; i < s.main.length; i++) if (s.main[i] == id) return new int[]{0, i};
            for (int i = 0; i < s.aux.length; i++) if (s.aux[i] == id) return new int[]{1, i};
            return new int[]{0, 0};
        }

        @Override protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0;
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            // dotted background
            g.setColor(LINE);
            for (int x = 9; x < getWidth(); x += 18) for (int y = 9; y < getHeight(); y += 18) g.fillRect(x, y, 1, 1);
            if (cur == null || vals.length == 0) return;

            int n = vals.length, W = getWidth();
            int slot = Math.max(30, Math.min(84, (W - 24) / n));
            int cw = Math.max(26, slot - 8), ch = Math.max(44, Math.min(64, cw));
            int yMain = 72, yAux = yMain + ch + 70, x0 = (W - slot * n) / 2;
            int max = 1;
            for (int v : vals) max = Math.max(max, v);
            double e = t < 0.5 ? 2 * t * t : 1 - Math.pow(-2 * t + 2, 2) / 2;

            Font small = new Font(Font.MONOSPACED, Font.BOLD, 11);
            // slots and index numbers
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{6f, 5f}, 0f));
            for (int i = 0; i < n; i++) {
                int sx = x0 + i * slot + (slot - cw) / 2;
                g.setColor(LINE);
                g.draw(new RoundRectangle2D.Double(sx + 1, yMain + 1, cw - 2, ch - 2, 10, 10));
                if (aux) g.draw(new RoundRectangle2D.Double(sx + 1, yAux + 1, cw - 2, ch - 2, 10, 10));
                g.setColor(MUTED);
                g.setFont(small);
                String s = String.valueOf(i);
                g.drawString(s, sx + (cw - g.getFontMetrics().stringWidth(s)) / 2, yMain + ch + 16);
            }
            g.setStroke(new BasicStroke(1f));
            if (aux) {
                g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
                g.setColor(MUTED);
                g.drawString("HOLDING AREA (TEMPORARY SPACE)", 12, yAux - 12);
            }

            // cards
            Font numFont = new Font(Font.MONOSPACED, Font.BOLD, Math.max(12, Math.min(24, (int) (cw * 0.4))));
            for (int id = 0; id < n; id++) {
                int[] to = where(cur, id);
                int[] from = prev != null ? where(prev, id) : to;
                double tx = x0 + to[1] * slot + (slot - cw) / 2.0, ty = to[0] == 1 ? yAux : yMain;
                double fx = x0 + from[1] * slot + (slot - cw) / 2.0, fy = from[0] == 1 ? yAux : yMain;
                double px = fx + (tx - fx) * e, py = fy + (ty - fy) * e;
                if (arc[id] != 0 && fy == ty && t < 1) py += arc[id] * ch * 0.8 * Math.sin(Math.PI * e);
                if (winOn) {
                    double ph = ((System.nanoTime() - winT0) / 1e6 - id * 55) / 600.0;
                    if (ph > 0 && ph < 1) py -= 14 * Math.sin(Math.PI * ph);
                }
                boolean isDone = cur.done[id];
                Color col = null;
                if (isDone) col = C_DONE;
                if (has(cur.groupIds, id)) col = C_G1;
                if (has(cur.group2Ids, id)) col = C_G2;
                if (to[0] == 1 || has(cur.holdIds, id)) col = C_HOLD;
                if (has(cur.pivotIds, id)) col = C_PIVOT;
                if (has(cur.cmpIds, id)) col = C_CMP;
                if (has(cur.swpIds, id)) col = C_SWAP;
                boolean dim = cur.lo >= 0 && !isDone && (to[1] < cur.lo || to[1] > cur.hi);
                Composite old = g.getComposite();
                if (dim) g.setComposite(AlphaComposite.SrcOver.derive(0.38f));
                Color border = col != null ? col : LINE;
                Color fill = col != null ? mix(CARD, col, 0.22) : CARD;
                g.setColor(border);
                g.fill(new RoundRectangle2D.Double(px, py + 3, cw, ch, 10, 10));
                g.setColor(fill);
                g.fill(new RoundRectangle2D.Double(px, py, cw, ch, 10, 10));
                g.setColor(border);
                g.setStroke(new BasicStroke(2f));
                g.draw(new RoundRectangle2D.Double(px + 1, py + 1, cw - 2, ch - 2, 10, 10));
                g.setStroke(new BasicStroke(1f));
                g.setFont(numFont);
                g.setColor(INK);
                String s = String.valueOf(vals[id]);
                FontMetrics fm = g.getFontMetrics();
                g.drawString(s, (float) (px + (cw - fm.stringWidth(s)) / 2.0), (float) (py + (ch + fm.getAscent() - fm.getDescent()) / 2.0 - 2));
                if (cw >= 36) {
                    g.setColor(new Color(0x5A, 0x6B, 0x7B, 110));
                    g.fill(new RoundRectangle2D.Double(px + 6, py + ch - 9, (cw - 12) * (vals[id] / (double) max), 4, 4, 4));
                }
                g.setComposite(old);
            }

            // pointer tags
            g.setFont(small);
            Map<String, Integer> stack = new HashMap<String, Integer>();
            for (Ptr p : cur.ptrs) {
                String key = (p.aux ? "a" : "m") + p.i;
                Integer lv = stack.get(key);
                int lvl = lv == null ? 0 : lv;
                stack.put(key, lvl + 1);
                FontMetrics fm = g.getFontMetrics();
                int tw = fm.stringWidth(p.t) + 14, th = 20;
                int cx = x0 + p.i * slot + slot / 2;
                int ty = p.aux ? yAux + ch + 9 + lvl * 24 : yMain - 27 - lvl * 24;
                g.setColor(INK);
                g.fill(new RoundRectangle2D.Double(cx - tw / 2.0, ty, tw, th, 7, 7));
                int[] xs, ys;
                if (p.aux) { xs = new int[]{cx - 4, cx + 4, cx}; ys = new int[]{ty, ty, ty - 5}; }
                else { xs = new int[]{cx - 4, cx + 4, cx}; ys = new int[]{ty + th, ty + th, ty + th + 5}; }
                g.fillPolygon(xs, ys, 3);
                g.setColor(Color.WHITE);
                g.drawString(p.t, cx - fm.stringWidth(p.t) / 2, ty + 14);
            }
        }
    }

    // ====================================================================
    //  PART 3 : APPLICATION WINDOW (menu-driven controls)
    // ====================================================================
    static final int[] SPEEDS = {1800, 1200, 800, 500, 280};

    private final JComboBox<String> algoBox = new JComboBox<String>(NAMES);
    private final JTextField numsField = new JTextField("8, 3, 5, 1, 9, 2, 7");
    private final JLabel errLabel = new JLabel(" ");
    private final StagePanel stage = new StagePanel();
    private final JLabel lblStep = chip(), lblCmp = chip(), lblMove = chip(), lblInfo = chip(), lblScore = chip();
    private final JTextArea msgArea = new JTextArea(3, 40);
    private final CardLayout msgLayout = new CardLayout();
    private final JPanel msgCards = new JPanel(msgLayout);
    private final JTextArea quizText = new JTextArea(2, 40);
    private final JPanel quizOpts = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    private final JSlider scrub = new JSlider(0, 0, 0);
    private final JSlider speed = new JSlider(1, 5, 3);
    private final JCheckBox challenge = new JCheckBox("Challenge mode");
    private final JButton btnRestart = new JButton("Restart"), btnBack = new JButton("Back"), btnPlay = new JButton("Play"),
        btnNext = new JButton("Next"), btnEnd = new JButton("Skip to end");
    private final JLabel aboutName = new JLabel();
    private final JTextArea aboutDesc = new JTextArea(4, 22);
    private final JLabel[] cxVals = new JLabel[5];
    private final JPanel codePanel = new JPanel();
    private JLabel[] codeLines = new JLabel[0];
    private final JTextArea logArea = new JTextArea(7, 22);

    private Rec rec;
    private int[] vals = {8, 3, 5, 1, 9, 2, 7};
    private int algoIdx = 0, idx = 0, prevIdx = 0, score = 0, streak = 0;
    private boolean updating = false;
    private final Map<Integer, Boolean> answered = new HashMap<Integer, Boolean>();
    private final javax.swing.Timer playTimer;

    private static JLabel chip() {
        JLabel l = new JLabel(" ");
        l.setFont(new Font(Font.MONOSPACED, Font.BOLD, 12));
        l.setOpaque(true);
        l.setBackground(STAGE);
        l.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE), BorderFactory.createEmptyBorder(3, 10, 3, 10)));
        return l;
    }

    private static void styleText(JTextArea t, int size, boolean bold) {
        t.setEditable(false);
        t.setLineWrap(true);
        t.setWrapStyleWord(true);
        t.setFont(new Font(Font.SANS_SERIF, bold ? Font.BOLD : Font.PLAIN, size));
        t.setBackground(Color.WHITE);
        t.setForeground(INK);
        t.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
    }

    private static JPanel card(String title) {
        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE), BorderFactory.createEmptyBorder(12, 14, 14, 14)));
        if (title != null) {
            JLabel l = new JLabel(title);
            l.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
            p.add(l, BorderLayout.NORTH);
        }
        return p;
    }

    public SortingArena() {
        super("Sorting Arena");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        getContentPane().setBackground(BG);
        setLayout(new BorderLayout(14, 14));
        ((JComponent) getContentPane()).setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        playTimer = new javax.swing.Timer(SPEEDS[2], new ActionListener() {
            public void actionPerformed(ActionEvent e) { tick(); }
        });
        playTimer.setRepeats(false);

        add(buildTop(), BorderLayout.NORTH);
        add(buildCenter(), BorderLayout.CENTER);
        add(buildSide(), BorderLayout.EAST);
        wireEvents();
        load(vals, 0);
        setMinimumSize(new Dimension(980, 700));
        setSize(1200, 800);
        setLocationRelativeTo(null);
    }

    private JComponent buildTop() {
        JPanel p = card(null);
        p.setLayout(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(2, 4, 2, 4);
        c.gridy = 0; c.anchor = GridBagConstraints.WEST;
        JLabel title = new JLabel("Sorting Arena");
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 22));
        c.gridx = 0; c.gridwidth = 5; p.add(title, c);
        c.gridy = 1;
        JLabel sub = new JLabel("Pick an algorithm, enter numbers, and watch every comparison and swap one step at a time.");
        sub.setForeground(MUTED);
        p.add(sub, c);
        c.gridy = 2; c.gridwidth = 1; c.gridx = 0; c.fill = GridBagConstraints.NONE;
        p.add(new JLabel("Algorithm:"), c);
        c.gridx = 1; p.add(algoBox, c);
        c.gridx = 2; p.add(new JLabel("Numbers (2 to 12 values, 0 to 99):"), c);
        c.gridx = 3; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL;
        numsField.setFont(new Font(Font.MONOSPACED, Font.BOLD, 14));
        p.add(numsField, c);
        c.weightx = 0; c.fill = GridBagConstraints.NONE;
        JButton load = new JButton("Load");
        load.addActionListener(new ActionListener() { public void actionPerformed(ActionEvent e) { doLoad(); } });
        JButton rnd = new JButton("Random");
        rnd.addActionListener(new ActionListener() { public void actionPerformed(ActionEvent e) { doRandom(); } });
        JPanel bp = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        bp.setOpaque(false);
        bp.add(load); bp.add(rnd);
        c.gridx = 4; p.add(bp, c);
        c.gridy = 3; c.gridx = 0; c.gridwidth = 5;
        errLabel.setForeground(C_NO);
        p.add(errLabel, c);
        numsField.addActionListener(new ActionListener() { public void actionPerformed(ActionEvent e) { doLoad(); } });
        return p;
    }

    private JComponent buildCenter() {
        JPanel col = new JPanel();
        col.setOpaque(false);
        col.setLayout(new BoxLayout(col, BoxLayout.Y_AXIS));

        // stage card
        JPanel sc = card(null);
        JPanel chips = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        chips.setOpaque(false);
        chips.add(lblStep); chips.add(lblCmp); chips.add(lblMove); chips.add(lblInfo); chips.add(lblScore);
        sc.add(chips, BorderLayout.NORTH);
        sc.add(stage, BorderLayout.CENTER);
        sc.add(buildLegend(), BorderLayout.SOUTH);
        sc.setAlignmentX(0f);
        col.add(sc);
        col.add(Box.createVerticalStrut(14));

        // message / quiz card
        styleText(msgArea, 16, true);
        styleText(quizText, 16, true);
        JPanel quizPanel = new JPanel(new BorderLayout(0, 8));
        quizPanel.setBackground(Color.WHITE);
        quizOpts.setBackground(Color.WHITE);
        quizPanel.add(quizText, BorderLayout.CENTER);
        quizPanel.add(quizOpts, BorderLayout.SOUTH);
        msgCards.setBackground(Color.WHITE);
        msgCards.add(new JScrollPane(msgArea, ScrollPaneConstants.VERTICAL_SCROLLBAR_NEVER, ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER), "msg");
        msgCards.add(quizPanel, "quiz");
        ((JScrollPane) msgCards.getComponent(0)).setBorder(null);
        JPanel mc = card(null);
        mc.add(msgCards, BorderLayout.CENTER);
        mc.setPreferredSize(new Dimension(600, 112));
        mc.setMinimumSize(new Dimension(300, 112));
        mc.setMaximumSize(new Dimension(Integer.MAX_VALUE, 112));
        mc.setAlignmentX(0f);
        col.add(mc);
        col.add(Box.createVerticalStrut(14));

        // controls card
        JPanel cc = card(null);
        JPanel stack = new JPanel(new GridLayout(3, 1, 0, 8));
        stack.setOpaque(false);
        scrub.setOpaque(false);
        stack.add(scrub);
        JPanel b1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        b1.setOpaque(false);
        b1.add(btnRestart); b1.add(btnBack); b1.add(btnPlay); b1.add(btnNext); b1.add(btnEnd);
        btnPlay.setFont(btnPlay.getFont().deriveFont(Font.BOLD));
        stack.add(b1);
        JPanel b2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        b2.setOpaque(false);
        speed.setOpaque(false);
        speed.setPreferredSize(new Dimension(120, 24));
        challenge.setOpaque(false);
        b2.add(new JLabel("Speed"));
        b2.add(speed);
        b2.add(Box.createHorizontalStrut(16));
        b2.add(challenge);
        stack.add(b2);
        cc.add(stack, BorderLayout.CENTER);
        cc.setAlignmentX(0f);
        col.add(cc);
        return col;
    }

    private JComponent buildLegend() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 4));
        p.setOpaque(false);
        Object[][] items = {{"Comparing", C_CMP}, {"Swapping or moving", C_SWAP}, {"Pivot or smallest so far", C_PIVOT}, {"Held aside", C_HOLD}, {"Sorted", C_DONE}};
        for (Object[] it : items) {
            JLabel l = new JLabel((String) it[0], new ColorIcon((Color) it[1]), SwingConstants.LEFT);
            l.setForeground(MUTED);
            l.setIconTextGap(6);
            p.add(l);
        }
        return p;
    }

    static class ColorIcon implements Icon {
        final Color c;
        ColorIcon(Color c) { this.c = c; }
        public int getIconWidth() { return 14; }
        public int getIconHeight() { return 14; }
        public void paintIcon(Component comp, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(mix(Color.WHITE, c, 0.25));
            g2.fillRoundRect(x, y, 13, 13, 5, 5);
            g2.setColor(c);
            g2.setStroke(new BasicStroke(2f));
            g2.drawRoundRect(x + 1, y + 1, 11, 11, 5, 5);
        }
    }

    private JComponent buildSide() {
        JPanel col = new JPanel();
        col.setOpaque(false);
        col.setLayout(new BoxLayout(col, BoxLayout.Y_AXIS));
        col.setPreferredSize(new Dimension(330, 600));

        JPanel about = card(null);
        aboutName.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
        about.add(aboutName, BorderLayout.NORTH);
        styleText(aboutDesc, 13, false);
        aboutDesc.setForeground(MUTED);
        about.add(aboutDesc, BorderLayout.CENTER);
        JPanel cx = new JPanel(new GridLayout(1, 5, 5, 0));
        cx.setOpaque(false);
        String[] heads = {"BEST", "AVG", "WORST", "SPACE", "STABLE"};
        for (int i = 0; i < 5; i++) {
            JPanel cell = new JPanel(new GridLayout(2, 1));
            cell.setBackground(STAGE);
            cell.setBorder(BorderFactory.createLineBorder(LINE));
            JLabel h = new JLabel(heads[i], SwingConstants.CENTER);
            h.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 9));
            h.setForeground(MUTED);
            cxVals[i] = new JLabel("", SwingConstants.CENTER);
            cxVals[i].setFont(new Font(Font.MONOSPACED, Font.BOLD, 11));
            cell.add(h); cell.add(cxVals[i]);
            cx.add(cell);
        }
        about.add(cx, BorderLayout.SOUTH);
        about.setAlignmentX(0f);
        col.add(about);
        col.add(Box.createVerticalStrut(14));

        JPanel code = card("Pseudocode");
        codePanel.setLayout(new BoxLayout(codePanel, BoxLayout.Y_AXIS));
        codePanel.setBackground(STAGE);
        codePanel.setBorder(BorderFactory.createLineBorder(LINE));
        code.add(codePanel, BorderLayout.CENTER);
        code.setAlignmentX(0f);
        col.add(code);
        col.add(Box.createVerticalStrut(14));

        JPanel log = card("Move log");
        logArea.setEditable(false);
        logArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        logArea.setBackground(Color.WHITE);
        log.add(new JScrollPane(logArea), BorderLayout.CENTER);
        log.setAlignmentX(0f);
        col.add(log);
        return col;
    }

    private void wireEvents() {
        algoBox.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                if (updating) return;
                int[] v = parse(numsField.getText());
                errLabel.setText(v == null ? lastError : " ");
                load(v != null ? v : vals, algoBox.getSelectedIndex());
            }
        });
        btnPlay.addActionListener(new ActionListener() { public void actionPerformed(ActionEvent e) { play(); } });
        btnNext.addActionListener(new ActionListener() { public void actionPerformed(ActionEvent e) { stop(); next(); } });
        btnBack.addActionListener(new ActionListener() { public void actionPerformed(ActionEvent e) { stop(); go(idx - 1, true); } });
        btnRestart.addActionListener(new ActionListener() { public void actionPerformed(ActionEvent e) { restart(); } });
        btnEnd.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                stop();
                challenge.setSelected(false);
                go(rec.steps.size() - 1, false);
            }
        });
        scrub.addChangeListener(new javax.swing.event.ChangeListener() {
            public void stateChanged(javax.swing.event.ChangeEvent e) {
                if (updating) return;
                stop();
                go(scrub.getValue(), false);
            }
        });
        speed.addChangeListener(new javax.swing.event.ChangeListener() {
            public void stateChanged(javax.swing.event.ChangeEvent e) { playTimer.setInitialDelay(SPEEDS[speed.getValue() - 1]); }
        });
        challenge.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                stop();
                answered.clear(); score = 0; streak = 0;
                go(0, false);
            }
        });
        // left / right arrow keys step through the animation
        JRootPane rp = getRootPane();
        rp.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_RIGHT, 0), "arena-next");
        rp.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_LEFT, 0), "arena-prev");
        rp.getActionMap().put("arena-next", new AbstractAction() {
            public void actionPerformed(ActionEvent e) { if (!typing()) { stop(); next(); } }
        });
        rp.getActionMap().put("arena-prev", new AbstractAction() {
            public void actionPerformed(ActionEvent e) { if (!typing()) { stop(); go(idx - 1, true); } }
        });
    }

    private boolean typing() {
        return KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner() instanceof JTextComponent;
    }

    // ---------- input ----------
    private String lastError = " ";

    private int[] parse(String text) {
        String[] parts = text.trim().split("[\\s,;]+");
        List<Integer> out = new ArrayList<Integer>();
        for (String s : parts) {
            if (s.isEmpty()) continue;
            try {
                int v = Integer.parseInt(s);
                if (v < 0 || v > 99) { lastError = "Use whole numbers from 0 to 99, separated by commas or spaces."; return null; }
                out.add(v);
            } catch (NumberFormatException ex) {
                lastError = "Use whole numbers from 0 to 99, separated by commas or spaces.";
                return null;
            }
        }
        if (out.size() < 2 || out.size() > 12) { lastError = "Enter between 2 and 12 numbers."; return null; }
        int[] r = new int[out.size()];
        for (int i = 0; i < r.length; i++) r[i] = out.get(i);
        return r;
    }

    private void doLoad() {
        int[] v = parse(numsField.getText());
        errLabel.setText(v == null ? lastError : " ");
        if (v != null) load(v, algoBox.getSelectedIndex());
    }

    private void doRandom() {
        Random r = new Random();
        int n = 6 + r.nextInt(4);
        int[] v = new int[n];
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) { v[i] = 1 + r.nextInt(99); sb.append(i > 0 ? ", " : "").append(v[i]); }
        numsField.setText(sb.toString());
        errLabel.setText(" ");
        load(v, algoBox.getSelectedIndex());
    }

    // ---------- state ----------
    private void load(int[] v, int algo) {
        stop();
        vals = v; algoIdx = algo;
        rec = runAlgorithm(algo, v);
        idx = 0; prevIdx = 0; answered.clear(); score = 0; streak = 0;
        updating = true;
        algoBox.setSelectedIndex(algo);
        updating = false;
        buildAbout();
        stage.setData(v, USES_AUX[algo]);
        render(false);
    }

    private void buildAbout() {
        aboutName.setText(NAMES[algoIdx]);
        aboutDesc.setText(DESC[algoIdx]);
        for (int i = 0; i < 5; i++) cxVals[i].setText(CX[algoIdx][i]);
        codePanel.removeAll();
        String[] code = CODE[algoIdx];
        codeLines = new JLabel[code.length];
        for (int i = 0; i < code.length; i++) {
            JLabel l = new JLabel(code[i].replace(" ", " "));
            l.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
            l.setOpaque(true);
            l.setBackground(STAGE);
            l.setBorder(BorderFactory.createEmptyBorder(2, 8, 2, 8));
            l.setAlignmentX(0f);
            l.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
            codeLines[i] = l;
            codePanel.add(l);
        }
        codePanel.revalidate();
        codePanel.repaint();
    }

    private boolean blocked() {
        Step st = rec.steps.get(idx);
        return challenge.isSelected() && st.quiz != null && !answered.containsKey(idx);
    }

    private void go(int i, boolean animate) {
        i = Math.max(0, Math.min(rec.steps.size() - 1, i));
        prevIdx = idx; idx = i;
        render(animate);
    }

    private boolean next() {
        if (idx >= rec.steps.size() - 1 || blocked()) return false;
        go(idx + 1, true);
        return true;
    }

    private void stop() {
        playTimer.stop();
        playing = false;
        btnPlay.setText(rec != null && idx >= rec.steps.size() - 1 ? "Replay" : "Play");
    }
    private boolean playing = false;

    private void tick() {
        if (!playing) return;
        if (!next()) { stop(); return; }
        playTimer.setInitialDelay(SPEEDS[speed.getValue() - 1]);
        playTimer.restart();
    }

    private void play() {
        if (playing) { stop(); return; }
        if (idx >= rec.steps.size() - 1) { answered.clear(); score = 0; streak = 0; go(0, false); }
        playing = true;
        btnPlay.setText("Pause");
        tick();
    }

    private void restart() { stop(); answered.clear(); score = 0; streak = 0; go(0, false); }

    private void answer(int i) {
        Step st = rec.steps.get(idx);
        boolean ok = i == st.quiz.ans;
        answered.put(idx, ok);
        if (ok) { score += 10; streak++; } else streak = 0;
        render(false);
    }

    // ---------- drawing the screen state ----------
    private void render(boolean animate) {
        Step st = rec.steps.get(idx);
        Step prevStep = rec.steps.get(prevIdx);
        int diff = Math.abs(idx - prevIdx);
        Step ref = diff == 1 ? rec.steps.get(Math.max(idx, prevIdx)) : st;
        int dur = Math.min(650, (int) (SPEEDS[speed.getValue() - 1] * 0.7));
        stage.show(prevStep, st, ref, animate && diff == 1, dur, animate && st.fin);

        int total = rec.steps.size();
        lblStep.setText("Step " + (idx + 1) + " / " + total);
        lblCmp.setText("Comparisons " + st.cmps);
        lblMove.setText(MOVE[algoIdx] + " " + st.moves);
        lblInfo.setVisible(!st.info.isEmpty());
        lblInfo.setText(st.info);
        lblScore.setVisible(challenge.isSelected());
        lblScore.setText("Score " + score + "  Streak " + streak);

        updating = true;
        scrub.setMaximum(total - 1);
        scrub.setValue(idx);
        scrub.setEnabled(!challenge.isSelected());
        updating = false;

        if (blocked()) {
            quizText.setText(st.quiz.text);
            quizOpts.removeAll();
            for (int i = 0; i < st.quiz.opts.length; i++) {
                final int pick = i;
                JButton b = new JButton(st.quiz.opts[i]);
                b.addActionListener(new ActionListener() { public void actionPerformed(ActionEvent e) { answer(pick); } });
                quizOpts.add(b);
            }
            quizOpts.revalidate();
            quizOpts.repaint();
            msgLayout.show(msgCards, "quiz");
        } else {
            String prefix = "";
            Boolean fb = answered.get(idx);
            if (challenge.isSelected() && fb != null) prefix = fb ? "[Correct +10]  " : "[Not quite]  ";
            String suffix = st.fin && challenge.isSelected() ? " Your score: " + score + "." : "";
            msgArea.setText(prefix + st.msg + suffix);
            msgArea.setCaretPosition(0);
            msgLayout.show(msgCards, "msg");
        }

        for (int i = 0; i < codeLines.length; i++) {
            boolean on = i == st.line;
            codeLines[i].setBackground(on ? mix(Color.WHITE, C_CMP, 0.3) : STAGE);
            codeLines[i].setFont(codeLines[i].getFont().deriveFont(on ? Font.BOLD : Font.PLAIN));
        }
        StringBuilder sb = new StringBuilder();
        int shown = 0;
        for (int i = idx; i >= 0 && shown < 40; i--) {
            String l = rec.steps.get(i).log;
            if (l != null) { sb.append("#").append(i + 1).append("  ").append(l).append("\n"); shown++; }
        }
        logArea.setText(shown == 0 ? "Swaps and moves will be listed here." : sb.toString());
        logArea.setCaretPosition(0);

        btnBack.setEnabled(idx > 0);
        btnNext.setEnabled(idx < total - 1 && !blocked());
        if (!playing) btnPlay.setText(idx >= total - 1 ? "Replay" : "Play");
        else if (blocked()) stop();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            public void run() {
                try { UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName()); } catch (Exception ignored) { }
                new SortingArena().setVisible(true);
            }
        });
    }
}
