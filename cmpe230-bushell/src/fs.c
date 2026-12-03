/* file system part
   making nodes and folders finding paths and freeing memory */

#include "bushell.h"

Directory *root = NULL;   /* top of the tree */
Directory *cwd = NULL;    /* where the user is right now */

/* malloc that quits if memory runs out so we never use a null pointer */
void *safe_malloc(size_t size)
{
    void *p = malloc(size);

    if (p == NULL) {
        printf("bushell: error\n");
        exit(1);
    }
    return p;
}

/* same idea for realloc */
void *safe_realloc(void *ptr, size_t size)
{
    void *p = realloc(ptr, size);

    if (p == NULL) {
        printf("bushell: error\n");
        exit(1);
    }
    return p;
}

/* our own strdup becuase strdup is not in standard c */
char *copy_string(const char *s)
{
    char *copy = (char *) safe_malloc(strlen(s) + 1);

    strcpy(copy, s);
    return copy;
}

Directory *new_directory(Directory *parent)
{
    Directory *dir = (Directory *) safe_malloc(sizeof(Directory));

    dir->parent = parent;
    dir->entries = NULL;
    dir->entry_count = 0;
    return dir;
}

/* makes a node with a name and a type
   the data part is filled by whoever calls this */
Node *new_node(const char *name, NodeType type, Directory *parent)
{
    Node *node = (Node *) safe_malloc(sizeof(Node));

    node->name = copy_string(name);
    node->type = type;
    node->parent = parent;
    node->data.inode = NULL;
    return node;
}

/* grows the entries array by one and puts the node at the end */
void add_entry(Directory *dir, Node *node)
{
    dir->entries = (Node **) safe_realloc(dir->entries, (dir->entry_count + 1) * sizeof(Node *));
    dir->entries[dir->entry_count] = node;
    dir->entry_count++;
}

/* takes the node out of the array and shifts the ones after it to the left
   the node itself is not freed here */
void remove_entry(Directory *dir, Node *node)
{
    size_t i, j;

    for (i = 0; i < dir->entry_count; i++) {
        if (dir->entries[i] == node) {
            for (j = i; j + 1 < dir->entry_count; j++)
                dir->entries[j] = dir->entries[j + 1];
            dir->entry_count--;
            return;
        }
    }
}

/* makes a regular file with its own new inode and adds it to the parent */
Node *create_file(Directory *parent, const char *name, const char *content)
{
    Node *node = new_node(name, NODE_FILE, parent);
    Inode *inode = (Inode *) safe_malloc(sizeof(Inode));

    inode->content = copy_string(content);
    inode->size = strlen(content);
    inode->ref_count = 1;
    node->data.inode = inode;
    add_entry(parent, node);
    return node;
}

/* replaces the whole content of a file */
void set_content(Inode *inode, const char *text)
{
    char *copy = copy_string(text);   /* copy first in case text is the old content itself */

    free(inode->content);
    inode->content = copy;
    inode->size = strlen(copy);
}

/* adds text to the end so the new lenght is old size plus text size */
void append_content(Inode *inode, const char *text)
{
    size_t add = strlen(text);

    inode->content = (char *) safe_realloc(inode->content, inode->size + add + 1);
    memcpy(inode->content + inode->size, text, add + 1);
    inode->size += add;
}

/* looks for a name inside one folder only */
Node *find_entry(Directory *dir, const char *name)
{
    size_t i;

    for (i = 0; i < dir->entry_count; i++) {
        if (strcmp(dir->entries[i]->name, name) == 0)
            return dir->entries[i];
    }
    return NULL;
}

/* a directory struct has no name so we look in its parent for the node that points to it */
static Node *dir_node(Directory *dir)
{
    size_t i;

    for (i = 0; i < dir->parent->entry_count; i++) {
        Node *node = dir->parent->entries[i];

        if (node->type == NODE_DIR && node->data.dir_ref == dir)
            return node;
    }
    return NULL;
}

/* splits a path into the folder part and the last name
   a slash at the end is ignored so docs and docs with a slash are the same */
static void split_path(const char *path, char *dir_part, char *name)
{
    int len = strlen(path);
    int k;

    while (len > 1 && path[len - 1] == '/')
        len--;
    k = len - 1;
    while (k >= 0 && path[k] != '/')
        k--;

    if (k < 0) {
        dir_part[0] = '\0';          /* no slash so it is in the base folder */
    } else if (k == 0) {
        strcpy(dir_part, "/");       /* something right under root */
    } else {
        memcpy(dir_part, path, k);
        dir_part[k] = '\0';
    }
    memcpy(name, path + k + 1, len - k - 1);
    name[len - k - 1] = '\0';
}

/* empty and dot and dot dot are not real names we can make or look up */
static int is_valid_name(const char *name)
{
    if (name[0] == '\0')
        return 0;
    if (strcmp(name, ".") == 0 || strcmp(name, "..") == 0)
        return 0;
    return 1;
}

/* walks the path and returns the folder it ends at or null
   base is where relative paths start
   dot stays in place and dot dot goes one up
   symlinks on the way are followed and depth counts them */
Directory *find_dir(Directory *base, const char *path, int depth)
{
    char part[LINE_BUF_SIZE];
    Directory *cur;
    Node *node;
    int i = 0;
    int len;

    if (depth > MAX_LINK_DEPTH)
        return NULL;

    if (path[0] == '/')
        cur = root;
    else
        cur = base;

    while (path[i] != '\0') {
        while (path[i] == '/')
            i++;
        if (path[i] == '\0')
            break;

        /* copy one part of the path untill the next slash */
        len = 0;
        while (path[i] != '\0' && path[i] != '/')
            part[len++] = path[i++];
        part[len] = '\0';

        if (strcmp(part, ".") == 0)
            continue;
        if (strcmp(part, "..") == 0) {
            if (cur->parent != NULL)    /* root has no parent so we just stay */
                cur = cur->parent;
            continue;
        }

        node = find_entry(cur, part);
        if (node == NULL)
            return NULL;
        if (node->type == NODE_DIR) {
            cur = node->data.dir_ref;
        } else if (node->type == NODE_SYMLINK) {
            /* link text is read starting from the folder the link is in */
            cur = find_dir(node->parent, node->data.target_path, depth + 1);
            if (cur == NULL)
                return NULL;
        } else {
            return NULL;    /* a regular file cant be in the middle of a path */
        }
    }
    return cur;
}

/* finds the node a path points to
   if the last part is a symlink we give back the link itself not its target */
Node *find_node(Directory *base, const char *path, int depth)
{
    char dir_part[LINE_BUF_SIZE];
    char name[LINE_BUF_SIZE];
    Directory *dir;

    split_path(path, dir_part, name);
    if (!is_valid_name(name))
        return NULL;
    dir = find_dir(base, dir_part, depth);
    if (dir == NULL)
        return NULL;
    return find_entry(dir, name);
}

/* if the node is a symlink jump to its target
   keep jumping while it is still a link but at most max link depth times */
Node *follow_link(Node *node)
{
    int depth = 0;

    while (node != NULL && node->type == NODE_SYMLINK) {
        depth++;
        if (depth > MAX_LINK_DEPTH)
            return NULL;
        node = find_node(node->parent, node->data.target_path, depth);
    }
    return node;
}

/* used when we make something new
   returns the folder it will go into and writes the new name into name */
Directory *find_parent(Directory *base, const char *path, char *name)
{
    char dir_part[LINE_BUF_SIZE];

    split_path(path, dir_part, name);
    if (!is_valid_name(name))
        return NULL;
    return find_dir(base, dir_part, 0);
}

/* returns 1 if dir is top itself or somewhere under top */
int is_inside(Directory *dir, Directory *top)
{
    while (dir != NULL) {
        if (dir == top)
            return 1;
        dir = dir->parent;
    }
    return 0;
}

/* prints the full path from root
   recursion goes up to root first and prints the names on the way back */
void print_path(Directory *dir)
{
    if (dir == root) {
        out("/");
        return;
    }
    if (dir->parent != root)
        print_path(dir->parent);
    out("/");
    out(dir_node(dir)->name);
}

/* one less name uses this inode
   when nobody uses it anymore the content and the inode are freed */
void release_inode(Inode *inode)
{
    inode->ref_count--;
    if (inode->ref_count == 0) {
        free(inode->content);
        free(inode);
    }
}

/* frees a node and the things it owns
   for a folder it goes down and frees everything inside too */
void free_node(Node *node)
{
    if (node->type == NODE_FILE)
        release_inode(node->data.inode);
    else if (node->type == NODE_SYMLINK)
        free(node->data.target_path);      /* only the link goes not the target */
    else
        free_directory(node->data.dir_ref);
    free(node->name);
    free(node);
}

void free_directory(Directory *dir)
{
    size_t i;

    for (i = 0; i < dir->entry_count; i++)
        free_node(dir->entries[i]);
    free(dir->entries);
    free(dir);
}
