package eduhelper.wix1002;

public class Matcher {

    // Finds all tutors matching the student's courseCode, budget, and teaching mode
    public Tutor[] findMatchingTutors(Student student, Tutor[] allTutors, int tutorCount)
            throws NoTutorFound {

        if (student == null) {
            throw new NoTutorFound("Student record cannot be null.");
        }
        if (allTutors == null || tutorCount <= 0) {
            throw new NoTutorFound("No tutors are currently registered in the system.");
        }

        String studentMode = (student.teachingMode == null || student.teachingMode.trim().isEmpty())
                ? "Online" : student.teachingMode.trim();

        // First pass: count how many tutors match courseCode, budget, and mode
        int matchCount = 0;
        for (int i = 0; i < tutorCount; i++) {
            Tutor t = allTutors[i];
            if (t != null
                    && t.courseCode.equalsIgnoreCase(student.courseCode)
                    && t.hourlyRate <= student.budget
                    && isModeCompatible(studentMode, t.teachingMode)) {
                matchCount++;
            }
        }

        if (matchCount == 0) {
            throw new NoTutorFound(
                "No tutor found for course " + student.courseCode
                + " (" + studentMode + ") within budget RM" + student.budget + "."
            );
        }

        // Second pass: copy matching tutors into an exact-size plain array
        Tutor[] matched = new Tutor[matchCount];
        int index = 0;
        for (int i = 0; i < tutorCount; i++) {
            Tutor t = allTutors[i];
            if (t != null
                    && t.courseCode.equalsIgnoreCase(student.courseCode)
                    && t.hourlyRate <= student.budget
                    && isModeCompatible(studentMode, t.teachingMode)) {
                matched[index] = t;
                index++;
            }
        }

        // Sort matched tutors: exact mode match first, then diagnosticScore, then average rating
        for (int i = 0; i < matched.length - 1; i++) {
            for (int j = 0; j < matched.length - 1 - i; j++) {
                boolean exactA = isExactModeMatch(studentMode, matched[j].teachingMode);
                boolean exactB = isExactModeMatch(studentMode, matched[j + 1].teachingMode);

                boolean swap = false;
                if (!exactA && exactB) {
                    swap = true;
                } else if (exactA == exactB) {
                    if (matched[j].diagnosticScore < matched[j + 1].diagnosticScore) {
                        swap = true;
                    } else if (matched[j].diagnosticScore == matched[j + 1].diagnosticScore
                            && matched[j].getAverageRating() < matched[j + 1].getAverageRating()) {
                        swap = true;
                    }
                }

                if (swap) {
                    Tutor temp = matched[j];
                    matched[j] = matched[j + 1];
                    matched[j + 1] = temp;
                }
            }
        }

        return matched;
    }

    private boolean isModeCompatible(String studentMode, String tutorMode) {
        String tMode = (tutorMode == null || tutorMode.trim().isEmpty()) ? "Online" : tutorMode.trim();
        if (studentMode.equalsIgnoreCase("Either") || tMode.equalsIgnoreCase("Either")) {
            return true;
        }
        return studentMode.equalsIgnoreCase(tMode);
    }

    private boolean isExactModeMatch(String studentMode, String tutorMode) {
        String tMode = (tutorMode == null || tutorMode.trim().isEmpty()) ? "Online" : tutorMode.trim();
        return studentMode.equalsIgnoreCase(tMode);
    }

    // Returns the single best-ranked tutor for the student
    public Tutor findBestTutor(Student student, Tutor[] allTutors, int tutorCount)
                               throws NoTutorFound {
        Tutor[] ranked = findMatchingTutors(student, allTutors, tutorCount);
        return ranked[0];
    }
}