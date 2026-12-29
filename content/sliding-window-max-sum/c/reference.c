#include <stdio.h>

#define MAX_SIZE 100

int max_window_sum(const int values[], int n, int k)
{
    int sum = 0;
    for (int i = 0; i < k; i++) {
        sum += values[i];
    }
    int best = sum;

    for (int i = k; i < n; i++) {
        sum = sum - values[i - k] + values[i];
        if (sum > best) {
            best = sum;
        }
    }

    return best;
}
