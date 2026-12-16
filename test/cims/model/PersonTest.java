package cims.model;

import static cims.Checks.check;
import static cims.Checks.checkRejected;

import cims.Checks;

/** Checks Person, Analyst and Reporter. Run main() to execute every check. */
public class PersonTest {

    public static void main(String[] args) {
        testAnalyst();
        testReporter();
        testInheritedSetters();
        testUpdateDetails();
        testInvalidDataIsRejected();
        testPolymorphism();
        Checks.finish();
    }

    private static Analyst sampleAnalyst() {
        return new Analyst("AN-001", "Alex Weber", "alex.weber@example.com", "Malware");
    }

    private static Reporter sampleReporter() {
        return new Reporter("RE-001", "Sam Klein", "sam.klein@example.com", "Finance");
    }

    private static void testAnalyst() {
        Analyst analyst = sampleAnalyst();
        check("analyst inherits id", "AN-001", analyst.getId());
        check("analyst inherits name", "Alex Weber", analyst.getFullName());
        check("analyst inherits email", "alex.weber@example.com", analyst.getEmail());
        check("analyst specialisation", "Malware", analyst.getSpecialisation());
        analyst.setSpecialisation("Phishing");
        check("setSpecialisation", "Phishing", analyst.getSpecialisation());
        check("role follows specialisation", "Security analyst specialising in Phishing", analyst.getRoleDescription());
    }

    private static void testReporter() {
        Reporter reporter = sampleReporter();
        check("reporter inherits id", "RE-001", reporter.getId());
        check("reporter department", "Finance", reporter.getDepartment());
        reporter.setDepartment("Sales");
        check("setDepartment", "Sales", reporter.getDepartment());
        check("role follows department", "Incident reporter from Sales", reporter.getRoleDescription());
    }

    private static void testInheritedSetters() {
        Analyst analyst = sampleAnalyst();
        analyst.setFullName("  Alex Braun ");
        analyst.setEmail("alex.braun@example.com");
        check("setFullName removes spaces", "Alex Braun", analyst.getFullName());
        check("setEmail", "alex.braun@example.com", analyst.getEmail());
    }

    private static void testUpdateDetails() {
        Person analyst = new Analyst("AN-001", "Alex Weber", "alex.weber@example.com", "Malware");
        Person reporter = new Reporter("RE-001", "Sam Klein", "sam.klein@example.com", "Finance");
        checkRejected("updateDetails rejects a bad email", "Email is not valid: wrong",
                () -> analyst.updateDetails("New", "wrong", "Cloud"));
        checkRejected("updateDetails rejects an empty detail", "Specialisation must not be empty",
                () -> analyst.updateDetails("New", "new@example.com", ""));
        check("rejected updates keep name and email", "Alex Weber alex.weber@example.com",
                analyst.getFullName() + " " + analyst.getEmail());
        analyst.updateDetails("Alex Braun", "alex.braun@example.com", "Cloud");
        check("updateDetails changes everything",
                "AN-001: Alex Braun <alex.braun@example.com>, Security analyst specialising in Cloud",
                analyst.toString());
        reporter.updateDetails("Sam Klein", "sam.klein@example.com", "Sales");
        check("detail of a reporter", "Department=Sales", reporter.getDetailName() + "=" + reporter.getDetail());
    }

    private static void testInvalidDataIsRejected() {
        checkRejected("blank id", "ID must not be empty",
                () -> new Analyst(" ", "Alex Weber", "a@example.com", "Malware"));
        checkRejected("null name", "Full name must not be empty",
                () -> new Reporter("RE-1", null, "a@example.com", "Finance"));
        checkRejected("null email", "Email must not be empty",
                () -> new Reporter("RE-1", "Sam Klein", null, "Finance"));
        checkRejected("email without @", "Email is not valid: sam.example.com",
                () -> new Reporter("RE-1", "Sam Klein", "sam.example.com", "Finance"));
        checkRejected("email without ending", "Email is not valid: sam@example",
                () -> new Reporter("RE-1", "Sam Klein", "sam@example", "Finance"));
        checkRejected("blank specialisation", "Specialisation must not be empty",
                () -> new Analyst("AN-1", "Alex Weber", "a@example.com", ""));
        checkRejected("blank department", "Department must not be empty",
                () -> new Reporter("RE-1", "Sam Klein", "a@example.com", ""));

        Analyst analyst = sampleAnalyst();
        checkRejected("setEmail rejects bad email", "Email is not valid: wrong", () -> analyst.setEmail("wrong"));
        check("rejected email leaves old email", "alex.weber@example.com", analyst.getEmail());
    }

    private static void testPolymorphism() {
        Person[] people = {sampleAnalyst(), sampleReporter()};
        check("Person variable runs Analyst version", "Security analyst specialising in Malware",
                people[0].getRoleDescription());
        check("Person variable runs Reporter version", "Incident reporter from Finance",
                people[1].getRoleDescription());
        check("shared toString uses Analyst role",
                "AN-001: Alex Weber <alex.weber@example.com>, Security analyst specialising in Malware",
                people[0].toString());
        check("shared toString uses Reporter role",
                "RE-001: Sam Klein <sam.klein@example.com>, Incident reporter from Finance",
                people[1].toString());
    }
}
