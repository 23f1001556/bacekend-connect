package com.connect.myapp.domain.Subject.dto;


import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SubjectDTO {

    private String subjectCode;
    private String subjectName;
    private Long id;
    private String name;
    private String shareToken;

    public SubjectDTO(String subjectCode, String subjectName) {
        this.subjectCode = subjectCode;
        this.subjectName = subjectName;
        this.name = subjectName;
    }

    public SubjectDTO() {}
}