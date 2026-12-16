package cims.model;

import cims.util.InputValidator;

/** Equipment that connects other devices, such as a router or firewall. */
public class NetworkDevice extends Asset {
    private String deviceType;

    public NetworkDevice(String id, String name, String ipAddress, String deviceType) {
        super(id, name, ipAddress);
        this.deviceType = InputValidator.requireText(deviceType, "Device type");
    }

    public String getDeviceType() {
        return deviceType;
    }

    public void setDeviceType(String deviceType) {
        this.deviceType = InputValidator.requireText(deviceType, "Device type");
    }

    /** Middle weight: a failure can cut off part of the network. */
    @Override
    public int getCriticalityWeight() {
        return 2;
    }

    @Override
    public String getTypeDescription() {
        return "Network device of type " + deviceType;
    }

    @Override
    public String getDetailName() {
        return "Device type";
    }

    @Override
    public String getDetail() {
        return deviceType;
    }

    @Override
    protected void setDetail(String value) {
        setDeviceType(value);
    }
}
