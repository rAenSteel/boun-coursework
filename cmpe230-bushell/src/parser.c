/* parser part
   turns one input line into seperate words
   double quotes keep spaces inside a word and backslash keeps the next char as it is */

#include "bushell.h"

static int is_space(char c)
{
    return c == ' ' || c == '\t';
}

/* words are written into buf one after another and words of i points to each one
   quoted of i becomes 1 if that word had a quote or a backslash
   we need that so a quoted arrow stays normal text and is not a redirect
   returns the word count or minus 1 if the line is broken like an unclosed quote */
int tokenize(const char *line, char *buf, char **words, int *quoted)
{
    int count = 0;
    int i = 0;      /* read position in line */
    int w = 0;      /* write position in buf */
    int in_quotes;

    while (1) {
        while (is_space(line[i]))
            i++;
        if (line[i] == '\0')
            break;

        words[count] = &buf[w];
        quoted[count] = 0;
        in_quotes = 0;

        while (line[i] != '\0') {
            if (line[i] == '\\') {
                if (line[i + 1] == '\0')
                    return -1;          /* nothing left to escape */
                buf[w++] = line[i + 1];
                i += 2;
                quoted[count] = 1;
            } else if (line[i] == '"') {
                /* the quote only switches quote mode it is not added to the word */
                in_quotes = !in_quotes;
                quoted[count] = 1;
                i++;
            } else if (is_space(line[i]) && !in_quotes) {
                break;                  /* word is done */
            } else {
                buf[w++] = line[i++];
            }
        }

        if (in_quotes)
            return -1;
        buf[w++] = '\0';
        count++;
    }
    return count;
}
