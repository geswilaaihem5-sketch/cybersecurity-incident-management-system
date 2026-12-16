package cims.model;

import cims.util.InputValidator;

/** A security team member who investigates incidents. */
public class Analyst extends Person {
    private String specialisation;

    public Analyst(String id, String fullName, String email, String specialisation) {
        super(id, fullName, email);
        this.specialisation = InputValidator.requireText(specialisation, "Specialisation");
    }

    public String getSpecialisation() {
        return specialisation;
    }

    public void setSpecialisation(String specialisation) {
        this.specialisation = InputValidator.requireText(specialisation, "Specialisation");
    }

    @Override
    public String getRoleDescription() {
        return "Security analyst specialising in " + specialisation;
    }

    @Override
    public String getDetailName() {
        return "Specialisation";
    }

    @Override
    public String getDetail() {
        return specialisation;
    }

    @Override
    protected void setDetail(String value) {
        setSpecialisation(value);
    }
}
