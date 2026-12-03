# Course registration system

CMPE 250 Data Structures and Algorithms, Project 2 (Fall 2026). A course registration simulator: students apply to courses with limited seats, the strongest applicants hold the seats, the rest wait in a ranked waiting list, and in phase 2 the system also checks whether a student can walk between buildings in the break between two classes. Heaps, hash tables, sorting and the shortest-path search are written by hand.

## Commands

Each line of the input file is one command. A wrong command name or a wrong number of words prints `ERROR`.

| Command | Effect |
| --- | --- |
| `AddStudent <id> <name> <surname> <dept> <year> <gpa>` | Adds a student |
| `AddCourse <code> <capacity> <minGpa> <day> <start> <end> <building>` | Adds a course session, for example `cmpe250 2 2.00 Mon 10:00 11:50 eta` |
| `Apply <studentId> <courseCode>` | Applies, then enrolls the student, puts them on the waiting list or rejects them |
| `Drop <studentId> <courseCode>` | Leaves a course or its waiting list |
| `GetRegistrationStatus <studentId> <courseCode>` | Enrolled, waiting or no application |
| `GetStudent <studentId>` | The student's weekly schedule in time order |
| `GetCourse <courseCode>` | Enrolled and waiting students, strongest first |
| `CourseOccupancy` | All courses, fullest first (ties by code) |
| `StudentRegistration` | All students by ID with their courses |
| `Route <nodeA> <nodeB>` | Shortest walking time on the campus map (phase 2 only) |

## Registration rules

An application goes through these checks in order, and the first one that fails rejects it:

1. The student already has an application for this course.
2. The student's GPA is below the course minimum.
3. The session overlaps a course already in the student's schedule (waiting-list courses count too).
4. Phase 2 only: the walk from the previous class or to the next class on the same day takes longer than the break.

An accepted application gets the score

$$\text{score} = 325\,m + 125\,y + 100\,g$$

where $m$ is 1 if the course code starts with the student's department, $y$ is the year and $g$ is the GPA. A higher score is stronger, and an earlier application wins a tie. If the course is full and the new application is stronger than the weakest enrolled one, it takes that seat and the weaker student moves to the waiting list. When an enrolled student drops, the strongest waiting student is promoted.

## Usage

```
javac -d out src/*.java
java -cp out Main 1 <input> <output>
java -cp out Main 2 <campus map> <input> <output>
```

The campus map has one undirected path per line: two node names and the walking time in minutes, for example `eta nh 4`. A phase 2 example is in [examples](examples):

```
java -cp out Main 2 examples/campus.txt examples/input.txt output.txt
diff output.txt examples/expected_output.txt
```

## How it works

- **Seats and waiting list.** Each course has two binary heaps of applications. The enrolled heap keeps the weakest student on top, so a stronger applicant can replace them in O(log n). The waiting heap keeps the strongest student on top for promotion. A drop can remove an entry from the middle of a heap, which the lecture heap does not support, so `ApplicationHeap` uses lazy deletion: the dropped entry is marked and thrown away when it reaches the top. When more than about half of the array is dead, the heap is rebuilt with linear-time buildheap.
- **Schedules.** Every student's schedule is kept sorted by day and start time, and it never contains overlaps. So only the session right before and the session right after a new course on the same day can conflict with it, for both the time check and the walking check.
- **Name lookups.** `NameTable` maps student IDs, course codes, departments and map nodes to array indices. It uses open addressing with linear probing, a prime table size and rehashing above a load factor of 0.5.
- **Walking times.** `CampusMap` stores the graph in compressed sparse row form and runs Dijkstra's algorithm with `DistanceHeap`, a min-heap that may hold several copies of a node and skips the outdated ones. The map never changes, so the result from each source is cached. Sources that are course buildings get priority in the cache because every apply check starts from one. If the cache is full, the search stops as soon as the target node is final.
- **Reports.** `Sorter` sorts with merge sort, which is stable. `StudentRegistration` remembers the students it already sorted and only sorts and merges the ones added since the last report. Occupancy ratios are compared by cross-multiplication, so no floating point is used. GPAs are stored as integers times 100 for the same reason.

## Files

| File | Role |
| --- | --- |
| `Main.java` | Input parsing, all commands and output |
| `Student.java`, `Course.java`, `Application.java` | The data model and the strength comparison |
| `ApplicationHeap.java` | Heap with lazy deletion for enrolled and waiting lists |
| `CampusMap.java` | Campus graph and cached Dijkstra |
| `DistanceHeap.java` | Min-heap of (distance, node) pairs |
| `NameTable.java` | String-to-index hash table |
| `Sorter.java` | Merge sort for applications, courses and students |
