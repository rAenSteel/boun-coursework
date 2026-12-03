import java.util.ArrayList;

public class Student {

    String id;
    String name;
    String surname;
    String department;
    int year;
    int gpa;   // gpa times 100, so 3.50 is kept as 350

    // active schedule (enrolled and waiting courses together)
    // always kept sorted by day and then start time. there is no overlap inside it
    // so the order is also the chronologcal order we print
    ArrayList<Application> schedule = new ArrayList<>();

    Student(String id, String name, String surname, String department, int year, int gpa) {
        this.id = id;
        this.name = name;
        this.surname = surname;
        this.department = department;
        this.year = year;
        this.gpa = gpa;
    }

    // first index in the schedule whose session doesnt start before the given slot
    int findPosition(int slot) {
        int pos = 0;
        while (pos < schedule.size() && schedule.get(pos).course.slot < slot) {
            pos++;
        }
        return pos;
    }

    // index of the application to course c, -1 if the student has no application to it
    int indexOf(Course c) {
        int pos = findPosition(c.slot);
        if (pos < schedule.size() && schedule.get(pos).course == c) {
            return pos;
        }
        return -1;
    }
}
