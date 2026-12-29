#include <stdio.h>
#include <string.h>

#define MAX_LENGTH 100

int lcs_length(const char a[], const char b[], int table[][MAX_LENGTH + 1])
{
    int m = (int)strlen(a);
    int n = (int)strlen(b);

    for (int i = 0; i <= m; i++) {
        table[i][0] = 0;
    }
    for (int j = 0; j <= n; j++) {
        table[0][j] = 0;
    }

    for (int i = 1; i <= m; i++) {
        for (int j = 1; j <= n; j++) {
            if (a[i - 1] == b[j - 1]) {
                table[i][j] = table[i - 1][j - 1] + 1;
            } else {
                int best = table[i - 1][j];
                if (table[i][j - 1] > best) {
                    best = table[i][j - 1];
                }
                table[i][j] = best;
            }
        }
    }

    return table[m][n];
}
