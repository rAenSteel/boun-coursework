# overclocked

CMPE 230 Systems Programming, Project 2 (Fall 2026). A tick-by-tick simulator of a restaurant kitchen, written in x86-64 assembly (GNU `as`, AT&T syntax). It uses no C library: the only system calls are `read`, `write` and `exit`.

## The kitchen

Orders pass through three stations in order: Prep, Cook and Plate. Each station has one chef who works on one dish per tick, and each chef follows one of three rules:

| Rule | The chef picks |
| --- | --- |
| `FIRST` | The dish that entered the station first, and keeps working on it until it is done |
| `QUICK` | The dish with the least remaining work at this station; a new, shorter dish interrupts the current one |
| `TURNS-q` | Round robin: the dish at the front of the line gets at most `q` ticks (1 ≤ q ≤ 9), then goes to the back |

Ties go to the dish that entered the station earlier, then to the one listed earlier in the input. A dish with 0 work at a station skips it instantly, and a dish that finishes a station at tick t can start the next one at tick t + 1.

## Input and output

The program reads one line: the three rules, then 1 to 10 orders written as `ID-arrival-prep-cook-plate`. It prints the Prep, Cook and Plate timelines (the order worked on at each tick, `.` when the chef is idle) and the tick at which each order is served.

```
$ echo 'FIRST TURNS-2 FIRST A-0-1-5-1 B-0-1-3-1' | ./overclocked
AB........
.AABBAABA.
........BA
A=10 B=9
```

Here the Cook chef switches between A and B every two ticks until B finishes at tick 7 and A at tick 8.

## Build and run

```
make
echo 'QUICK TURNS-2 FIRST A-0-3-2-1 B-1-1-0-2 C-1-2-3-0' | ./overclocked
```

`make` assembles with `as` and links with `ld`. The `testcases` and `grade` targets need the course's test cases and grader, which are not included here.

## How it works

- **State.** All data is in fixed-size tables in `.bss`, one 8-byte entry per element, so every access has the form `base + index * 8`. The remaining work is a 3 × 10 table indexed by `station * 10 + order`. Registers have fixed roles for the whole program: `r15` is the current tick, `r14` the number of orders, `r13` the orders not yet served, `r12` the station index and `rbx` the order index.
- **Queues without queues.** An order is waiting at station s when it is at s and its entry time is not in the future. One routine, `choose_order`, scans the orders for every station and keeps the one with the smallest key. Only the key depends on the rule: the entry time for `FIRST`, `work * 1024 + entry_time` for `QUICK`, and a ticket number for `TURNS`. Scanning in input order and replacing only on a strictly smaller key gives the tie-breaking for free.
- **Round robin.** Each `TURNS` station hands out increasing ticket numbers, like a bakery. A dish whose turn ends is parked for one step and gets a new ticket at the start of the next tick, after the orders that arrive at that tick.
- **Tick order.** Each tick updates the lines, lets all three chefs choose and work, and only then handles finished dishes. This keeps a dish from moving on to the next station in the same tick it finished one.
- **Parsing and printing.** Numbers are parsed digit by digit and printed with repeated division by 10, pushing digits on the stack to reverse them. `read` is called in a loop, so input that arrives in pieces through a pipe is handled correctly.

## Files

| File | Role |
| --- | --- |
| `src/overclocked.s` | The whole program |
| `Makefile` | Build, test and clean targets |

## Credits

The Makefile and the `.exit` block at the end of `_start` came from the course's starter files.
