package com.backend.innfrapulseapi.base.excel;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;


@AllArgsConstructor
@Getter
public class MergeCell {

    private String key;
    private List<String> cols;
}
