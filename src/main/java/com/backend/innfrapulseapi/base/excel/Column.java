package com.backend.innfrapulseapi.base.excel;


import lombok.Getter;

@Getter
public class Column{

    private String field;
    private String title;
    private Class<?> type;

    public Column(String field, String title) {
        this.field = field;
        this.title = title;
    }

    public Column(String field, String title, Class<?> type) {
        this.field = field;
        this.title = title;
        this.type = type;
    }
}
