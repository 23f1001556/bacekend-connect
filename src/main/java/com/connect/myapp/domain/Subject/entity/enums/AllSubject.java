package com.connect.myapp.domain.Subject.entity.enums;

public enum AllSubject {
    // Foundation Level
    MATHS1("Mathematics I", "Foundation"),
    STATS1("Statistics I", "Foundation"),
    ENG1("English I", "Foundation"),
    CT("Computational Thinking", "Foundation"),
    MATHS2("Mathematics II", "Foundation"),
    STATS2("Statistics II", "Foundation"),
    ENG2("English II", "Foundation"),
    PYTHON("Python Programming", "Foundation"),

    // Diploma Level - Programming
    DBMS("Database Management", "Diploma in Programming"),
    PDSA("Programming & DSA", "Diploma in Programming"),
    MAD1("Modern App Dev I", "Diploma in Programming"),
    MAD2("Modern App Dev II", "Diploma in Programming"),
    SC("System Commands", "Diploma in Programming"),
    MAD1_PROJECT("MAD I Project", "Diploma in Programming"),
    MAD2_PROJECT("MAD II Project", "Diploma in Programming"),

    // Diploma Level - Data Science
    MLF("ML Foundations", "Diploma in Data Science"),
    MLP("ML Practice", "Diploma in Data Science"),
    MLT("ML Techniques", "Diploma in Data Science"),
    TDS("Tools in Data Science", "Diploma in Data Science"),
    BDM("Business Data Mgmt", "Diploma in Data Science"),
    BA("Business Analytics", "Diploma in Data Science"),
    MLP_PROJECT("MLP Project", "Diploma in Data Science"),
    BDM_PROJECT("BDM Project", "Diploma in Data Science"),
    DL("Deep Learning", "Diploma in Data Science"),
    DL_PROJECT("DL Project", "Diploma in Data Science");

    private final String label;
    private final String category;

    AllSubject(String label, String category) {
        this.label = label;
        this.category = category;
    }

    public String getLabel() {
        return label;
    }

    public String getCategory() {
        return category;
    }
}
