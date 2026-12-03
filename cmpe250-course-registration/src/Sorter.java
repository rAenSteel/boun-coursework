// merge sort from the sorting lecture, used for every report and roster
// we cant use a comparator so there is one version for each type we sort
// merge sort is stable and always o(n log n), thats why we picked it
public class Sorter {

    // ---------------- applications, strongest first

    static void sortApplications(Application[] a) {
        if (a.length < 2) {
            return;
        }
        Application[] tmp = new Application[a.length];
        mergeSort(a, tmp, 0, a.length - 1);
    }

    private static void mergeSort(Application[] a, Application[] tmp, int left, int right) {
        if (left < right) {
            int center = (left + right) / 2;
            mergeSort(a, tmp, left, center);
            mergeSort(a, tmp, center + 1, right);
            merge(a, tmp, left, center + 1, right);
        }
    }

    private static void merge(Application[] a, Application[] tmp, int leftPos, int rightPos, int rightEnd) {
        int leftEnd = rightPos - 1;
        int tmpPos = leftPos;
        int numElements = rightEnd - leftPos + 1;
        while (leftPos <= leftEnd && rightPos <= rightEnd) {
            // right one goes first only if it is really stronger, so equal ones keep their order
            if (a[rightPos].isStrongerThan(a[leftPos])) {
                tmp[tmpPos++] = a[rightPos++];
            } else {
                tmp[tmpPos++] = a[leftPos++];
            }
        }
        while (leftPos <= leftEnd) {
            tmp[tmpPos++] = a[leftPos++];
        }
        while (rightPos <= rightEnd) {
            tmp[tmpPos++] = a[rightPos++];
        }
        for (int i = 0; i < numElements; i++, rightEnd--) {
            a[rightEnd] = tmp[rightEnd];
        }
    }

    // ---------------- courses, for the occupancy report

    static void sortCourses(Course[] a) {
        if (a.length < 2) {
            return;
        }
        Course[] tmp = new Course[a.length];
        mergeSort(a, tmp, 0, a.length - 1);
    }

    private static void mergeSort(Course[] a, Course[] tmp, int left, int right) {
        if (left < right) {
            int center = (left + right) / 2;
            mergeSort(a, tmp, left, center);
            mergeSort(a, tmp, center + 1, right);
            merge(a, tmp, left, center + 1, right);
        }
    }

    private static void merge(Course[] a, Course[] tmp, int leftPos, int rightPos, int rightEnd) {
        int leftEnd = rightPos - 1;
        int tmpPos = leftPos;
        int numElements = rightEnd - leftPos + 1;
        while (leftPos <= leftEnd && rightPos <= rightEnd) {
            if (a[rightPos].comesBeforeInOccupancy(a[leftPos])) {
                tmp[tmpPos++] = a[rightPos++];
            } else {
                tmp[tmpPos++] = a[leftPos++];
            }
        }
        while (leftPos <= leftEnd) {
            tmp[tmpPos++] = a[leftPos++];
        }
        while (rightPos <= rightEnd) {
            tmp[tmpPos++] = a[rightPos++];
        }
        for (int i = 0; i < numElements; i++, rightEnd--) {
            a[rightEnd] = tmp[rightEnd];
        }
    }

    // ---------------- students, by id (same order as string compareto)

    static void sortStudents(Student[] a) {
        if (a.length < 2) {
            return;
        }
        Student[] tmp = new Student[a.length];
        mergeSort(a, tmp, 0, a.length - 1);
    }

    private static void mergeSort(Student[] a, Student[] tmp, int left, int right) {
        if (left < right) {
            int center = (left + right) / 2;
            mergeSort(a, tmp, left, center);
            mergeSort(a, tmp, center + 1, right);
            merge(a, tmp, left, center + 1, right);
        }
    }

    private static void merge(Student[] a, Student[] tmp, int leftPos, int rightPos, int rightEnd) {
        int leftEnd = rightPos - 1;
        int tmpPos = leftPos;
        int numElements = rightEnd - leftPos + 1;
        while (leftPos <= leftEnd && rightPos <= rightEnd) {
            if (a[rightPos].id.compareTo(a[leftPos].id) < 0) {
                tmp[tmpPos++] = a[rightPos++];
            } else {
                tmp[tmpPos++] = a[leftPos++];
            }
        }
        while (leftPos <= leftEnd) {
            tmp[tmpPos++] = a[leftPos++];
        }
        while (rightPos <= rightEnd) {
            tmp[tmpPos++] = a[rightPos++];
        }
        for (int i = 0; i < numElements; i++, rightEnd--) {
            a[rightEnd] = tmp[rightEnd];
        }
    }

    // merge step only: two sorted student arrays -> one new sorted array
    // the report uses it so old students are not sorted again every time
    static Student[] mergeSorted(Student[] first, int firstCount, Student[] second, int secondCount) {
        Student[] result = new Student[firstCount + secondCount];
        int i = 0;
        int j = 0;
        int k = 0;
        while (i < firstCount && j < secondCount) {
            if (second[j].id.compareTo(first[i].id) < 0) {
                result[k++] = second[j++];
            } else {
                result[k++] = first[i++];
            }
        }
        while (i < firstCount) {
            result[k++] = first[i++];
        }
        while (j < secondCount) {
            result[k++] = second[j++];
        }
        return result;
    }
}
