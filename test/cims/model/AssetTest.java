package cims.model;

import static cims.Checks.check;
import static cims.Checks.checkRejected;

import cims.Checks;

/** Checks Asset, Server, Workstation and NetworkDevice. Run main() to execute every check. */
public class AssetTest {

    public static void main(String[] args) {
        testServer();
        testWorkstation();
        testNetworkDevice();
        testInheritedSetters();
        testUpdateDetails();
        testInvalidDataIsRejected();
        testPolymorphism();
        Checks.finish();
    }

    private static Server sampleServer() {
        return new Server("AS-001", "Mail server", "10.0.0.5", "Linux");
    }

    private static Workstation sampleWorkstation() {
        return new Workstation("AS-002", "Finance laptop", "10.0.1.20", "Sam Klein");
    }

    private static NetworkDevice sampleNetworkDevice() {
        return new NetworkDevice("AS-003", "Main firewall", "10.0.0.1", "Firewall");
    }

    private static void testServer() {
        Server server = sampleServer();
        check("server inherits id", "AS-001", server.getId());
        check("server inherits name", "Mail server", server.getName());
        check("server inherits IP address", "10.0.0.5", server.getIpAddress());
        check("server operating system", "Linux", server.getOperatingSystem());
        server.setOperatingSystem("Windows Server");
        check("setOperatingSystem", "Windows Server", server.getOperatingSystem());
    }

    private static void testWorkstation() {
        Workstation workstation = sampleWorkstation();
        check("workstation user", "Sam Klein", workstation.getAssignedUser());
        workstation.setAssignedUser("Kim Vogel");
        check("setAssignedUser", "Kim Vogel", workstation.getAssignedUser());
    }

    private static void testNetworkDevice() {
        NetworkDevice device = sampleNetworkDevice();
        check("network device type", "Firewall", device.getDeviceType());
        device.setDeviceType("Router");
        check("setDeviceType", "Router", device.getDeviceType());
    }

    private static void testInheritedSetters() {
        Server server = sampleServer();
        server.setName("  Backup server ");
        server.setIpAddress("192.168.0.255");
        check("setName removes spaces", "Backup server", server.getName());
        check("setIpAddress", "192.168.0.255", server.getIpAddress());
    }

    private static void testUpdateDetails() {
        Asset asset = new Server("AS-001", "Mail server", "10.0.0.5", "Linux");
        checkRejected("updateDetails rejects a bad address", "IP address is not valid: abc",
                () -> asset.updateDetails("New", "abc", "Windows"));
        checkRejected("updateDetails rejects an empty detail", "Operating system must not be empty",
                () -> asset.updateDetails("New", "10.0.0.6", " "));
        check("rejected updates change nothing",
                "AS-001: Mail server (10.0.0.5), Server running Linux, criticality 3", asset.toString());
        asset.updateDetails("Web server", "10.0.0.6", "Windows");
        check("updateDetails changes everything",
                "AS-001: Web server (10.0.0.6), Server running Windows, criticality 3", asset.toString());

        Asset[] assets = {asset, new Workstation("AS-002", "Laptop", "10.0.1.20", "Sam Klein"),
                new NetworkDevice("AS-003", "Firewall", "10.0.0.1", "Router")};
        String details = "";
        for (Asset each : assets) {
            details += each.getDetailName() + "=" + each.getDetail() + ";";
        }
        check("each kind has its own detail",
                "Operating system=Windows;Assigned user=Sam Klein;Device type=Router;", details);
    }

    private static void testInvalidDataIsRejected() {
        checkRejected("blank id", "ID must not be empty", () -> new Server(" ", "N", "10.0.0.1", "Linux"));
        checkRejected("null name", "Name must not be empty", () -> new Server("A", null, "10.0.0.1", "Linux"));
        checkRejected("null IP address", "IP address must not be empty", () -> new Server("A", "N", null, "Linux"));
        checkRejected("blank operating system", "Operating system must not be empty",
                () -> new Server("A", "N", "10.0.0.1", ""));
        checkRejected("blank user", "Assigned user must not be empty",
                () -> new Workstation("A", "N", "10.0.0.1", ""));
        checkRejected("blank device type", "Device type must not be empty",
                () -> new NetworkDevice("A", "N", "10.0.0.1", ""));

        String[] badAddresses = {"10.0.0", "10.0.0.1.5", "10.0.0.256", "10.0.0.x", "10.0..1", "10.0.0.-1", "10.0.0.1."};
        for (String address : badAddresses) {
            checkRejected("IP address " + address, "IP address is not valid: " + address,
                    () -> new Server("A", "N", address, "Linux"));
        }

        Server server = sampleServer();
        checkRejected("setIpAddress rejects bad address", "IP address is not valid: wrong",
                () -> server.setIpAddress("wrong"));
        check("rejected address leaves old address", "10.0.0.5", server.getIpAddress());
    }

    private static void testPolymorphism() {
        Asset[] assets = {sampleServer(), sampleWorkstation(), sampleNetworkDevice()};
        check("server weight", 3, assets[0].getCriticalityWeight());
        check("workstation weight", 1, assets[1].getCriticalityWeight());
        check("network device weight", 2, assets[2].getCriticalityWeight());
        check("server text", "AS-001: Mail server (10.0.0.5), Server running Linux, criticality 3",
                assets[0].toString());
        check("workstation text", "AS-002: Finance laptop (10.0.1.20), Workstation used by Sam Klein, criticality 1",
                assets[1].toString());
        check("network device text", "AS-003: Main firewall (10.0.0.1), Network device of type Firewall, criticality 2",
                assets[2].toString());
    }
}
