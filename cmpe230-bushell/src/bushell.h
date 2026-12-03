/* bushell header
   every c file includes this so they all share the same types and functions */

#ifndef BUSHELL_H
#define BUSHELL_H

#include <stdio.h>
#include <stdlib.h>
#include <string.h>

/* the template had 1024 here but then a line of 1023 chars and its newline would not fit
   the whole input is at most 1024 bytes so 2048 is always enough */
#define LINE_BUF_SIZE  2048

/* we follow at most this many symlinks so a link loop cant freeze the shell */
#define MAX_LINK_DEPTH 16

/* these types are the same as in the template
   an inode is the real data of a file and hard links point to the same inode
   ref count is how many names use that inode
   a node is one name inside a folder and which part of the union is used depends on type
   a directory has no name of its own so its name is read from the node that points to it */
typedef enum {
	NODE_FILE,
	NODE_DIR,
	NODE_SYMLINK
} NodeType;

typedef struct Inode {
	char *content;
	size_t size;
	size_t ref_count;
} Inode;

typedef struct Directory Directory;

typedef struct Node {
	char *name;
	NodeType type;
	Directory *parent;
	union {
		Inode *inode;
		char *target_path;
		Directory *dir_ref;
	} data;
} Node;

struct Directory {
	Directory *parent;
	Node **entries;
	size_t entry_count;
};

/* these two are in the fs file */
extern Directory *root;
extern Directory *cwd;

/* fs file memory and tree helpers */
void *safe_malloc(size_t size);
void *safe_realloc(void *ptr, size_t size);
char *copy_string(const char *s);
Directory *new_directory(Directory *parent);
Node *new_node(const char *name, NodeType type, Directory *parent);
void add_entry(Directory *dir, Node *node);
void remove_entry(Directory *dir, Node *node);
Node *create_file(Directory *parent, const char *name, const char *content);
void set_content(Inode *inode, const char *text);
void append_content(Inode *inode, const char *text);
Node *find_entry(Directory *dir, const char *name);
Directory *find_dir(Directory *base, const char *path, int depth);
Node *find_node(Directory *base, const char *path, int depth);
Node *follow_link(Node *node);
Directory *find_parent(Directory *base, const char *path, char *name);
int is_inside(Directory *dir, Directory *top);
void print_path(Directory *dir);
void release_inode(Inode *inode);
void free_node(Node *node);
void free_directory(Directory *dir);

/* parser file */
int tokenize(const char *line, char *buf, char **words, int *quoted);

/* main file */
void out(const char *text);

/* commands file
   each one returns 0 when it works and minus 1 on error */
int cmd_pwd(int argc, char **argv);
int cmd_cd(int argc, char **argv);
int cmd_ls(int argc, char **argv);
int cmd_tree(int argc, char **argv);
int cmd_cat(int argc, char **argv);
int cmd_du(int argc, char **argv);
int cmd_mkdir(int argc, char **argv);
int cmd_touch(int argc, char **argv);
int cmd_echo(int argc, char **argv);
int cmd_ln(int argc, char **argv);
int cmd_rm(int argc, char **argv);
int cmd_cp(int argc, char **argv);
int cmd_mv(int argc, char **argv);

#endif
