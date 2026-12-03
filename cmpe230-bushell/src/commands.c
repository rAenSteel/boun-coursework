/* all the shell commands
   each one returns 0 if it worked and minus 1 if something is wrong
   commands never print the error themselves process line does that */

#include "bushell.h"

/* compare function for qsort
   qsort gives us pointers to the array items and our items are node pointers
   so a and b are really node pointer pointers */
static int compare_nodes(const void *a, const void *b)
{
    Node *x = *(Node **) a;
    Node *y = *(Node **) b;

    return strcmp(x->name, y->name);
}

/* sorts a folder by name */
static void sort_entries(Directory *dir)
{
    if (dir->entry_count > 1)
        qsort(dir->entries, dir->entry_count, sizeof(Node *), compare_nodes);
}

/* folders end with a slash and symlinks end with an at sign */
static const char *type_suffix(Node *node)
{
    if (node->type == NODE_DIR)
        return "/";
    if (node->type == NODE_SYMLINK)
        return "@";
    return "";
}

/* pwd prints the path of the current folder */
int cmd_pwd(int argc, char **argv)
{
    (void) argv;    /* argv is not used here this line just stops the warning */

    if (argc != 1)
        return -1;
    print_path(cwd);
    out("\n");
    return 0;
}

int cmd_cd(int argc, char **argv)
{
    Directory *dir;

    if (argc != 2)
        return -1;
    dir = find_dir(cwd, argv[1], 0);
    if (dir == NULL)
        return -1;
    cwd = dir;
    return 0;
}

/* ls lists a folder in alphabetical order with one space between names
   names starting with a dot are hidden unless we get the a flag
   with the a flag the line starts with dot and dot dot that have two spaces between them
   this is how the given test cases want it */
int cmd_ls(int argc, char **argv)
{
    Directory *dir;
    Node *node;
    const char *path = NULL;
    int show_all = 0;
    int printed = 0;
    int i;
    size_t k;

    for (i = 1; i < argc; i++) {
        if (strcmp(argv[i], "-a") == 0)
            show_all = 1;
        else if (argv[i][0] == '-')
            return -1;          /* any other flag like z is wrong */
        else if (path == NULL)
            path = argv[i];
        else
            return -1;          /* more than one path */
    }

    if (path == NULL)
        dir = cwd;
    else
        dir = find_dir(cwd, path, 0);
    if (dir == NULL)
        return -1;

    sort_entries(dir);
    if (show_all) {
        out("./  ../");
        printed = 1;
    }
    for (k = 0; k < dir->entry_count; k++) {
        node = dir->entries[k];
        if (!show_all && node->name[0] == '.')
            continue;
        if (printed)
            out(" ");
        out(node->name);
        out(type_suffix(node));
        printed = 1;
    }
    if (printed)
        out("\n");
    return 0;
}

/* prints everything inside dir and goes one level deeper for each folder
   every level adds two spaces */
static void print_tree(Directory *dir, int depth)
{
    Node *node;
    size_t i;
    int k;

    sort_entries(dir);
    for (i = 0; i < dir->entry_count; i++) {
        node = dir->entries[i];
        for (k = 0; k < depth; k++)
            out("  ");
        out(node->name);
        out(type_suffix(node));
        out("\n");
        /* only real folders are opened symlinks are just printed */
        if (node->type == NODE_DIR)
            print_tree(node->data.dir_ref, depth + 1);
    }
}

/* tree starts from the current folder or from the given folder
   first line is the full path of that folder */
int cmd_tree(int argc, char **argv)
{
    Directory *dir;

    if (argc > 2)
        return -1;
    if (argc == 2)
        dir = find_dir(cwd, argv[1], 0);
    else
        dir = cwd;
    if (dir == NULL)
        return -1;

    print_path(dir);
    out("\n");
    print_tree(dir, 1);
    return 0;
}

/* cat prints the content of a file and follows symlinks */
int cmd_cat(int argc, char **argv)
{
    Node *node;

    if (argc != 2)
        return -1;
    node = follow_link(find_node(cwd, argv[1], 0));
    if (node == NULL || node->type != NODE_FILE)
        return -1;
    out(node->data.inode->content);
    return 0;
}

/* du prints the size then a tab then the name we were given */
int cmd_du(int argc, char **argv)
{
    Node *node;
    char size_text[32];

    if (argc != 2)
        return -1;
    node = follow_link(find_node(cwd, argv[1], 0));
    if (node == NULL || node->type != NODE_FILE)
        return -1;
    sprintf(size_text, "%lu\t", (unsigned long) node->data.inode->size);
    out(size_text);
    out(argv[1]);
    out("\n");
    return 0;
}

int cmd_mkdir(int argc, char **argv)
{
    char name[LINE_BUF_SIZE];
    Directory *parent;
    Node *node;

    if (argc != 2)
        return -1;
    parent = find_parent(cwd, argv[1], name);
    if (parent == NULL || find_entry(parent, name) != NULL)
        return -1;

    /* a folder is a node in its parent plus its own directory struct */
    node = new_node(name, NODE_DIR, parent);
    node->data.dir_ref = new_directory(parent);
    add_entry(parent, node);
    return 0;
}

/* touch makes an empty file only if nothing with that name is there */
int cmd_touch(int argc, char **argv)
{
    char name[LINE_BUF_SIZE];
    Directory *parent;

    if (argc != 2)
        return -1;
    if (find_node(cwd, argv[1], 0) != NULL || find_dir(cwd, argv[1], 0) != NULL)
        return 0;       /* already exists so nothing to do */
    parent = find_parent(cwd, argv[1], name);
    if (parent == NULL)
        return -1;
    create_file(parent, name, "");
    return 0;
}

/* echo prints the words with one space between them and a newline at the end */
int cmd_echo(int argc, char **argv)
{
    int i;

    for (i = 1; i < argc; i++) {
        if (i > 1)
            out(" ");
        out(argv[i]);
    }
    out("\n");
    return 0;
}

/* a hard link is just another name for the same inode
   so we dont copy anything we only count one more user */
static int make_hard_link(const char *src, const char *dest)
{
    char name[LINE_BUF_SIZE];
    Directory *parent;
    Node *source;
    Node *link;

    source = find_node(cwd, src, 0);
    if (source == NULL || source->type != NODE_FILE)
        return -1;      /* folders and symlinks are not allowed */
    parent = find_parent(cwd, dest, name);
    if (parent == NULL || find_entry(parent, name) != NULL)
        return -1;

    link = new_node(name, NODE_FILE, parent);
    link->data.inode = source->data.inode;
    link->data.inode->ref_count++;
    add_entry(parent, link);
    return 0;
}

/* a symlink only saves the target path as a string
   the target has to be a regular file when we make the link */
static int make_symlink(const char *target, const char *link_path)
{
    char name[LINE_BUF_SIZE];
    Directory *parent;
    Node *target_node;
    Node *link;

    parent = find_parent(cwd, link_path, name);
    if (parent == NULL || find_entry(parent, name) != NULL)
        return -1;
    /* we check the target starting from the links own folder since thats how it is read later */
    target_node = find_node(parent, target, 0);
    if (target_node == NULL || target_node->type != NODE_FILE)
        return -1;

    link = new_node(name, NODE_SYMLINK, parent);
    link->data.target_path = copy_string(target);
    add_entry(parent, link);
    return 0;
}

int cmd_ln(int argc, char **argv)
{
    if (argc == 4 && strcmp(argv[1], "-s") == 0)
        return make_symlink(argv[2], argv[3]);
    if (argc == 3 && strcmp(argv[1], "-s") != 0)
        return make_hard_link(argv[1], argv[2]);
    return -1;
}

/* rm removes a file or a link or an empty folder */
int cmd_rm(int argc, char **argv)
{
    Node *node;

    if (argc != 2)
        return -1;
    /* root and dot and dot dot give null here so they can never be removed */
    node = find_node(cwd, argv[1], 0);
    if (node == NULL)
        return -1;
    if (node->type == NODE_DIR) {
        if (node->data.dir_ref->entry_count > 0)
            return -1;
        if (is_inside(cwd, node->data.dir_ref))
            return -1;      /* we are standing inside it */
    }
    remove_entry(node->parent, node);
    free_node(node);        /* for a file this lowers ref count and frees only at zero */
    return 0;
}

/* decides where cp and mv put things
   if dest is a folder that exists the thing goes inside with its old name
   otherwise dest is the new path wich also gives the new name */
static Directory *get_destination(const char *dest, const char *old_name, char *name)
{
    Directory *dir = find_dir(cwd, dest, 0);

    if (dir != NULL) {
        strcpy(name, old_name);
        return dir;
    }
    return find_parent(cwd, dest, name);
}

/* cp is a deep copy so the new file gets its own inode and its own content */
int cmd_cp(int argc, char **argv)
{
    char name[LINE_BUF_SIZE];
    Directory *dest_dir;
    Node *src_node;
    Node *src_file;
    Node *existing;

    if (argc != 3)
        return -1;
    src_node = find_node(cwd, argv[1], 0);
    src_file = follow_link(src_node);
    if (src_file == NULL || src_file->type != NODE_FILE)
        return -1;      /* missing or a folder */

    dest_dir = get_destination(argv[2], src_node->name, name);
    if (dest_dir == NULL)
        return -1;

    existing = find_entry(dest_dir, name);
    if (existing == NULL) {
        create_file(dest_dir, name, src_file->data.inode->content);
        return 0;
    }

    /* something is already there so we write over its content like real cp */
    existing = follow_link(existing);
    if (existing == NULL || existing->type != NODE_FILE)
        return -1;
    if (existing->data.inode == src_file->data.inode)
        return -1;      /* copying a file onto itself */
    set_content(existing->data.inode, src_file->data.inode->content);
    return 0;
}

/* mv copies nothing it only moves pointers
   the node leaves its old folder and joins the new one maybe with a new name */
int cmd_mv(int argc, char **argv)
{
    char name[LINE_BUF_SIZE];
    Directory *dest_dir;
    Node *node;
    Node *existing;

    if (argc != 3)
        return -1;
    node = find_node(cwd, argv[1], 0);
    if (node == NULL)
        return -1;
    dest_dir = get_destination(argv[2], node->name, name);
    if (dest_dir == NULL)
        return -1;
    /* a folder cant go into itself or into its own child */
    if (node->type == NODE_DIR && is_inside(dest_dir, node->data.dir_ref))
        return -1;

    existing = find_entry(dest_dir, name);
    if (existing == node)
        return -1;          /* same place same name */
    if (existing != NULL) {
        /* only a non folder can replace another non folder */
        if (existing->type == NODE_DIR || node->type == NODE_DIR)
            return -1;
        remove_entry(dest_dir, existing);
        free_node(existing);
    }

    remove_entry(node->parent, node);
    free(node->name);
    node->name = copy_string(name);
    node->parent = dest_dir;
    if (node->type == NODE_DIR)
        node->data.dir_ref->parent = dest_dir;   /* the directory struct keeps its own parent so it changes too */
    add_entry(dest_dir, node);
    return 0;
}
