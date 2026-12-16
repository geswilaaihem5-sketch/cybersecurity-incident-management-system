package cims.model;

import cims.util.InputValidator;

/** A piece of IT equipment that can be affected by incidents. */
public abstract class Asset implements Identifiable {
    private final String id;
    private String name;
    private String ipAddress;

    protected Asset(String id, String name, String ipAddress) {
        this.id = InputValidator.requireText(id, "ID");
        this.name = InputValidator.requireText(name, "Name");
        this.ipAddress = InputValidator.requireIpAddress(ipAddress);
    }

    /** Returns how important this kind of asset is, from 1 (low) to 3 (high). */
    public abstract int getCriticalityWeight();

    /** Describes what kind of asset this is. */
    public abstract String getTypeDescription();

    /** Returns the name of the attribute that only this kind of asset has, for example "Operating system". */
    public abstract String getDetailName();

    /** Returns the value of that attribute. */
    public abstract String getDetail();

    /** Changes the value of that attribute, or throws if it is empty. */
    protected abstract void setDetail(String value);

    @Override
    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = InputValidator.requireText(name, "Name");
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public void setIpAddress(String ipAddress) {
        this.ipAddress = InputValidator.requireIpAddress(ipAddress);
    }

    /** Changes all editable details at once. If any value is invalid, nothing is changed. */
    public void updateDetails(String name, String ipAddress, String detail) {
        String newName = InputValidator.requireText(name, "Name");
        String newIpAddress = InputValidator.requireIpAddress(ipAddress);
        setDetail(detail);
        this.name = newName;
        this.ipAddress = newIpAddress;
    }

    @Override
    public String toString() {
        return id + ": " + name + " (" + ipAddress + "), " + getTypeDescription()
                + ", criticality " + getCriticalityWeight();
    }
}
