package cims.model;

import cims.util.InputValidator;

/** An employee who reports incidents. */
public class Reporter extends Person {
    private String department;

    public Reporter(String id, String fullName, String email, String department) {
        super(id, fullName, email);
        this.department = InputValidator.requireText(department, "Department");
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = InputValidator.requireText(department, "Department");
    }

    @Override
    public String getRoleDescription() {
        return "Incident reporter from " + department;
    }

    @Override
    public String getDetailName() {
        return "Department";
    }

    @Override
    public String getDetail() {
        return department;
    }

    @Override
    protected void setDetail(String value) {
        setDepartment(value);
    }
}
