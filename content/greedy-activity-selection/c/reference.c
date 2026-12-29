#include <stdio.h>
#include <stdlib.h>

#define MAX_ACTIVITIES 100

typedef struct {
    int id;
    int start;
    int end;
} Activity;

static int compare_activities(const void *left, const void *right)
{
    const Activity *a = left;
    const Activity *b = right;

    if (a->end != b->end) return (a->end > b->end) - (a->end < b->end);
    if (a->start != b->start) return (a->start > b->start) - (a->start < b->start);
    return a->id - b->id;
}

int select_activities(Activity activities[], int n, int selected[])
{
    qsort(activities, n, sizeof(Activity), compare_activities);
    int count = 0;
    int last_end = 0;

    for (int i = 0; i < n; i++) {
        if (count == 0 || activities[i].start >= last_end) {
            selected[count++] = activities[i].id;
            last_end = activities[i].end;
        }
    }

    return count;
}
