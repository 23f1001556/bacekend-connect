package com.connect.myapp.domain.Subject.entity.enums;

public enum AllSubject {
    MATHS1("Mathematics I"),
    STATS1("Statistics I"),
    ENG1("English I"),
    CT("Computational Thinking"),
    MATHS2("Mathematics II"),
    STATS2("Statistics II"),
    ENG2("English II"),
    PYTHON("Python Programming"),

    // Diploma Level - Programming
    DBMS("Database Management"),
    PDSA("Programming & DSA"),
    MAD1("Modern App Dev I"),
    MAD2("Modern App Dev II"),
    SC("System Commands"),
    MAD1_PROJECT("MAD I Project"),
    MAD2_PROJECT("MAD II Project"),

    // Diploma Level - Data Science
    MLF("ML Foundations"),
    MLP("ML Practice"),
    MLT("ML Techniques"),
    TDS("Tools in Data Science"),
    BDM("Business Data Mgmt"),
    BA("Business Analytics"),
    MLP_PROJECT("MLP Project"),
    BDM_PROJECT("BDM Project"),
    DL("Deep Learning"),
    DL_PROJECT("DL Project");

    private final String label;

    AllSubject(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
