package io.example.qa.api.dto.request;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * One phone number of a SIP trunk (swagger: DialPhoneNumberRequest) — a {@code phone} in E.164 format
 * and an optional dialing {@code prefix} (digits only, ≤4). For positive tests the prefix is left
 * empty (per the test rules). The backend validates the phone with libphonenumber, so only
 * real-format numbers pass.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class DialPhoneNumberRequest {
    private String phone;
    private String prefix;
}
