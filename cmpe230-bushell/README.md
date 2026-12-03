# BUShell

CMPE 230 Systems Programming, Project 1 (Fall 2026). A small Unix-like shell in C that runs on an in-memory file system: folders, files, hard links and symbolic links all live on the heap, and nothing touches the real disk.

## Example session

```
user@boun: /$ mkdir docs
user@boun: /$ cd docs
user@boun: /docs$ echo "Hello   World" > a.txt
user@boun: /docs$ ln a.txt b.txt
user@boun: /docs$ ln -s a.txt s
user@boun: /docs$ echo again >> b.txt
user@boun: /docs$ cat s
Hello   World
again
user@boun: /docs$ ls -a
./  ../ a.txt b.txt s@
user@boun: /docs$ du a.txt
20	a.txt
user@boun: /docs$ cd ..
user@boun: /$ tree
/
  docs/
    a.txt
    b.txt
    s@
user@boun: /$ rm docs
bushell: error
user@boun: /$ exit
```

`a.txt` and `b.txt` are hard links to one inode, so the line appended through `b.txt` is also visible through the symbolic link `s`. `rm docs` fails because the folder is not empty.

## Features

| Command | Notes |
| --- | --- |
| `pwd`, `cd <path>` | Absolute and relative paths, `.` and `..` |
| `ls [-a] [path]` | Sorted by name; folders end with `/`, symbolic links with `@`; `-a` also shows hidden names |
| `tree [path]` | Recursive listing, two spaces per level |
| `cat <file>`, `du <file>` | Follow symbolic links; `du` prints the size in bytes |
| `mkdir`, `touch`, `echo` | |
| `ln <src> <dest>`, `ln -s <target> <link>` | Hard links share an inode; symbolic links store a path |
| `rm <path>` | Files, links and empty folders; never the current folder or one of its parents |
| `cp <src> <dest>`, `mv <src> <dest>` | Into an existing folder or to a new name |
| `>` and `>>` | Output redirection for every command |
| `exit` | Frees the whole tree and quits |

Double quotes keep spaces inside one word, and a backslash escapes the next character. A quoted `">"` is plain text, not a redirection. Every failure prints exactly one line, `bushell: error`.

## Build and run

```
make
./bushell
```

The code compiles with `gcc -Wall -Wextra -pedantic` without warnings. `make clean` removes the objects and the executable. The `grade` target in the Makefile needs the course's grader and test cases, which are not included here.

## How it works

- **File system.** A `Directory` holds a growable array of `Node` pointers. A `Node` is one name, and a union holds either an `Inode` (file), a target path string (symbolic link) or a child `Directory`. An `Inode` keeps the content, its size and a reference count, so a hard link is just a second `Node` pointing to the same `Inode`, and the content is freed when the last name is removed.
- **Paths.** `find_dir` resolves a path one part at a time, starting from the root or the current folder. Symbolic links inside a path are followed from the folder that contains them, up to 16 levels, so a link loop ends in an error instead of hanging. The last part of a path is not followed, so `rm` and `mv` act on the link itself, while `cat`, `du` and `cp` follow it to the file.
- **Redirection.** Every command prints through one function, `out()`. During a redirected command `out()` appends to a buffer instead of standard output, and the buffer is written to the target file afterwards. The target inode's reference count is raised for the duration of the command, so even `rm f > f` cannot leave a dangling pointer.
- **Memory.** Every allocation has a matching free; directories and nodes free each other recursively. The test sessions run clean under Valgrind with `--leak-check=full`.

## Files

| File | Role |
| --- | --- |
| `src/main.c` | Prompt and input loop, dispatching, redirection and `out()` |
| `src/parser.c` | Splits a line into words, handling quotes and escapes |
| `src/fs.c` | Tree creation, path lookup, links and freeing |
| `src/commands.c` | One function per command |
| `src/bushell.h` | Shared types and prototypes |

## Credits

The input loop in `main.c`, the type definitions in `bushell.h` and the original single-file Makefile came from the course template. The Makefile was extended to build all four source files.
