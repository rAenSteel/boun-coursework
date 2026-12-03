import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;

// cmpe250 project 2 - course registration system
// phase 1 args: 1 <input> <output>
// phase 2 args: 2 <graph> <input> <output>
public class Main {

    static int phase;
    static CampusMap campus;   // only phase 2 has a map

    static NameTable studentIndex = new NameTable(4096);
    static NameTable courseIndex = new NameTable(1024);
    static NameTable departmentIndex = new NameTable(64);
    static ArrayList<String> departmentNames = new ArrayList<>();
    static ArrayList<Student> students = new ArrayList<>();
    static ArrayList<Course> courses = new ArrayList<>();

    static int applicationCounter = 0;   // every new application gets the next number as its time

    // students sorted by id for the report. we remember the sorted part and next time
    // only the students added after it are sorted and merged in
    static Student[] sortedStudents = new Student[0];
    static int sortedCount = 0;

    // output is collected here and writen to the file in big pieces
    static StringBuilder out = new StringBuilder(1 << 17);
    static BufferedWriter writer;

    public static void main(String[] args) throws IOException {
        if (args.length < 3 || (args[0].equals("2") && args.length < 4)) {
            System.err.println("usage: java Main 1 <input> <output>  |  java Main 2 <graph> <input> <output>");
            return;
        }
        phase = Integer.parseInt(args[0]);
        String inputFile;
        String outputFile;
        if (phase == 2) {
            campus = new CampusMap(args[1]);
            inputFile = args[2];
            outputFile = args[3];
        } else {
            inputFile = args[1];
            outputFile = args[2];
        }

        BufferedReader reader = new BufferedReader(new FileReader(inputFile), 1 << 16);
        writer = new BufferedWriter(new FileWriter(outputFile), 1 << 16);

        String[] words = new String[9];
        String line;
        while ((line = reader.readLine()) != null) {
            int count = splitLine(line, words);
            if (count == 0) {
                continue;   // empty line, nothing to do
            }
            runCommand(words, count);
            flushIfBig();
        }
        writer.write(out.toString());
        reader.close();
        writer.close();
    }

    // splits the line on spaces. words go into the array, returns the number of words
    // (if there are more words than the array can hold they are only counted)
    static int splitLine(String line, String[] words) {
        int count = 0;
        int i = 0;
        int n = line.length();
        while (i < n) {
            while (i < n && line.charAt(i) <= ' ') {
                i++;
            }
            if (i == n) {
                break;
            }
            int begin = i;
            while (i < n && line.charAt(i) > ' ') {
                i++;
            }
            if (count < words.length) {
                words[count] = line.substring(begin, i);
            }
            count++;
        }
        return count;
    }

    // writes the collected output when it gets big, so memory stays small
    static void flushIfBig() throws IOException {
        if (out.length() > (1 << 16)) {
            writer.write(out.toString());
            out.setLength(0);
        }
    }

    // calls the right method for the command, wrong command or wrong word count -> error
    static void runCommand(String[] w, int count) throws IOException {
        switch (w[0]) {
            case "AddStudent":
                if (count == 7) {
                    addStudent(w[1], w[2], w[3], w[4], w[5], w[6]);
                    return;
                }
                break;
            case "AddCourse":
                if (count == 8) {
                    addCourse(w[1], w[2], w[3], w[4], w[5], w[6], w[7]);
                    return;
                }
                break;
            case "Apply":
                if (count == 3) {
                    apply(w[1], w[2]);
                    return;
                }
                break;
            case "Drop":
                if (count == 3) {
                    drop(w[1], w[2]);
                    return;
                }
                break;
            case "GetRegistrationStatus":
                if (count == 3) {
                    getRegistrationStatus(w[1], w[2]);
                    return;
                }
                break;
            case "GetStudent":
                if (count == 2) {
                    getStudent(w[1]);
                    return;
                }
                break;
            case "GetCourse":
                if (count == 2) {
                    getCourse(w[1]);
                    return;
                }
                break;
            case "CourseOccupancy":
                if (count == 1) {
                    courseOccupancy();
                    return;
                }
                break;
            case "StudentRegistration":
                if (count == 1) {
                    studentRegistration();
                    return;
                }
                break;
            case "Route":
                if (count == 3) {
                    route(w[1], w[2]);
                    return;
                }
                break;
            default:
                break;
        }
        out.append("ERROR\n");
    }

    // ------------------------------------------------------------------ setup commands

    // adds a new student, the same id twice is not allowed
    static void addStudent(String id, String name, String surname, String department,
                           String yearText, String gpaText) {
        if (studentIndex.get(id) != -1) {
            out.append("Student ").append(id).append(" already exists.\n");
            return;
        }
        int year = parseNumber(yearText);
        int gpa = parseGpa(gpaText);
        if (year < 0 || gpa < 0) {
            out.append("ERROR\n");
            return;
        }
        studentIndex.put(id, students.size());
        students.add(new Student(id, name, surname, sharedDepartment(department), year, gpa));
        out.append("Student ").append(name).append(' ').append(surname)
           .append(" (").append(id).append(") added.\n");
    }

    // adds a new course. in phase 2 we also find the node of its bulding
    static void addCourse(String code, String capacityText, String minGpaText, String dayText,
                          String startText, String endText, String building) {
        if (courseIndex.get(code) != -1) {
            out.append("Course ").append(code).append(" already exists.\n");
            return;
        }
        int capacity = parseNumber(capacityText);
        int minGpa = parseGpa(minGpaText);
        int day = dayIndex(dayText);
        int start = parseTime(startText);
        int end = parseTime(endText);
        if (capacity <= 0 || minGpa < 0 || day < 0 || start < 0 || end <= start) {
            out.append("ERROR\n");
            return;
        }
        Course c = new Course(code, capacity, minGpa, day, start, end, startText, endText, building);
        if (phase == 2) {
            c.buildingNode = campus.nodeNumber(building);
            if (c.buildingNode != -1) {
                campus.markBuilding(c.buildingNode);
            }
        }
        courseIndex.put(code, courses.size());
        courses.add(c);
        out.append("Course ").append(code).append(" added.\n");
    }

    // ------------------------------------------------------------------ registration commands

    // student applies to a course. checks are done in the order of the description
    // and the first failing one rejects the application
    static void apply(String studentId, String courseCode) {
        Student s = findStudent(studentId);
        Course c = findCourse(courseCode);
        if (s == null || c == null) {
            out.append("ERROR\n");
            return;
        }
        ArrayList<Application> schedule = s.schedule;
        int pos = s.findPosition(c.slot);   // where c would go in the sorted schedule

        // 1) already enrolled in or waiting for c
        if (pos < schedule.size() && schedule.get(pos).course == c) {
            reject(s, c, "already applied.");
            return;
        }
        // 2) gpa
        if (s.gpa < c.minGpa) {
            reject(s, c, "insufficient GPA.");
            return;
        }
        // 3) time conflict. the schedule has no overlaps so only the session right
        //    before c and the one right after c on the same day can conflict with it
        Application before = null;
        Application after = null;
        if (pos > 0 && schedule.get(pos - 1).course.day == c.day) {
            before = schedule.get(pos - 1);
        }
        if (pos < schedule.size() && schedule.get(pos).course.day == c.day) {
            after = schedule.get(pos);
        }
        if (before != null && before.course.end > c.start) {
            reject(s, c, "time conflict with " + before.course.code + ".");
            return;
        }
        if (after != null && c.end > after.course.start) {
            reject(s, c, "time conflict with " + after.course.code + ".");
            return;
        }
        // 4) phase 2 only: can the student walk to c and from c in the breaks
        if (phase == 2) {
            if (before != null && walkTime(c, before.course) > c.start - before.course.end) {
                reject(s, c, "cannot reach on time.");
                return;
            }
            if (after != null && walkTime(c, after.course) > after.course.start - c.end) {
                reject(s, c, "cannot reach on time.");
                return;
            }
        }

        // eligible. score = 325 * m + 125 * y + g, computed only once here
        int sameDepartment = s.department.equals(c.department) ? 1 : 0;
        int score = 325 * sameDepartment + 125 * s.year + s.gpa;
        Application app = new Application(s, c, score, ++applicationCounter);

        if (c.enrolled.size() < c.capacity) {
            app.state = Application.ENROLLED;
            c.enrolled.insert(app);
            out.append(s.id).append(" enrolled in ").append(c.code).append(".\n");
        } else {
            Application weakest = c.enrolled.peek();
            if (app.isStrongerThan(weakest)) {
                // weakest one loses the seat and goes to the waiting list
                c.enrolled.poll();
                weakest.state = Application.WAITING;
                c.waiting.insert(weakest);
                app.state = Application.ENROLLED;
                c.enrolled.insert(app);
                out.append(s.id).append(" enrolled in ").append(c.code).append(", ")
                   .append(weakest.student.id).append(" moved to waiting list.\n");
            } else {
                app.state = Application.WAITING;
                c.waiting.insert(app);
                out.append(s.id).append(" added to waiting list of ").append(c.code).append(".\n");
            }
        }
        // waiting courses take their place in the schedule too
        schedule.add(pos, app);
    }

    // prints one rejection line
    static void reject(Student s, Course c, String reason) {
        out.append(s.id).append(" rejected from ").append(c.code).append(": ").append(reason).append('\n');
    }

    // walking time from the building of course a to the building of course b
    static int walkTime(Course a, Course b) {
        if (a.building.equals(b.building)) {
            return 0;
        }
        return campus.distance(a.buildingNode, b.buildingNode);
    }

    // removes the application, if a seat becomes free the strongest waiting one takes it
    static void drop(String studentId, String courseCode) {
        Student s = findStudent(studentId);
        Course c = findCourse(courseCode);
        if (s == null || c == null) {
            out.append("ERROR\n");
            return;
        }
        int index = s.indexOf(c);
        if (index == -1) {
            out.append(s.id).append(" is not registered or waiting for ").append(c.code).append(".\n");
            return;
        }
        Application app = s.schedule.remove(index);
        if (app.state == Application.ENROLLED) {
            app.state = Application.DROPPED;
            c.enrolled.markRemoved();
            // the free seat goes to the strongest waiting student, if there is one
            Application next = c.waiting.poll();
            if (next != null) {
                next.state = Application.ENROLLED;
                c.enrolled.insert(next);
                out.append(s.id).append(" dropped ").append(c.code).append(", ")
                   .append(next.student.id).append(" promoted from waiting list.\n");
            } else {
                out.append(s.id).append(" dropped ").append(c.code).append(".\n");
            }
        } else {
            app.state = Application.DROPPED;
            c.waiting.markRemoved();
            out.append(s.id).append(" removed from waiting list of ").append(c.code).append(".\n");
        }
    }

    // ------------------------------------------------------------------ query commands

    // state of one student for one course. the description says error only for a
    // missing course, a student that doesnt exist simply has no application
    static void getRegistrationStatus(String studentId, String courseCode) {
        Course c = findCourse(courseCode);
        if (c == null) {
            out.append("ERROR\n");
            return;
        }
        Student s = findStudent(studentId);
        int index = s == null ? -1 : s.indexOf(c);
        if (index == -1) {
            out.append(studentId).append(" has no application for ").append(c.code).append(".\n");
        } else if (s.schedule.get(index).state == Application.ENROLLED) {
            out.append(s.id).append(" is enrolled in ").append(c.code).append(".\n");
        } else {
            out.append(s.id).append(" is on the waiting list of ").append(c.code).append(".\n");
        }
    }

    // prints the active schedule of the student
    static void getStudent(String studentId) {
        Student s = findStudent(studentId);
        if (s == null) {
            out.append("ERROR\n");
            return;
        }
        out.append("Schedule of ").append(s.id).append(" (").append(s.name).append(' ')
           .append(s.surname).append("):");
        if (s.schedule.isEmpty()) {
            out.append(" empty.\n");
            return;
        }
        out.append('\n');
        // schedule is already in chronological order
        for (int i = 0; i < s.schedule.size(); i++) {
            Application a = s.schedule.get(i);
            Course c = a.course;
            out.append("- ").append(c.code).append(" (").append(Course.DAY_NAMES[c.day]).append(' ')
               .append(c.startText).append('-').append(c.endText).append(", ").append(c.building)
               .append("): ").append(statusText(a)).append('\n');
        }
    }

    // roster of the course, enrolled and waiting lists both strongest first
    static void getCourse(String courseCode) {
        Course c = findCourse(courseCode);
        if (c == null) {
            out.append("ERROR\n");
            return;
        }
        out.append("Roster for ").append(c.code).append(" (").append(c.enrolled.size()).append('/')
           .append(c.capacity).append("):\n");
        appendRoster("Enrolled: ", c.enrolled);
        appendRoster("Waiting: ", c.waiting);
    }

    // heap order is not sorted order, so we copy the list and sort it (strongest first)
    static void appendRoster(String title, ApplicationHeap heap) {
        out.append(title);
        Application[] list = heap.liveEntries();
        if (list.length == 0) {
            out.append("none\n");
            return;
        }
        Sorter.sortApplications(list);
        for (int i = 0; i < list.length; i++) {
            if (i > 0) {
                out.append(", ");
            }
            out.append(list[i].student.id).append(" (").append(list[i].score).append(')');
        }
        out.append('\n');
    }

    // shortest walking time between two nodes, only phase 2 has the map
    static void route(String nodeA, String nodeB) {
        if (phase != 2) {
            out.append("ERROR\n");
            return;
        }
        int time = campus.distance(campus.nodeNumber(nodeA), campus.nodeNumber(nodeB));
        if (time == CampusMap.INF) {
            out.append("Cannot reach ").append(nodeB).append(" from ").append(nodeA).append(".\n");
        } else {
            out.append("Shortest walk from ").append(nodeA).append(" to ").append(nodeB)
               .append(" is ").append(time).append(" minutes.\n");
        }
    }

    // ------------------------------------------------------------------ report commands

    // all courses, bigger fill ratio first and ties by code
    static void courseOccupancy() throws IOException {
        Course[] list = new Course[courses.size()];
        for (int i = 0; i < list.length; i++) {
            list[i] = courses.get(i);
        }
        Sorter.sortCourses(list);
        out.append("Course occupancy:\n");
        for (int i = 0; i < list.length; i++) {
            Course c = list[i];
            out.append("- ").append(c.code).append(": ").append(c.enrolled.size()).append('/')
               .append(c.capacity).append(" (waiting: ").append(c.waiting.size()).append(")\n");
            flushIfBig();
        }
    }

    // every student by id together with the schedule
    static void studentRegistration() throws IOException {
        int total = students.size();
        if (sortedCount < total) {
            // students are never removed, so only the new ones need sortnig
            int newCount = total - sortedCount;
            Student[] newOnes = new Student[newCount];
            for (int i = 0; i < newCount; i++) {
                newOnes[i] = students.get(sortedCount + i);
            }
            Sorter.sortStudents(newOnes);
            sortedStudents = Sorter.mergeSorted(sortedStudents, sortedCount, newOnes, newCount);
            sortedCount = total;
        }
        out.append("Student registrations:\n");
        for (int i = 0; i < sortedCount; i++) {
            Student s = sortedStudents[i];
            out.append("- ").append(s.id).append(": ");
            if (s.schedule.isEmpty()) {
                out.append("none");
            }
            for (int j = 0; j < s.schedule.size(); j++) {
                Application a = s.schedule.get(j);
                if (j > 0) {
                    out.append(", ");
                }
                out.append(a.course.code).append(" (").append(statusText(a)).append(')');
            }
            out.append('\n');
            flushIfBig();
        }
    }

    // ------------------------------------------------------------------ helpers

    // enrolled or waiting, the text we print
    static String statusText(Application a) {
        return a.state == Application.ENROLLED ? "ENROLLED" : "WAITING";
    }

    // there are only a few departments, so all students of a department share one
    // string object instead of keeping a copy each (saves memory with many students)
    static String sharedDepartment(String name) {
        int index = departmentIndex.get(name);
        if (index == -1) {
            index = departmentNames.size();
            departmentIndex.put(name, index);
            departmentNames.add(name);
        }
        return departmentNames.get(index);
    }

    // null if there is no such student
    static Student findStudent(String id) {
        int index = studentIndex.get(id);
        return index == -1 ? null : students.get(index);
    }

    // null if there is no such course
    static Course findCourse(String code) {
        int index = courseIndex.get(code);
        return index == -1 ? null : courses.get(index);
    }

    // non negative integer, -1 if the text is not a number
    static int parseNumber(String text) {
        if (text.length() == 0 || text.length() > 9) {
            return -1;
        }
        int value = 0;
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (ch < '0' || ch > '9') {
                return -1;
            }
            value = value * 10 + (ch - '0');
        }
        return value;
    }

    // "3.50" -> 350. we keep gpa as an int so there is no floating point trouble
    static int parseGpa(String text) {
        int dot = text.indexOf('.');
        if (dot == -1) {
            int whole = parseNumber(text);
            return whole < 0 ? -1 : whole * 100;
        }
        int whole = parseNumber(text.substring(0, dot));
        String fractionText = text.substring(dot + 1);
        if (whole < 0 || fractionText.length() == 0 || fractionText.length() > 2) {
            return -1;
        }
        int fraction = parseNumber(fractionText);
        if (fraction < 0) {
            return -1;
        }
        if (fractionText.length() == 1) {
            fraction *= 10;   // "3.5" means 3.50
        }
        return whole * 100 + fraction;
    }

    // "10:30" -> 630 (minutes after midnight)
    static int parseTime(String text) {
        int colon = text.indexOf(':');
        if (colon == -1) {
            return -1;
        }
        int hours = parseNumber(text.substring(0, colon));
        int mins = parseNumber(text.substring(colon + 1));
        if (hours < 0 || mins < 0 || mins > 59) {
            return -1;
        }
        return hours * 60 + mins;
    }

    // mon -> 0 ... fri -> 4, -1 for anything else
    static int dayIndex(String text) {
        for (int i = 0; i < Course.DAY_NAMES.length; i++) {
            if (Course.DAY_NAMES[i].equals(text)) {
                return i;
            }
        }
        return -1;
    }
}
