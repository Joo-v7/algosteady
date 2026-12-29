MAX_ACTIVITIES = 100


class Activity:
    def __init__(self, id: int, start: int, end: int):
        self.id = id
        self.start = start
        self.end = end


def select_activities(activities: list[Activity], n: int, selected: list[int]) -> int:
    activities.sort(key=lambda activity: (activity.end, activity.start, activity.id))
    count = 0
    last_end = 0

    for activity in activities:
        if count == 0 or activity.start >= last_end:
            selected[count] = activity.id
            count += 1
            last_end = activity.end

    return count
