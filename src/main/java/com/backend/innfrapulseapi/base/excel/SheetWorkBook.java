package com.backend.innfrapulseapi.base.excel;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;
import java.util.Map;

@Getter
@AllArgsConstructor
public class SheetWorkBook {

    private String sheetName;
    private List<Column> columnData;
    private List<Map<String, Object>> rowData;
    private MergeCell mergeCell;

}
