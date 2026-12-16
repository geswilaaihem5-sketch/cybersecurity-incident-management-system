package cims.service;

import cims.enums.IncidentCategory;
import cims.enums.IncidentStatus;
import cims.enums.Severity;
import cims.model.Analyst;
import cims.model.Asset;
import cims.model.Incident;
import cims.model.Reporter;

/** Fills the system with invented sample data, so that it is not empty at start-up. */
public final class DataSeeder {

    private DataSeeder() {
        // Only static methods, so no object is ever needed.
    }

    public static void load(IncidentService incidents, AssetService assets, PersonService people) {
        Analyst alex = people.registerAnalyst("Alex Weber", "alex.weber@example.com", "Malware");
        Analyst robin = people.registerAnalyst("Robin Maier", "robin.maier@example.com", "Network security");
        Reporter sam = people.registerReporter("Sam Klein", "sam.klein@example.com", "Finance");
        Reporter jordan = people.registerReporter("Jordan Becker", "jordan.becker@example.com", "IT operations");

        Asset mailServer = assets.registerServer("Mail server", "10.0.0.5", "Linux");
        Asset database = assets.registerServer("Customer database", "10.0.0.8", "Windows Server");
        Asset firewall = assets.registerNetworkDevice("Main firewall", "10.0.0.1", "Firewall");
        Asset laptop = assets.registerWorkstation("Finance laptop", "10.0.1.20", "Sam Klein");

        Incident email = incidents.reportIncident("Suspicious email",
                "Employee received a fake login link",
                Severity.HIGH, IncidentCategory.PHISHING, sam);
        email.addAffectedAsset(laptop);
        email.assignTo(alex);
        email.changeStatus(IncidentStatus.IN_PROGRESS);
        email.addLog(alex.getFullName(), "Sender blocked on the mail server");

        Incident port = incidents.reportIncident("Open database port",
                "The customer database can be reached from the internet",
                Severity.CRITICAL, IncidentCategory.MISCONFIGURATION, jordan);
        port.addAffectedAsset(database);

        Incident virus = incidents.reportIncident("Virus found on laptop",
                "The virus scanner reported an infected file",
                Severity.MEDIUM, IncidentCategory.MALWARE, sam);
        virus.addAffectedAsset(laptop);
        virus.assignTo(alex);
        virus.changeStatus(IncidentStatus.IN_PROGRESS);
        virus.addLog(alex.getFullName(), "Infected file removed, full scan finished without findings");
        virus.changeStatus(IncidentStatus.RESOLVED);

        Incident logins = incidents.reportIncident("Many failed logins",
                "Hundreds of failed logins to one mailbox during the night",
                Severity.MEDIUM, IncidentCategory.UNAUTHORIZED_ACCESS, jordan);
        logins.addAffectedAsset(mailServer);
        logins.assignTo(robin);
        logins.changeStatus(IncidentStatus.IN_PROGRESS);

        Incident overload = incidents.reportIncident("Firewall overloaded",
                "Unusually many requests from a few addresses",
                Severity.HIGH, IncidentCategory.DENIAL_OF_SERVICE, jordan);
        overload.addAffectedAsset(firewall);
        overload.assignTo(robin);

        Incident usbStick = incidents.reportIncident("Lost USB stick",
                "The stick was encrypted and has been found again",
                Severity.LOW, IncidentCategory.DATA_BREACH, sam);
        usbStick.assignTo(alex);
        usbStick.changeStatus(IncidentStatus.IN_PROGRESS);
        usbStick.changeStatus(IncidentStatus.RESOLVED);
        usbStick.changeStatus(IncidentStatus.CLOSED);
    }
}
