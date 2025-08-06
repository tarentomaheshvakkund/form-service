package com.tarento.formservice.modelsv2;

import lombok.Builder;
import lombok.Data;
import lombok.ToString;

@Data
@Builder
@ToString(includeFieldNames = true)
public class QuestionResponse {
    private String question;     // Question text
    private Object answer;       // Answer (String or numeric)
    private String questionId;   // Optional question ID
    private String answerType;   // e.g., "text", "rating", "date"
}

