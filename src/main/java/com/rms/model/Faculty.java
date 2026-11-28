package com.rms.model;

import java.util.ArrayList;
import java.util.List;

public class Faculty {

    private int id;
    private String name;
    private final List<Department> departments = new ArrayList<>();

    public Faculty() {
    }

    public Faculty(int id, String name) {
        this.id = id;
        this.name = name;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public List<Department> getDepartments() {
        return departments;
    }
}
