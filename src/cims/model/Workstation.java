package cims.model;

import cims.util.InputValidator;

/** A computer used by one employee. */
public class Workstation extends Asset {
    private String assignedUser;

    public Workstation(String id, String name, String ipAddress, String assignedUser) {
        super(id, name, ipAddress);
        this.assignedUser = InputValidator.requireText(assignedUser, "Assigned user");
    }

    public String getAssignedUser() {
        return assignedUser;
    }

    public void setAssignedUser(String assignedUser) {
        this.assignedUser = InputValidator.requireText(assignedUser, "Assigned user");
    }

    /** Lowest weight: usually only one person is affected. */
    @Override
    public int getCriticalityWeight() {
        return 1;
    }

    @Override
    public String getTypeDescription() {
        return "Workstation used by " + assignedUser;
    }

    @Override
    public String getDetailName() {
        return "Assigned user";
    }

    @Override
    public String getDetail() {
        return assignedUser;
    }

    @Override
    protected void setDetail(String value) {
        setAssignedUser(value);
    }
}
