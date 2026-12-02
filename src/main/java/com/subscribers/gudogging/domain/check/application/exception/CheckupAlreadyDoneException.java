package com.subscribers.gudogging.domain.check.application.exception;

import com.subscribers.gudogging.global.common.exception.ApplicationException;

public class CheckupAlreadyDoneException extends ApplicationException {

    public CheckupAlreadyDoneException() {
        super(CheckErrorCode.CHECKUP_ALREADY_DONE);
    }
}
