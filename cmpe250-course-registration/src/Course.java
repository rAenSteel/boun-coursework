public class Course {

    static final String[] DAY_NAMES = {"Mon", "Tue", "Wed", "Thu", "Fri"};

    String code;
    String department;
    int capacity;
    int minGpa;        // times 100 like the student gpa
    int day;           // 0 = mon ... 4 = fri
    int start;         // minutes after midnight
    int end;
    int slot;          // day * 1440 + start, used to order the sessions in a week
    String startText;  // original texts, we print them back exactly
    String endText;
    String building;
    int buildingNode = -1;  // node number of the building in the campus map (phase 2)

    ApplicationHeap enrolled = new ApplicationHeap(true, Application.ENROLLED);   // weakest one on top
    ApplicationHeap waiting = new ApplicationHeap(false, Application.WAITING);    // strongest one on top

    Course(String code, int capacity, int minGpa, int day, int start, int end,
           String startText, String endText, String building) {
        this.code = code;
        this.capacity = capacity;
        this.minGpa = minGpa;
        this.day = day;
        this.start = start;
        this.end = end;
        this.slot = day * 1440 + start;
        this.startText = startText;
        this.endText = endText;
        this.building = building;

        // department is the leading letters of the code, cmpe205 -> cmpe
        int i = 0;
        while (i < code.length() && (code.charAt(i) < '0' || code.charAt(i) > '9')) {
            i++;
        }
        this.department = code.substring(0, i);
    }

    // true if this course should come before the other one in the occupancy report
    // bigger fill ratio first, compared with cross multiplication (no doubles), than code
    boolean comesBeforeInOccupancy(Course other) {
        long mine = (long) enrolled.size() * other.capacity;
        long theirs = (long) other.enrolled.size() * capacity;
        if (mine != theirs) {
            return mine > theirs;
        }
        return code.compareTo(other.code) < 0;
    }
}
