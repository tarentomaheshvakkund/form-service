package com.tarento.formservice.modelsv2;

import lombok.*;

@Data
@Builder
@ToString(includeFieldNames = true)
@AllArgsConstructor(access = AccessLevel.PUBLIC)
@NoArgsConstructor(access = AccessLevel.PUBLIC)
public class QuestionResponse {
    private String question;     // Question text
    private Object answer;       // Answer (String or numeric)
    private String questionId;   // Optional question ID
    private String answerType;   // e.g., "text", "rating", "date"
}

