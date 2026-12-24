package com.bardaghji.erpmigration.adapter.domain;

public class InvalidRequestContextException extends RuntimeException{
    public InvalidRequestContextException (String message){
        super(message);
    }
}
