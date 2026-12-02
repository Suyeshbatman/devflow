package com.devflow.analytics.event;


// [CLASS] The JSON parsed, but the event makes no sense (missing ids, no items...).
//   Retrying won't help, so it goes straight to the dead-letter topic.
public class InvalidEventException extends RuntimeException{
    public InvalidEventException(String message){
        super(message);
    }
}
