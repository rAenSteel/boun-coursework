CC := gcc
CFLAGS := -Wall -Wextra -pedantic

# every c file in src becomes an object file and then they are linked into bushell
# every object depends on the header so changing the header rebuilds all of them
OBJS := src/main.o src/parser.o src/fs.o src/commands.o

.PHONY: default grade clean

default: bushell

bushell: $(OBJS)
	$(CC) $(CFLAGS) -o $@ $(OBJS)

src/main.o: src/main.c src/bushell.h
	$(CC) $(CFLAGS) -c src/main.c -o src/main.o

src/parser.o: src/parser.c src/bushell.h
	$(CC) $(CFLAGS) -c src/parser.c -o src/parser.o

src/fs.o: src/fs.c src/bushell.h
	$(CC) $(CFLAGS) -c src/fs.c -o src/fs.o

src/commands.o: src/commands.c src/bushell.h
	$(CC) $(CFLAGS) -c src/commands.c -o src/commands.o

grade: bushell
	python3 test/grader.py ./bushell test-cases $(if $(findstring s,$(MAKEFLAGS)),--quiet,)

clean:
	rm -f bushell src/*.o
