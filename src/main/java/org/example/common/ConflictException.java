package org.example.common;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

// Requesten er gyldig, men strider mod det, der allerede er registreret (409),
// fx et nummer, der er brugt, eller en bakke, der er fuld
@ResponseStatus(HttpStatus.CONFLICT)
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
