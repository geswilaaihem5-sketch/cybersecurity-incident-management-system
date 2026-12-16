package cims.model;

import cims.util.InputValidator;

/** The data and behaviour shared by everyone who works with incidents. */
public abstract class Person implements Identifiable {
    private final String id;
    private String fullName;
    private String email;

    protected Person(String id, String fullName, String email) {
        this.id = InputValidator.requireText(id, "ID");
        this.fullName = InputValidator.requireText(fullName, "Full name");
        this.email = InputValidator.requireEmail(email);
    }

    /** Describes what this person does. Each kind of person answers differently. */
    public abstract String getRoleDescription();

    /** Returns the name of the attribute that only this kind of person has, for example "Department". */
    public abstract String getDetailName();

    /** Returns the value of that attribute. */
    public abstract String getDetail();

    /** Changes the value of that attribute, or throws if it is empty. */
    protected abstract void setDetail(String value);

    @Override
    public String getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = InputValidator.requireText(fullName, "Full name");
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = InputValidator.requireEmail(email);
    }

    /** Changes all editable details at once. If any value is invalid, nothing is changed. */
    public void updateDetails(String fullName, String email, String detail) {
        String newFullName = InputValidator.requireText(fullName, "Full name");
        String newEmail = InputValidator.requireEmail(email);
        setDetail(detail);
        this.fullName = newFullName;
        this.email = newEmail;
    }

    @Override
    public String toString() {
        return id + ": " + fullName + " <" + email + ">, " + getRoleDescription();
    }
}
