package com.cotra.note.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

public record TravelNoteRequest(
        Integer visitId,
        String title,
        String content) {

    @JsonCreator
    public static TravelNoteRequest fromJson(
            @JsonProperty("visitId") Object visitId,
            @JsonProperty("title") Object title,
            @JsonProperty("content") Object content) {
        // 只有省略或显式传 null 才表示整趟旅行，不能把错误的编号当成 null 或截断成整数。
        if (visitId != null && !(visitId instanceof Integer)) {
            throw new IllegalArgumentException("到访编号必须是整数");
        }
        return new TravelNoteRequest(
                (Integer) visitId,
                title instanceof String text ? text : null,
                content instanceof String text ? text : null);
    }
}
