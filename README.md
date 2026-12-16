# Sorting Arena

Sorting Arena is an interactive, game-style sorting algorithm visualizer built with **Java** and **Java Swing**. Instead of studying static pseudocode, learners can enter custom numbers or generate random ones and watch sorting algorithms execute one step at a time with animated cards, plain-language explanations, live pseudocode highlighting, and a move log.

## Supported Algorithms

* **Bubble Sort**
* **Selection Sort**
* **Insertion Sort**
* **Shell Sort**
* **Quick Sort**
* **Merge Sort**

## Key Features

* **Custom & Random Inputs:** Enter **2 to 12 whole numbers** from **0 to 99**, or click **Random** to generate a dataset.
* **Step-by-Step Recording & Replay:** Runs the chosen algorithm once and records every comparison, swap, shift, and write as a discrete step snapshot.
* **Full Playback Controls:** Includes **Play**, **Pause**, **Next**, **Back**, **Restart**, and **Skip to end**, along with an adjustable **Speed** slider and a **Step** timeline slider.
* **Visual & Educational Aids:**
  * Color-coded cards for comparing, swapping/moving, pivot/smallest-so-far, held-aside, and sorted states.
  * Dedicated **Holding Area (Temporary Space)** for operations such as Merge Sort.
  * Live **Pseudocode** highlighting, **Move log**, and counters for **Comparisons** and **Writes**.
  * Complexity badges showing **Best**, **Average**, and **Worst** time complexity, **Space** complexity, and **Stability**.
* **Challenge Mode:** Pauses at decision points so you can predict the next algorithmic action and earn points.

## Algorithm Complexity Overview

| Algorithm | Best | Average | Worst | Space | Stable |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Bubble Sort | $O(n)$ | $O(n^2)$ | $O(n^2)$ | $O(1)$ | Yes |
| Selection Sort | $O(n^2)$ | $O(n^2)$ | $O(n^2)$ | $O(1)$ | No |
| Insertion Sort | $O(n)$ | $O(n^2)$ | $O(n^2)$ | $O(1)$ | Yes |
| Shell Sort | $O(n \log n)$ | $\sim O(n^{1.5})$ | $O(n^2)$ | $O(1)$ | No |
| Quick Sort | $O(n \log n)$ | $O(n \log n)$ | $O(n^2)$ | $O(\log n)$ | No |
| Merge Sort | $O(n \log n)$ | $O(n \log n)$ | $O(n \log n)$ | $O(n)$ | Yes |

## Data Structures & Concepts Used

* **Primitive Arrays (`int[]`, `boolean[]`):** Store the main array, temporary holding area, sorted flags, and highlighted index groups across step snapshots.
* **`ArrayList`:** Stores recorded step snapshots for smooth forward/backward navigation and stores pointer markers (`Ptr`).
* **`HashMap`:** Stores user answers and tracking state in **Challenge Mode**.
* **Recursion:** Powers divide-and-conquer execution in **Quick Sort** and **Merge Sort**.
* **Java Swing & Custom 2D Rendering:** Builds the desktop interface, controls, and custom-drawn card stage (`SortingArenaColor`).

## Project Structure

* `SortingArena.java` — Core sorting engine, step recorder (`Rec`, `Step`, `Ptr`), algorithm implementations, playback controls, and Challenge Mode.
* `SortingArenaColor.java` — Custom Java Swing stage/color styling wrapper (`ColorStage` extending `SortingArena.StagePanel`).

## Getting Started

### Prerequisites
* Java Development Kit (JDK) installed (Java 8 or newer recommended).

### Compile and Run

Open a terminal in the project directory and compile the source files:

```bash
javac SortingArena.java SortingArenaColor.java
