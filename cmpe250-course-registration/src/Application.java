// one application of a student to a course
// it keeps its score and its time for its whole life, only the state chagnes
public class Application {

    static final int DROPPED = 0;
    static final int ENROLLED = 1;
    static final int WAITING = 2;

    Student student;
    Course course;
    int score;
    int time;   // order of the application, smaller means it was made earlier
    int state;

    Application(Student student, Course course, int score, int time) {
        this.student = student;
        this.course = course;
        this.score = score;
        this.time = time;
        this.state = DROPPED;
    }

    // higher score wins, if the scores are same the earlier one wins
    boolean isStrongerThan(Application other) {
        if (score != other.score) {
            return score > other.score;
        }
        return time < other.time;
    }
}
