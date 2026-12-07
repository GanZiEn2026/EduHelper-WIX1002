package eduhelper.wix1002;

// AppContext: small helper holding data that must be shared between
// pages while the program is running (not one of the 18 spec classes).
public class AppContext {

    // A tutor registers first (name/password/contact), then takes the
    // 20-question diagnostic. The registration data waits here until the
    // test is done and the real account is created (needs 16/20 to pass).
    static class PendingRegistration {
        String id;
        String name;
        String password;
        String contact;

        PendingRegistration(String id, String name, String password, String contact) {
            this.id = id;
            this.name = name;
            this.password = password;
            this.contact = contact;
        }
    }

    static PendingRegistration pendingTutor = null;

    // The AI weakness summary of the student's last Test 1,
    // shown to the tutor during negotiation. Key = student userId.
    static String lastWeaknessStudentId = "";
    static String lastWeaknessSummary = "";
}
