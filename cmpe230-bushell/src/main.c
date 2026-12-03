/* main part
   prints the prompt reads lines and runs them
   redirect is done here by catching the output of a command first */

#include "bushell.h"

/* while capturing is 1 the out function saves text here instead of printing it */
static int capturing = 0;
static char *captured = NULL;
static size_t captured_len = 0;

/* every command prints through this so a redirect can catch the text */
void out(const char *text)
{
    size_t len = strlen(text);

    if (!capturing) {
        fputs(text, stdout);
        return;
    }
    captured = (char *) safe_realloc(captured, captured_len + len + 1);
    memcpy(captured + captured_len, text, len + 1);
    captured_len += len;
}

static void print_error(void)
{
    printf("bushell: error\n");
}

/* calls the right function for the command name */
static int run_command(int argc, char **argv)
{
    if (strcmp(argv[0], "pwd") == 0)
        return cmd_pwd(argc, argv);
    if (strcmp(argv[0], "cd") == 0)
        return cmd_cd(argc, argv);
    if (strcmp(argv[0], "ls") == 0)
        return cmd_ls(argc, argv);
    if (strcmp(argv[0], "tree") == 0)
        return cmd_tree(argc, argv);
    if (strcmp(argv[0], "cat") == 0)
        return cmd_cat(argc, argv);
    if (strcmp(argv[0], "du") == 0)
        return cmd_du(argc, argv);
    if (strcmp(argv[0], "mkdir") == 0)
        return cmd_mkdir(argc, argv);
    if (strcmp(argv[0], "touch") == 0)
        return cmd_touch(argc, argv);
    if (strcmp(argv[0], "echo") == 0)
        return cmd_echo(argc, argv);
    if (strcmp(argv[0], "ln") == 0)
        return cmd_ln(argc, argv);
    if (strcmp(argv[0], "rm") == 0)
        return cmd_rm(argc, argv);
    if (strcmp(argv[0], "cp") == 0)
        return cmd_cp(argc, argv);
    if (strcmp(argv[0], "mv") == 0)
        return cmd_mv(argc, argv);
    return -1;      /* unknown command */
}

/* finds or makes the file we redirect into and gives back its inode
   with a single arrow the old content is cleared first like a real shell */
static Inode *open_target(const char *path, int append)
{
    char name[LINE_BUF_SIZE];
    Directory *parent;
    Node *node;

    node = find_node(cwd, path, 0);
    if (node == NULL) {
        parent = find_parent(cwd, path, name);
        if (parent == NULL)
            return NULL;
        node = create_file(parent, name, "");
    } else {
        node = follow_link(node);
        if (node == NULL || node->type != NODE_FILE)
            return NULL;        /* cant write into a folder */
    }
    if (!append)
        set_content(node->data.inode, "");
    return node->data.inode;
}

/* runs one line and returns 1 if the shell should stop */
static int process_line(char *line)
{
    char buf[2 * LINE_BUF_SIZE];
    char *words[LINE_BUF_SIZE];
    int quoted[LINE_BUF_SIZE];
    int count, i, append, result;
    Inode *target;

    // Strip trailing newline if present
    line[strcspn(line, "\r\n")] = '\0';

    count = tokenize(line, buf, words, quoted);
    if (count < 0) {
        print_error();
        return 0;
    }
    if (count == 0)
        return 0;       /* empty line */

    /* exit only works when it is alone on the line */
    if (strcmp(words[0], "exit") == 0) {
        if (count == 1)
            return 1;
        print_error();
        return 0;
    }

    /* look for an arrow that was not written inside quotes */
    for (i = 0; i < count; i++) {
        if (!quoted[i] && (strcmp(words[i], ">") == 0 || strcmp(words[i], ">>") == 0))
            break;
    }

    if (i == count) {
        /* normal command with no redirect */
        if (run_command(count, words) != 0)
            print_error();
        return 0;
    }

    /* the arrow needs a command before it and exactly one file name after it */
    if (i == 0 || i != count - 2) {
        print_error();
        return 0;
    }
    append = (strcmp(words[i], ">>") == 0);
    target = open_target(words[i + 1], append);
    if (target == NULL) {
        print_error();
        return 0;
    }

    /* we hold the inode with one extra count so it stays alive
       even if the command itself deletes that file */
    target->ref_count++;
    capturing = 1;
    result = run_command(i, words);
    capturing = 0;

    if (result != 0)
        print_error();
    else if (captured != NULL)
        append_content(target, captured);

    release_inode(target);
    free(captured);
    captured = NULL;
    captured_len = 0;
    return 0;
}

int main(void)
{
    char line[LINE_BUF_SIZE];

    root = new_directory(NULL);
    cwd = root;

    while (1) {
        printf("user@boun: ");
        print_path(cwd);
        printf("$ ");
        fflush(stdout); // Flushed after printing prompt so it renders immediately

        if (!fgets(line, sizeof line, stdin))
            break;
        if (process_line(line))
            break;
    }

    /* free the whole tree so valgrind shows no leaks */
    free_directory(root);
    return 0;
}
