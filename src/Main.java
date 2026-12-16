import cims.enums.Severity;

public class Main {
    public static void main(String[] args) {
        String systemName = "Cybersecurity Incident Management System";
        System.out.println(systemName + " is starting...");
        System.out.println("Running on Java " + System.getProperty("java.version"));

        for (Severity severity : Severity.values()) {
            System.out.println(severity + " has weight " + severity.getWeight());
        }
    }
}