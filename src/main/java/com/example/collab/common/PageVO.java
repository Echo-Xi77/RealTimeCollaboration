package com.example.collab.common;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "分页结果")
public class PageVO<T> {

    @Schema(description = "当前页记录")
    private List<T> records;

    @Schema(description = "记录总数", example = "100")
    private long total;

    public PageVO() {
    }

    public PageVO(List<T> records, long total) {
        this.records = records;
        this.total = total;
    }

    public List<T> getRecords() {
        return records;
    }

    public void setRecords(List<T> records) {
        this.records = records;
    }

    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = total;
    }
}
