package cims.model;

import cims.util.InputValidator;

/** A computer that provides services to many users. */
public class Server extends Asset {
    private String operatingSystem;

    public Server(String id, String name, String ipAddress, String operatingSystem) {
        super(id, name, ipAddress);
        this.operatingSystem = InputValidator.requireText(operatingSystem, "Operating system");
    }

    public String getOperatingSystem() {
        return operatingSystem;
    }

    public void setOperatingSystem(String operatingSystem) {
        this.operatingSystem = InputValidator.requireText(operatingSystem, "Operating system");
    }

    /** Highest weight: many people depend on a server. */
    @Override
    public int getCriticalityWeight() {
        return 3;
    }

    @Override
    public String getTypeDescription() {
        return "Server running " + operatingSystem;
    }

    @Override
    public String getDetailName() {
        return "Operating system";
    }

    @Override
    public String getDetail() {
        return operatingSystem;
    }

    @Override
    protected void setDetail(String value) {
        setOperatingSystem(value);
    }
}
